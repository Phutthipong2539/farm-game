begin;
alter table farm_private.farm_state_v19 add column shop_stock jsonb not null default '{}'::jsonb;
create table farm_private.shop_price_v19 (id text primary key, baht integer not null default 10 check (baht>=0), units integer not null default 1 check (units>0));
insert into farm_private.shop_price_v19(id) select prefix || '_' || n from (values ('field',17),('vegetable',20),('fruit',12),('herb',11),('flower',7)) as ranges(prefix,max_n) cross join lateral pg_catalog.generate_series(1,max_n) n where prefix<>'field' or n<>2;
insert into farm_private.shop_price_v19(id,units) values ('cassava',10),('fertilizer',1);
revoke all on farm_private.shop_price_v19 from public,anon,authenticated;
create function public.farm_shop_prices_v19(p_session text) returns jsonb language sql stable security definer set search_path=pg_catalog as $fn$
 select case when farm_private.phone_actor_v2(p_session) is not null then (select jsonb_object_agg(id,baht) from farm_private.shop_price_v19) end;
$fn$;
create function public.farm_shop_buy_v19(p_session text,p_id text,p_quantity integer,p_quote integer) returns jsonb language plpgsql security definer set search_path=pg_catalog as $fn$
declare a uuid := farm_private.phone_actor_v2(p_session); item farm_private.shop_price_v19%rowtype; s farm_private.farm_state_v19%rowtype; total bigint; qty bigint;
begin
 if a is null then return jsonb_build_object('status','signed_out'); end if;
 if p_quantity is null or p_quantity<1 then return jsonb_build_object('status','invalid_quantity'); end if;
 select * into item from farm_private.shop_price_v19 where id=p_id for share;
 if not found then return jsonb_build_object('status','invalid_item'); end if;
 if item.baht is distinct from p_quote then return jsonb_build_object('status','price_changed'); end if;
 select * into s from farm_private.farm_state_v19 where player=a for update;
 if not found or s.revision=0 then return jsonb_build_object('status','not_available'); end if;
 total := item.baht::bigint*p_quantity;
 if total>s.money then return jsonb_build_object('status','insufficient_funds'); end if;
 qty := (case when p_id='fertilizer' then s.fertilizer else coalesce((s.shop_stock->>p_id)::bigint,0) end)+item.units::bigint*p_quantity;
 if qty>2147483647 then return jsonb_build_object('status','inventory_full'); end if;
 update farm_private.farm_state_v19 set money=s.money-total::integer,
  fertilizer=case when p_id='fertilizer' then qty::integer else s.fertilizer end,
  shop_stock=case when p_id='fertilizer' then s.shop_stock else s.shop_stock||jsonb_build_object(p_id,qty) end,
  revision=s.revision+1,updated_at=now() where player=a returning * into s;
 return jsonb_build_object('status','ok','state',to_jsonb(s)-'player');
end;
$fn$;
revoke all on function public.farm_shop_prices_v19(text),public.farm_shop_buy_v19(text,text,integer,integer) from public,anon,authenticated;
grant execute on function public.farm_shop_prices_v19(text),public.farm_shop_buy_v19(text,text,integer,integer) to anon,authenticated;
commit;
