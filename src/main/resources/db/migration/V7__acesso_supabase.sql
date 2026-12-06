do $$
declare t text;
begin
  foreach t in array array['profiles','user_roles','follows','blocks','cuisines','restaurants','dishes','want_to_go',
                           'visits','dish_ratings','photos','likes','comments','reports'] loop
    execute format('alter table public.%I enable row level security', t);
  end loop;
  if exists (select 1 from pg_roles where rolname = 'anon') then
    execute 'revoke all on all tables in schema public from anon, authenticated';
    execute 'alter default privileges in schema public revoke all on tables from anon, authenticated';
  end if;
end $$;
