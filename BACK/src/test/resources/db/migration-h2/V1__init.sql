create table app_users (
    id uuid primary key,
    full_name varchar(120) not null,
    email varchar(160) not null unique,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create table farms (
    id uuid primary key,
    owner_id uuid not null references app_users(id),
    name varchar(140) not null,
    location varchar(180),
    total_area_hectares numeric(12,2) not null,
    productive_area_hectares numeric(12,2) not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_farms_owner_id on farms(owner_id);

create table plots (
    id uuid primary key,
    farm_id uuid not null references farms(id),
    name varchar(120) not null,
    area_hectares numeric(12,2) not null,
    status varchar(20) not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_plots_farm_id on plots(farm_id);

create table crop_periods (
    id uuid primary key,
    plot_id uuid not null references plots(id),
    crop_name varchar(120) not null,
    start_date date not null,
    end_date date,
    notes varchar(500),
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_crop_periods_plot_id on crop_periods(plot_id);

create table operational_records (
    id uuid primary key,
    plot_id uuid not null references plots(id),
    crop_period_id uuid not null references crop_periods(id),
    application_date date not null,
    notes varchar(1000),
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_operational_records_plot_id on operational_records(plot_id);
create index idx_operational_records_crop_period_id on operational_records(crop_period_id);

create table operational_record_items (
    id uuid primary key,
    operational_record_id uuid not null references operational_records(id) on delete cascade,
    category varchar(50) not null,
    item_name varchar(180) not null,
    quantity numeric(16,4) not null,
    unit varchar(40) not null,
    density_kg_per_m3 numeric(12,4),
    benefit_time_years numeric(8,4),
    active_ingredient_name varchar(160),
    active_ingredient_concentration numeric(12,4),
    composition_n_percent numeric(8,4),
    composition_p2o5_percent numeric(8,4),
    composition_k2o_percent numeric(8,4),
    reliability_score integer,
    completeness_score integer,
    temporal_difference_score integer,
    geographical_difference_score integer,
    technological_difference_score integer,
    notes varchar(500),
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_operational_record_items_record_id on operational_record_items(operational_record_id);
