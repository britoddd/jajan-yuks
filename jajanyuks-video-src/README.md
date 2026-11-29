# JajanYuks explainer video — source

Code-made motion graphics for the JajanYuks (Team amdg) semifinal video.
The visuals are one HTML page with SVG and HTML; a headless Chrome films it frame by frame,
and ffmpeg turns the frames into video. The voice-over is made by Kokoro, a free open-source TTS model.

Two cuts come from the same source:

| Cut | Command | Length | Scenes |
| --- | --- | --- | --- |
| Semifinal | `./build.sh 2min` | 1:56.9 | 9 (no "Target users" scene) |
| Detailed | `./build.sh full` | 3:05.2 | 10 |

## Quick start: render with your own recorded voice (Windows)

`python make_package.py path	ofmpeg.exe` makes `dist/JajanYuks-video.zip`: source, fonts, portable Python
with Playwright and ffmpeg. Unzip it on any Windows 10/11 PC and double-click `render.bat` (it uses Microsoft Edge).
Put one recording per scene in `voice/` (names in `script.txt`, e.g. `01_title.wav`); `build.py` trims the
silence, stretches each scene to the recording, mixes the voice in and writes subtitles. See `PACKAGE_README.txt`.

## Files

| File | What it does |
| --- | --- |
| `anim.html` | All scenes. Each scene is a function `scene(t, cues)` that returns the SVG and HTML for time `t` (seconds). Nothing animates by itself, so every frame is exact. |
| `narration_full.py` | Narration text for the detailed cut. Makes one WAV per scene and `cues_full.json` (start/end time of each sentence). |
| `narration_2min.py` | Narration text for the 2-minute cut. Makes `audio/vo_s_*.wav` and `cues_2min.json`. |
| `cues_full.json` | Sentence timing of the detailed cut. **The animation is timed against this file.** |
| `cues_2min.json` | Sentence timing of the 2-minute cut. Each short scene is time-mapped onto its detailed scene sentence by sentence. |
| `render_full.py`, `render_2min.py` | Film the page with Playwright. Modes: `still`, `check`, `video`. |
| `make_srt.py` | Makes English subtitles from the 2-minute narration and timing. |
| `build.sh` | Runs everything and joins the scenes, voice and subtitles. |

## Setup

1. **Python 3.10+, ffmpeg** on your PATH.
2. Python packages:
   ```
   pip install -r requirements.txt
   playwright install chromium
   ```
   To use your own Chrome instead, set `CHROME=/path/to/chrome`.
3. **Fonts** (install system-wide, from Google Fonts): Inter, Poppins (weight 700), DejaVu Sans Mono.
   If a font is missing, Chrome uses another font and text widths change.
4. **Voice model** (about 340 MB, not included). Put both files in `models/`:
   - https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0/kokoro-v1.0.onnx
   - https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0/voices-v1.0.bin

   No model? The voice WAV files are not in this package either, so you need the model once.
   After the first build, `SKIP_VOICE=1 ./build.sh 2min` reuses `audio/`.

## Build

```
./build.sh 2min      # out/JajanYuks_semifinal_2min.mp4 + out/JajanYuks_semifinal_2min.en.srt
./build.sh full      # out/JajanYuks_explainer_full.mp4
NO_AUDIO=1 ./build.sh 2min   # out/JajanYuks_semifinal_2min_noaudio.mp4 (silent, no voice model needed)
```
Rendering takes a few minutes (about 3,500 frames for the 2-minute cut).

## Common changes

- **Change a narration sentence (2-minute cut):** edit `SCENES` in `narration_2min.py`, then `./build.sh 2min`.
  Keep the **same number of sentences per scene**: the time map pairs sentence *k* of the short cut with
  sentence *k* of the detailed cut. Check that the total stays under 120 s (the script prints `TOTAL`).
- **Change the voice or speed:** `voice="af_heart"` and `speed=` in the narration scripts.
  Other Kokoro voices: `af_bella`, `am_michael`, `bf_emma`, `bm_george`. Kokoro has no Indonesian voice.
- **Pronunciation:** the narration uses respellings: `Jahjahn Yooks` (JajanYuks), `chee-lock` (cilok),
  `bahkso` (bakso), `A, M, D, G` (amdg). `make_srt.py` changes them back for the subtitles.
- **Change on-screen text or layout:** edit the scene function in `anim.html`. Margins: `M = 120` px.
  Preview one frame: `python3 render_2min.py still 3:10` (scene 3 at 10 s → `frames/2min_3_10.png`).
  Scene numbers in the 2-minute cut: 0 title, 1 problem, 2 solution, 3 user flow, 4 voice, 5 location, 6 tech, 7 progress, 8 closing.
- **Check margins:** `python3 render_2min.py check` lists any text outside the safe area on every 3rd frame.
  (The "Es teh"/"Cilok" labels during the map zoom are clipped by the map frame and can be ignored.)
- **Re-render one scene:** `python3 render_2min.py video 3`, then run the join steps in `build.sh`.

## Notes

- Example data in the animation (prices, stock numbers, distances, extra vendor names, the JSON format) is made up for the demo.
- Do not run `narration_full.py` unless you want to change the detailed cut: it rewrites `cues_full.json`,
  which also sets the timing of the 2-minute cut.
