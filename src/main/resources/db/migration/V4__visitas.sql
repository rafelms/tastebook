
create table public.visits (
  id             uuid primary key default gen_random_uuid(),
  author_id      uuid not null references public.profiles (id) on delete cascade,
  restaurant_id  uuid not null references public.restaurants (id) on delete restrict,
  stars          smallint not null check (stars between 1 and 5),
  comment        text check (char_length(comment) <= 2000),
  created_at     timestamptz not null default now(),
  updated_at     timestamptz not null default now()
);
create index visits_feed_idx       on public.visits (created_at desc, id desc);
create index visits_feed5_idx      on public.visits (created_at desc, id desc) where stars = 5;
create index visits_author_idx     on public.visits (author_id, created_at desc, id desc);
create index visits_restaurant_idx on public.visits (restaurant_id, created_at desc);
create trigger visits_updated_at before update on public.visits
  for each row execute function public.toca_updated_at();

create table public.dish_ratings (
  id         uuid primary key default gen_random_uuid(),
  visit_id   uuid not null references public.visits (id) on delete cascade,
  dish_id    uuid not null references public.dishes (id) on delete cascade,
  score      smallint check (score between 0 and 100),
  position   smallint not null default 0,
  created_at timestamptz not null default now(),
  constraint dish_ratings_uq unique (visit_id, dish_id)
);
create index dish_ratings_dish_idx on public.dish_ratings (dish_id, created_at desc) include (score);

create type public.photo_kind as enum ('dish', 'ambient');

create table public.photos (
  id             uuid primary key default gen_random_uuid(),
  visit_id       uuid not null references public.visits (id) on delete cascade,
  restaurant_id  uuid not null references public.restaurants (id) on delete cascade,
  dish_id        uuid references public.dishes (id) on delete cascade,
  kind           public.photo_kind not null,
  storage_path   text not null unique,
  width          integer check (width > 0),
  height         integer check (height > 0),
  position       smallint not null default 0,
  created_at     timestamptz not null default now(),
  constraint photos_kind_dish check ((kind = 'dish') = (dish_id is not null))
);
create index photos_visit_idx      on public.photos (visit_id, position);
create index photos_ambient_idx    on public.photos (restaurant_id, created_at desc) where kind = 'ambient';
create index photos_dish_idx       on public.photos (dish_id, created_at desc) where kind = 'dish';

alter table public.dishes
  add constraint dishes_cover_photo_fk foreign key (cover_photo_id)
  references public.photos (id) on delete set null;

create table public.likes (
  visit_id    uuid not null references public.visits (id) on delete cascade,
  profile_id  uuid not null references public.profiles (id) on delete cascade,
  created_at  timestamptz not null default now(),
  primary key (visit_id, profile_id)
);
create index likes_profile_idx on public.likes (profile_id, created_at desc);

create table public.comments (
  id          uuid primary key default gen_random_uuid(),
  visit_id    uuid not null references public.visits (id) on delete cascade,
  author_id   uuid not null references public.profiles (id) on delete cascade,
  body        text not null check (char_length(btrim(body)) between 1 and 1000),
  created_at  timestamptz not null default now()
);
create index comments_visit_idx on public.comments (visit_id, created_at);
