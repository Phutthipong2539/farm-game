begin;
-- Only a newly harvested catalog plot contributes typed inventory.
-- Existing aggregate stock has no provenance and is deliberately not backfilled.
create table farm_private.farm_crop_stock_v19 (
 player uuid not null references farm_private.phone_auth_v2(id) on delete cascade,
 crop_id text not null references farm_private.crop_catalog_v19(id),
 quantity integer not null check(quantity >= 0),
 primary key(player,crop_id)
);
alter table farm_private.farm_crop_stock_v19 enable row level security;
revoke all on farm_private.farm_crop_stock_v19 from public,anon,authenticated;

create function farm_private.record_catalog_crop_v19() returns trigger
language plpgsql security definer set search_path='' as $$
declare plot_count integer; harvested text;
begin
 if new.player is distinct from old.player or new.crop::bigint<>old.crop::bigint+1
   or new.revision::numeric<>old.revision::numeric+1 then return new; end if;
 select count(*), min(p.value->>'id') into plot_count, harvested
 from jsonb_each(old.catalog_plots) p where not (new.catalog_plots ? p.key);
 if plot_count<>1 or harvested is null then return new; end if;
 if new.catalog_plots is distinct from (
   select coalesce(jsonb_object_agg(p.key,p.value),'{}'::jsonb)
   from jsonb_each(old.catalog_plots) p where new.catalog_plots ? p.key
 ) then return new; end if;
 insert into farm_private.farm_crop_stock_v19 as stock(player,crop_id,quantity) values(new.player,harvested,1)
 on conflict(player,crop_id) do update set quantity=stock.quantity+1;
 return new;
end $$;
revoke all on function farm_private.record_catalog_crop_v19() from public,anon,authenticated;
create trigger farm_record_catalog_crop_v19 after update of catalog_plots on farm_private.farm_state_v19
for each row when (old.catalog_plots is distinct from new.catalog_plots)
execute function farm_private.record_catalog_crop_v19();
commit;
