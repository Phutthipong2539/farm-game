begin;
create function public.farm_work_v19(p_session text,p_action text,p_plot integer) returns jsonb
language plpgsql security definer set search_path = '' as '
declare actor uuid := farm_private.phone_actor_v2(p_session); s farm_private.farm_state_v19%rowtype; planted bigint; current_ms bigint := (extract(epoch from pg_catalog.clock_timestamp())*1000)::bigint;
begin
 if actor is null then return jsonb_build_object(''status'',''signed_out''); end if;
 insert into farm_private.farm_state_v19(player) values(actor) on conflict(player) do nothing;
 select * into s from farm_private.farm_state_v19 where player=actor for update;
 if p_action=''start'' and s.revision=0 then s.money:=20;s.plots:=''[0,0,0,0,0,0]''::jsonb;
 elsif p_action=''buy_seed'' and s.money>=3 and s.seeds<2147483647 then s.money:=s.money-3;s.seeds:=s.seeds+1;
 elsif p_action=''sell_crop'' and s.crop>0 and s.money<=2147483640 then s.crop:=s.crop-1;s.money:=s.money+7;
 elsif p_action in (''plant'',''harvest'') and p_plot>=0 and p_plot<pg_catalog.jsonb_array_length(s.plots) then
  if pg_catalog.jsonb_typeof(s.plots->p_plot) is distinct from ''number'' then return jsonb_build_object(''status'',''not_available''); end if;
  planted:=(s.plots->>p_plot)::bigint;
  if p_action=''plant'' and s.seeds>0 and planted=0 then s.seeds:=s.seeds-1;s.plots:=pg_catalog.jsonb_set(s.plots,array[p_plot::text],pg_catalog.to_jsonb(current_ms));
  elsif p_action=''harvest'' and planted>0 and planted<=current_ms-60000 and s.crop<2147483647 then s.crop:=s.crop+1;s.plots:=pg_catalog.jsonb_set(s.plots,array[p_plot::text],''0''::jsonb);
  else return jsonb_build_object(''status'',''not_available''); end if;
 else return jsonb_build_object(''status'',''not_available''); end if;
 update farm_private.farm_state_v19 set money=s.money,seeds=s.seeds,crop=s.crop,plots=s.plots,revision=s.revision+1,updated_at=pg_catalog.now() where player=actor returning * into s;
 return jsonb_build_object(''status'',''ok'',''state'',pg_catalog.to_jsonb(s)-''player'');
end';
revoke all on function public.farm_work_v19(text,text,integer) from public, anon, authenticated;
grant execute on function public.farm_work_v19(text,text,integer) to anon, authenticated;
revoke execute on function public.farm_save_state_v19(text,bigint,integer,integer,integer,jsonb) from public, anon, authenticated;
commit;
