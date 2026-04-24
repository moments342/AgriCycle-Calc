update app_users
set email = lower(trim(email))
where email <> lower(trim(email));

alter table app_users
    drop constraint if exists app_users_email_key;

alter table app_users
    add constraint chk_app_users_email_normalized
        check (email = lower(trim(email)));

create unique index if not exists uq_app_users_email_normalized
    on app_users (email);
