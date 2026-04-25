alter table calculated_flows add column lci_category varchar(80);
alter table calculated_flows add column compartment varchar(80);
alter table calculated_flows add column quantity_per_kg numeric(20,6);
alter table calculated_flows add column source_sheet varchar(120);
alter table calculated_flows add column source_cell varchar(40);

create table br_input_values (
    id uuid primary key,
    owner_id uuid not null references app_users(id),
    farm_id uuid not null references farms(id),
    plot_id uuid not null references plots(id),
    crop_period_id uuid not null references crop_periods(id),
    field_key varchar(160) not null,
    field_value clob,
    unit varchar(80),
    comment varchar(1000),
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint uk_br_input_values_context_field unique (owner_id, farm_id, plot_id, crop_period_id, field_key)
);

create index idx_br_input_values_context
    on br_input_values(owner_id, farm_id, plot_id, crop_period_id);

create table br_calc_input_snapshots (
    id uuid primary key,
    br_calc_run_id uuid not null unique references br_calc_runs(id) on delete cascade,
    source_version varchar(80) not null,
    snapshot_json clob not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create table br_calc_intermediates (
    id uuid primary key,
    br_calc_run_id uuid not null references br_calc_runs(id) on delete cascade,
    module_code varchar(40) not null,
    source_sheet varchar(120) not null,
    source_cell varchar(40),
    label varchar(220) not null,
    unit varchar(80),
    intermediate_value numeric(20,6),
    source_formula clob,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_br_calc_intermediates_run
    on br_calc_intermediates(br_calc_run_id);
