do $$
begin
    if exists (
        select lower(trim(email))
        from app_users
        group by lower(trim(email))
        having count(*) > 1
    ) then
        raise exception 'Cannot normalize app_users.email because duplicate values differ only by case or whitespace';
    end if;
end
$$;

update app_users
set email = lower(trim(email))
where email <> lower(trim(email));

alter table app_users
    drop constraint if exists app_users_email_key;

alter table app_users
    add constraint chk_app_users_email_normalized
        check (email = lower(trim(email)));

create unique index if not exists uq_app_users_email_normalized
    on app_users (lower(trim(email)));
