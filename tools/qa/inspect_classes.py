#!/usr/bin/env python3
"""Prints signatures or bytecode of Minecraft classes from the jar a workspace compiles against.

    python3 tools/qa/inspect_classes.py 26.3 net.minecraft.world.entity.Mob net.minecraft.world.entity.LivingEntity#swing

`class` prints every member; `class#method` prints the bytecode of the methods with that name. Used when porting to
a new version, after a Gradle build has put the named jar in the Gradle or loom cache.
"""
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path

JAVAP = os.path.join(os.environ['JAVA_HOME'], 'bin', 'javap') if os.environ.get('JAVA_HOME') else 'javap'


def find_jar(minecraft, entry):
    roots = [Path(minecraft), Path.home() / '.gradle/caches']
    best = None
    for root in roots:
        for jar in root.rglob('*.jar'):
            if minecraft not in str(jar) or 'sources' in jar.name:
                continue
            try:
                with zipfile.ZipFile(jar) as z:
                    if entry in z.namelist() and (best is None or 'intermediary' in str(best)):
                        best = jar
            except zipfile.BadZipFile:
                continue
    return best


def main():
    minecraft, wanted = sys.argv[1], sys.argv[2:]
    jar = find_jar(minecraft, 'net/minecraft/world/entity/LivingEntity.class')
    if jar is None:
        sys.exit('No named Minecraft jar found')
    print('jar', jar.name)
    for item in wanted:
        cls, _, method = item.partition('#')
        out = subprocess.run([JAVAP, '-p', *(['-c'] if method else []), '-cp', str(jar), cls], capture_output=True, text=True)
        print(f'==== {item}')
        if not method:
            print(out.stdout or out.stderr)
            continue
        for block in re.split(r'\n\s*\n', out.stdout):
            if re.search(r'[ .]' + re.escape(method) + r'\(', block.strip().split('\n')[0] if 'Code:' in block else ''):
                print(block)


if __name__ == '__main__':
    main()
