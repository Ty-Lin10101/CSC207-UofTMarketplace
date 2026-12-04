begin;

create unique index if not exists reviews_one_per_reviewer_and_reviewee
    on public.reviews (reviewer_id, reviewee_id);

-- Reviews belong to accounts. Removing a listing must leave the published rating intact.
alter table public.reviews alter column listing_id drop not null;

do $migration$
declare
    listing_foreign_key text;
begin
    for listing_foreign_key in
        select conname
        from pg_catalog.pg_constraint
        where conrelid = 'public.reviews'::regclass
          and confrelid = 'public.listings'::regclass
          and contype = 'f'
          and confdeltype <> 'n'
          and conkey = array[
              (select attnum from pg_catalog.pg_attribute
               where attrelid = 'public.reviews'::regclass and attname = 'listing_id')
          ]
    loop
        execute format('alter table public.reviews drop constraint %I', listing_foreign_key);
        execute format('alter table public.reviews add constraint %I foreign key (listing_id) '
                       'references public.listings (id) on delete set null', listing_foreign_key);
    end loop;
end;
$migration$;

-- Keep reading permissions for profiles and listing details. The review function owns writes.
revoke insert, update, delete, truncate on public.reviews from public, anon, authenticated;

-- Count turns by generated message ID. Clients supply the sender and text through the existing chat API.
revoke insert on public.messages from public, anon, authenticated;
grant insert (conversation_id, sender_id, body) on public.messages to authenticated;
create index if not exists messages_conversation_id_order_idx on public.messages (conversation_id, id);

create or replace function public.marketplace_review_status(p_conversation_id bigint)
returns text
language sql
stable
security definer
set search_path = ''
as $function$
    select coalesce((
        select case
            when exists (
                select 1 from public.reviews as r
                where r.reviewer_id = viewer.id
                  and r.reviewee_id = case when c.buyer_id = viewer.id then c.seller_id else c.buyer_id end
            ) then 'submitted'
            when 4 = (
                select count(*) from (
                    select 1 from (
                        select sender_id, lag(sender_id) over (order by id) as previous_sender
                        from public.messages
                        where conversation_id = c.id and sender_id in (c.buyer_id, c.seller_id)
                    ) as messages_by_id
                    where sender_id is distinct from previous_sender
                    limit 4
                ) as turns
            ) then 'available'
            else 'waiting'
        end
        from public.conversations as c
        cross join (select auth.uid() as id) as viewer
        where c.id = p_conversation_id and viewer.id in (c.buyer_id, c.seller_id)
    ), 'waiting');
$function$;

create or replace function public.submit_marketplace_review(
    p_conversation_id bigint, p_stars integer, p_description text
)
returns text
language plpgsql
security definer
set search_path = ''
as $function$
declare
    viewer uuid := auth.uid();
    thread public.conversations%rowtype;
    review_status text;
    reviewee uuid;
    comment_text text := btrim(coalesce(p_description, ''));
begin
    if p_stars is null or p_stars not between 1 and 5 or char_length(comment_text) > 500 then
        raise exception 'Invalid rating or review length.' using errcode = '22023';
    end if;

    select c.* into thread from public.conversations as c
        where c.id = p_conversation_id and viewer in (c.buyer_id, c.seller_id)
        for key share;
    if not found then
        return 'waiting';
    end if;

    review_status := public.marketplace_review_status(p_conversation_id);
    if review_status <> 'available' then
        return review_status;
    end if;
    reviewee := case when thread.buyer_id = viewer then thread.seller_id else thread.buyer_id end;
    insert into public.reviews (reviewer_id, reviewee_id, listing_id, star_rating,
                                description, is_item_bought, time_reviewed)
        values (viewer, reviewee, thread.listing_id, p_stars, comment_text, false, now())
        on conflict (reviewer_id, reviewee_id) do nothing;
    return 'submitted';
end;
$function$;

revoke all on function public.marketplace_review_status(bigint) from public, anon, authenticated;
revoke all on function public.submit_marketplace_review(bigint, integer, text) from public, anon, authenticated;
grant execute on function public.marketplace_review_status(bigint) to authenticated;
grant execute on function public.submit_marketplace_review(bigint, integer, text) to authenticated;

commit;
