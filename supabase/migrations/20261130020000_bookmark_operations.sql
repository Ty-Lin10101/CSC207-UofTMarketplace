-- Uses the marketplace schema's existing users, listings, bookmarks and session_username function.
begin;

create function public.my_bookmarked_listings(p_token uuid)
returns table(listing_id bigint, title text, price numeric)
language plpgsql stable security definer set search_path = ''
as $$
declare
    owner_name text := public.session_username(p_token);
begin
    return query
        select l.id, l.title, l.price
        from public.bookmarks b join public.listings l on l.id = b.listing_id
        where b.username = owner_name order by b.created_at, l.id;
end;
$$;

create function public.toggle_my_bookmark(p_token uuid, p_listing_id bigint)
returns boolean
language plpgsql security definer set search_path = ''
as $$
declare
    owner_name text := public.session_username(p_token);
begin
    perform 1 from public.listings where id = p_listing_id for key share;
    if not found then
        return null;
    end if;
    -- Serialize simultaneous clicks by the same user on the same listing.
    perform pg_advisory_xact_lock(hashtext(owner_name), hashint8(p_listing_id));
    delete from public.bookmarks where username = owner_name and listing_id = p_listing_id;
    if found then
        return false;
    end if;
    insert into public.bookmarks(username, listing_id) values (owner_name, p_listing_id);
    return true;
end;
$$;

revoke all on function public.my_bookmarked_listings(uuid), public.toggle_my_bookmark(uuid, bigint) from public;
grant execute on function public.my_bookmarked_listings(uuid), public.toggle_my_bookmark(uuid, bigint)
    to anon, authenticated;
commit;
