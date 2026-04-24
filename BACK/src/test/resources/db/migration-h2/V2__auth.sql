alter table app_users
    add column password_hash varchar(255) not null;

create table user_sessions (
    id uuid primary key,
    user_id uuid not null references app_users(id) on delete cascade,
    token_hash varchar(64) not null unique,
    expires_at timestamp with time zone not null,
    revoked_at timestamp with time zone,
    last_used_at timestamp with time zone not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create index idx_user_sessions_user_id on user_sessions(user_id);
create index idx_user_sessions_token_hash on user_sessions(token_hash);
