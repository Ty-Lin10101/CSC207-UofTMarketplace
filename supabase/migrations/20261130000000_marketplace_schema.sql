-- UofT Marketplace schema for the "207 project" Supabase project.
-- Applied with the Supabase MCP as migration "marketplace_schema" on 2026-11-30.
-- To recreate it in another project, run this file in the SQL editor, then seed.sql.

create extension if not exists pgcrypto with schema extensions;

-- Accounts. password_hash is a bcrypt hash and is never readable through the API.
create table public.users (
    username      text primary key check (username ~ '^[a-z0-9_]{1,30}$'),
    email         text not null unique check (email = lower(email)),
    first_name    text not null default '',
    last_name     text not null default '',
    campus        text not null default '',
    bio           text not null default '' check (length(bio) <= 1000),
    profile_image text not null default '',
    password_hash text not null,
    created_at    timestamptz not null default now()
);

create table public.listings (
    id          bigint generated always as identity primary key,
    seller      text not null references public.users (username) on delete cascade,
    title       text not null check (length(title) between 1 and 120),
    description text not null default '' check (length(description) <= 5000),
    price       numeric(10, 2) not null check (price >= 0),
    categories  text[] not null default '{}',
    condition   text not null default '',
    campus      text not null default '',
    status      text not null default 'Active' check (status in ('Active', 'Pending', 'Sold')),
    photos      text[] not null default '{}' check (cardinality(photos) <= 10),
    main_photo  text,
    posted_at   timestamptz not null default now()
);
create index listings_seller_idx on public.listings (seller);
create index listings_posted_at_idx on public.listings (posted_at desc);

create table public.reviews (
    id         bigint generated always as identity primary key,
    reviewer   text references public.users (username) on delete set null,
    seller     text not null references public.users (username) on delete cascade,
    listing_id bigint references public.listings (id) on delete set null,
    stars      numeric(2, 1) not null check (stars between 1 and 5),
    comment    text not null default '',
    created_at timestamptz not null default now()
);
create index reviews_seller_idx on public.reviews (seller);
create index reviews_reviewer_idx on public.reviews (reviewer);
create index reviews_listing_idx on public.reviews (listing_id);

create table public.bookmarks (
    username   text not null references public.users (username) on delete cascade,
    listing_id bigint not null references public.listings (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (username, listing_id)
);
create index bookmarks_listing_idx on public.bookmarks (listing_id);

create table public.sessions (
    token      uuid primary key default gen_random_uuid(),
    username   text not null references public.users (username) on delete cascade,
    created_at timestamptz not null default now(),
    expires_at timestamptz not null default now() + interval '30 days'
);
create index sessions_username_idx on public.sessions (username);

-- Row level security: the API can read listings, reviews and public profile columns.
-- Bookmarks, sessions, emails and password hashes are only reachable through the functions below.
alter table public.users enable row level security;
alter table public.listings enable row level security;
alter table public.reviews enable row level security;
alter table public.bookmarks enable row level security;
alter table public.sessions enable row level security;

revoke all on public.users, public.listings, public.reviews, public.bookmarks, public.sessions from anon, authenticated;
grant select (username, first_name, last_name, campus, bio, profile_image) on public.users to anon, authenticated;
grant select on public.listings, public.reviews to anon, authenticated;

create policy "Profiles are public" on public.users for select to anon, authenticated using (true);
create policy "Listings are public" on public.listings for select to anon, authenticated using (true);
create policy "Reviews are public" on public.reviews for select to anon, authenticated using (true);

-- Returns the signed-in username for a session token, or raises an error.
create function public.session_username(p_token uuid)
returns text
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
    v_username text;
begin
    select s.username into v_username
    from public.sessions s
    where s.token = p_token and s.expires_at > now();
    if v_username is null then
        raise exception 'Your session has expired. Please log in again.' using errcode = '28000';
    end if;
    return v_username;
end;
$$;

create function public.email_taken(p_email text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (select 1 from public.users u where u.email = lower(trim(p_email)));
$$;

create function public.sign_up(p_username text, p_email text, p_password text,
                               p_first_name text, p_last_name text, p_campus text)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_token uuid;
begin
    if p_password is null or length(p_password) < 8 then
        raise exception 'Password must be at least 8 characters.' using errcode = '22023';
    end if;
    if exists (select 1 from public.users u where u.username = lower(trim(p_username))) then
        raise exception 'Username is already taken.' using errcode = '23505';
    end if;
    if exists (select 1 from public.users u where u.email = lower(trim(p_email))) then
        raise exception 'An account with this email already exists.' using errcode = '23505';
    end if;
    insert into public.users (username, email, first_name, last_name, campus, password_hash)
    values (lower(trim(p_username)), lower(trim(p_email)), coalesce(p_first_name, ''),
            coalesce(p_last_name, ''), coalesce(p_campus, ''),
            extensions.crypt(p_password, extensions.gen_salt('bf', 10)));
    insert into public.sessions (username) values (lower(trim(p_username))) returning token into v_token;
    return v_token;
end;
$$;

-- Checks the password inside the database and returns a session, or nothing if it doesn't match.
create function public.log_in(p_email text, p_password text)
returns table (token uuid, username text)
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user public.users;
begin
    select * into v_user from public.users u where u.email = lower(trim(p_email));
    if v_user.username is null
            or v_user.password_hash <> extensions.crypt(coalesce(p_password, ''), v_user.password_hash) then
        return;
    end if;
    delete from public.sessions s where s.username = v_user.username and s.expires_at <= now();
    return query
        insert into public.sessions as s (username) values (v_user.username)
        returning s.token, s.username;
end;
$$;

create function public.log_out(p_token uuid)
returns void
language sql
security definer
set search_path = ''
as $$
    delete from public.sessions s where s.token = p_token;
$$;

create function public.create_listing(p_token uuid, p_title text, p_description text, p_price numeric,
                                      p_categories text[], p_condition text, p_campus text,
                                      p_photos text[], p_main_photo text)
returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_id bigint;
begin
    insert into public.listings (seller, title, description, price, categories, condition, campus,
                                 photos, main_photo)
    values (public.session_username(p_token), trim(p_title), coalesce(p_description, ''), p_price,
            coalesce(p_categories, '{}'), coalesce(p_condition, ''), coalesce(p_campus, ''),
            coalesce(p_photos, '{}'), p_main_photo)
    returning id into v_id;
    return v_id;
end;
$$;

create function public.my_bookmarks(p_token uuid)
returns setof bigint
language sql
stable
security definer
set search_path = ''
as $$
    select b.listing_id
    from public.bookmarks b
    where b.username = public.session_username(p_token)
    order by b.created_at, b.listing_id;
$$;

-- Saves the signed-in user's editable profile fields and replaces their bookmarks.
create function public.save_my_account(p_token uuid, p_first_name text, p_last_name text, p_campus text,
                                       p_bio text, p_profile_image text, p_bookmarks bigint[])
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_username text := public.session_username(p_token);
begin
    update public.users u
    set first_name = coalesce(p_first_name, ''),
        last_name = coalesce(p_last_name, ''),
        campus = coalesce(p_campus, ''),
        bio = coalesce(p_bio, ''),
        profile_image = coalesce(p_profile_image, '')
    where u.username = v_username;

    delete from public.bookmarks b
    where b.username = v_username and not (b.listing_id = any (coalesce(p_bookmarks, '{}')));

    insert into public.bookmarks (username, listing_id, created_at)
    select v_username, ids.listing_id, now() + (ids.position * interval '1 microsecond')
    from unnest(coalesce(p_bookmarks, '{}')) with ordinality as ids (listing_id, position)
    where exists (select 1 from public.listings l where l.id = ids.listing_id)
    on conflict (username, listing_id) do nothing;
end;
$$;

-- Listings whose title, description or a category contains the keyword, ignoring case.
create function public.search_listings(p_keyword text)
returns setof public.listings
language sql
stable
set search_path = ''
as $$
    select l.*
    from public.listings l
    where coalesce(trim(p_keyword), '') = ''
       or strpos(lower(l.title || ' ' || l.description || ' ' || array_to_string(l.categories, ' ')),
                 lower(trim(p_keyword))) > 0
    order by l.posted_at desc;
$$;

revoke execute on all functions in schema public from public, anon, authenticated;
grant execute on function public.email_taken(text) to anon, authenticated;
grant execute on function public.sign_up(text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.log_in(text, text) to anon, authenticated;
grant execute on function public.log_out(uuid) to anon, authenticated;
grant execute on function public.create_listing(uuid, text, text, numeric, text[], text, text, text[], text)
    to anon, authenticated;
grant execute on function public.my_bookmarks(uuid) to anon, authenticated;
grant execute on function public.save_my_account(uuid, text, text, text, text, text, bigint[])
    to anon, authenticated;
grant execute on function public.search_listings(text) to anon, authenticated;

-- Public bucket for listing photos: anyone can view, uploads are limited to small images.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('listing-photos', 'listing-photos', true, 5242880, array['image/jpeg', 'image/png']);

create policy "Anyone can upload listing photos"
on storage.objects for insert to anon, authenticated
with check (bucket_id = 'listing-photos' and (storage.foldername(name))[1] = 'listings');
