begin;
create table farm_private.farm_resume_v19 (
 player uuid primary key references farm_private.phone_auth_v2(id) on delete cascade,
 location text not null check (location in ('farm','work','field','vegetable','orchard','shop')),
 revision bigint not null check (revision > 0),
 last_request uuid not null,
 updated_at timestamptz not null default now()
);
alter table farm_private.farm_resume_v19 enable row level security;
revoke all on farm_private.farm_resume_v19 from public, anon, authenticated;

create function public.farm_load_resume_v19(p_session text) returns jsonb
language plpgsql stable security definer set search_path = '' as $$
declare a uuid := farm_private.phone_actor_v2(p_session); r farm_private.farm_resume_v19%rowtype;
begin
 if a is null then return pg_catalog.jsonb_build_object('status','signed_out'); end if;
 select * into r from farm_private.farm_resume_v19 where player=a;
 return pg_catalog.jsonb_build_object('status','ok','location',coalesce(r.location,'farm'),'revision',coalesce(r.revision,0));
end;
$$;

create function public.farm_save_resume_v19(p_session text,p_location text,p_expected bigint,p_request uuid) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare a uuid := farm_private.phone_actor_v2(p_session); r farm_private.farm_resume_v19%rowtype;
begin
 if a is null then return pg_catalog.jsonb_build_object('status','signed_out'); end if;
 if p_request is null or p_expected is null or p_expected < 0 or p_expected >= 9223372036854775807 or
    p_location is null or p_location not in ('farm','work','field','vegetable','orchard','shop') then
  return pg_catalog.jsonb_build_object('status','invalid');
 end if;
 if p_expected=0 then
  insert into farm_private.farm_resume_v19(player,location,revision,last_request)
  values(a,p_location,1,p_request) on conflict(player) do nothing returning * into r;
  if found then return pg_catalog.jsonb_build_object('status','ok','location',r.location,'revision',r.revision); end if;
 end if;
 select * into r from farm_private.farm_resume_v19 where player=a for update;
 if not found then return pg_catalog.jsonb_build_object('status','conflict','location','farm','revision',0); end if;
 if r.last_request=p_request then
  if r.location<>p_location or r.revision-1<>p_expected then
   return pg_catalog.jsonb_build_object('status','invalid');
  end if;
 elsif r.revision<>p_expected then
  return pg_catalog.jsonb_build_object('status','conflict','location',r.location,'revision',r.revision);
 else
  update farm_private.farm_resume_v19 set location=p_location, revision=r.revision+1,
   last_request=p_request, updated_at=pg_catalog.now() where player=a returning * into r;
 end if;
 return pg_catalog.jsonb_build_object('status','ok','location',r.location,'revision',r.revision);
end;
$$;

revoke all on function public.farm_load_resume_v19(text) from public, anon, authenticated;
revoke all on function public.farm_save_resume_v19(text,text,bigint,uuid) from public, anon, authenticated;
grant execute on function public.farm_load_resume_v19(text) to anon, authenticated;
grant execute on function public.farm_save_resume_v19(text,text,bigint,uuid) to anon, authenticated;
commit;
