
create table public.profiles (
  id            uuid primary key references auth.users (id) on delete cascade,
  username      text not null,
  display_name  text not null,
  avatar_path   text,
  avatar_color  smallint not null default 0 check (avatar_color between 0 and 7),
  city          text,
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now(),
  constraint profiles_username_formato check (username ~ '^[a-z0-9_.]{3,30}$'),
  constraint profiles_display_name_tam check (char_length(btrim(display_name)) between 1 and 60)
);
create unique index profiles_username_uq on public.profiles (username);
create index profiles_busca_trgm on public.profiles
  using gin (public.normaliza(display_name || ' ' || username) extensions.gin_trgm_ops);
create trigger profiles_updated_at before update on public.profiles
  for each row execute function public.toca_updated_at();

create table public.follows (
  follower_id  uuid not null references public.profiles (id) on delete cascade,
  followee_id  uuid not null references public.profiles (id) on delete cascade,
  created_at   timestamptz not null default now(),
  primary key (follower_id, followee_id),
  constraint follows_nao_a_si check (follower_id <> followee_id)
);
create index follows_followee_idx on public.follows (followee_id, created_at desc);

create table public.blocks (
  blocker_id  uuid not null references public.profiles (id) on delete cascade,
  blocked_id  uuid not null references public.profiles (id) on delete cascade,
  created_at  timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  constraint blocks_nao_a_si check (blocker_id <> blocked_id)
);
create index blocks_blocked_idx on public.blocks (blocked_id, blocker_id);

create table public.user_roles (
  profile_id  uuid not null references public.profiles (id) on delete cascade,
  role        text not null check (role in ('ADMIN')),
  granted_at  timestamptz not null default now(),
  primary key (profile_id, role)
);
