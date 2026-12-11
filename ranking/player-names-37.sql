-- Apply to the existing verified-run leaderboard. The historical scores remain intact.
begin;

create or replace function west_game.player_key_37(input text)
returns text language sql immutable strict parallel safe set search_path = pg_catalog
as $$
  select regexp_replace(upper(normalize(input, NFKD)) collate "C", '[^A-Z0-9]', '', 'g')
$$;
revoke all on function west_game.player_key_37(text) from public, anon, authenticated;

create or replace view west_game.standings_37 as
select west_game.player_key_37(player) as player, max(points) as points
from west_game.records_34
where west_game.player_key_37(player) <> ''
group by 1;
revoke all on west_game.standings_37 from public, anon, authenticated;

-- Retain the deployed RPC signatures, permissions and event validation.
do $$
declare f regprocedure; src text;
begin
  foreach f in array array['public.super_west_board_34()'::regprocedure,
                           'public.super_west_full_34()'::regprocedure] loop
    src := pg_get_functiondef(f);
    if strpos(src,'from west_game.standings_37') = 0 then
      if strpos(src,'from west_game.records_34') = 0 then raise exception 'Unexpected ranking definition'; end if;
      execute replace(src,'from west_game.records_34','from west_game.standings_37');
    end if;
  end loop;
  src := pg_get_functiondef('public.super_west_finish_34(text,uuid,text)'::regprocedure);
  if strpos(src,'west_game.player_key_37(player_name)') = 0 then
    if strpos(src,'upper(normalize(trim(player_name),NFC))') = 0 or strpos(src,'if r.player=nick') = 0 then
      raise exception 'Unexpected writer definition';
    end if;
    src := replace(src,'upper(normalize(trim(player_name),NFC))','west_game.player_key_37(player_name)');
    execute replace(src,'if r.player=nick','if west_game.player_key_37(r.player)=nick');
  end if;
end $$;
commit;
