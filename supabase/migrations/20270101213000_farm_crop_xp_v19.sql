begin;
create table farm_private.farm_crop_xp_receipt_v19 (
 player uuid not null references farm_private.phone_auth_v2(id) on delete cascade,
 request uuid not null,
 command jsonb not null,
 result jsonb not null,
 primary key(player,request)
);
alter table farm_private.farm_crop_xp_receipt_v19 enable row level security;
revoke all on farm_private.farm_crop_xp_receipt_v19 from public,anon,authenticated;
create function public.farm_catalog_work_with_xp_v19(p_session text,p_action text,p_area text,p_plot integer,p_item text,p_expected bigint,p_request uuid) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare a uuid:=farm_private.phone_actor_v2(p_session); rev bigint; payload jsonb; old farm_private.farm_crop_xp_receipt_v19%rowtype; result jsonb; award integer; total integer;
begin
 if a is null then return pg_catalog.jsonb_build_object('status','signed_out');end if;
 if p_request is null or p_expected is null or p_expected<=0 or p_expected>=9223372036854775807 or p_action is null or p_action not in ('plant','harvest','fertilize') or p_area is null or p_area not in ('field','vegetable','orchard') or p_plot is null or p_plot not between 0 and 5 or pg_catalog.length(p_item)>100 then return pg_catalog.jsonb_build_object('status','invalid');end if;
 select revision into rev from farm_private.farm_state_v19 where player=a for update;
 if not found then return pg_catalog.jsonb_build_object('status','not_available');end if;
 payload:=pg_catalog.jsonb_build_array(p_action,p_area,p_plot,p_item,p_expected);
 select * into old from farm_private.farm_crop_xp_receipt_v19 where player=a and request=p_request;
 if found then
  if old.command is distinct from payload then return pg_catalog.jsonb_build_object('status','invalid');end if;
  return old.result || pg_catalog.jsonb_build_object('replayed',true);
 end if;
 if rev<>p_expected then return pg_catalog.jsonb_build_object('status','conflict','revision',rev);end if;
 result:=public.farm_catalog_work_v19(p_session,p_action,p_area,p_plot,p_item);
 if result->>'status' is distinct from 'ok' then return result;end if;
 award:=case p_action when 'plant' then 4 when 'harvest' then 8 else 0 end;
 insert into farm_private.farm_animal_care_v19(player,xp) values(a,award)
 on conflict(player) do update set xp=least(2147483647,farm_animal_care_v19.xp::bigint+excluded.xp)::integer returning xp into total;
 result:=result||pg_catalog.jsonb_build_object('xp',total,'xp_awarded',award);
 insert into farm_private.farm_crop_xp_receipt_v19 values(a,p_request,payload,result-'state');
 return result;
end;
$$;
revoke all on function public.farm_catalog_work_with_xp_v19(text,text,text,integer,text,bigint,uuid) from public,anon,authenticated;
grant execute on function public.farm_catalog_work_with_xp_v19(text,text,text,integer,text,bigint,uuid) to anon,authenticated;
commit;
