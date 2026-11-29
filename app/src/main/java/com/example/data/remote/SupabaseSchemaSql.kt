package com.example.data.remote

object SupabaseSchemaSql {
    val FULL_SCHEMA_SQL = """
-- MADA SOCIAL — Schéma SQL Supabase (PostgreSQL + RLS)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  first_name text not null,
  last_name text not null,
  email text not null,
  birth_date text default '',
  bio text default '',
  avatar_uri text,
  cover_uri text,
  city text default 'Antananarivo, Madagascar',
  is_email_verified boolean default false,
  is_creator boolean default false,
  is_online boolean default true,
  created_at bigint not null
);

create table if not exists public.posts (
  id text primary key,
  author_id uuid not null references public.profiles(id) on delete cascade,
  author_name text not null,
  author_avatar_uri text,
  is_author_creator boolean default false,
  content text not null,
  post_type text default 'TEXT',
  media_uris jsonb default '[]'::jsonb,
  tagged_friend_ids jsonb default '[]'::jsonb,
  tagged_friend_names jsonb default '[]'::jsonb,
  visibility text default 'PUBLIC',
  reactions jsonb default '{}'::jsonb,
  comments_count int default 0,
  shares_count int default 0,
  saved_by_user_ids jsonb default '[]'::jsonb,
  shared_from_author_name text,
  created_at bigint not null,
  updated_at bigint
);

create table if not exists public.stories (
  id text primary key,
  author_id uuid not null references public.profiles(id) on delete cascade,
  author_name text not null,
  media_uri text not null,
  is_video boolean default false,
  caption text default '',
  created_at bigint not null,
  expires_at bigint not null
);

create table if not exists public.messages (
  id text primary key,
  conversation_id text not null,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  sender_name text not null,
  message_type text default 'TEXT',
  content text not null,
  attachment_uri text,
  attachment_name text,
  voice_duration_sec int default 0,
  created_at bigint not null
);

alter table public.profiles enable row level security;
alter table public.posts enable row level security;
alter table public.stories enable row level security;
alter table public.messages enable row level security;
    """.trimIndent()
}
