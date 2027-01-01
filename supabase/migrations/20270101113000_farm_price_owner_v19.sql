begin;
-- Provision the verified owner's player UUID only through trusted database administration.
-- An empty table disables price administration; there is deliberately no client enrollment RPC.
create table farm_private.shop_owner_v19 (
 singleton boolean primary key default true check(singleton),
 player uuid not null
);
revoke all on farm_private.shop_owner_v19 from public,anon,authenticated;
create function public.farm_shop_can_edit_v19(p_session text) returns boolean
language sql stable security definer set search_path=pg_catalog as $fn$
 select exists(select 1 from farm_private.shop_owner_v19 where player=farm_private.phone_actor_v2(p_session));
$fn$;
create function public.farm_shop_set_price_v19(p_session text,p_id text,p_baht integer) returns boolean
language plpgsql security definer set search_path=pg_catalog as $fn$
declare actor uuid := farm_private.phone_actor_v2(p_session);
begin
 if actor is null or p_baht is null or p_baht<0 then return false; end if;
 perform 1 from farm_private.shop_owner_v19 where player=actor for share;
 if not found then return false; end if;
 update farm_private.shop_price_v19 set baht=p_baht where id=p_id;
 return found;
end;
$fn$;
revoke all on function public.farm_shop_can_edit_v19(text),public.farm_shop_set_price_v19(text,text,integer) from public,anon,authenticated;
grant execute on function public.farm_shop_can_edit_v19(text),public.farm_shop_set_price_v19(text,text,integer) to anon,authenticated;
commit;
