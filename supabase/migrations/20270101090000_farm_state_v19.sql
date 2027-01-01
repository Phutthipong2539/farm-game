begin;
create table if not exists farm_private.farm_state_v19 (
 player uuid primary key references farm_private.phone_auth_v2(id),
 money integer not null default 0 check (money >= 0),
 seeds integer not null default 0 check (seeds >= 0),
 crop integer not null default 0 check (crop >= 0),
 plots jsonb not null default '[]'::jsonb check (jsonb_typeof(plots) = 'array' and jsonb_array_length(plots) <= 9),
 revision bigint not null default 0 check (revision >= 0),
 updated_at timestamptz not null default now()
);
alter table farm_private.farm_state_v19 enable row level security;
revoke all on table farm_private.farm_state_v19 from public, anon, authenticated;
create or replace function public.farm_load_state_v19(p_session text) returns jsonb
language plpgsql stable security definer set search_path = '' as '
declare actor uuid := farm_private.phone_actor_v2(p_session); out_state jsonb;
begin
 if actor is null then return null; end if;
 select pg_catalog.to_jsonb(s) - ''player'' into out_state from farm_private.farm_state_v19 s where s.player=actor;
 return coalesce(out_state, ''{"money":0,"seeds":0,"crop":0,"plots":[],"revision":0}''::jsonb);
end';
create or replace function public.farm_save_state_v19(p_session text,p_revision bigint,p_money integer,p_seeds integer,p_crop integer,p_plots jsonb) returns bigint
language plpgsql security definer set search_path = '' as '
declare actor uuid := farm_private.phone_actor_v2(p_session); next_revision bigint;
begin
 if actor is null or p_revision is null or p_revision < 0 or p_money is null or p_money < 0 or p_seeds is null or p_seeds < 0 or p_crop is null or p_crop < 0 or p_plots is null or pg_catalog.jsonb_typeof(p_plots) <> ''array'' then return null; end if;
 if pg_catalog.jsonb_array_length(p_plots) > 9 then return null; end if;
 if p_revision=0 then
  insert into farm_private.farm_state_v19(player,money,seeds,crop,plots,revision) values(actor,p_money,p_seeds,p_crop,p_plots,1) on conflict(player) do nothing returning revision into next_revision;
 else
  update farm_private.farm_state_v19 s set money=p_money,seeds=p_seeds,crop=p_crop,plots=p_plots,revision=s.revision+1,updated_at=pg_catalog.now() where s.player=actor and s.revision=p_revision returning s.revision into next_revision;
 end if;
 return next_revision;
end';
revoke all on function public.farm_load_state_v19(text) from public, anon, authenticated;
revoke all on function public.farm_save_state_v19(text,bigint,integer,integer,integer,jsonb) from public, anon, authenticated;
grant execute on function public.farm_load_state_v19(text) to anon, authenticated;
grant execute on function public.farm_save_state_v19(text,bigint,integer,integer,integer,jsonb) to anon, authenticated;
commit;
