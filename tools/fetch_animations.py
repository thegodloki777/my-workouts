#!/usr/bin/env python3
"""Regenerate animated exercise loops for האימונים שלי v1.4+.

Source: wger (https://wger.de) exercise VIDEOS, per-item Creative
Commons licenses (all CC-BY-SA 4 at time of writing) — see the
"animations" array in image-credits.json. Do NOT substitute
ExerciseDB/GymVisual GIFs or free-exercise-db media (unlicensed /
unknown provenance).

Each loop: a 2.2s segment starting at 30% of the video (mid-set,
past setup, before most camera-angle changes), boomerang
(forward+reverse) so it loops seamlessly, 288px wide, 8 fps,
animated WebP quality 45. Played with AnimatedImageDrawable (API 28+);
older APIs fall back to the static demo image.

Mapping: exact wger exercise id from fetch_assets.MAPPING where a
video exists, else a same-movement variant id (VARIANT below).
Never a different movement. Exercises with no correct video keep
their static image / placeholder.

Video downloads are cached in $WGER_VIDEO_CACHE (default
/tmp/wger-videos) as <video_id>.mp4; requires ffmpeg with libwebp_anim.
"""
import json, os, re, subprocess, sys
import requests

APP = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.environ.get("WGER_VIDEO_CACHE", "/tmp/wger-videos")

# our English name -> variant wger exercise id WITH video (same movement)
VARIANT = {
    "Machine Chest Press": 1694, "Pec Deck Fly": 1922,
    "Cable Crossover": 1270, "Lat Pulldown": 355,
    "Cable Pullover": 1726, "Overhead Press": 687,
    "Cable Lateral Raise": 348, "Reverse Pec Deck": 1775,
    "Cable Face Pull": 222, "Machine Lateral Raise": 1744,
    "EZ-Bar Curl": 91, "Cable Triceps Pushdown": 1900,
    "Overhead Cable Extension": 1513, "Triceps Dips": 194,
    "Dumbbell Overhead Extension": 211, "Dumbbell Kickback": 655,
    "Barbell Squat": 615, "Dumbbell Romanian Deadlift": 507,
    "Seated Calf Raise": 590,
}

def slug(name):
    return re.sub(r'[^a-z0-9]+', '-', name.lower()).strip('-')

def fetch_all(s, url):
    out = []
    while url:
        r = s.get(url, timeout=60); r.raise_for_status(); d = r.json()
        out += d['results']; url = d['next']
    return out

def main():
    sys.path.insert(0, os.path.join(APP, 'tools'))
    from fetch_assets import MAPPING
    s = requests.Session()
    s.headers['User-Agent'] = 'philip-workout-app/1.4 (personal app; attribution in-app)'
    info = {e['id']: e for e in fetch_all(s, 'https://wger.de/api/v2/exerciseinfo/?limit=100')}
    videos = fetch_all(s, 'https://wger.de/api/v2/video/?limit=100')
    licenses = {l['id']: l for l in fetch_all(s, 'https://wger.de/api/v2/license/?limit=50')}
    by = {}
    for v in videos:
        by.setdefault(v['exercise'], []).append(v)
    os.makedirs(CACHE, exist_ok=True)
    os.makedirs(os.path.join(APP, 'assets/anim'), exist_ok=True)
    credits, covered = [], []
    for en, eid in MAPPING.items():
        use = eid if (eid and eid in by) else VARIANT.get(en)
        if not use or use not in by:
            continue
        v = sorted(by[use], key=lambda x: (not x['is_main'],
                                           float(x['duration'])))[0]
        src = os.path.join(CACHE, str(v['id']) + '.mp4')
        if not os.path.exists(src):
            r = s.get(v['video'], timeout=180); r.raise_for_status()
            open(src, 'wb').write(r.content)
        dur = float(v['duration'])
        start = max(0.0, min(dur * 0.30, dur - 3.2))
        fn = slug(en) + '.webp'
        out = os.path.join(APP, 'assets/anim', fn)
        subprocess.run([
            'ffmpeg', '-v', 'error', '-y', '-ss', str(round(start, 2)),
            '-t', '2.2', '-i', src,
            '-filter_complex',
            '[0:v]fps=8,scale=288:-2,split[a][b];[b]reverse[r];'
            '[a][r]concat=n=2:v=1',
            '-c:v', 'libwebp_anim', '-quality', '45', '-loop', '0', out],
            check=True)
        lic = licenses.get(v['license'], {})
        wger_name = [t['name'] for t in info[use]['translations']
                     if t['language'] == 2]
        credits.append({
            "exercise_en": en, "file": "anim/" + fn,
            "wger_exercise_id": use,
            "wger_exercise_name": wger_name[0] if wger_name else "",
            "wger_video_id": v['id'], "source_url": v['video'],
            "license": lic.get('short_name', ''),
            "license_full": lic.get('full_name', '').strip(),
            "license_url": v.get('license_object_url', ''),
            "author": v.get('license_author', ''),
            "author_url": v.get('license_author_url', ''),
            "source": "wger (https://wger.de)"})
        covered.append(en)
        print(en, '->', use, v['id'], fn, os.path.getsize(out))
    credits.sort(key=lambda c: c['exercise_en'])
    for dest in [os.path.join(APP, 'image-credits.json'),
                 os.path.join(APP, 'assets/credits.json')]:
        data = json.load(open(dest))
        data['animations'] = credits
        data['note'] = ("Exercise demo images and animated loops from wger "
                        "videos, per-item Creative Commons licenses. "
                        "Images resized/compressed; animations are short "
                        "boomerang loops cut from the source videos.")
        json.dump(data, open(dest, 'w'), ensure_ascii=False, indent=1)
    print('animations:', len(covered), 'of', len(MAPPING))

if __name__ == '__main__':
    main()
