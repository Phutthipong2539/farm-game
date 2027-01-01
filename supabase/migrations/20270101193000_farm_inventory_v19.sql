begin;
create table farm_private.farm_inventory_receipt_v19 (
 player uuid not null references farm_private.phone_auth_v2(id) on delete cascade,
 request uuid not null,
 expected bigint not null check (expected > 0),
 item text not null,
 quantity integer not null check (quantity between 1 and 1000),
 quote integer not null check (quote >= 0),
 result jsonb not null,
 primary key(player,request)
);
alter table farm_private.farm_inventory_receipt_v19 enable row level security;
revoke all on farm_private.farm_inventory_receipt_v19 from public, anon, authenticated;

create function public.farm_inventory_buy_v19(p_session text,p_id text,p_quantity integer,p_quote integer,p_expected bigint,p_request uuid) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare a uuid:=farm_private.phone_actor_v2(p_session); rev bigint; prior farm_private.farm_inventory_receipt_v19%rowtype; result jsonb;
begin
 if a is null then return pg_catalog.jsonb_build_object('status','signed_out'); end if;
 if p_request is null or p_expected is null or p_expected<=0 or p_expected>=9223372036854775807 or p_id is null or pg_catalog.length(p_id) not between 1 and 100 or p_quantity is null or p_quantity not between 1 and 1000 or p_quote is null or p_quote<0 then
  return pg_catalog.jsonb_build_object('status','invalid');
 end if;
 -- Keep the price-before-state lock order of the existing shop operation.
 perform 1 from farm_private.shop_price_v19 where id=p_id for share;
 select revision into rev from farm_private.farm_state_v19 where player=a for update;
 if not found then return pg_catalog.jsonb_build_object('status','not_available'); end if;
 select * into prior from farm_private.farm_inventory_receipt_v19 where player=a and request=p_request;
 if found then
  if (prior.expected,prior.item,prior.quantity,prior.quote) is distinct from (p_expected,p_id,p_quantity,p_quote) then
   return pg_catalog.jsonb_build_object('status','invalid');
  end if;
  return prior.result || pg_catalog.jsonb_build_object('replayed',true);
 end if;
 if rev<>p_expected then return pg_catalog.jsonb_build_object('status','conflict','revision',rev); end if;
 result:=public.farm_shop_buy_v19(p_session,p_id,p_quantity,p_quote);
 if result->>'status'='ok' then
  insert into farm_private.farm_inventory_receipt_v19(player,request,expected,item,quantity,quote,result)
  values(a,p_request,p_expected,p_id,p_quantity,p_quote,result - 'state');
 end if;
 return result;
end;
$$;
revoke all on function public.farm_inventory_buy_v19(text,text,integer,integer,bigint,uuid) from public, anon, authenticated;
grant execute on function public.farm_inventory_buy_v19(text,text,integer,integer,bigint,uuid) to anon, authenticated;
commit;
