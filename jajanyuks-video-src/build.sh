#!/usr/bin/env bash
# Build the JajanYuks explainer video.
#   ./build.sh 2min    -> out/JajanYuks_semifinal_2min.mp4 + .srt  (semifinal cut, 1:56.9)
#   ./build.sh full    -> out/JajanYuks_explainer_full.mp4          (detailed cut, 3:05)
# Optional: SKIP_VOICE=1 reuses the WAV files already in audio/ (no voice model needed).
set -euo pipefail
cd "$(dirname "$0")"
CUT="${1:-2min}"
mkdir -p audio scenes frames out

if [[ "$CUT" == "2min" ]]; then
  # NO_AUDIO=1: silent video only, timed by the existing cues_2min.json (no voice model needed).
  [[ "${SKIP_VOICE:-0}" == "1" || "${NO_AUDIO:-0}" == "1" ]] || python3 narration_2min.py     # audio/vo_s_*.wav + cues_2min.json
  python3 render_2min.py video                                      # scenes/2min_*.mp4
  python3 - <<'EOF'
import json
c = json.load(open("cues_2min.json"))
open("scenes/list_2min.txt", "w").write("".join(f"file '2min_{i}.mp4'\n" for i in range(len(c))))
open("audio/list_2min.txt", "w").write("".join(f"file 'vo_s_{x['name']}.wav'\n" for x in c))
EOF
  ffmpeg -y -loglevel error -f concat -safe 0 -i scenes/list_2min.txt -c copy out/video_only_2min.mp4
  if [[ "${NO_AUDIO:-0}" == "1" ]]; then
    ffmpeg -y -loglevel error -i out/video_only_2min.mp4 -c copy -movflags +faststart out/JajanYuks_semifinal_2min_noaudio.mp4
    echo "Done: out/JajanYuks_semifinal_2min_noaudio.mp4 (no sound)"; exit 0
  fi
  ffmpeg -y -loglevel error -f concat -safe 0 -i audio/list_2min.txt -af "loudnorm=I=-16:TP=-1.5:LRA=11" -ar 48000 out/voice_2min.wav
  ffmpeg -y -loglevel error -i out/video_only_2min.mp4 -i out/voice_2min.wav -map 0:v -map 1:a -c:v copy -c:a aac -b:a 192k -shortest -movflags +faststart out/JajanYuks_semifinal_2min.mp4
  python3 make_srt.py
  echo "Done: out/JajanYuks_semifinal_2min.mp4 and out/JajanYuks_semifinal_2min.en.srt"

elif [[ "$CUT" == "full" ]]; then
  # WARNING: narration_full.py rewrites cues_full.json, which is also the timing base of the 2min cut.
  [[ "${SKIP_VOICE:-0}" == "1" ]] || python3 narration_full.py     # audio/vo_*.wav + cues_full.json
  python3 render_full.py video                                      # scenes/full_*.mp4
  python3 - <<'EOF'
import json
c = json.load(open("cues_full.json"))
open("scenes/list_full.txt", "w").write("".join(f"file 'full_{i}.mp4'\n" for i in range(len(c))))
open("audio/list_full.txt", "w").write("".join(f"file 'vo_{x['name']}.wav'\n" for x in c))
EOF
  ffmpeg -y -loglevel error -f concat -safe 0 -i scenes/list_full.txt -c copy out/video_only_full.mp4
  ffmpeg -y -loglevel error -f concat -safe 0 -i audio/list_full.txt -af "loudnorm=I=-16:TP=-1.5:LRA=11" -ar 48000 out/voice_full.wav
  ffmpeg -y -loglevel error -i out/video_only_full.mp4 -i out/voice_full.wav -map 0:v -map 1:a -c:v copy -c:a aac -b:a 192k -shortest -movflags +faststart out/JajanYuks_explainer_full.mp4
  echo "Done: out/JajanYuks_explainer_full.mp4"
else
  echo "usage: ./build.sh [2min|full]"; exit 1
fi
