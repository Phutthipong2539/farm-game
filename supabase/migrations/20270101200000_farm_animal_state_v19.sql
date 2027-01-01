begin;
-- Server-owned animal catalog and account-scoped state; mutation rules arrive separately.
create table farm_private.farm_animal_catalog_v19 (
 id text primary key check(id in ('chicken','cow','pig','buffalo')),
 buy_cost integer not null check(buy_cost>0),
 min_level integer not null check(min_level>0),
 feed_cost integer not null check(feed_cost>0),
 sale_value integer not null check(sale_value>0),
 produce_seconds integer not null check(produce_seconds>0)
);
insert into farm_private.farm_animal_catalog_v19 values
 ('chicken',12,1,2,6,60),('cow',45,3,5,14,180),('pig',20,1,2,8,120),('buffalo',40,1,2,16,240);
create table farm_private.farm_animal_state_v19 (
 player uuid not null references farm_private.phone_auth_v2(id) on delete cascade,
 animal text not null references farm_private.farm_animal_catalog_v19(id),
 fed_at timestamptz not null,
 watered_at timestamptz not null,
 ready_at timestamptz,
 goods integer not null default 0 check(goods>=0),
 revision bigint not null default 1 check(revision>0),
 primary key(player,animal),
 check(ready_at is null or ready_at>=fed_at)
);
alter table farm_private.farm_animal_catalog_v19 enable row level security;
alter table farm_private.farm_animal_state_v19 enable row level security;
revoke all on farm_private.farm_animal_catalog_v19,farm_private.farm_animal_state_v19 from public,anon,authenticated;
create function public.farm_load_animals_v19(p_session text) returns jsonb
language plpgsql stable security definer set search_path = '' as $$
declare a uuid:=farm_private.phone_actor_v2(p_session); animals jsonb;
begin
 if a is null then return pg_catalog.jsonb_build_object('status','signed_out'); end if;
 select coalesce(pg_catalog.jsonb_agg(pg_catalog.to_jsonb(s)-'player' order by s.animal),'[]'::jsonb)
 into animals from farm_private.farm_animal_state_v19 s where s.player=a;
 return pg_catalog.jsonb_build_object('status','ok','animals',animals);
end;
$$;
revoke all on function public.farm_load_animals_v19(text) from public,anon,authenticated;
grant execute on function public.farm_load_animals_v19(text) to anon,authenticated;
commit;
