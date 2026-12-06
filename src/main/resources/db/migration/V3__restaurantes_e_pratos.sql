
create table public.cuisines (
  id           smallint primary key,
  slug         text not null unique,
  name         text not null unique,
  in_passport  boolean not null default false
);
insert into public.cuisines (id, slug, name, in_passport) values
  (1, 'japonesa',   'Japonesa',   true),
  (2, 'italiana',   'Italiana',   true),
  (3, 'nordestina', 'Nordestina', true),
  (4, 'mexicana',   'Mexicana',   true),
  (5, 'arabe',      'Árabe',      true),
  (6, 'vegana',     'Vegana',     true),
  (7, 'brasileira', 'Brasileira', true),
  (8, 'chinesa',    'Chinesa',    true);

create type public.restaurant_status as enum ('active', 'hidden');

create table public.restaurants (
  id                 uuid primary key default gen_random_uuid(),
  name               text not null check (char_length(btrim(name)) between 1 and 120),
  address            text not null,
  neighborhood       text not null,
  city               text not null default 'Palmas',
  state              char(2) not null default 'TO' check (state ~ '^[A-Z]{2}$'),
  lat                double precision not null check (lat between -90 and 90),
  lng                double precision not null check (lng between -180 and 180),
  cuisine_id         smallint not null references public.cuisines (id),
  cover_photo_path   text,

  map_provider       text check (map_provider in ('mapbox', 'google')),
  provider_place_id  text,
  provider_synced_at timestamptz,
  status             public.restaurant_status not null default 'active',
  created_at         timestamptz not null default now(),
  updated_at         timestamptz not null default now(),
  constraint restaurants_provider_par check ((map_provider is null) = (provider_place_id is null))
);
create unique index restaurants_provider_uq on public.restaurants (map_provider, provider_place_id)
  where provider_place_id is not null;
create index restaurants_cuisine_idx on public.restaurants (cuisine_id) where status = 'active';
create index restaurants_latlng_idx  on public.restaurants (lat, lng) where status = 'active';
create index restaurants_busca_trgm  on public.restaurants
  using gin (public.normaliza(name || ' ' || neighborhood) extensions.gin_trgm_ops);
create trigger restaurants_updated_at before update on public.restaurants
  for each row execute function public.toca_updated_at();

create table public.dishes (
  id             uuid primary key default gen_random_uuid(),
  restaurant_id  uuid not null references public.restaurants (id) on delete cascade,
  name           text not null check (char_length(btrim(name)) between 1 and 80),
  name_key       text generated always as (public.normaliza(name)) stored,
  added_by       uuid references public.profiles (id) on delete set null,
  cover_photo_id uuid,
  created_at     timestamptz not null default now()
);
create unique index dishes_restaurant_name_uq on public.dishes (restaurant_id, name_key);
create index dishes_name_trgm on public.dishes using gin (name_key extensions.gin_trgm_ops);

create table public.want_to_go (
  profile_id     uuid not null references public.profiles (id) on delete cascade,
  restaurant_id  uuid not null references public.restaurants (id) on delete cascade,
  created_at     timestamptz not null default now(),
  primary key (profile_id, restaurant_id)
);
