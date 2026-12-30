"""Joins filmed scenes into one film with captions and the mod's own sounds: python tools/motion/story.py <script.txt> <folder>[,<folder> ...] film.mp4
Each line of the script: scene | first picture | last picture | pictures per step | caption | tick:sound:volume tick:sound:volume ...
The ticks count from the first picture shown. Several folders are searched for film_<scene>_000.png one after the other, the last one wins."""
import shutil
import subprocess
import sys
from pathlib import Path

SOUNDS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/hollowstar/sounds'
FONT = r'C\:/Windows/Fonts/segoeuib.ttf'


def main(script, folders, out):
    given, chains, videos, noises, start = [], [], [], [], 0
    for line in Path(script).read_text(encoding='utf-8').splitlines():
        if not line.strip() or line.startswith('#'):
            continue
        scene, first, last, times, caption, sounds = [part.strip() for part in line.split('|')]
        folder = [f for f in folders.split(',') if Path(f, f'film_{scene}_000.png').exists()][-1]
        first, last, n = int(first), int(last), len(videos)
        for k in range(first + 1, last + 1):  # a tick without a picture shows the one before
            if not (here := Path(folder, f'film_{scene}_{k:03d}.png')).exists():
                shutil.copy(here.with_name(f'film_{scene}_{k - 1:03d}.png'), here)
        given += ['-framerate', str(20 / int(times)), '-start_number', str(first), '-t', str((last - first + 1) * int(times) / 20), '-i', f'{folder}/film_{scene}_%03d.png']
        text = caption.replace("'", '\u2019').replace(':', r'\:')
        videos.append(f"[{n}:v]scale=1280:720:flags=lanczos,fps=20,setsar=1,drawtext=fontfile='{FONT}':text='{text}':fontsize=30:fontcolor=white:borderw=3:bordercolor=black@0.8:x=(w-tw)/2:y=h-64[v{n}]")
        for sound in sounds.split():
            tick, name, volume = sound.split(':')
            noises.append((start + int(tick), name, float(volume)))
        start += (last - first + 1) * int(times)
    for k, (tick, name, volume) in enumerate(noises):
        file = SOUNDS / f'{name}.ogg'
        if not file.exists():
            raise SystemExit(f'there is no sound {name}')
        given += ['-i', str(file)]
        chains.append(f'[{len(videos) + k}:a]aresample=44100,pan=stereo|c0=c0|c1=c0,volume={volume},adelay={tick * 50}:all=1[a{k}]')
    parts = videos + [''.join(f'[v{i}]' for i in range(len(videos))) + f'concat=n={len(videos)}:v=1:a=0[v]'] + chains
    parts.append(''.join(f'[a{k}]' for k in range(len(chains))) + f'amix=inputs={len(chains)}:normalize=0,volume=.6,alimiter=limit=0.9:level=0,apad[a]')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', *given, '-filter_complex', ';'.join(parts), '-map', '[v]', '-map', '[a]', '-t', str(start / 20),
                    '-c:v', 'libx264', '-crf', '23', '-preset', 'fast', '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '128k', '-movflags', '+faststart', out], check=True)
    print(f'{len(videos)} scenes, {start / 20} seconds, {len(noises)} sounds')


if __name__ == '__main__':
    main(*sys.argv[1:4])
