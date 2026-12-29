create table public.restaurant_candidates (
  id            uuid primary key default gen_random_uuid(),
  source        text not null check (source in ('overture')),
  source_id     text not null check (char_length(btrim(source_id)) between 1 and 100),
  name          text not null check (char_length(btrim(name)) between 1 and 120),
  address       text check (address is null or char_length(btrim(address)) between 1 and 200),
  neighborhood  text check (neighborhood is null or char_length(btrim(neighborhood)) between 1 and 80),
  city_id       integer not null references public.cities (id),
  cuisine_id    smallint not null references public.cuisines (id),
  lat           double precision not null check (lat between -90 and 90),
  lng           double precision not null check (lng between -180 and 180),
  confidence    numeric(3, 2) not null check (confidence between 0 and 1),
  status        text not null default 'pending' check (status in ('pending', 'approved', 'discarded')),
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now(),
  constraint restaurant_candidates_origem_uq unique (source, source_id)
);

create trigger restaurant_candidates_updated_at before update on public.restaurant_candidates
  for each row execute function public.toca_updated_at();

alter table public.restaurant_candidates enable row level security;

do $$
begin
  if exists (select 1 from pg_roles where rolname = 'anon') then
    execute 'revoke all on public.restaurant_candidates from anon, authenticated';
  end if;
end $$;
