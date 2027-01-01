begin;
create table farm_private.farm_profile_v19 (
 player uuid primary key references farm_private.phone_auth_v2(id),
 display_name text not null check (char_length(display_name) between 1 and 32)
);
alter table farm_private.farm_profile_v19 enable row level security;
revoke all on table farm_private.farm_profile_v19 from public, anon, authenticated;
create function public.farm_signup_v19(p_name text,p_phone text,p_pin text) returns text
language plpgsql security definer set search_path = '' as '
declare name_clean text := pg_catalog.btrim(p_name); session_token text; actor uuid;
begin
 if name_clean is null or pg_catalog.char_length(name_clean) not between 1 and 32 or name_clean ~ ''[[:cntrl:]]'' then return null; end if;
 if public.farm_phone_signup_v2(p_phone,p_pin) is distinct from true then return null; end if;
 session_token := public.farm_phone_login_v2(p_phone,p_pin);
 actor := farm_private.phone_actor_v2(session_token);
 if actor is null then raise exception ''New farm session unavailable''; end if;
 insert into farm_private.farm_profile_v19(player,display_name) values(actor,name_clean);
 insert into farm_private.farm_state_v19(player) values(actor);
 return session_token;
end';
revoke all on function public.farm_signup_v19(text,text,text) from public, anon, authenticated;
grant execute on function public.farm_signup_v19(text,text,text) to anon, authenticated;
commit;
