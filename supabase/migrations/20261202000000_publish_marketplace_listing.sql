-- Uses the listings, profiles and listing_images schema shared by UC3 and UC8.
begin;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('listing_images', 'listing_images', true, 5242880, array['image/jpeg', 'image/png'])
on conflict (id) do nothing;

create policy "UC5 upload own listing photos" on storage.objects
for insert to authenticated
with check (bucket_id = 'listing_images'
    and (storage.foldername(name))[1] = 'listings'
    and (storage.foldername(name))[2] = (select auth.uid())::text);

create policy "UC5 select own listing photos" on storage.objects
for select to authenticated
using (bucket_id = 'listing_images' and owner_id = (select auth.uid())::text);

create policy "UC5 delete own listing photos" on storage.objects
for delete to authenticated
using (bucket_id = 'listing_images' and owner_id = (select auth.uid())::text);

alter table public.listings enable row level security;
alter table public.listing_images enable row level security;

grant insert (seller_id, name, description, price, categories, condition, campus, status, time_posted)
    on public.listings to authenticated;
grant insert (listing_id, storage_path, is_main) on public.listing_images to authenticated;
grant select on public.listing_images to anon, authenticated;

create policy "UC5 insert own listings" on public.listings
for insert to authenticated
with check (seller_id = (select auth.uid()));

create policy "UC5 insert images for own listings" on public.listing_images
for insert to authenticated
with check (exists (
    select 1 from public.listings as listing
    where listing.id = listing_images.listing_id and listing.seller_id = (select auth.uid())
));

create policy "UC5 read images for visible listings" on public.listing_images
for select to anon, authenticated
using (exists (
    select 1 from public.listings as listing where listing.id = listing_images.listing_id
));

create function public.publish_marketplace_listing(
    p_name text,
    p_description text,
    p_price numeric,
    p_categories text[],
    p_condition text,
    p_campus text,
    p_photo_urls text[]
) returns integer
language plpgsql
security invoker
set search_path = ''
as $$
declare
    seller uuid := auth.uid();
    new_listing_id integer;
begin
    if seller is null then
        raise exception 'Sign in to publish a listing.' using errcode = '42501';
    end if;

    if coalesce(cardinality(p_photo_urls), 0) > 10 then
        raise exception 'Maximum 10 photos.' using errcode = '22023';
    end if;

    if exists (
        select 1 from unnest(p_photo_urls) as photo(url)
        where photo.url is null
            or photo.url !~ ('^https?://[^/?#]+/storage/v1/object/public/listing_images/listings/'
                || seller::text || '/[0-9a-f-]{36}\.(jpg|png)$')
            or not exists (
                select 1 from storage.objects as object
                where object.bucket_id = 'listing_images' and object.owner_id = seller::text
                    and object.name = split_part(photo.url, '/storage/v1/object/public/listing_images/', 2)
            )
    ) then
        raise exception 'Listing photos must be uploaded by the signed-in seller.' using errcode = '22023';
    end if;

    insert into public.listings (seller_id, name, description, price, categories, condition, campus, status, time_posted)
    values (seller, p_name, p_description, p_price, p_categories, p_condition, p_campus, 'Active', current_timestamp)
    returning id into new_listing_id;

    insert into public.listing_images (listing_id, storage_path, is_main)
    select new_listing_id, photo.url, photo.position = 1
    from unnest(p_photo_urls) with ordinality as photo(url, position);

    return new_listing_id;
end;
$$;

revoke execute on function public.publish_marketplace_listing(text, text, numeric, text[], text, text, text[])
    from public, anon;
grant execute on function public.publish_marketplace_listing(text, text, numeric, text[], text, text, text[])
    to authenticated;

commit;
