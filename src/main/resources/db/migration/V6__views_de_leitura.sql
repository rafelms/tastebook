
create view public.dish_stats as
select d.id                                   as dish_id,
       d.restaurant_id,
       count(r.score)::int                    as rating_count,
       round(avg(r.score) / 10.0, 1)          as rating
from public.dishes d
left join public.dish_ratings r on r.dish_id = d.id and r.score is not null
group by d.id, d.restaurant_id;

create view public.restaurant_stats as
select d.restaurant_id,
       count(r.score)::int                    as rating_count,
       round(avg(r.score) / 10.0, 1)          as rating
from public.dishes d
join public.dish_ratings r on r.dish_id = d.id and r.score is not null
group by d.restaurant_id;
