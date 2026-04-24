create table br_calc_runs (
    id uuid primary key,
    operational_record_id uuid not null references operational_records(id) on delete cascade,
    climate_condition varchar(30) not null,
    soil_ph numeric(6,3) not null,
    ph_class varchar(10) not null,
    status varchar(20) not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_br_calc_runs_operational_record_id
    on br_calc_runs(operational_record_id);

create table br_calc_module_results (
    id uuid primary key,
    br_calc_run_id uuid not null references br_calc_runs(id) on delete cascade,
    module_code varchar(40) not null,
    module_display_name varchar(160) not null,
    status varchar(20) not null,
    note varchar(500),
    result_payload_json text,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_br_calc_module_results_run_id
    on br_calc_module_results(br_calc_run_id);
