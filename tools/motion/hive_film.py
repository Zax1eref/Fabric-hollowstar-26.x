"""Makes the film of a hive with the mod's own sounds: python tools/motion/hive_film.py <folder with film_0000.png ...> film.mp4
The heart beats when the flesh fills with blood, so the pictures themselves say when a beat has to be heard."""
import glob
import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image

SOUNDS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/hollowstar/sounds'
CUT, DEATH, END = 260, 290, 332  # the pictures in which HiveTest cuts the knots and kills the heart. After END the camera stands in a wall.


def beats(files):
    red = []
    for f in files[:DEATH]:
        ground = np.asarray(Image.open(f).convert('RGB').resize((160, 90)), float)[62:]
        red.append(np.median(ground[..., 0]))
    red = np.array(red)
    red -= np.convolve(np.pad(red, 30, 'edge'), np.ones(61) / 61, 'valid')
    # the flesh changes every 60 ticks and looks the same each time, so the best offset is the one all beats agree on
    folded = np.array([red[k::60].mean() for k in range(60)])
    first = int(folded.argmax()) - 6
    return [t for t in range(first % 60, DEATH, 60)], folded


def main(folder, out):
    files = sorted(glob.glob(f'{folder}/film_*.png'))
    times, folded = beats(files)
    print('beats at', times, 'swing', round(float(np.ptp(folded)), 2))
    events = [(t, f'hive_beat{1 + i % 3}', 1.0) for i, t in enumerate(times)]
    events += [(20 + 90 * i, f'hive_breath{1 + i % 2}', .7) for i in range(3)]
    events += [(CUT + i * 2, f'knot_break{1 + i % 2}', .8) for i in range(4)] + [(CUT + 8, 'hive_scream1', 1), (DEATH, 'hive_death1', 1)]
    given, chains = [], []
    for tick, name, volume in events:
        file = next((p for p in (SOUNDS / f'{name}.ogg', SOUNDS / f'{name[:-1]}.ogg', SOUNDS / f'{name[:-1]}1.ogg') if p.exists()))
        k = len(chains) + 1
        given += ['-i', str(file)]
        chains.append(f'[{k}:a]aresample=44100,volume={volume},adelay={tick * 50}:all=1[a{k}]')
    mix = ';'.join(chains) + ';' + ''.join(f'[a{k + 1}]' for k in range(len(chains))) + f'amix=inputs={len(chains)}:normalize=0,volume=.55,alimiter=limit=0.9:level=0,apad[a]'
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-framerate', '20', '-i', f'{folder}/film_%04d.png', *given, '-filter_complex', mix, '-map', '0:v', '-map', '[a]',
                    '-t', str(min(END, len(files)) / 20), '-c:v', 'libx264', '-crf', '23', '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '128k', '-movflags', '+faststart', out], check=True)


if __name__ == '__main__':
    main(*sys.argv[1:3])
