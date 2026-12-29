alter table public.restaurants
  add column postal_code text
    constraint restaurants_cep_formato
    check (postal_code is null or (postal_code ~ '^[0-9]{8}$' and postal_code <> '77000000'));

alter table public.restaurant_candidates
  add column postal_code text
    constraint restaurant_candidates_cep_formato
    check (postal_code is null or (postal_code ~ '^[0-9]{8}$' and postal_code <> '77000000')),
  add column restaurant_id uuid references public.restaurants (id),
  add constraint restaurant_candidates_restaurante_unico unique (restaurant_id),
  add constraint restaurant_candidates_aprovado_tem_restaurante
    check ((status = 'approved') = (restaurant_id is not null));

create index restaurant_candidates_cidade_nome_idx
  on public.restaurant_candidates (city_id, public.normaliza(name));
