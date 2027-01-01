begin;
alter table farm_private.farm_state_v19 add column catalog_plots jsonb not null default '{}'::jsonb;
create table farm_private.crop_catalog_v19 (
 id text primary key references farm_private.shop_price_v19(id),
 area text not null check(area in ('field','vegetable','orchard')),
 minutes integer not null check(minutes>0)
);
insert into farm_private.crop_catalog_v19 (id,area,minutes) values
('field_1','field',60),
('cassava','field',120),
('field_3','field',135),
('field_4','field',50),
('field_5','field',55),
('field_6','field',25),
('field_7','field',65),
('field_8','field',55),
('field_9','field',150),
('field_10','field',70),
('field_11','field',50),
('field_12','field',90),
('field_13','field',75),
('field_14','field',95),
('field_15','field',40),
('field_16','field',70),
('field_17','field',85),
('vegetable_1','vegetable',30),
('vegetable_2','vegetable',32),
('vegetable_3','vegetable',40),
('vegetable_4','vegetable',35),
('vegetable_5','vegetable',48),
('vegetable_6','vegetable',43),
('vegetable_7','vegetable',38),
('vegetable_8','vegetable',52),
('vegetable_9','vegetable',45),
('vegetable_10','vegetable',65),
('vegetable_11','vegetable',70),
('vegetable_12','vegetable',68),
('vegetable_13','vegetable',48),
('vegetable_14','vegetable',60),
('vegetable_15','vegetable',78),
('vegetable_16','vegetable',57),
('vegetable_17','vegetable',50),
('vegetable_18','vegetable',46),
('vegetable_19','vegetable',62),
('vegetable_20','vegetable',80),
('fruit_1','orchard',180),
('fruit_2','orchard',240),
('fruit_3','orchard',220),
('fruit_4','orchard',210),
('fruit_5','orchard',200),
('fruit_6','orchard',155),
('fruit_7','orchard',120),
('fruit_8','orchard',140),
('fruit_9','orchard',195),
('fruit_10','orchard',95),
('fruit_11','orchard',130),
('fruit_12','orchard',85),
('herb_1','orchard',90),
('herb_2','orchard',110),
('herb_3','orchard',160),
('herb_4','orchard',75),
('herb_5','orchard',150),
('herb_6','orchard',125),
('herb_7','orchard',80),
('herb_8','orchard',90),
('herb_9','orchard',65),
('herb_10','orchard',45),
('herb_11','orchard',48),
('flower_1','orchard',90),
('flower_2','orchard',55),
('flower_3','orchard',60),
('flower_4','orchard',110),
('flower_5','orchard',85),
('flower_6','orchard',95),
('flower_7','orchard',80);
revoke all on farm_private.crop_catalog_v19 from public,anon,authenticated;
create function public.farm_catalog_work_v19(p_session text,p_action text,p_area text,p_plot integer,p_item text default null)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $fn$
declare
 actor uuid := farm_private.phone_actor_v2(p_session);
 s farm_private.farm_state_v19%rowtype;
 item farm_private.crop_catalog_v19%rowtype;
 plot_key text;
 plot_data jsonb;
 now_ms bigint;
 remaining bigint;
 used integer;
 stock integer;
begin
 if actor is null then return jsonb_build_object('status','signed_out'); end if;
 if p_area is null or p_area not in ('field','vegetable','orchard') or p_plot is null or p_plot not between 0 and 5 then
   return jsonb_build_object('status','invalid_plot');
 end if;
 select * into s from farm_private.farm_state_v19 where player=actor for update;
 if not found or s.revision=0 then return jsonb_build_object('status','not_available'); end if;
 now_ms := (extract(epoch from clock_timestamp())*1000)::bigint;
 plot_key := p_area || ':' || p_plot;
 plot_data := s.catalog_plots->plot_key;
 if p_action='plant' then
   select * into item from farm_private.crop_catalog_v19 where id=p_item and area=p_area;
   if not found or plot_data is not null then return jsonb_build_object('status','not_available'); end if;
   stock := coalesce((s.shop_stock->>p_item)::integer,0);
   if stock<1 then return jsonb_build_object('status','no_stock'); end if;
   s.shop_stock := s.shop_stock || jsonb_build_object(p_item,stock-1);
   s.catalog_plots := s.catalog_plots || jsonb_build_object(plot_key,jsonb_build_object('id',p_item,'ready_at',now_ms+item.minutes::bigint*60000,'fertilizer_uses',0));
 elsif p_action='fertilize' and plot_data is not null then
   remaining := (plot_data->>'ready_at')::bigint-now_ms;
   used := (plot_data->>'fertilizer_uses')::integer;
   if remaining<=0 or used>=(case when p_area='vegetable' then 2 else 1 end) or (used=0 and s.fertilizer<1) then
     return jsonb_build_object('status','not_available');
   end if;
   if used=0 then s.fertilizer := s.fertilizer-1; end if;
   s.catalog_plots := s.catalog_plots || jsonb_build_object(plot_key,plot_data || jsonb_build_object('ready_at',now_ms+greatest(1,remaining*65/100),'fertilizer_uses',used+1));
 elsif p_action='harvest' and plot_data is not null and (plot_data->>'ready_at')::bigint<=now_ms and s.crop<2147483647 then
   s.crop := s.crop+1;
   s.catalog_plots := s.catalog_plots-plot_key;
 else return jsonb_build_object('status','not_available');
 end if;
 update farm_private.farm_state_v19 set crop=s.crop,fertilizer=s.fertilizer,shop_stock=s.shop_stock,catalog_plots=s.catalog_plots,revision=s.revision+1,updated_at=now() where player=actor returning * into s;
 return jsonb_build_object('status','ok','state',to_jsonb(s)-'player');
end;
$fn$;
revoke all on function public.farm_catalog_work_v19(text,text,text,integer,text) from public,anon,authenticated;
grant execute on function public.farm_catalog_work_v19(text,text,text,integer,text) to anon,authenticated;
commit;
