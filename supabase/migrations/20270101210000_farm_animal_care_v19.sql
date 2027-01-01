begin;
alter table farm_private.farm_animal_state_v19 add column isolated boolean not null default false;
create table farm_private.farm_animal_care_v19 (
 player uuid primary key references farm_private.phone_auth_v2(id) on delete cascade,
 phase_started_at timestamptz not null default now(),
 gate_schedule text not null default 'day' check(gate_schedule in ('day','short','night')),
 xp integer not null default 0 check(xp>=0)
);
alter table farm_private.farm_animal_care_v19 enable row level security;
revoke all on farm_private.farm_animal_care_v19 from public,anon,authenticated;
alter table farm_private.farm_animal_receipt_v19 drop constraint farm_animal_receipt_v19_action_check;
alter table farm_private.farm_animal_receipt_v19 add check(action in ('buy','feed','collect','sell','water','isolate','return','gate_day','gate_short','gate_night'));
create or replace function public.farm_animal_work_v19(p_session text,p_animal text,p_action text,p_expected bigint,p_request uuid) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare a uuid:=farm_private.phone_actor_v2(p_session); t timestamptz:=pg_catalog.clock_timestamp(); s farm_private.farm_state_v19%rowtype; c farm_private.farm_animal_catalog_v19%rowtype; pet farm_private.farm_animal_state_v19%rowtype; receipt farm_private.farm_animal_receipt_v19%rowtype; care farm_private.farm_animal_care_v19%rowtype; phase int; slot int; minute_of_day int; gate_open boolean; marks int[]:=array[360,720,780,960,1140,1440,1800]; health numeric; result jsonb;
begin
 if a is null then return pg_catalog.jsonb_build_object('status','signed_out'); end if;
 if p_request is null or p_expected is null or p_expected<=0 or p_expected>=9223372036854775807 or p_animal is null or p_animal not in ('chicken','cow','pig','buffalo') or p_action is null or p_action not in ('buy','feed','collect','sell','water','isolate','return','gate_day','gate_short','gate_night') then return pg_catalog.jsonb_build_object('status','invalid'); end if;
 select * into s from farm_private.farm_state_v19 where player=a for update;
 if not found or s.revision=0 then return pg_catalog.jsonb_build_object('status','not_available'); end if;
 select * into receipt from farm_private.farm_animal_receipt_v19 where player=a and request=p_request;
 if found then
  if (receipt.animal,receipt.action,receipt.expected) is distinct from (p_animal,p_action,p_expected) then return pg_catalog.jsonb_build_object('status','invalid');end if;
  return receipt.result || pg_catalog.jsonb_build_object('replayed',true);
 end if;
 if s.revision<>p_expected then return pg_catalog.jsonb_build_object('status','conflict','revision',s.revision);end if;
 select * into c from farm_private.farm_animal_catalog_v19 where id=p_animal;
 if not found then return pg_catalog.jsonb_build_object('status','not_available');end if;
 insert into farm_private.farm_animal_care_v19(player,phase_started_at) values(a,t) on conflict(player) do nothing;
 select * into care from farm_private.farm_animal_care_v19 where player=a;
 phase:=(greatest(0,pg_catalog.floor(extract(epoch from t-care.phase_started_at)*1000))::bigint%1800000)::int;
 slot:=phase/300000+1;
 minute_of_day:=(marks[slot]+(phase%300000)*(marks[slot+1]-marks[slot])/300000)%1440;
 gate_open:=case care.gate_schedule when 'short' then minute_of_day>=480 and minute_of_day<960 when 'night' then minute_of_day>=1080 or minute_of_day<360 else minute_of_day>=360 and minute_of_day<1080 end;
 select * into pet from farm_private.farm_animal_state_v19 where player=a and animal=p_animal for update;
 if p_action in ('gate_day','gate_short','gate_night') then
  update farm_private.farm_animal_care_v19 set gate_schedule=pg_catalog.substring(p_action,6) where player=a returning * into care;
 elsif p_action='buy' then
  if pet.player is not null then return pg_catalog.jsonb_build_object('status','already_owned');end if;
  if 1+care.xp/25<c.min_level then return pg_catalog.jsonb_build_object('status','level_required');end if;
  if s.money<c.buy_cost then return pg_catalog.jsonb_build_object('status','insufficient_funds');end if;
  s.money:=s.money-c.buy_cost;
  insert into farm_private.farm_animal_state_v19(player,animal,fed_at,watered_at) values(a,p_animal,t,t) returning * into pet;
 elsif pet.player is null then return pg_catalog.jsonb_build_object('status','not_owned');
 elsif p_action='water' then
  update farm_private.farm_animal_state_v19 set watered_at=t,revision=s.revision+1 where player=a and animal=p_animal returning * into pet;
 elsif p_action in ('isolate','return') then
  update farm_private.farm_animal_state_v19 set isolated=(p_action='isolate'),revision=s.revision+1 where player=a and animal=p_animal returning * into pet;
 elsif p_action='feed' then
  if not gate_open then return pg_catalog.jsonb_build_object('status','gate_closed');end if;
  health:=90-least(35,greatest(0,pg_catalog.floor(extract(epoch from t-pet.fed_at)/3600))*5)-least(45,greatest(0,pg_catalog.floor(extract(epoch from t-pet.watered_at)/3600))*8);
  if health<50 then return pg_catalog.jsonb_build_object('status','care_required');end if;
  if pet.ready_at is not null then return pg_catalog.jsonb_build_object('status','pending_produce');end if;
  if s.money<c.feed_cost then return pg_catalog.jsonb_build_object('status','insufficient_funds');end if;
  s.money:=s.money-c.feed_cost;
  update farm_private.farm_animal_state_v19 set fed_at=t,ready_at=t+pg_catalog.make_interval(secs=>c.produce_seconds),revision=s.revision+1 where player=a and animal=p_animal returning * into pet;
 elsif p_action='collect' then
  if not gate_open then return pg_catalog.jsonb_build_object('status','gate_closed');end if;
  if pet.isolated then return pg_catalog.jsonb_build_object('status','isolated');end if;
  if pet.ready_at is null or pet.ready_at>t then return pg_catalog.jsonb_build_object('status','not_ready');end if;
  if pet.goods=2147483647 then return pg_catalog.jsonb_build_object('status','inventory_full');end if;
  update farm_private.farm_animal_state_v19 set goods=goods+1,ready_at=null,revision=s.revision+1 where player=a and animal=p_animal returning * into pet;
 else
  if pet.goods=0 then return pg_catalog.jsonb_build_object('status','no_produce');end if;
  if s.money>2147483647-c.sale_value then return pg_catalog.jsonb_build_object('status','wallet_full');end if;
  s.money:=s.money+c.sale_value;
  update farm_private.farm_animal_state_v19 set goods=goods-1,revision=s.revision+1 where player=a and animal=p_animal returning * into pet;
 end if;
 update farm_private.farm_state_v19 set money=s.money,revision=s.revision+1,updated_at=t where player=a returning * into s;
 result:=pg_catalog.jsonb_build_object('status','ok','revision',s.revision,'money',s.money,'gate_schedule',care.gate_schedule,'xp',care.xp,'animal',pg_catalog.to_jsonb(pet)-'player');
 insert into farm_private.farm_animal_receipt_v19 values(a,p_request,p_animal,p_action,p_expected,result);
 return result;
end;
$$;
commit;
