begin;
create table farm_private.farm_factory_recipe_control_v19 (
 player uuid primary key references farm_private.phone_auth_v2(id) on delete cascade
);
alter table farm_private.farm_factory_recipe_control_v19 enable row level security;
revoke all on farm_private.farm_factory_recipe_control_v19 from public,anon,authenticated;

-- First draw of the existing game-weather sequence, using server UTC half-hour steps.
create function farm_private.farm_factory_storm_v19(p_at timestamptz) returns boolean
language plpgsql immutable set search_path='' as $$
declare seed bigint; bits bigint; clouds bigint;
begin
 seed := ((floor(extract(epoch from p_at)/1800)::bigint*48271+614) # 25214903917) & 281474976710655;
 loop
  seed := mod(seed::numeric*25214903917+11,281474976710656)::bigint;
  bits := seed >> 17;
  clouds := bits % 101;
  exit when bits-clouds+100<2147483648;
 end loop;
 return clouds>=94;
end $$;
revoke all on function farm_private.farm_factory_storm_v19(timestamptz) from public,anon,authenticated;

create function public.farm_factory_production_v19(p_session text,p_factory smallint,p_action text,p_expected bigint,p_request uuid) returns jsonb
language plpgsql security definer set search_path='' as $$
declare a uuid:=farm_private.phone_actor_v2(p_session); s farm_private.farm_state_v19%rowtype;
 c farm_private.farm_factory_catalog_v19%rowtype; f farm_private.farm_factory_state_v19%rowtype;
 prior farm_private.farm_factory_receipt_v19%rowtype; payload jsonb; result jsonb;
 at_time timestamptz; rejected boolean:=false;
begin
 if a is null then return jsonb_build_object('status','signed_out'); end if;
 if p_request is null or p_expected is null or p_expected not between 1 and 9223372036854775806
  or p_action is null or p_action not in ('start','collect','sell','recipe_control')
  or (p_action='recipe_control' and p_factory is not null)
  or (p_action<>'recipe_control' and (p_factory is null or p_factory not between 0 and 2))
 then return jsonb_build_object('status','invalid_request'); end if;
 payload:=jsonb_build_array('production',p_factory,p_action,p_expected);
 select * into s from farm_private.farm_state_v19 where player=a for update;
 if not found then return jsonb_build_object('status','no_state'); end if;
 select * into prior from farm_private.farm_factory_receipt_v19 where player=a and request=p_request;
 if found then
  if prior.payload is distinct from payload then return jsonb_build_object('status','request_reused'); end if;
  return prior.result;
 end if;
 if s.revision<>p_expected then return jsonb_build_object('status','conflict','revision',s.revision); end if;
 at_time:=clock_timestamp();
 if p_action='recipe_control' then
  insert into farm_private.farm_factory_recipe_control_v19 values(a) on conflict do nothing;
 else
  select * into f from farm_private.farm_factory_state_v19 where player=a and factory=p_factory for update;
  if not found then return jsonb_build_object('status','not_owned'); end if;
  select * into strict c from farm_private.farm_factory_catalog_v19 where id=p_factory;
  if p_action='start' then
   if f.ready_at is not null then return jsonb_build_object('status','production_pending'); end if;
   if p_factory=1 then
    update farm_private.farm_crop_stock_v19 set quantity=quantity-1 where player=a and crop_id='field_1' and quantity>0;
   else
    update farm_private.farm_animal_state_v19 set goods=goods-1,revision=s.revision+1
     where player=a and animal=case when p_factory=0 then 'chicken' else 'cow' end and goods>0;
   end if;
   if not found then return jsonb_build_object('status','ingredient_missing'); end if;
   f.ready_at:=at_time+make_interval(secs=>c.produce_seconds);
   f.offgrade:=farm_private.farm_factory_storm_v19(at_time) and not exists
    (select 1 from farm_private.farm_factory_recipe_control_v19 where player=a);
  elsif p_action='collect' then
   if f.ready_at is null or f.ready_at>at_time then return jsonb_build_object('status','not_ready'); end if;
   rejected:=f.offgrade;
   if not rejected then
    if f.goods=2147483647 then return jsonb_build_object('status','inventory_full'); end if;
    f.goods:=f.goods+1;
   end if;
   f.ready_at:=null; f.offgrade:=false;
  else
   if f.goods=0 then return jsonb_build_object('status','nothing_to_sell'); end if;
   if s.money::bigint+c.sale_value>2147483647 then return jsonb_build_object('status','wallet_full'); end if;
   f.goods:=f.goods-1; s.money:=s.money+c.sale_value;
  end if;
  update farm_private.farm_factory_state_v19 set ready_at=f.ready_at,offgrade=f.offgrade,goods=f.goods
   where player=a and factory=p_factory returning * into f;
 end if;
 update farm_private.farm_state_v19 set money=s.money,revision=s.revision+1,updated_at=at_time where player=a returning * into s;
 result:=jsonb_build_object('status','ok','revision',s.revision,'money',s.money,'discarded',rejected,
  'factory',case when p_action='recipe_control' then null else to_jsonb(f)-'player' end);
 insert into farm_private.farm_factory_receipt_v19 values(a,p_request,payload,result);
 return result;
end $$;
revoke all on function public.farm_factory_production_v19(text,smallint,text,bigint,uuid) from public,anon,authenticated;
grant execute on function public.farm_factory_production_v19(text,smallint,text,bigint,uuid) to anon,authenticated;
commit;
