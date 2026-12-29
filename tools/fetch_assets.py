#!/usr/bin/env python3
"""Regenerate bundled assets for האימונים שלי v1.1+.

1. Exercise demo images from wger (https://wger.de) public API.
   Per-image Creative Commons licenses (CC-BY-SA / CC-BY / CC0) — see
   image-credits.json. Do NOT substitute free-exercise-db/wrkout images
   (unknown provenance) or scraped images.
2. Icon tiles cropped from Philip's reference sheet
   (~/workspace/user/files/1000083492_0_q9bo.png, 5x3 grid).

Mapping rule: exact or clearly-same-movement variant only. Exercises with
no correct wger image map to None and get a placeholder icon in-app.
"""
import json, os, re, sys
import requests
from PIL import Image

APP = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHEET = os.path.expanduser("~/workspace/user/files/1000083492_0_q9bo.png")

# our English name -> wger exercise id (None = placeholder)
MAPPING = {
 "Barbell Bench Press":73, "Dumbbell Bench Press":75, "Incline Dumbbell Press":537,
 "Incline Barbell Press":538, "Machine Chest Press":129, "Pec Deck Fly":926,
 "Cable Crossover":323, "Dumbbell Fly":238, "Chest Dips":194, "Push-Ups":1902,  # weighted variant: 1551 main image is a cartoon (v1.3 swap),
 "Deadlift":184, "Barbell Row":83, "Lat Pulldown":1136, "Seated Cable Row":1117,
 "One-Arm Dumbbell Row":81, "Pull-Ups":475, "Machine Row":1725,
 "Close-Grip Lat Pulldown":158, "Cable Pullover":1137, "T-Bar Row":513,
 "Overhead Press":1893, "Dumbbell Shoulder Press":567, "Dumbbell Lateral Raise":348,
 "Cable Lateral Raise":1378, "Machine Shoulder Press":543, "Front Raise":256,
 "Reverse Pec Deck":822, "Cable Face Pull":2766, "Upright Row":693,
 "Machine Lateral Raise":1654,
 "Barbell Curl":91, "Dumbbell Curl":92, "Hammer Curl":272, "Cable Curl":95,
 "EZ-Bar Curl":94, "Preacher Curl":465, "Incline Dumbbell Curl":204,
 "Machine Curl":1109, "Concentration Curl":None,
 "Cable Triceps Pushdown":1185, "Overhead Cable Extension":1519,
 "Close-Grip Bench Press":76, "Triceps Dips":197, "EZ-Bar Skull Crusher":246,
 "Dumbbell Overhead Extension":1336, "Dumbbell Kickback":None,
 "Machine Triceps Extension":None, "Diamond Push-Ups":1086,
 "Barbell Squat":1801, "Leg Press":371, "Leg Extension":369,
 "Bulgarian Split Squat":1706, "Hack Squat":375, "Dumbbell Lunges":206,
 "Front Squat":257, "Goblet Squat":203, "Dumbbell Step-Up":981,
 "Smith Machine Squat":1747,
 "Romanian Deadlift":507, "Lying Leg Curl":365, "Seated Leg Curl":366,
 "Barbell Hip Thrust":294, "Glute Bridge":265, "Good Morning":1392,
 "Hip Abduction Machine":1748, "Cable Glute Kickback":1131,
 "Dumbbell Romanian Deadlift":1652, "Cable Leg Curl":367,
 "Standing Calf Raise":622, "Seated Calf Raise":1620, "Leg Press Calf Raise":146,
 "Dumbbell Calf Raise":622, "Step Calf Raise":622,
 "Smith Machine Calf Raise":None, "Single-Leg Calf Raise":None,
 "Donkey Calf Raise":None,
 "Cable Crunch":None, "Hanging Leg Raise":979, "Crunches":167, "Plank":458,
 "Ab Wheel Rollout":1573, "Machine Crunch":None, "Russian Twist":1193,
 "Hanging Knee Raise":978, "Reverse Crunch":None, "Side Plank":None,
 # אמות ידיים (v1.8): only wrist curl has a correct wger image
 # (exercise 51 "Barbell Wrist Curl", image shows dumbbell variant).
 "Dumbbell Wrist Curl":51, "Dumbbell Reverse Wrist Curl":None,
 "Reverse Barbell Curl":None, "Farmer's Carry":None,
 "Dead Hang":None, "Plate Pinch":None,
}
# Specific image-id overrides where the is_main image is wrong/unusable:
# Ab Wheel main is a logo; lunges 4-panel is clearer; dumbbell calf flat-floor shot.
IMAGE_OVERRIDES = {"Ab Wheel Rollout":660, "Dumbbell Lunges":652,
                   "Dumbbell Calf Raise":439}
ICON_NAMES = ["dumbbell","torso","checklist","chart","kettlebell",
              "shoe","stopwatch","flame","calendar","medal",
              "shaker","heart","gear","play","trophy"]

def slug(name):
    return re.sub(r'[^a-z0-9]+','-',name.lower()).strip('-')

def fetch_all(s, url):
    out=[]
    while url:
        r=s.get(url,timeout=30); r.raise_for_status(); d=r.json()
        out+=d['results']; url=d['next']
    return out

def main():
    s=requests.Session()
    s.headers['User-Agent']='philip-workout-app/1.1 (personal app; attribution in-app)'
    info={e['id']:e for e in fetch_all(s,'https://wger.de/api/v2/exerciseinfo/?limit=100')}
    images=fetch_all(s,'https://wger.de/api/v2/exerciseimage/?limit=100')
    licenses={l['id']:l for l in fetch_all(s,'https://wger.de/api/v2/license/?limit=50')}
    by={}
    for i in images: by.setdefault(i['exercise'],[]).append(i)
    os.makedirs(os.path.join(APP,'assets/exercises'),exist_ok=True)
    credits=[]
    for en,eid in MAPPING.items():
        if not eid: continue
        cands=sorted(by[eid],key=lambda i:(not i['is_main'],i['id']))
        chosen=cands[0]
        if en in IMAGE_OVERRIDES:
            chosen=[i for i in by[eid] if i['id']==IMAGE_OVERRIDES[en]][0]
        fn=slug(en)+'.jpg'
        path=os.path.join(APP,'assets/exercises',fn)
        if not os.path.exists(path):
            r=s.get(chosen['image'],timeout=30); r.raise_for_status()
            tmp=path+'.tmp'; open(tmp,'wb').write(r.content)
            im=Image.open(tmp).convert('RGBA')
            bg=Image.new('RGBA',im.size,(255,255,255,255)); bg.alpha_composite(im)
            im=bg.convert('RGB')
            if im.width>480: im=im.resize((480,round(im.height*480/im.width)),Image.LANCZOS)
            im.save(path,quality=80,optimize=True); os.remove(tmp)
        lic=licenses.get(chosen['license'],{})
        wger_name=[t['name'] for t in info[eid]['translations'] if t['language']==2]
        credits.append({
            "exercise_en":en,"file":"exercises/"+fn,
            "wger_exercise_id":eid,"wger_exercise_name":wger_name[0] if wger_name else "",
            "wger_image_id":chosen['id'],"source_url":chosen['image'],
            "license":lic.get('short_name',''),"license_full":lic.get('full_name','').strip(),
            "license_url":chosen.get('license_object_url',''),
            "author":chosen.get('license_author',''),
            "author_url":chosen.get('license_author_url',''),
            "source":"wger (https://wger.de)"})
        print(en,'->',eid,chosen['id'],fn)
    credits.sort(key=lambda c:c['exercise_en'])
    for dest in [os.path.join(APP,'image-credits.json'),
                 os.path.join(APP,'assets/credits.json')]:
        json.dump({"source":"wger (https://wger.de)",
                   "note":"Exercise demo images, per-image Creative Commons licenses. "
                          "Resized/compressed for bundling; no other changes.",
                   "images":credits},open(dest,'w'),ensure_ascii=False,indent=1)
    print('credits:',len(credits),'of',len(MAPPING))

    # ---- icons from reference sheet (grid bounds found by projection) ----
    sheet=Image.open(SHEET).convert('RGB')
    col_runs=[(54,330),(355,614),(642,897),(924,1186),(1213,1480)]
    row_runs=[(76,330),(367,623),(663,923)]
    os.makedirs(os.path.join(APP,'assets/icons'),exist_ok=True)
    size=276
    for idx,name in enumerate(ICON_NAMES):
        cx=(col_runs[idx%5][0]+col_runs[idx%5][1])//2
        cy=(row_runs[idx//5][0]+row_runs[idx//5][1])//2
        crop=sheet.crop((cx-size//2,cy-size//2,cx+size//2,cy+size//2))
        crop.save(os.path.join(APP,'assets/icons',name+'.png'),optimize=True)
        print('icon',name,crop.size)
    # launcher icon = dumbbell
    os.makedirs(os.path.join(APP,'res/drawable-nodpi'),exist_ok=True)
    Image.open(os.path.join(APP,'assets/icons/dumbbell.png')).resize(
        (512,512),Image.LANCZOS).save(
        os.path.join(APP,'res/drawable-nodpi/ic_launcher.png'),optimize=True)

if __name__=='__main__':
    main()
