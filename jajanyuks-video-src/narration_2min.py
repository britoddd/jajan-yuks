"""Synthesize per-sentence narration with Kokoro, compute cue times per scene,
and build one WAV per scene plus cues.json for the animation."""
import json, numpy as np, soundfile as sf
import os
HERE = os.path.dirname(os.path.abspath(__file__))
from kokoro_onnx import Kokoro

FPS = 30
LEAD, GAP, TAIL = 0.5, 0.28, 0.6
JY = "Jahjahn Yooks"

SCENES = [
  ("title", [f"We are team A, M, D, G: Brian, Jonathan, and Michaela. This is {JY}: find street food selling near you, right now."]),
  ("problem", [
    "Street food vendors in Indonesia keep moving.",
    "Map apps show a registered spot, not where they sell right now.",
    "So buyers miss the food, and vendors miss the sale.",
    "The real gap is connecting both sides at the right place and time."]),
  ("solution", [
    "One Android app for two groups: vendors who need to be found, and buyers nearby.",
    "It connects them with real-time location, live stock, and remote ordering.",
    "No delivery and no online payment. Buyers pick up, and pay in person."]),
  ("loop", [
    "User flow: the seller taps Start Selling, and nearby buyers see the pin.",
    "A buyer orders remotely. It starts as pending.",
    "The seller accepts, and stock drops in one transaction, so nothing sells twice.",
    "When it is ready, the buyer is notified and walks over.",
    "They pay in person, and the order completes.",
    "Stop Selling removes the pin."]),
  ("voice", [
    "Busy sellers can update stock and status by voice, in Indonesian.",
    "Gemini turns it into proposed changes.",
    "Nothing is saved until the seller confirms."]),
  ("location", [
    "Location updates itself: a new position every twenty meters while walking.",
    "When parked, a heartbeat every four minutes.",
    "Buyers see vendors within one kilometer, or up to five, nearest first. Silent vendors are hidden, and the buyer's location stays on the phone.",
    "At most, about fifteen hundred writes a day: inside the free quota."]),
  ("tech", [
    "It is built with Kotlin, Jetpack Compose, and Firebase.",
    "Firestore syncs in seconds, behind strict security rules.",
    "Maps use MapLibre. Gemini runs through Firebase AI Logic."]),
  ("progress", [
    "Completed: the full loop works end to end, tested on Android emulators.",
    "Still to build: a real-phone field test, ID and phone verification, then ratings and hotspot requests."]),
  ("outro", [f"{JY}. Thank you."]),
]

k = Kokoro(os.path.join(HERE, "models/kokoro-v1.0.onnx"), os.path.join(HERE, "models/voices-v1.0.bin"))
cues, durs, sr = [], [], 24000
for name, sents in SCENES:
    clips = []
    for s in sents:
        a, sr = k.create(s, voice="af_heart", speed=1.06, lang="en-us")
        clips.append(a.astype(np.float32))
    t, starts, ends = LEAD, [], []
    for a in clips:
        starts.append(round(t, 3)); t += len(a) / sr; ends.append(round(t, 3)); t += GAP
    dur = round((t - GAP + TAIL) * FPS) / FPS
    buf = np.zeros(int(round(dur * sr)), np.float32)
    for st, a in zip(starts, clips):
        i = int(st * sr); buf[i:i + len(a)] += a
    sf.write(os.path.join(HERE, "audio", f"vo_s_{name}.wav"), buf, sr)
    cues.append({"name": name, "dur": dur, "starts": starts, "ends": ends})
    durs.append(dur)
    print(f"{name:9s} {dur:6.2f}s  starts={starts}")
V2 = {c["name"]: i for i, c in enumerate(json.load(open(os.path.join(HERE, "cues_full.json"))))}
for c in cues: c["v2"] = V2[c["name"]]
json.dump(cues, open(os.path.join(HERE, "cues_2min.json"), "w"), indent=1)
print("TOTAL", round(sum(durs), 2))
