begin;
create function public.farm_change_pin_v19(p_session text,p_old_pin text,p_new_pin text) returns boolean
language plpgsql security definer set search_path = '' as '
declare actor uuid := farm_private.phone_actor_v2(p_session); account_phone text; proof text; pe bytea;
begin
 if actor is null or p_old_pin is null or p_new_pin is null or p_old_pin !~ ''^[0-9]{6}$'' or p_new_pin !~ ''^[0-9]{6}$'' or p_old_pin=p_new_pin then return false; end if;
 select a.phone into account_phone from farm_private.phone_auth_v2 a where a.id=actor for update;
 if account_phone is null or farm_private.phone_actor_v2(p_session) is distinct from actor then return false; end if;
 proof := public.farm_phone_login_v2(account_phone,p_old_pin);
 if farm_private.phone_actor_v2(proof) is distinct from actor then return false; end if;
 select pepper into strict pe from farm_private.pin_pepper;
 update farm_private.phone_auth_v2 a set verifier=extensions.crypt(pg_catalog.encode(extensions.hmac(pg_catalog.convert_to(''farm-v2:''||account_phone||'':''||p_new_pin,''UTF8''),pe,''sha256''),''hex''),extensions.gen_salt(''bf'',10)) where a.id=actor;
 delete from farm_private.phone_sessions_v2 s where s.player=actor and s.digest is distinct from extensions.digest(p_session,''sha256'');
 return true;
end';
revoke all on function public.farm_change_pin_v19(text,text,text) from public, anon, authenticated;
grant execute on function public.farm_change_pin_v19(text,text,text) to anon, authenticated;
commit;
