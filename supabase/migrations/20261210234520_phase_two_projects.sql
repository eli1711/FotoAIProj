create table app.projects (
 id uuid primary key default gen_random_uuid(),
 owner_id uuid not null references app.photographer_profiles(id),
 name varchar(160) not null check(length(trim(name)) between 1 and 160),
 description varchar(4000) not null default '',
 event_date date,
 category varchar(80) not null check(length(trim(category)) between 1 and 80),
 source_ref uuid,
 export_settings jsonb not null default '{"format":"JPEG","quality":90,"removeGps":true}'::jsonb
   check(jsonb_typeof(export_settings)='object'),
 status varchar(16) not null default 'ACTIVE' check(status in ('ACTIVE','ARCHIVED')),
 revision bigint not null default 0,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 deleted_at timestamptz,
 unique(id,owner_id)
);
create index projects_owner_created_idx on app.projects(owner_id,created_at desc,id desc) where deleted_at is null;
create index projects_owner_status_idx on app.projects(owner_id,status) where deleted_at is null;
alter table app.projects enable row level security;
alter table app.projects force row level security;
create policy projects_select on app.projects for select to photoai_runtime using(owner_id=app.current_owner());
create policy projects_insert on app.projects for insert to photoai_runtime with check(owner_id=app.current_owner());
create policy projects_update on app.projects for update to photoai_runtime using(owner_id=app.current_owner()) with check(owner_id=app.current_owner());
grant select,insert,update on app.projects to photoai_runtime;

alter table app.audit_logs drop constraint audit_logs_action_check;
alter table app.audit_logs add constraint audit_logs_action_check
 check(action ~ '^(profile|settings|project|photo|import)\.[a-z_]+$');
alter table app.audit_logs add column project_id uuid;
alter table app.audit_logs add column details jsonb not null default '{}'::jsonb check(jsonb_typeof(details)='object');
alter table app.audit_logs add constraint audit_project_owner_fk foreign key(project_id,owner_id) references app.projects(id,owner_id);
create index audit_project_owner_idx on app.audit_logs(project_id,owner_id);

create table app.notifications (
 id uuid primary key default gen_random_uuid(),
 owner_id uuid not null references app.photographer_profiles(id),
 project_id uuid,
 type varchar(80) not null,
 details jsonb not null default '{}'::jsonb check(jsonb_typeof(details)='object'),
 is_read boolean not null default false,
 created_at timestamptz not null default now(),
 foreign key(project_id,owner_id) references app.projects(id,owner_id)
);
create index notifications_owner_created_idx on app.notifications(owner_id,created_at desc,id desc);
create index notifications_project_owner_idx on app.notifications(project_id,owner_id);
alter table app.notifications enable row level security;
alter table app.notifications force row level security;
create policy notifications_select on app.notifications for select to photoai_runtime using(owner_id=app.current_owner());
create policy notifications_insert on app.notifications for insert to photoai_runtime with check(owner_id=app.current_owner());
create policy notifications_update on app.notifications for update to photoai_runtime using(owner_id=app.current_owner()) with check(owner_id=app.current_owner());
grant select,insert,update on app.notifications to photoai_runtime;

