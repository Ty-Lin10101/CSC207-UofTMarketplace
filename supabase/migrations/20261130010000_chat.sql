-- Chat between buyers and sellers, by Tony Lin.
-- Applied with the Supabase MCP as migration "chat" on 2026-11-30.

-- Chat between a buyer and a seller about one listing. Designed by Tony Lin.
-- Only the two people in a conversation can read or add to it, through the functions below.
create table public.conversations (
    id              bigint generated always as identity primary key,
    listing_id      bigint not null references public.listings (id) on delete cascade,
    buyer           text not null references public.users (username) on delete cascade,
    seller          text not null references public.users (username) on delete cascade,
    created_at      timestamptz not null default now(),
    last_message_at timestamptz not null default now(),
    unique (listing_id, buyer),
    check (buyer <> seller)
);
create index conversations_buyer_idx on public.conversations (buyer, last_message_at desc);
create index conversations_seller_idx on public.conversations (seller, last_message_at desc);

create table public.messages (
    id              bigint generated always as identity primary key,
    conversation_id bigint not null references public.conversations (id) on delete cascade,
    sender          text not null references public.users (username) on delete cascade,
    body            text not null check (length(btrim(body)) between 1 and 2000),
    sent_at         timestamptz not null default now()
);
create index messages_conversation_idx on public.messages (conversation_id, id);
create index messages_sender_idx on public.messages (sender);

alter table public.conversations enable row level security;
alter table public.messages enable row level security;
revoke all on public.conversations, public.messages from anon, authenticated;

-- Returns the conversation if the session's user is in it, or raises an error.
create function public.my_conversation(p_token uuid, p_conversation_id bigint)
returns public.conversations
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
    v_username text := public.session_username(p_token);
    v_conversation public.conversations;
begin
    select * into v_conversation from public.conversations c where c.id = p_conversation_id;
    if v_conversation.id is null or v_username not in (v_conversation.buyer, v_conversation.seller) then
        raise exception 'This conversation is no longer available.' using errcode = '22023';
    end if;
    return v_conversation;
end;
$$;

-- Opens the signed-in buyer's conversation with a listing's seller, creating it the first time.
create function public.start_conversation(p_token uuid, p_listing_id bigint)
returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_username text := public.session_username(p_token);
    v_seller text;
    v_id bigint;
begin
    select l.seller into v_seller from public.listings l where l.id = p_listing_id;
    if v_seller is null then
        raise exception 'This listing is no longer available.' using errcode = '22023';
    end if;
    if v_seller = v_username then
        raise exception 'This is your own listing.' using errcode = '22023';
    end if;
    insert into public.conversations (listing_id, buyer, seller)
    values (p_listing_id, v_username, v_seller)
    on conflict (listing_id, buyer) do nothing;
    select c.id into v_id from public.conversations c where c.listing_id = p_listing_id and c.buyer = v_username;
    return v_id;
end;
$$;

-- The signed-in user's conversations, most recent first, with the latest message.
-- Pass a conversation ID to get just that one.
create function public.my_conversations(p_token uuid, p_conversation_id bigint default null)
returns table (
    id bigint, listing_id bigint, listing_title text, listing_photo text, listing_category text,
    other_username text, other_first_name text, other_last_name text, i_am_seller boolean,
    last_message text, last_sender text, last_message_at timestamptz, message_count bigint
)
language sql
stable
security definer
set search_path = ''
as $$
    with me as (select public.session_username(p_token) as username)
    select c.id, c.listing_id, l.title, coalesce(l.main_photo, l.photos[1]), coalesce(l.categories[1], ''),
           other.username, other.first_name, other.last_name, c.seller = me.username,
           last_m.body, last_m.sender, c.last_message_at,
           (select count(*) from public.messages m where m.conversation_id = c.id)
    from public.conversations c
    cross join me
    join public.listings l on l.id = c.listing_id
    join public.users other on other.username = case when c.seller = me.username then c.buyer else c.seller end
    left join lateral (
        select m.body, m.sender from public.messages m
        where m.conversation_id = c.id order by m.id desc limit 1
    ) last_m on true
    where me.username in (c.buyer, c.seller)
      and (p_conversation_id is null or c.id = p_conversation_id)
    order by c.last_message_at desc, c.id desc;
$$;

-- Messages in one conversation, oldest first. Pass the last ID you have to get only newer ones.
create function public.conversation_messages(p_token uuid, p_conversation_id bigint, p_after_id bigint default 0)
returns table (id bigint, sender text, body text, sent_at timestamptz)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
    perform public.my_conversation(p_token, p_conversation_id);
    return query
        select m.id, m.sender, m.body, m.sent_at
        from public.messages m
        where m.conversation_id = p_conversation_id and m.id > coalesce(p_after_id, 0)
        order by m.id;
end;
$$;

create function public.send_message(p_token uuid, p_conversation_id bigint, p_body text)
returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_conversation public.conversations := public.my_conversation(p_token, p_conversation_id);
    v_id bigint;
begin
    if p_body is null or length(btrim(p_body)) = 0 then
        raise exception 'Type a message first.' using errcode = '22023';
    end if;
    if length(btrim(p_body)) > 2000 then
        raise exception 'Messages can be at most 2000 characters.' using errcode = '22023';
    end if;
    insert into public.messages (conversation_id, sender, body)
    values (v_conversation.id, public.session_username(p_token), btrim(p_body))
    returning id into v_id;
    update public.conversations c set last_message_at = now() where c.id = v_conversation.id;
    return v_id;
end;
$$;

revoke execute on function public.my_conversation(uuid, bigint) from public, anon, authenticated;
revoke execute on function public.start_conversation(uuid, bigint) from public, anon, authenticated;
revoke execute on function public.my_conversations(uuid, bigint) from public, anon, authenticated;
revoke execute on function public.conversation_messages(uuid, bigint, bigint) from public, anon, authenticated;
revoke execute on function public.send_message(uuid, bigint, text) from public, anon, authenticated;
grant execute on function public.start_conversation(uuid, bigint) to anon, authenticated;
grant execute on function public.my_conversations(uuid, bigint) to anon, authenticated;
grant execute on function public.conversation_messages(uuid, bigint, bigint) to anon, authenticated;
grant execute on function public.send_message(uuid, bigint, text) to anon, authenticated;
