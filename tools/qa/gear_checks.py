#!/usr/bin/env python3
"""Checks the roster's Equipment tab and films the sellsword animations, on a running dev server and QA client.

Like fellowship_checks.py: PASS/FAIL per check, pictures in --shots. Run with the client already in the world. The
click positions are those of a 1920x1080 window at GUI scale 4 (a 480x270 screen), which is what devrun.sh opens.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from client import PLAYER, Session  # noqa: E402
from fellowship_checks import RESULTS, as_player, check, clear  # noqa: E402

SCALE = 4
ALLY = '@e[type=better_with_gold:ally,limit=1,sort=nearest]'
KIT = ['minecraft:diamond_chestplate', 'minecraft:diamond_helmet', 'minecraft:diamond_leggings', 'minecraft:diamond_boots',
       'minecraft:diamond_axe']


def gui(s, x, y, click=True):
    if click:
        s.click(1, int(x * SCALE), int(y * SCALE))
    else:
        s.move(int(x * SCALE), int(y * SCALE))
    time.sleep(1.2)


def inventory(index):
    """Centre of an inventory slot (0 to 8 are the hotbar) on the Equipment tab."""
    i = (index - 9) % 36
    row = i // 9
    return 164 + (i % 9) * 20 + 9.5, 154 + row * 20 + 9.5 + (3 if row == 3 else 0)


def worn(n):
    """Centre of a worn slot: 0 to 3 head to feet, 4 weapon, 5 off hand."""
    return (174, 47 + n * 26) if n < 4 else (280, 47 + (n - 4) * 26)


def ally_has(s, item):
    return item in s.cmd(f'execute at {PLAYER} run data get entity {ALLY}')


def player_count(s, item):
    m = re.search(r'(\d+) matching', s.cmd(f'clear {PLAYER} {item} 0'))
    return int(m.group(1)) if m else 0


def film(s, shots, name, seconds, fps=10, crop='760x760+580+200', speed=4):
    """Records the screen and keeps a strip of stills and a GIF. The world runs slowed down, the GIF plays it back at speed."""
    frames = shots.parent / f'frames-{name}'
    s.burst(frames, seconds, fps=fps).wait()
    files = sorted(frames.glob('f*.png'))
    pick = files[:: max(1, len(files) // 12)][:12]
    subprocess.run(['montage', *map(str, pick), '-crop', crop, '+repage', '-resize', '320x320', '-tile', '6x', '-geometry', '+3+3',
                    str(shots / f'{name}.png')], check=False)
    subprocess.run(['convert', '-delay', str(max(2, round(100 / (fps * speed)))), '-loop', '0', *map(str, files), '-crop', crop, '+repage',
                    '-resize', '240x240', '-colors', '96', '-layers', 'Optimize', str(shots / f'{name}.gif')], check=False)


def equipment(s, shots):
    as_player(s, 'fellowship recruit bulwark 6')
    as_player(s, 'fellowship order follow')
    time.sleep(4)
    s.cmd(f'clear {PLAYER}')
    for i, item in enumerate(KIT):
        s.cmd(f'item replace entity {PLAYER} container.{9 + i} with {item}')
    s.cmd(f'item replace entity {PLAYER} container.15 with minecraft:golden_apple 5', f'item replace entity {PLAYER} container.0 with minecraft:bow')
    time.sleep(9)  # let the recipe toasts pass, they cover the tabs
    s.key('u')
    time.sleep(3)
    s.shot(shots / 'gear-1-warband.png')
    gui(s, 360, 21.5)
    s.shot(shots / 'gear-2-equipment.png')
    check('the ally starts without the diamond gear', not ally_has(s, 'diamond_'))
    for i, item in enumerate(KIT):
        gui(s, *inventory(9 + i))
        check(f'click hands over {item}', ally_has(s, item) and player_count(s, item) == 0)
    check('the replaced weapon comes back', player_count(s, 'minecraft:iron_sword') + player_count(s, 'minecraft:stone_sword')
          + player_count(s, 'minecraft:golden_sword') >= 1)
    gui(s, *inventory(15))
    check('an item nobody can wear stays', player_count(s, 'minecraft:golden_apple') == 5)
    gui(s, *worn(0), click=False)
    time.sleep(1)
    s.shot(shots / 'gear-3-worn.png')
    gui(s, *worn(0))
    check('click takes the chosen piece back', ally_has(s, 'diamond_boots') and player_count(s, 'minecraft:diamond_helmet') == 1 and not ally_has(s, 'diamond_helmet'))
    s.key('Escape')
    time.sleep(1)
    as_player(s, 'fellowship stow all')
    time.sleep(2)
    as_player(s, 'fellowship summon all')
    time.sleep(3)
    check('gear survives a stay at camp', all(ally_has(s, i) for i in KIT if 'helmet' not in i))
    # Crouch-and-use still works next to the tab.
    s.cmd(f'item replace entity {PLAYER} weapon.mainhand with minecraft:golden_helmet')
    s.cmd(f'execute at {ALLY} run tp {PLAYER} ~ ~ ~-1.6 0 20')
    time.sleep(0.6)
    s.focus()
    s.xdo('keydown', 'shift')
    time.sleep(0.8)
    s.click(3)
    time.sleep(0.8)
    s.xdo('keyup', 'shift')
    time.sleep(0.6)
    check('crouch and use still hands gear over', ally_has(s, 'golden_helmet'))


def animations(s, shots):
    s.cmd('tick rate 5')  # quarter speed for more frames per step; 1.20.1 has no such command and films at full speed
    slow = 'not' not in s.cmd('tick query').lower() and 'unknown' not in s.cmd('tick query').lower()
    speed = 4 if slow else 1
    stretch = 1 if slow else 0.4
    s.hud(False)
    for cls in ('bulwark', 'skirmisher', 'mender'):
        clear_allies(s)
        as_player(s, f'fellowship recruit {cls} 8')
        as_player(s, 'fellowship order follow')
        s.tp(0, -60, 0, yaw=0, pitch=8)
        clear(s, '@e[type=minecraft:item]')
        time.sleep(4)
        if cls == 'bulwark':
            s.cmd(f'tp {ALLY} -9 -60 5')
            s.tp(0, -60, 0, yaw=35, pitch=8)
            time.sleep(0.4)
            film(s, shots, 'walk', 14 * stretch, crop='1500x700+200+300', speed=speed)
        # an enemy that does not move or die, to the side so the attack is seen
        s.cmd(f'tp {ALLY} -1.6 -60 4', 'summon minecraft:husk 1.2 -60 4 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[90f,0f]}',
              'effect give @e[type=minecraft:husk] minecraft:resistance 9999 3 true', 'effect give @e[type=minecraft:husk] minecraft:regeneration 9999 9 true',
              'effect give @e[type=minecraft:husk] minecraft:fire_resistance 9999 0 true')
        s.tp(0, -60, 0, yaw=0, pitch=8)
        as_player(s, 'fellowship order charge')
        time.sleep(5 * stretch)
        film(s, shots, f'fight-{cls}', 16 * stretch, crop='1000x760+460+240', speed=speed)
        clear(s, '@e[type=minecraft:husk]')
    s.cmd('tick rate 20')
    s.hud(True)


def clear_allies(s):
    as_player(s, 'fellowship order follow')
    s.cmd('kill @e[type=better_with_gold:ally]')
    time.sleep(1)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--shots', default='/tmp/fs-qa/shots')
    ap.add_argument('--display', default=':1')
    args = ap.parse_args()
    shots = Path(args.shots)
    shots.mkdir(parents=True, exist_ok=True)
    s = Session(display=args.display)
    s.cmd(f'op {PLAYER}', 'gamerule doDaylightCycle false', 'gamerule advance_time false', 'time set 6000', 'weather clear',
          'gamerule doMobSpawning false', 'gamerule spawn_mobs false', 'gamerule spawn_monsters false',
          f'gamemode survival {PLAYER}', f'effect give {PLAYER} minecraft:resistance 99999 4 true', f'tp {PLAYER} 0 -60 0 0 10')
    clear(s, '@e[type=!minecraft:player]')
    time.sleep(2)
    equipment(s, shots)
    animations(s, shots)
    failed = [r for r in RESULTS if not r[1]]
    print(f'{len(RESULTS) - len(failed)}/{len(RESULTS)} checks passed')
    return 1 if failed else 0


if __name__ == '__main__':
    sys.exit(main())
