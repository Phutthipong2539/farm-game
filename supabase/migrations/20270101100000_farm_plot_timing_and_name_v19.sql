begin;
alter table farm_private.farm_state_v19
 add column fertilizer integer not null default 0 check (fertilizer >= 0),
 add column plot_timing jsonb not null default '{}'::jsonb check (jsonb_typeof(plot_timing) = 'object');

create or replace function public.farm_work_v19(p_session text,p_action text,p_plot integer) returns jsonb
language plpgsql security definer set search_path = '' as '
declare actor uuid := farm_private.phone_actor_v2(p_session); s farm_private.farm_state_v19%rowtype; planted bigint; ready_at bigint; current_ms bigint := (extract(epoch from pg_catalog.clock_timestamp())*1000)::bigint;
begin
 if actor is null then return jsonb_build_object(''status'',''signed_out''); end if;
 insert into farm_private.farm_state_v19(player) values(actor) on conflict(player) do nothing;
 select * into s from farm_private.farm_state_v19 where player=actor for update;
 if p_action=''start'' and s.revision=0 then s.money:=20;s.plots:=''[0,0,0,0,0,0]''::jsonb;
 elsif p_action=''buy_seed'' and s.money>=3 and s.seeds<2147483647 then s.money:=s.money-3;s.seeds:=s.seeds+1;
 elsif p_action=''buy_fertilizer'' and s.revision>0 and s.money>=5 and s.fertilizer<2147483647 then s.money:=s.money-5;s.fertilizer:=s.fertilizer+1;
 elsif p_action=''sell_crop'' and s.crop>0 and s.money<=2147483640 then s.crop:=s.crop-1;s.money:=s.money+7;
 elsif p_action in (''plant'',''harvest'',''fertilize'') and p_plot>=0 and p_plot<pg_catalog.jsonb_array_length(s.plots) then
  if pg_catalog.jsonb_typeof(s.plots->p_plot) is distinct from ''number'' then return jsonb_build_object(''status'',''not_available''); end if;
  planted:=(s.plots->>p_plot)::bigint;
  -- Legacy plots keep their original planted timestamp and 60-second deadline.
  ready_at:=coalesce((s.plot_timing #>> array[p_plot::text,''ready_at''])::bigint,planted+60000);
  if p_action=''plant'' and s.seeds>0 and planted=0 then s.seeds:=s.seeds-1;s.plots:=pg_catalog.jsonb_set(s.plots,array[p_plot::text],pg_catalog.to_jsonb(current_ms));
   s.plot_timing:=s.plot_timing || pg_catalog.jsonb_build_object(p_plot::text,pg_catalog.jsonb_build_object(''ready_at'',current_ms+60000));
  elsif p_action=''fertilize'' and planted>0 and ready_at>current_ms and s.fertilizer>0 and not coalesce((s.plot_timing #>> array[p_plot::text,''fertilized''])::boolean,false) then
   s.fertilizer:=s.fertilizer-1;
   s.plot_timing:=s.plot_timing || pg_catalog.jsonb_build_object(p_plot::text,pg_catalog.jsonb_build_object(''ready_at'',current_ms+greatest(1,(ready_at-current_ms)*65/100),''fertilized'',true));
  elsif p_action=''harvest'' and planted>0 and ready_at<=current_ms and s.crop<2147483647 then s.crop:=s.crop+1;s.plots:=pg_catalog.jsonb_set(s.plots,array[p_plot::text],''0''::jsonb);s.plot_timing:=s.plot_timing-p_plot::text;
  else return jsonb_build_object(''status'',''not_available''); end if;
 else return jsonb_build_object(''status'',''not_available''); end if;
 update farm_private.farm_state_v19 set money=s.money,seeds=s.seeds,crop=s.crop,plots=s.plots,fertilizer=s.fertilizer,plot_timing=s.plot_timing,revision=s.revision+1,updated_at=pg_catalog.now() where player=actor returning * into s;
 return jsonb_build_object(''status'',''ok'',''state'',pg_catalog.to_jsonb(s)-''player'');
end';
revoke all on function public.farm_work_v19(text,text,integer) from public, anon, authenticated;
grant execute on function public.farm_work_v19(text,text,integer) to anon, authenticated;
create function public.farm_change_name_v19(p_session text,p_name text) returns boolean
language plpgsql security definer set search_path = '' as $fn$
declare actor uuid := farm_private.phone_actor_v2(p_session); name_clean text := pg_catalog.btrim(p_name);
begin
 if actor is null or name_clean is null or pg_catalog.char_length(name_clean) not between 1 and 32 or name_clean ~ '[[:cntrl:]]' then return false; end if;
 insert into farm_private.farm_profile_v19(player,display_name) values(actor,name_clean)
 on conflict(player) do update set display_name=excluded.display_name;
 return true;
end;
$fn$;
revoke all on function public.farm_change_name_v19(text,text) from public, anon, authenticated;
grant execute on function public.farm_change_name_v19(text,text) to anon, authenticated;
commit;
