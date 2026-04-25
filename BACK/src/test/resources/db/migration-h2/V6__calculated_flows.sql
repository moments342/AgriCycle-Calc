create table calculated_flows (
    id uuid primary key,
    owner_id uuid not null references app_users(id),
    farm_id uuid not null references farms(id),
    plot_id uuid not null references plots(id),
    crop_period_id uuid not null references crop_periods(id),
    operational_record_id uuid not null references operational_records(id) on delete cascade,
    br_calc_run_id uuid not null references br_calc_runs(id) on delete cascade,
    application_date date not null,
    year_value integer not null,
    month_value integer not null,
    flow_type varchar(20) not null,
    module_code varchar(40),
    category_code varchar(50),
    flow_name varchar(220) not null,
    quantity numeric(20,6) not null,
    unit varchar(60) not null,
    quantity_per_hectare numeric(20,6) not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_calculated_flows_owner_date
    on calculated_flows(owner_id, application_date);

create index idx_calculated_flows_run_id
    on calculated_flows(br_calc_run_id);

create index idx_calculated_flows_plot_date
    on calculated_flows(plot_id, application_date);
