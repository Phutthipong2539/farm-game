begin;
-- Server-owned v0.19 factory rules and account-scoped state. No legacy save changes.
create table farm_private.farm_factory_catalog_v19 (
 id smallint primary key check (id between 0 and 2),
 min_level integer not null check (min_level > 0),
 buy_cost integer not null check (buy_cost > 0),
 produce_seconds integer not null check (produce_seconds > 0),
 sale_value integer not null check (sale_value > 0)
);
insert into farm_private.farm_factory_catalog_v19 values
 (0,2,20,90,10), (1,3,35,120,12), (2,4,50,180,22);
create table farm_private.farm_factory_state_v19 (
 player uuid not null references farm_private.phone_auth_v2(id) on delete cascade,
 factory smallint not null references farm_private.farm_factory_catalog_v19(id),
 slot smallint not null check (slot between 0 and 5),
 ready_at timestamptz,
 offgrade boolean not null default false check (not offgrade or ready_at is not null),
 goods integer not null default 0 check (goods >= 0),
 primary key (player,factory),
 unique (player,slot)
);
alter table farm_private.farm_factory_catalog_v19 enable row level security;
alter table farm_private.farm_factory_state_v19 enable row level security;
revoke all on farm_private.farm_factory_catalog_v19,farm_private.farm_factory_state_v19 from public,anon,authenticated;
commit;
