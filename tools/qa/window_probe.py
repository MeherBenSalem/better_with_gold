#!/usr/bin/env python3
"""Finds out how the client window behaves on this virtual screen: starts the client once per setup, then reports
whether a window is there, whether it draws, and whether a key press (E, the inventory) changes the picture.

    python3 tools/qa/window_probe.py --shots /tmp/fs-qa/shots --display :1      (MC and LOADER in the environment)
"""
import argparse
import os
import subprocess
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SETUPS = [
    ('egl-nowm', 'SDL_VIDEO_FORCE_EGL=1', False),
    ('glx-nowm', 'SDL_VIDEO_FORCE_EGL=0', False),
    ('egl-openbox', 'SDL_VIDEO_FORCE_EGL=1', True),
    ('glx-openbox', 'SDL_VIDEO_FORCE_EGL=0', True),
]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--shots', required=True)
    ap.add_argument('--display', default=':1')
    a = ap.parse_args()
    env = dict(os.environ, DISPLAY=a.display)
    mc, loader = env['MC'], env['LOADER']
    logs = Path(env.get('QA_LOGS', '/tmp/fs-qa'))
    server_log, client_log = logs / f'{loader}-server.log', logs / f'{loader}-client.log'

    def sh(cmd, **kw):
        return subprocess.run(cmd, shell=True, env=dict(env, **kw), capture_output=True, text=True).stdout

    def joins():
        return server_log.read_text(errors='replace').count('joined the game')

    def shot(name):
        path = f'{a.shots}/{name}.png'
        sh(f'import -window root {path}')
        return float(sh(f"convert {path} -colorspace Gray -format '%[fx:mean*255]' info:") or 0), path

    for name, client_env, wm in SETUPS:
        sh(f'bash {ROOT}/tools/qa/devrun.sh stop-client')
        time.sleep(4)
        sh('pkill -x openbox')
        if wm:
            subprocess.Popen(['openbox'], env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        before = joins()
        subprocess.Popen(['bash', f'{ROOT}/tools/qa/devrun.sh', 'start-client', mc, loader],
                         env=dict(env, QA_CLIENT_ENV=client_env), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        end = time.time() + 150
        while joins() == before and time.time() < end:
            time.sleep(2)
        print(f'== {name}: joined={joins() > before}', flush=True)
        time.sleep(15)
        print(sh("xwininfo -root -tree | grep -E ' [0-9]{3,}x[0-9]{3,}'").rstrip())
        ids = sh('xdotool search --name Minecraft').split()
        print('named Minecraft:', ids, 'focus:', sh('xdotool getwindowfocus').strip())
        plain, p1 = shot(f'{name}-1')
        if ids:
            sh(f'xdotool windowfocus --sync {ids[-1]}')
        sh('xdotool key --delay 60 e')
        time.sleep(3)
        opened, p2 = shot(f'{name}-2')
        print(f'brightness {plain:.1f}, after E {opened:.1f}')
        print('client alive:', bool(sh('pgrep -fa java | grep -iE "KnotClient|QaClient|quickPlay"')))
        print('\n'.join(l[:200] for l in client_log.read_text(errors='replace').splitlines()[-6:]), flush=True)


if __name__ == '__main__':
    main()
