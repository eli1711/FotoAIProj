-- Supabase CLI is the sole owner of remote schema history.
create schema app;
revoke all on schema app from public, anon, authenticated;

-- Roles survive a local database reset; reuse only the expected safe role.
do $runtime$
begin
  if not exists(select 1 from pg_roles where rolname='photoai_runtime') then
    create role photoai_runtime nologin nosuperuser nocreatedb nocreaterole noinherit nobypassrls;
  elsif exists(select 1 from pg_roles where rolname='photoai_runtime'
    and (rolcanlogin or rolsuper or rolcreatedb or rolcreaterole or rolbypassrls)) then
    raise exception 'Unexpected privileges on photoai_runtime';
  end if;
end $runtime$;
grant usage on schema app to photoai_runtime;

create function app.current_owner() returns uuid
language sql stable security invoker set search_path = ''
as $$ select nullif(current_setting('app.owner_id', true), '')::uuid $$;
revoke all on function app.current_owner() from public;
grant execute on function app.current_owner() to photoai_runtime;

create table app.photographer_profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name varchar(160) not null default '',
  business_name varchar(160) not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint profile_name_lengths check (length(display_name)<=160 and length(business_name)<=160)
);
create table app.user_settings (
  owner_id uuid primary key references app.photographer_profiles(id) on delete cascade,
  theme varchar(16) not null default 'DARK' check(theme in ('DARK','LIGHT','SYSTEM')),
  performance_profile varchar(24) not null default 'ECONOMICAL'
    check(performance_profile in ('ECONOMICAL','BALANCED','HIGH_QUALITY')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create table app.audit_logs (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references app.photographer_profiles(id) on delete cascade,
  action varchar(80) not null check(action in ('profile.updated','settings.updated')),
  created_at timestamptz not null default now()
);
create index audit_owner_created_idx on app.audit_logs(owner_id,created_at);

alter table app.photographer_profiles enable row level security;
alter table app.photographer_profiles force row level security;
alter table app.user_settings enable row level security;
alter table app.user_settings force row level security;
alter table app.audit_logs enable row level security;
alter table app.audit_logs force row level security;

create policy profile_select on app.photographer_profiles for select to photoai_runtime using(id=app.current_owner());
create policy profile_insert on app.photographer_profiles for insert to photoai_runtime with check(id=app.current_owner());
create policy profile_update on app.photographer_profiles for update to photoai_runtime using(id=app.current_owner()) with check(id=app.current_owner());
create policy settings_select on app.user_settings for select to photoai_runtime using(owner_id=app.current_owner());
create policy settings_insert on app.user_settings for insert to photoai_runtime with check(owner_id=app.current_owner());
create policy settings_update on app.user_settings for update to photoai_runtime using(owner_id=app.current_owner()) with check(owner_id=app.current_owner());
create policy audit_select on app.audit_logs for select to photoai_runtime using(owner_id=app.current_owner());
create policy audit_insert on app.audit_logs for insert to photoai_runtime with check(owner_id=app.current_owner());

grant select,insert,update on app.photographer_profiles,app.user_settings to photoai_runtime;
grant select,insert on app.audit_logs to photoai_runtime;
-- No DELETE, TRUNCATE, DDL, Data API grants or administrative key access.
