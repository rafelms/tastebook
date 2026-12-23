alter table public.restaurants add column city_id integer references public.cities (id);

update public.restaurants r
set city_id = c.id
from public.cities c
where public.normaliza(c.name) = public.normaliza(r.city) and c.state = r.state;

alter table public.restaurants alter column city_id set not null;
alter table public.restaurants drop column city, drop column state;

alter table public.restaurants
  add constraint restaurants_address_tamanho check (char_length(btrim(address)) between 1 and 200),
  add constraint restaurants_neighborhood_tamanho check (char_length(btrim(neighborhood)) between 1 and 80);

create unique index restaurants_nome_endereco_cidade_uq
  on public.restaurants (public.normaliza(name), public.normaliza(address), city_id);
