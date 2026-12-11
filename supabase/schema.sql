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

create index if not exists idx_daily_steps_date on public.daily_step_totals(date);
create index if not exists idx_group_members_device on public.group_members(device_id);

alter table public.athletes enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.daily_step_totals enable row level security;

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
