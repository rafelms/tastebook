
create type public.report_target as enum ('visit', 'comment', 'profile');
create type public.report_status as enum ('open', 'reviewing', 'actioned', 'dismissed');

create table public.reports (
  id           uuid primary key default gen_random_uuid(),
  reporter_id  uuid references public.profiles (id) on delete set null,
  target_type  public.report_target not null,
  target_id    uuid not null,
  reason       text not null check (reason in ('spam', 'improper_photo', 'offensive', 'fake_review', 'other')),
  details      text check (char_length(details) <= 1000),
  status       public.report_status not null default 'open',
  created_at   timestamptz not null default now(),
  resolved_at  timestamptz
);
create unique index reports_uma_por_pessoa on public.reports (reporter_id, target_type, target_id);
create index reports_fila_idx on public.reports (created_at) where status in ('open', 'reviewing');
