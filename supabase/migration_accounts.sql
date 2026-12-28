-- Run ONCE in Supabase SQL Editor, after schema.sql.
-- Adds accounts (participants are the login users), the collecting switch,
-- and the location check result for each session.

alter table public.participants drop column if exists delete_token_hash;

alter table public.participants
  add column if not exists collecting boolean not null default true;

alter table public.participants
  add constraint participants_user_fk
  foreign key (id) references auth.users (id) on delete cascade;

alter table public.sessions
  add column if not exists location_check text not null default 'unchecked'
  check (location_check in ('ok', 'mock', 'unchecked'));
