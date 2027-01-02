begin;
create function public.farm_current_player_uuid_v19(p_session text)
returns uuid
language sql stable strict security definer
set search_path = ''
as $$
  select farm_private.phone_actor_v2(p_session);
$$;
revoke all on function public.farm_current_player_uuid_v19(text) from public, anon, authenticated;
grant execute on function public.farm_current_player_uuid_v19(text) to anon, authenticated;
commit;
