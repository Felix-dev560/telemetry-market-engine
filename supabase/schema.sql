-- Market Insights: database schema (Supabase / Postgres).
-- Run once in Supabase: SQL Editor -> New query -> paste this file -> Run.
-- Row-level security is on and no public policies are added, so only the
-- server (which uses the service role key) can read or write these tables.

-- One row per person who agreed to take part.
-- The delete token is stored only as a hash, so the server cannot reveal it.
create table if not exists public.participants (
  id uuid primary key,
  delete_token_hash text not null,
  consented_at timestamptz not null default now(),
  created_at timestamptz not null default now()
);

-- One row per finished session the person chose to record.
create table if not exists public.sessions (
  id uuid primary key,
  participant_id uuid not null references public.participants(id) on delete cascade,
  category text not null check (char_length(category) between 1 and 60),
  state text not null check (char_length(state) between 1 and 40),
  area text not null check (char_length(area) between 1 and 60),
  started_at timestamptz not null,
  ends_at timestamptz not null,
  ended_at timestamptz not null,
  received_at timestamptz not null default now(),
  check (ended_at >= started_at),
  check (ended_at <= ends_at)
);

create index if not exists sessions_participant_idx on public.sessions (participant_id);
create index if not exists sessions_area_idx on public.sessions (state, area);

alter table public.participants enable row level security;
alter table public.sessions enable row level security;

-- Let the server (service role key) read and write these tables.
-- Needed on a fresh project; without it sign-up fails with "permission denied".
grant select, insert, update, delete on public.participants to service_role;
grant select, insert, update, delete on public.sessions to service_role;
