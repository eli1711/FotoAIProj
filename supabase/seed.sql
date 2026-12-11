-- Local development only. Auth identities are created through the Auth API,
-- never by manufacturing password hashes in SQL. Optional profiles for smoke users:
insert into app.photographer_profiles(id,display_name,business_name)
select id, 'Fotógrafo de teste', 'PhotoAI desenvolvimento'
from auth.users where email in ('photographer-a@example.invalid','photographer-b@example.invalid')
on conflict(id) do nothing;
