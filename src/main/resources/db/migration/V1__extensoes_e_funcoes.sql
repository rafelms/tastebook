create schema if not exists extensions;
create extension if not exists pg_trgm  with schema extensions;
create extension if not exists unaccent with schema extensions;

create or replace function public.normaliza(t text)
returns text
language sql immutable strict parallel safe
as $$
  select regexp_replace(lower(extensions.unaccent('extensions.unaccent'::regdictionary, btrim(t))), '\s+', ' ', 'g')
$$;

create or replace function public.toca_updated_at()
returns trigger language plpgsql as $$
begin
  new.updated_at := now();
  return new;
end $$;
