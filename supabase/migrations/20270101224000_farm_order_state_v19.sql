begin;
-- One current customer order per account, with a server-controlled cooldown.
create table farm_private.farm_customer_order_v19 (
 player uuid primary key references farm_private.phone_auth_v2(id) on delete cascade,
 next_order_at timestamptz not null default now()
);
create table farm_private.farm_customer_order_line_v19 (
 player uuid not null references farm_private.farm_customer_order_v19(player) on delete cascade,
 line smallint not null check(line between 0 and 2),
 crop_id text references farm_private.crop_catalog_v19(id),
 animal_id text references farm_private.farm_animal_catalog_v19(id),
 factory_id smallint references farm_private.farm_factory_catalog_v19(id),
 quantity smallint not null check(quantity between 1 and 3),
 unit_value integer not null check(unit_value>0),
 primary key(player,line),
 unique(player,crop_id), unique(player,animal_id), unique(player,factory_id),
 check(num_nonnulls(crop_id,animal_id,factory_id)=1)
);
create table farm_private.farm_customer_order_receipt_v19 (
 player uuid not null references farm_private.phone_auth_v2(id) on delete cascade,
 request uuid not null, payload jsonb not null, result jsonb not null,
 primary key(player,request)
);
alter table farm_private.farm_customer_order_v19 enable row level security;
alter table farm_private.farm_customer_order_line_v19 enable row level security;
alter table farm_private.farm_customer_order_receipt_v19 enable row level security;
revoke all on farm_private.farm_customer_order_v19,farm_private.farm_customer_order_line_v19,farm_private.farm_customer_order_receipt_v19 from public,anon,authenticated;
commit;
