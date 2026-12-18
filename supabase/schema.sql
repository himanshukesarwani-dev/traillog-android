-- TrailLog Social & Leaderboard Schema for Supabase (Postgres)
-- Paste and run this entire script once in your Supabase Dashboard -> SQL Editor.

create extension if not exists pgcrypto;

create table if not exists public.athletes (
    device_id text primary key,
    display_name text not null,
    updated_at timestamptz not null default now()
);

create table if not exists public.groups (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    invite_code text not null unique,
    created_by text not null references public.athletes(device_id) on delete cascade,
    created_at timestamptz not null default now()
);

create table if not exists public.group_members (
    group_id uuid not null references public.groups(id) on delete cascade,
    device_id text not null references public.athletes(device_id) on delete cascade,
    joined_at timestamptz not null default now(),
    primary key (group_id, device_id)
);

create table if not exists public.daily_step_totals (
    device_id text not null references public.athletes(device_id) on delete cascade,
    date text not null,
    steps integer not null default 0,
    mapped_meters double precision not null default 0,
    updated_at timestamptz not null default now(),
    primary key (device_id, date)
);

create table if not exists public.walk_routes (
    device_id text not null references public.athletes(device_id) on delete cascade,
    client_walk_id bigint not null,
    date text not null,
    title text not null default 'Walk',
    start_time_ms bigint not null,
    end_time_ms bigint not null,
    steps integer not null default 0,
    distance_meters double precision not null default 0,
    points_json jsonb not null default '[]'::jsonb,
    is_live boolean not null default false,
    updated_at timestamptz not null default now(),
    primary key (device_id, client_walk_id)
);

create index if not exists idx_daily_steps_date on public.daily_step_totals(date);
create index if not exists idx_group_members_device on public.group_members(device_id);
create index if not exists idx_walk_routes_device_date on public.walk_routes(device_id, date, start_time_ms desc);

alter table public.athletes enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.daily_step_totals enable row level security;
alter table public.walk_routes enable row level security;

-- Lock down direct table access; client calls the scoped RPC functions below.
create or replace function public.upsert_athlete_and_steps(
    p_device_id text,
    p_display_name text,
    p_entries jsonb
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    item jsonb;
begin
    insert into public.athletes (device_id, display_name, updated_at)
    values (p_device_id, coalesce(nullif(trim(p_display_name), ''), 'Runner'), now())
    on conflict (device_id) do update
        set display_name = excluded.display_name,
            updated_at = now();

    for item in select * from jsonb_array_elements(coalesce(p_entries, '[]'::jsonb))
    loop
        insert into public.daily_step_totals (device_id, date, steps, mapped_meters, updated_at)
        values (
            p_device_id,
            item->>'date',
            greatest(0, coalesce((item->>'steps')::int, 0)),
            greatest(0, coalesce((item->>'mapped_meters')::double precision, 0)),
            now()
        )
        on conflict (device_id, date) do update
            set steps = excluded.steps,
                mapped_meters = excluded.mapped_meters,
                updated_at = now();
    end loop;
end;
$$;

create or replace function public.create_group_with_owner(
    p_name text,
    p_invite_code text,
    p_device_id text,
    p_display_name text
)
returns table (
    id uuid,
    name text,
    invite_code text,
    member_count bigint
)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_group_id uuid;
    v_code text := upper(trim(p_invite_code));
begin
    insert into public.athletes (device_id, display_name, updated_at)
    values (p_device_id, coalesce(nullif(trim(p_display_name), ''), 'Runner'), now())
    on conflict (device_id) do update
        set display_name = excluded.display_name,
            updated_at = now();

    insert into public.groups (name, invite_code, created_by)
    values (trim(p_name), v_code, p_device_id)
    returning groups.id into v_group_id;

    insert into public.group_members (group_id, device_id)
    values (v_group_id, p_device_id)
    on conflict do nothing;

    return query
    select g.id, g.name, g.invite_code, count(gm.device_id)::bigint as member_count
    from public.groups g
    join public.group_members gm on gm.group_id = g.id
    where g.id = v_group_id
    group by g.id, g.name, g.invite_code;
end;
$$;

create or replace function public.join_group_by_code(
    p_invite_code text,
    p_device_id text,
    p_display_name text
)
returns table (
    id uuid,
    name text,
    invite_code text,
    member_count bigint
)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_group_id uuid;
    v_code text := upper(trim(p_invite_code));
begin
    select g.id into v_group_id
    from public.groups g
    where upper(g.invite_code) = v_code
    limit 1;

    if v_group_id is null then
        raise exception 'Group not found for invite code %', v_code;
    end if;

    insert into public.athletes (device_id, display_name, updated_at)
    values (p_device_id, coalesce(nullif(trim(p_display_name), ''), 'Runner'), now())
    on conflict (device_id) do update
        set display_name = excluded.display_name,
            updated_at = now();

    insert into public.group_members (group_id, device_id)
    values (v_group_id, p_device_id)
    on conflict do nothing;

    return query
    select g.id, g.name, g.invite_code, count(gm.device_id)::bigint as member_count
    from public.groups g
    join public.group_members gm on gm.group_id = g.id
    where g.id = v_group_id
    group by g.id, g.name, g.invite_code;
end;
$$;

create or replace function public.get_my_groups(p_device_id text)
returns table (
    id uuid,
    name text,
    invite_code text,
    member_count bigint
)
language sql
security definer
set search_path = public
as $$
    select g.id, g.name, g.invite_code, count(all_m.device_id)::bigint as member_count
    from public.groups g
    join public.group_members my_m on my_m.group_id = g.id and my_m.device_id = p_device_id
    join public.group_members all_m on all_m.group_id = g.id
    group by g.id, g.name, g.invite_code, g.created_at
    order by g.created_at desc;
$$;

create or replace function public.get_group_leaderboard(
    p_group_id uuid,
    p_start_date text,
    p_end_date text
)
returns table (
    device_id text,
    display_name text,
    total_steps bigint,
    total_meters double precision,
    active_days bigint
)
language sql
security definer
set search_path = public
as $$
    select
        a.device_id,
        a.display_name,
        coalesce(sum(d.steps), 0)::bigint as total_steps,
        coalesce(sum(d.mapped_meters), 0)::double precision as total_meters,
        count(d.date) filter (where d.steps > 0)::bigint as active_days
    from public.group_members gm
    join public.athletes a on a.device_id = gm.device_id
    left join public.daily_step_totals d
        on d.device_id = gm.device_id
        and d.date >= p_start_date
        and d.date <= p_end_date
    where gm.group_id = p_group_id
    group by a.device_id, a.display_name
    order by total_steps desc, a.display_name asc;
$$;

grant execute on function public.upsert_athlete_and_steps(text, text, jsonb) to anon, authenticated;
grant execute on function public.create_group_with_owner(text, text, text, text) to anon, authenticated;
grant execute on function public.join_group_by_code(text, text, text) to anon, authenticated;
grant execute on function public.get_my_groups(text) to anon, authenticated;
grant execute on function public.get_group_leaderboard(uuid, text, text) to anon, authenticated;

create or replace function public.upsert_athlete_walk_routes(
    p_device_id text,
    p_display_name text,
    p_sync_start_date text,
    p_sync_end_date text,
    p_routes jsonb
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    item jsonb;
    v_keep_ids bigint[] := '{}'::bigint[];
    v_walk_id bigint;
begin
    insert into public.athletes (device_id, display_name, updated_at)
    values (p_device_id, coalesce(nullif(trim(p_display_name), ''), 'Runner'), now())
    on conflict (device_id) do update
        set display_name = excluded.display_name,
            updated_at = now();

    for item in select * from jsonb_array_elements(coalesce(p_routes, '[]'::jsonb))
    loop
        v_walk_id := (item->>'client_walk_id')::bigint;
        if v_walk_id is null then
            continue;
        end if;
        v_keep_ids := array_append(v_keep_ids, v_walk_id);

        insert into public.walk_routes (
            device_id,
            client_walk_id,
            date,
            title,
            start_time_ms,
            end_time_ms,
            steps,
            distance_meters,
            points_json,
            is_live,
            updated_at
        )
        values (
            p_device_id,
            v_walk_id,
            item->>'date',
            coalesce(nullif(trim(item->>'title'), ''), 'Walk'),
            coalesce((item->>'start_time_ms')::bigint, 0),
            coalesce((item->>'end_time_ms')::bigint, 0),
            greatest(0, coalesce((item->>'steps')::int, 0)),
            greatest(0, coalesce((item->>'distance_meters')::double precision, 0)),
            coalesce(item->'points_json', '[]'::jsonb),
            coalesce((item->>'is_live')::boolean, false),
            now()
        )
        on conflict (device_id, client_walk_id) do update
            set date = excluded.date,
                title = excluded.title,
                start_time_ms = excluded.start_time_ms,
                end_time_ms = excluded.end_time_ms,
                steps = excluded.steps,
                distance_meters = excluded.distance_meters,
                points_json = excluded.points_json,
                is_live = excluded.is_live,
                updated_at = now();
    end loop;

    delete from public.walk_routes wr
    where wr.device_id = p_device_id
      and wr.date >= p_sync_start_date
      and wr.date <= p_sync_end_date
      and not (wr.client_walk_id = any(v_keep_ids));
end;
$$;

create or replace function public.get_group_leaderboard_with_routes(
    p_group_id uuid,
    p_start_date text,
    p_end_date text
)
returns table (
    device_id text,
    display_name text,
    total_steps bigint,
    total_meters double precision,
    active_days bigint,
    route_count bigint,
    is_live boolean,
    preview_points jsonb
)
language sql
security definer
set search_path = public
as $$
    select
        a.device_id,
        a.display_name,
        coalesce((
            select sum(d.steps)::bigint
            from public.daily_step_totals d
            where d.device_id = gm.device_id
              and d.date >= p_start_date
              and d.date <= p_end_date
        ), 0)::bigint as total_steps,
        coalesce((
            select sum(d.mapped_meters)::double precision
            from public.daily_step_totals d
            where d.device_id = gm.device_id
              and d.date >= p_start_date
              and d.date <= p_end_date
        ), 0)::double precision as total_meters,
        coalesce((
            select count(d.date)::bigint
            from public.daily_step_totals d
            where d.device_id = gm.device_id
              and d.date >= p_start_date
              and d.date <= p_end_date
              and d.steps > 0
        ), 0)::bigint as active_days,
        coalesce((
            select count(wr.client_walk_id)::bigint
            from public.walk_routes wr
            where wr.device_id = gm.device_id
              and wr.date >= p_start_date
              and wr.date <= p_end_date
              and jsonb_array_length(wr.points_json) >= 2
        ), 0)::bigint as route_count,
        coalesce((
            select bool_or(wr.is_live and wr.updated_at >= now() - interval '3 minutes')
            from public.walk_routes wr
            where wr.device_id = gm.device_id
              and wr.date >= p_start_date
              and wr.date <= p_end_date
        ), false) as is_live,
        coalesce((
            select wr.points_json
            from public.walk_routes wr
            where wr.device_id = gm.device_id
              and wr.date >= p_start_date
              and wr.date <= p_end_date
              and jsonb_array_length(wr.points_json) >= 2
            order by wr.is_live desc, wr.end_time_ms desc
            limit 1
        ), '[]'::jsonb) as preview_points
    from public.group_members gm
    join public.athletes a on a.device_id = gm.device_id
    where gm.group_id = p_group_id
    order by total_steps desc, a.display_name asc;
$$;

create or replace function public.get_member_routes(
    p_group_id uuid,
    p_requester_device_id text,
    p_target_device_id text,
    p_start_date text,
    p_end_date text
)
returns table (
    client_walk_id bigint,
    device_id text,
    display_name text,
    date text,
    title text,
    start_time_ms bigint,
    end_time_ms bigint,
    steps integer,
    distance_meters double precision,
    points_json jsonb,
    is_live boolean
)
language sql
security definer
set search_path = public
as $$
    select
        wr.client_walk_id,
        wr.device_id,
        a.display_name,
        wr.date,
        wr.title,
        wr.start_time_ms,
        wr.end_time_ms,
        wr.steps,
        wr.distance_meters,
        wr.points_json,
        (wr.is_live and wr.updated_at >= now() - interval '3 minutes') as is_live
    from public.walk_routes wr
    join public.athletes a on a.device_id = wr.device_id
    where wr.device_id = p_target_device_id
      and wr.date >= p_start_date
      and wr.date <= p_end_date
      and jsonb_array_length(wr.points_json) >= 2
      and exists (
          select 1 from public.group_members req
          where req.group_id = p_group_id and req.device_id = p_requester_device_id
      )
      and exists (
          select 1 from public.group_members tgt
          where tgt.group_id = p_group_id and tgt.device_id = p_target_device_id
      )
    order by wr.is_live desc, wr.start_time_ms desc;
$$;

create or replace function public.get_group_routes(
    p_group_id uuid,
    p_requester_device_id text,
    p_start_date text,
    p_end_date text
)
returns table (
    client_walk_id bigint,
    device_id text,
    display_name text,
    date text,
    title text,
    start_time_ms bigint,
    end_time_ms bigint,
    steps integer,
    distance_meters double precision,
    points_json jsonb,
    is_live boolean
)
language sql
security definer
set search_path = public
as $$
    select
        wr.client_walk_id,
        wr.device_id,
        a.display_name,
        wr.date,
        wr.title,
        wr.start_time_ms,
        wr.end_time_ms,
        wr.steps,
        wr.distance_meters,
        wr.points_json,
        (wr.is_live and wr.updated_at >= now() - interval '3 minutes') as is_live
    from public.group_members gm
    join public.athletes a on a.device_id = gm.device_id
    join public.walk_routes wr on wr.device_id = gm.device_id
    where gm.group_id = p_group_id
      and wr.date >= p_start_date
      and wr.date <= p_end_date
      and jsonb_array_length(wr.points_json) >= 2
      and exists (
          select 1 from public.group_members req
          where req.group_id = p_group_id and req.device_id = p_requester_device_id
      )
    order by wr.is_live desc, wr.start_time_ms desc
    limit 60;
$$;

grant execute on function public.upsert_athlete_walk_routes(text, text, text, text, jsonb) to anon, authenticated;
grant execute on function public.get_group_leaderboard_with_routes(uuid, text, text) to anon, authenticated;
grant execute on function public.get_member_routes(uuid, text, text, text, text) to anon, authenticated;
grant execute on function public.get_group_routes(uuid, text, text, text) to anon, authenticated;

create or replace function public.delete_or_leave_group(
    p_group_id uuid,
    p_device_id text
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_owner text;
    v_remaining integer;
begin
    select created_by into v_owner
    from public.groups
    where id = p_group_id;

    if v_owner is null then
        return;
    end if;

    if v_owner = p_device_id then
        delete from public.groups where id = p_group_id;
        return;
    end if;

    delete from public.group_members
    where group_id = p_group_id
      and device_id = p_device_id;

    select count(*)::int into v_remaining
    from public.group_members
    where group_id = p_group_id;

    if coalesce(v_remaining, 0) = 0 then
        delete from public.groups where id = p_group_id;
    end if;
end;
$$;

grant execute on function public.delete_or_leave_group(uuid, text) to anon, authenticated;
