# האימונים שלי — Philip's workout app (v1.9)

Native Java Android app, no external dependencies, fully offline, Hebrew RTL,
dark theme. Built with the manual pipeline in `~/workspace/android-toolchain/`
(aapt2 → javac → d8 → zipalign → apksigner, no Gradle).

## Rebuild

```bash
~/workspace/android-workout-app/build.sh
# optional custom output:
~/workspace/android-workout-app/build.sh /path/to/output.apk
```

Default output: `~/workspace/your_files/my-workouts.apk`.

## Identity / signing

- Package: `com.philip.workout` (keep forever — updates install over v1 and keep data)
- versionCode 10, versionName 1.9 — **bump versionCode for every update Philip installs**
- minSdk 26, targetSdk 35, label "האימונים שלי"
- Signed with `~/workspace/android-toolchain/keystore/debug.keystore`
  (alias `androiddebugkey`) — same key as the test app; never regenerate.
- Only permission: `VIBRATE` (rest-timer buzz). No network, no account, no ads.

## Data model (SQLite `workouts.db`, on-device only)

- `exercises` — library (92 built-in across 10 muscle groups) + custom exercises;
  `notes` = persistent per-exercise note / machine setup.
- `days` + `day_exercises` — the current program (variable day count, 3–6).
  Editing the program or applying a template touches ONLY these two tables.
- `sessions` (day name snapshot, start/finish times) + `session_sets`
  (exercise name snapshot, weight, reps, `is_warmup`) — history; never
  deleted by program/template changes.
- `bodyweight` — date + kg entries.
- `readiness` — daily coach check-in (sleep/soreness/energy 1–5, one row
  per day; added in v1.5 via DB version 1→2 migration, new table only).
- `measurements` — date + optional weight kg / arm / chest / waist / thigh
  cm (v1.6, DB version 2→3 migration, new tables only).
- `progress_photos` — date + pose (חזית/צד/גב) + file name; the image files
  live in app-internal storage (`files/progress_photos/`), on-device only.
- JSON backup export/import (home screen, file picker) covers all tables
  EXCEPT progress photos (too large/private; stated in the backup UI);
  measurements ARE included, and old backups without them still import.
  Import replaces everything after a confirmation dialog; existing photos
  on the phone are not touched by an import.

## What's in v1

- Home: current program days (start workout / edit program), templates,
  library, progress, history, plate calculator, backup export/import.
- Templates ("תוכניות מוכנות"), preview → apply with confirmation, history
  preserved: Upper/Lower 4d (default, Sat/Sun/Tue/Wed), Push/Pull/Legs 3d,
  PPL×2 6d, Full Body 3d, Bro Split 5d, Arnold 3d, Arnold×2 6d, PHUL 4d,
  Upper/Lower+PPL hybrid 5d, 5×5 strength 3d. (PHAT not included.)
- Exercise library: muscle filter + search, Hebrew+English names, equipment,
  one Hebrew technique cue per built-in exercise (`Cues.java`), add custom exercise.
- Program builder per day: add from library, remove, reorder ↑/↓,
  sets × rep range + rest seconds.
- Session: targets, last time's sets, per-set weight/reps prefilled, done
  checkbox starts rest timer (+30s / skip / vibrate at end), warm-up sets
  (saved, excluded from PR/overload/volume/top-weight), in-session exercise
  swap (session only), per-exercise notes editable in-session, plate
  calculator (bar default 20 kg, plates 25/20/15/10/5/2.5/1.25 per side),
  back-press guard, duration recorded.
- Progressive overload suggestion (never auto-applied): all sets at top of
  rep range → +2.5 kg upper / +5 kg lower; missed reps → repeat weight.
- Progress: weekly working sets per muscle vs 10–20 target band, bodyweight
  log + chart, per-exercise top-weight chart (PR sessions green), history
  with 🏆 PR badges (top weight or Epley estimated 1RM, labelled estimate).
- History: past sessions with duration and per-exercise sets; delete option.

## v1.1 additions (Philip's request, 2026-12-28)

- **Exercise demo images**: 76 of 86 built-in exercises have a bundled
  execution image from wger (wger.de) public API, per-image CC-BY-SA
  (53× CC-BY-SA 4, 23× CC-BY-SA 3; author listed where the API provides
  one, 62/76). Resized to ≤480px wide JPEG q80, fully offline in
  `assets/exercises/`. Shown as thumbnails in library, program builder,
  session, progress and template preview; large + tap-to-enlarge in the
  exercise detail screen. Credits screen in-app (gear → קרדיטים לתמונות)
  + machine-readable `image-credits.json` (also `assets/credits.json`).
  Mapping is exact or clearly-same-movement variant only; the 10 without a
  correct wger image get a muscle-group placeholder icon: Concentration
  Curl, Dumbbell Kickback, Machine Triceps Extension, Smith Machine Calf
  Raise, Single-Leg Calf Raise, Donkey Calf Raise, Cable Crunch, Machine
  Crunch, Reverse Crunch, Side Plank. Custom exercises also get the
  placeholder. Regenerate with `tools/fetch_assets.py` (mapping lives
  there). Do NOT use free-exercise-db/wrkout images (unknown provenance).
- **Icon buttons**: main actions/navigation are large icon tiles cropped
  from Philip's reference sheet (`assets/icons/`, 15 icons, black +
  neon-green; app theme matched: black bg, neon-green accent, dumbbell
  launcher icon). Mapping: start workout=play, edit program / templates=
  checklist, library=torso, progress=chart, history=calendar, plate
  calculator=kettlebell, settings/backup/credits=gear, add exercise /
  add custom=dumbbell, warm-up set=flame, swap exercise=shoe, rest
  timer=stopwatch, finish workout=trophy, bodyweight=heart. Every icon
  button has a Hebrew contentDescription + tooltipText (long-press).
  Dialog confirmations, form labels, filter chips and destructive actions
  (הסר/מחק) stay as text.
- No new permissions (still only VIBRATE), no runtime network, no DB
  schema change — v1 data survives the update.

## v1.2 layout fixes (Philip's screenshots, 2026-12-28)

Philip installed v1.1 and reported: exercise images sat too close /
overlapped the Hebrew text in the picker, and scrolling to the bottom
of the home screen left the last icon row cut off. Root causes found
in code and fixed across all screens:

- **Text under thumbnails**: `Ui.row()` had wrap-content width, so
  weighted text columns measured at intrinsic width and in RTL ran
  under the thumbnail. Rows are now MATCH_PARENT wide (weights get
  the remaining space); the one exception is the filter-chips row
  inside its HorizontalScrollView. Thumbnail gap is now a 12dp
  `marginEnd` (v1.1 used a physical right margin, which in RTL padded
  the card edge, not the text side). Thumbnails 72–84dp square,
  rounded-corner clipped, white frame; titles/subtitles/cues capped
  at 2 lines with ellipsis.
- **Cut off at top/bottom**: targetSdk 35 on Android 15+ draws
  edge-to-edge behind the status/navigation bars. Scroll screens now
  pad for system-bar insets (SDK 35+ only; older versions already
  inset the window), the session screen pads its pinned timer bar the
  same way, and every scroll content gets +96dp bottom padding so the
  last row scrolls fully clear of the navigation bar.
- **Oversized icons / dead space**: main grid icons 84→76dp, day-card
  play/edit 84→64dp (equal halves), session finish/plates 88/72→64dp
  side by side, template apply 88→64dp, add-custom/add-exercise tiles
  are compact wrap-content instead of full-width empty cards,
  in-card icon buttons 52→48dp, tile padding 8→6dp, card padding
  14→12dp. Filter chips get fading edge + end padding so the last
  chip scrolls fully into view. Chart labels sized in dp.
- No feature/data/image/icon-mapping changes; no new permissions;
  installs over v1.1 keeping all data. Runtime still compile-verified
  only (no emulator) — Philip's phone is the live test.

## v1.3 polish (Philip's screen recording, 2026-12-29)

Philip recorded himself using v1.2 (Arnold 3-day activated, day edited).
v1.2 layout fixes held; these observed issues were fixed:

- **Bidi sets×reps**: "3×6–8" rendered backwards ("8-6×3"). All
  sets/reps now go through `Ui.setsReps()` -> "3 סטים × 6–8 חזרות"
  with bidi isolates (LRI…PDI) around numeric runs; logged sets use
  `Ui.weightReps()` ("60×8" isolated). Applied in template preview,
  day edit, session target + last-time line, history detail,
  exercise progress, picker toast, plate calculator, template names
  (×2, 5×5), weekly-volume target.
- **Black card-in-card**: text columns beside thumbnails used
  `Ui.root()` (black page background). New transparent `Ui.column()`
  used in library, day edit, session header, progress. Day-edit meta
  shortened to "… · מנוחה 90 שנ׳ · חזה" (no orphan wrap); edit
  sets/reps/rest is now the gear icon (tooltip "עריכת סטים וחזרות");
  in-card icon buttons 48->40dp icon (52dp tile); button row tighter.
- **Home day cards**: one tight row — text column + play 56dp +
  edit 48dp (was title/subtitle over two half-width 64dp tiles).
  **Next-workout indicator**: day after the most recently completed
  session's day (matched by day-name snapshot; no history/no match
  -> first day) gets a green border + "הבא בתור" chip. Read-only,
  no schema change.
- **Template preview rows**: name (bold) + sets×reps (accent) in a
  weighted column right beside the thumbnail, using the row width.
- **Templates list**: icon + weighted column (title, green
  days-per-week line, description below) — icon cannot overlap text.
- **Picker chips**: fading edge 32->56dp, scroll padding 4->16dp,
  chips row end padding 8->24dp; partial chip reads as scrollable.
- **Push-Ups image**: wger 1551 main image was a colorful cartoon.
  Swapped to Weighted push-ups (wger exercise 1902, image 651,
  CC-BY-SA 4, author nishant0712) — anatomical two-panel, same
  movement with a plate. Credits updated in both JSON copies and
  `tools/fetch_assets.py` mapping. Still 76/86 with real images.
- No feature/data-model/permission changes; installs over v1.2
  keeping all data. Compile-verified only (no emulator).

## v1.4 animated demos + ABC templates (Philip's request, 2026-12-29)

- **Animated exercise demos**: 57 of 86 built-in exercises now have a
  looping animation converted from wger exercise VIDEOS (per-item
  CC-BY-SA 4, author credited in-app; only 93 wger exercises have
  videos at all, 38 exact-id matches + 19 same-movement variants).
  Each loop: 2.2s segment from 30% into the video, boomerang
  (forward+reverse, seamless), 288px wide, 8 fps, animated WebP q45,
  bundled in `assets/anim/` (~9.9 MB; APK 14 MB). Playback via
  AnimatedImageDrawable (API 28+; API 26–27 fall back to the static
  image), stopped on detach. Animates in the exercise detail screen,
  the tap-to-enlarge dialog, and workout-session thumbnails; long
  lists (library/builder/preview/progress) keep static thumbnails
  for scroll performance, tap opens the animated dialog. The other
  29 exercises keep their static wger image (19) or placeholder
  icon (10 minus Dumbbell Kickback, which gained an animation but
  still has no static image — its list thumbnail is the WebP first
  frame). No ExerciseDB/GymVisual/free-exercise-db media (licensing).
  Regenerate with `tools/fetch_animations.py` (needs ffmpeg
  libwebp_anim; video cache in $WGER_VIDEO_CACHE). Credits:
  `animations` array in `image-credits.json` / `assets/credits.json`,
  shown in-app under the image credits.
- **ABC templates** (list only, never auto-applied; Philip's Arnold
  program untouched): "ABC — חזה/גב/רגליים" 3 days (A chest+biceps
  4+3, B back+triceps 5+3, C legs+shoulders 4+3+calves) — the split
  a gym trainer once gave him — and "ABC + גוף מלא" 4 days, same
  ABC plus day D full-body light/moderate (goblet squat, bench,
  seated row, RDL, lateral raise, curl, calf raise, knee raise;
  2–3 sets × 8–15). Templates list is now 12.
- Also fixed a pre-existing syntax error in `tools/fetch_assets.py`
  (missing comma) so it imports again.
- No schema/data/permission changes; installs over v1.3 keeping
  data. Compile-verified only (no emulator).

## v1.5 smart coach (Philip's request, 2026-12-29)

- **מאמן חכם**: offline rules-based coach over the logged data — NOT a
  cloud AI chat; no network, no API keys, no new permissions.
  Suggestions only, never auto-changes program/weights.
- Entry: medal tile in the home grid + compact coach card on home with
  today's headline recommendation (tap opens `CoachActivity`).
  Settings gear moved to the home header to keep the 2×3 grid.
- Daily readiness check-in (sleep / muscle recovery / energy, 1–5,
  large buttons, auto-saved per day in the new `readiness` table).
  Low score -> suggest ~30% fewer sets or ~10% less weight, no
  failure; normal -> train as planned; high -> push top set / PR
  attempt. Always with a one-sentence Hebrew explanation; severe
  soreness gets generic rest/see-a-professional wording, no diagnosis.
- Next-workout guidance: per-exercise suggested weight for the
  "הבא בתור" day from last session + progressive-overload rules,
  adjusted -10% on a low-readiness day.
- Plateau detection (no top-weight/est-1RM gain across last 3 logged
  sessions -> one concrete fix: add a set / change rep range / swap
  variation / exercise deload) + PR-based positive reinforcement.
- Weekly volume balance vs the 10–20 sets/muscle band: neglected
  muscles called out with a specific fix, >20 sets flagged as overload.
- Deload suggestion after ~6+ consistent weeks or performance drops
  in 3+ exercises in the last week (half sets, ~60% weight).
- Weekly summary: workouts, working sets, PRs, bodyweight trend,
  one focus for next week.
- Empty state is honest: with <3 logged sessions the coach says there
  isn't enough data yet instead of inventing insights.
- Migration: DB version 1->2 adds ONLY the `readiness` table
  (CREATE TABLE IF NOT EXISTS, also guarded in onOpen); program,
  history, notes and bodyweight untouched. JSON backup now includes
  the readiness table. Installs over v1.4 keeping all data.
  Compile-verified only (no emulator).

## v1.6 progress photos + measurements + coach emphasis (Philip's request, 2026-12-29)

Philip asked for a section where he photographs himself and the app says
whether he grew, which muscle to emphasize and how. Honest boundary,
stated in-app: the offline app cannot reliably judge growth from a photo
(lighting/pose/pump confound everything), so it never claims to "see"
growth. Photos are for his own eyes in a compare view; the emphasis call
comes from measurement changes + logged weekly volume. In-app text
suggests sending a photo to Ziggy in chat for a visual opinion.

- **Entry**: home grid third row — trophy tile (tooltip "תמונות התקדמות"),
  heart tile ("מדידות גוף", same screen), gear tile (settings; header gear
  kept). Coach screen also has the emphasis card + a button into the screen.
- **Progress photos** (`BodyProgressActivity`): pose chips חזית/צד/גב, then
  camera intent or gallery picker (`ACTION_OPEN_DOCUMENT`). No CAMERA or
  storage permission: full-size capture goes through `PhotoFileProvider`,
  a dependency-free FileProvider substitute (manual build has no AndroidX)
  that serves ONLY the temporary capture file in app-internal storage,
  not exported, per-intent grant only; any other path is refused.
  Thumbnail-only camera results are handled as a fallback. Photos are
  EXIF-rotated, downscaled to ≤1280px, JPEG q82, stored in
  `files/progress_photos/`, tagged by date + pose. In-app guidance: same
  lighting/pose/distance, morning before training, every 2–4 weeks.
- **Compare**: tap two photos of the same pose (mismatched poses are
  refused with an explanation) → side-by-side (לפני/אחרי with dates and
  days between) plus an overlay with an opacity slider. Delete per photo
  with confirmation (file + row).
- **Measurements**: large optional inputs (weight kg, arm/chest/waist/
  thigh cm, sanity ranges), history list with delete, per-measurement
  trend via the existing `ChartView` + first→last delta. A weight entry
  also writes to the existing `bodyweight` log so its chart stays in sync.
- **Coach emphasis** (`Coach.emphasisInsights`, shown in the photos screen
  and the coach screen): measurement deltas over ~4–8 weeks (baseline
  21–84 days back, preferring ~6 weeks) combined with average weekly
  volume per muscle over the last 4 weeks. Rules: waist growing faster
  than arm/chest → check surplus size (general wording, no diet
  prescription); arm flat while chest/weight grows → add arm sets (or
  variation if volume is already fine); thigh flat + low leg volume →
  leg emphasis; shoulders <8 sets/week avg → lateral-raise emphasis
  (no tape measure for delts, volume is the signal); muscle measures up
  with waist controlled → positive reinforcement. Every suggestion shows
  the data behind it, bidi-isolated numbers. Insufficient data (<3 weeks
  between measurements) is stated honestly with what to record; only a
  clearly-low-volume call is added then.
- **Privacy/backup**: photos on-device only, no network, still only the
  VIBRATE permission. JSON backup does NOT embed photos (stated in the
  settings dialog, import dialog and the screen's privacy card; uninstall
  deletes them). Measurements DO export/import (backup version 2;
  decimal cm values preserved; old backups without measurements import
  fine and clear current measurements, consistent with replace semantics).
- **ATHLEAN-X-inspired principles** (Philip's addition, same day): general,
  publicly discussed principles in original Hebrew wording, labelled
  in-app "בהשראת עקרונות ציבוריים של Jeff Cavaliere (ATHLEAN-X) — לא
  תוכנית רשמית" — no proprietary program/text/video content copied.
  New template (13th, list only, never auto-applied) "אתלטי —
  Push/Pull/Legs + גוף מלא": Upper Push / Legs / Upper Pull / Full Body,
  rest or conditioning between, shoulders on push day, face pulls
  3 sets closing BOTH push and pull days. Cable Face Pull already
  existed in the library (shoulders/cable, with demo image) — not
  duplicated; its cue updated to "מרפקים גבוהים, סיבוב חיצוני בסוף,
  שכמות למטה". Coach screen gains an "עקרונות המאמן" section: train
  hard or long not both (effective reps near failure, heavy compounds
  stop short), joint-friendly selection / swap painful movements,
  push-pull posture balance + rear delts/rotator cuff, conditioning
  after lifting or separate days, abs bottom-up → combined → top-down
  with quality contractions, ~9–16 quality sets/muscle/week guideline
  (reconciled with the app's 10–20 outer band; volume logic unchanged),
  warm-up/mobility before + static stretching after. Coach logic:
  `Coach.postureAndAbsInsights` — last-14-days pushing volume ≥1.5×
  pulling (and ≥8 sets more) suggests face pulls/rows; zero abs sets
  for 2+ weeks (or since logging began, stated honestly) suggests the
  bottom-up-first abs finisher.
- **Migration**: DB version 2→3 adds ONLY `measurements` +
  `progress_photos` (CREATE TABLE IF NOT EXISTS, also guarded in onOpen);
  program, history, notes, bodyweight and readiness untouched. Installs
  over v1.5 keeping all data. Compile-verified only (no emulator) —
  camera capture via the custom provider is the main thing to confirm
  on Philip's phone; gallery picker is the fallback path.

## v1.7 interactive muscle map (Philip's concept, 2026-12-29)

Philip generated a concept image (front/back anatomical figures, green
highlighted muscles, English buttons baked into the sides, FRONT/BACK
toggle) and specced an interactive muscle map: each muscle group a
clickable hotspot over the figure, tapping opens that muscle's
exercises, FRONT/BACK toggle per side.

- **Assets**: the whole concept is NOT used as-is (baked English buttons
  would duplicate the native Hebrew UI). Front figure cropped
  x320–730/y0–945 and back figure x790–1200/y0–945 from his
  1536×1024 concept (`~/workspace/user/files/1000083702_0_93my.png`),
  saved as `assets/musclemap/front.jpg` + `back.jpg` (410×945 px,
  ~71 KB each, JPEG q85). His own generated image, personal app.
  The green highlights baked into the concept (chest/shoulders/quads
  front, back/shoulders rear) remain as the design base.
- **Screen** (`MuscleMapActivity`, home torso tile — library moved to
  the dumbbell tile, settings is header-gear only, all entries still
  reachable): חזית/גב toggle with neon outline on the active side,
  figure centered at exact asset aspect (FIT_XY, no distortion),
  native Hebrew muscle buttons in a 104dp column beside the figure
  on screens ≥340dp wide (figure width = screen − 32 padding − 104
  buttons − 8 gap, capped 240dp; e.g. 360dp phone → 216×498dp
  figure), buttons below the figure in 2-column rows on narrower
  screens. Safe insets + bottom scroll padding via `Ui.scroll`.
- **Hotspots**: transparent clickable rectangles over the figure,
  relative coordinates (x0,y0,x1,y1 of figure w/h; paired muscles one
  rect per side), neon flash (translucent green fill + border, 300ms)
  on tap before opening the library. Front: כתפיים (.02,.155,.25,.265)
  + (.75,.155,.98,.265); חזה (.23,.165,.77,.285); יד קדמית
  (.04,.265,.23,.40) + (.77,.265,.96,.40); בטן (.30,.285,.70,.435);
  ארבע ראשי (.17,.555,.47,.765) + (.53,.555,.83,.765). Back: כתפיים
  (.04,.165,.26,.275) + (.74,.165,.96,.275); גב (.23,.125,.77,.405);
  יד אחורית (.03,.275,.23,.43) + (.77,.275,.97,.43); ירך אחורית
  וישבן (.19,.43,.81,.585) + (.19,.585,.47,.725) + (.53,.585,.81,.725);
  שוקיים (.17,.71,.47,.885) + (.53,.71,.83,.885). Side buttons
  guarantee usability even if a hotspot is slightly off; coordinates
  estimated from the cropped figures, not device-tested.
- **Tap target**: opens `LibraryActivity` with a validated
  `muscleFilter` extra (preset chip selected, title "תרגילי X",
  chips/search/detail work as before). Selected muscle keeps a
  neon-green outline/glow on its button (refreshed on resume);
  selection survives the חזית/גב toggle only if visible on both sides
  (כתפיים). Forearms from the concept are omitted — not a library
  group.
- No schema/data/permission changes (still only VIBRATE); installs
  over v1.6 keeping all data. Compile-verified only (no emulator) —
  hotspot alignment on Philip's phone is the live test.

## v1.8 Hebrew muscle-map labels + forearms + Heebo font (Philip's request, 2026-12-29)

Philip sent a corrected Hebrew version of his muscle-map concept
(`~/workspace/user/files/1000083703_1_ey12.png`) and asked for the map
in Hebrew; he also asked which Hebrew font the app uses (it was the
Android system default, Roboto + Noto Sans Hebrew fallback).

- **Muscle map labels** exactly per his Hebrew concept (typos in his
  image corrected: ארבע ראשי, שרירי השוקיים): toggle קדמי / אחורי;
  front buttons חזה, כתפיים, יד קדמית (דו-ראשי),
  יד אחורית (תלת-ראשי), אמות ידיים, בטן; back buttons גב, ישבן,
  ירכיים (ארבע ראשי), שרירי הירך האחוריים, שרירי השוקיים.
  Stored group names stay short (DB/history untouched);
  `Db.displayName()` provides the fuller Hebrew names for library
  titles/section headers, and the map passes its exact label as the
  library title. Front quads and rear shoulders/triceps have no
  button in his concept but stay tappable on the figure.
- **New forearms group אמות ידיים** (6 exercises, Hebrew+English
  names, equipment, Hebrew cue each): Dumbbell Wrist Curl,
  Dumbbell Reverse Wrist Curl, Reverse Barbell Curl, Farmer's Carry,
  Dead Hang, Plate Pinch. Hammer Curl already existed under
  יד קדמית — not duplicated. Library is now 92 built-in exercises
  across 10 groups. Migration: DB version 3→4 +
  `Db.ensureBuiltinForearms()` insert-if-missing by English name
  (also guarded in onOpen and after JSON import, so restoring an
  older backup re-adds them); fresh installs seed them directly.
  Nothing else touched — program/history/notes/bodyweight preserved.
  Coach volume logic never flags forearms as "neglected" (heavy
  indirect grip work); overload check still applies.
- **Forearm images**: checked wger — only wrist curl has a correct
  licensed image (exercise 51 "Barbell Wrist Curl", image 567,
  CC-BY-SA 4; the image itself shows the dumbbell variant, so the
  exercise is named Dumbbell Wrist Curl to match). Bundled as
  `assets/exercises/dumbbell-wrist-curl.jpg` (360px), credits updated
  in both JSON copies + `tools/fetch_assets.py` mapping (77 images
  total). The other five forearm exercises get the dumbbell
  placeholder icon — no wrong-movement images.
- **ישבן vs שרירי הירך האחוריים sub-filters** inside the combined
  "ירך אחורית וישבן" group, classified by English name in `Db`
  (glutes: hip thrust, glute bridge, hip abduction, cable kickback;
  hamstrings: RDL ×2, leg curl ×3, good morning — all 10 built-ins
  classified). Unclassified/custom exercises in the group appear in
  both sub-views so nothing is hidden. Separate hotspots: glutes =
  buttocks rect (.19,.43,.81,.585), hamstrings = back-of-thigh rects
  (.19/.53,.585,.47/.81,.725). Forearm hotspots added on both figures
  (front lower arms y .40–.53, back y .43–.56). Library validates
  the sub-filter extra like the preset filter; tapping a filter chip
  clears it.
- **Heebo font**: bundled `assets/fonts/Heebo-Regular.ttf` (58,128 B)
  + `Heebo-Bold.ttf` (58,760 B) + `OFL.txt` — Heebo by Oded Ezer,
  SIL Open Font License 1.1, Hebrew+Latin, from the google/fonts
  GitHub repo (variable font instantiated to static 400/700 weights;
  bold name/weight metadata fixed). Loaded once via
  `Typeface.createFromAsset` in `Ui.font()`/`Ui.fontBold()` and
  applied through all Ui helpers (text, buttons, inputs, titles,
  chips) plus every former `Typeface.DEFAULT_BOLD` call site and the
  chart labels — so all screens render in Heebo. Load failure falls
  back to the system default; missing glyphs (emoji, █, ✓) fall back
  per-glyph to system fonts. AlertDialog chrome/Toast/Spinner
  dropdowns still use the system font. Font credit added to the
  credits screen. APK size impact ≈ +133 KB (fonts + wrist image).
- No new permissions (still only VIBRATE), offline; installs over
  v1.7 keeping all data. Compile-verified only (no emulator) —
  hotspot alignment and Heebo rendering on Philip's phone are the
  live test.

## v1.9 animated thumbnails everywhere (Philip's recording, 2026-12-29)

Philip's screen recording showed template preview thumbnails static;
the multi-frame movement loops only played in session/detail. He
asked for the animations in the lists too.

- **All exercise thumbnails animate in place** wherever
  `Assets.exerciseThumb` is used: template preview, exercise library
  (including muscle-map filtered view and the add-exercise picker),
  program builder / day edit, progress list, and the workout session
  (as before). Exercise detail + tap-to-enlarge dialog unchanged.
  Exercises without a bundled loop (35 of 92, incl. all abs and the
  forearm group — no wger video) keep their static image/placeholder.
- **Performance approach** (the reason lists were static in v1.4):
  lists are ScrollView+LinearLayout with no recycling, so a central
  thumb manager in `Assets` animates ONLY thumbnails actually on
  screen. Static frame shows instantly; the AnimatedImageDrawable is
  decoded lazily on first visibility, scaled to thumbnail display
  size via ImageDecoder target size (not native 288px), started after
  scrolling settles (120ms debounce), stopped immediately when it
  scrolls off, on detach, or when the window loses focus (dialog /
  another activity). At most 10 loops run concurrently (topmost rows
  first; a screenful is ~6–9 rows) and at most 16 decoded loops are
  cached — beyond that, off-screen loops are released back to their
  static frame. API 26–27 keep static thumbnails as before.
- Tap on a thumbnail still opens the animated enlarged dialog.
- No schema/data/permission changes (still only VIBRATE), offline;
  installs over v1.8 keeping all data. Compile-verified only (no
  emulator) — scroll smoothness with animations on Philip's phone is
  the live test.

## Deferred (explicitly not built)

Background rest-timer notifications, supersets/drop sets, automatic
deload scheduling, calendar streaks/gamification, cloud sync/accounts,
PHAT template.

## Source layout

`src/com/philip/workout/`: MainActivity, TemplatesActivity,
TemplatePreviewActivity, LibraryActivity, DayEditActivity, SessionActivity,
ProgressActivity, ExerciseProgressActivity, HistoryActivity, CreditsActivity,
Db, Coach, CoachActivity, BodyProgressActivity, MuscleMapActivity,
PhotoFileProvider,
Templates, Cues, PlateCalculator, JsonBackup,
ChartView, Ui, Assets.
Programmatic UI (no XML layouts); `res/` holds label + launcher icon;
`assets/` holds exercise images, icons and credits.json (build.sh passes
`-A assets` to aapt2).
