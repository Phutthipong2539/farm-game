begin;
create table farm_private.farm_factory_receipt_v19 (
 player uuid not null references farm_private.phone_auth_v2(id) on delete cascade,
 request uuid not null, payload jsonb not null, result jsonb not null,
 primary key(player,request)
);
alter table farm_private.farm_factory_receipt_v19 enable row level security;
revoke all on farm_private.farm_factory_receipt_v19 from public,anon,authenticated;

create function public.farm_load_factories_v19(p_session text) returns jsonb
language plpgsql stable security definer set search_path='' as $$
declare a uuid:=farm_private.phone_actor_v2(p_session); rev bigint; items jsonb;
begin
 if a is null then return jsonb_build_object('status','signed_out'); end if;
 select revision into rev from farm_private.farm_state_v19 where player=a;
 select coalesce(jsonb_agg(to_jsonb(f)-'player' order by f.factory),'[]'::jsonb) into items
 from farm_private.farm_factory_state_v19 f where f.player=a;
 return jsonb_build_object('status','ok','revision',rev,'factories',items);
end $$;

-- Building transactions only. Production, weather and stock consumption are a separate migration.
create function public.farm_factory_building_v19(p_session text,p_factory smallint,p_action text,p_slot smallint,p_expected bigint,p_request uuid) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=farm_private.phone_actor_v2(p_session); s farm_private.farm_state_v19%rowtype;
 c farm_private.farm_factory_catalog_v19%rowtype; f farm_private.farm_factory_state_v19%rowtype;
 old farm_private.farm_factory_receipt_v19%rowtype; v_xp integer; dest smallint; payload jsonb; result jsonb;
begin
 if a is null then return jsonb_build_object('status','signed_out'); end if;
 if p_factory is null or p_factory not between 0 and 2 or p_action is null or p_action not in ('buy','move')
  or p_request is null or p_expected is null or p_expected<1
  or (p_action='move' and (p_slot is null or p_slot not between 0 and 5))
  or (p_action='buy' and p_slot is not null) then return jsonb_build_object('status','invalid_request'); end if;
 payload:=jsonb_build_array(p_factory,p_action,p_slot,p_expected);
 select * into s from farm_private.farm_state_v19 where player=a for update;
 if not found then return jsonb_build_object('status','no_state'); end if;
 select * into old from farm_private.farm_factory_receipt_v19 where player=a and request=p_request;
 if found then
  if old.payload<>payload then return jsonb_build_object('status','request_reused'); end if;
  return old.result;
 end if;
 if s.revision<>p_expected then return jsonb_build_object('status','conflict','revision',s.revision); end if;
 select * into f from farm_private.farm_factory_state_v19 where player=a and factory=p_factory;
 if p_action='buy' then
  if f.factory is not null then return jsonb_build_object('status','already_owned'); end if;
  select * into strict c from farm_private.farm_factory_catalog_v19 where id=p_factory;
  select xp into v_xp from farm_private.farm_animal_care_v19 where player=a;
  if 1+coalesce(v_xp,0)/25<c.min_level then return jsonb_build_object('status','level_required'); end if;
  if s.money<c.buy_cost then return jsonb_build_object('status','insufficient_money'); end if;
  dest:=p_factory;
 else
  if f.factory is null then return jsonb_build_object('status','not_owned'); end if;
  if f.ready_at is not null then return jsonb_build_object('status','production_pending'); end if;
  dest:=p_slot;
 end if;
 if exists(select 1 from farm_private.farm_factory_state_v19 where player=a and slot=dest and factory<>p_factory)
  or (dest<3 and dest<>p_factory and not exists(select 1 from farm_private.farm_factory_state_v19 where player=a and factory=dest))
 then return jsonb_build_object('status','slot_taken'); end if;
 if p_action='buy' then
  insert into farm_private.farm_factory_state_v19(player,factory,slot) values(a,p_factory,dest) returning * into f;
  s.money:=s.money-c.buy_cost;
 else
  update farm_private.farm_factory_state_v19 set slot=dest where player=a and factory=p_factory returning * into f;
 end if;
 update farm_private.farm_state_v19 set money=s.money,revision=s.revision+1,updated_at=now() where player=a returning * into s;
 result:=jsonb_build_object('status','ok','revision',s.revision,'money',s.money,'factory',to_jsonb(f)-'player');
 insert into farm_private.farm_factory_receipt_v19 values(a,p_request,payload,result);
 return result;
end $$;
revoke all on function public.farm_load_factories_v19(text),public.farm_factory_building_v19(text,smallint,text,smallint,bigint,uuid) from public,anon,authenticated;
grant execute on function public.farm_load_factories_v19(text),public.farm_factory_building_v19(text,smallint,text,smallint,bigint,uuid) to anon,authenticated;
commit;
