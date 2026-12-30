"""Puts the pictures of the motion test together into one film, one picture per tick.

    SHOWCASE=motion gradlew runClientGameTest
    python tools/motion/film.py <folder with the pictures> film.mp4
"""
import glob
import os
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor

FONT = 'C\\:/Windows/Fonts/segoeuib.ttf'
SCENES = [
    ('walk_two_legs', 'Two legs: piglin, zombie, villager'),
    ('walk_four_legs', 'Four legs and more: wolf, cow, spider'),
    ('walk_heavy', 'Heavy: ravager, iron golem'),
    ('walk_hop', 'Hopping: chicken, rabbit, frog'),
    ('eat_two_legs', 'Eating: zombie, villager, piglin'),
    ('eat_four_legs', 'Eating: wolf, cow, spider'),
    ('fight_arms', 'Moves: zombie, vindicator'),
    ('fight_beasts', 'Moves: cow, wolf'),
    ('fight_horrors', 'Moves: spider, creeper'),
    ('stand', 'Standing: cow, zombie, fox, villager'),
    ('fly', 'Flying: bee, blaze, phantom'),
    ('swim', 'Swimming: dolphin, squid, guardian'),
]

LENGTH = {'walk_heavy': 68}  # they have left the picture by then


def main(folder, out):
    with tempfile.TemporaryDirectory() as tmp:
        parts = []

        def scene(i, name, words):
            text = os.path.join(tmp, f'{i}.txt')
            open(text, 'w', encoding='utf-8').write(words)
            part = os.path.join(tmp, f'{i}.mp4')
            escaped = text.replace('\\', '/').replace(':', '\\:')
            subprocess.run(['ffmpeg', '-v', 'error', '-y', '-framerate', '20', '-i', f'{folder}/film_{name}_%03d.png',
                            '-frames:v', str(LENGTH.get(name, 999)), '-vf',
                            f"scale=1280:720:flags=lanczos,drawtext=fontfile='{FONT}':textfile='{escaped}':fontsize=34:fontcolor=white:borderw=3:bordercolor=black:x=(w-tw)/2:y=h-64",
                            '-c:v', 'libx264', '-crf', '24', '-pix_fmt', 'yuv420p', '-threads', '4', part], check=True)
            return part

        found = [s for s in SCENES if glob.glob(f'{folder}/film_{s[0]}_000.png')]
        with ThreadPoolExecutor(3) as pool:
            parts = list(pool.map(lambda a: scene(a[0], *a[1]), enumerate(found)))
        names = os.path.join(tmp, 'parts.txt')
        open(names, 'w').write(''.join(f"file '{p}'\n".replace('\\', '/') for p in parts))
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', names, '-c', 'copy', '-movflags', '+faststart', out], check=True)
        print(f'{len(parts)} scenes, {os.path.getsize(out) // 1024} KB')


if __name__ == '__main__':
    main(*sys.argv[1:3])
