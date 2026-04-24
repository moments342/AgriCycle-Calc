alter table operational_record_items
    add column if not exists catalog_code varchar(160);

create index if not exists idx_operational_record_items_catalog_code
    on operational_record_items(catalog_code);
