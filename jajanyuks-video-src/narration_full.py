"""Synthesize per-sentence narration with Kokoro, compute cue times per scene,
and build one WAV per scene plus cues.json for the animation."""
import json, numpy as np, soundfile as sf
import os
HERE = os.path.dirname(os.path.abspath(__file__))
from kokoro_onnx import Kokoro

FPS = 30
LEAD, GAP, TAIL = 0.8, 0.45, 1.1
JY = "Jahjahn Yooks"

SCENES = [
  ("title", [f"This is {JY}: an app that helps you find street food vendors who are selling near you, right now."]),
  ("problem", [
    "Street food vendors are part of daily life in Indonesia. But many of them keep moving.",
    "Map apps show a registered spot, not where the vendor is selling right now.",
    "So buyers waste time, or miss the food. And vendors miss the sale.",
    "The problem is not supply or demand. It is connecting both sides at the right place and time."]),
  ("users", [
    f"{JY} serves two groups.",
    "Vendors: small businesses and mobile sellers of chee-lock, bahkso, snacks and drinks, who need to be found.",
    "And buyers: students, workers and residents who want food nearby, now."]),
  ("solution", [
    "It is one Android app with two roles: seller and buyer.",
    "It connects them with three things: real-time location, live stock, and remote ordering.",
    "There is no delivery and no online payment. Buyers pick up their food and pay in person."]),
  ("loop", [
    "Here is the core loop. The seller taps Start Selling, and buyers within one kilometer see the pin.",
    "A buyer orders remotely. The order starts as pending.",
    "The seller accepts, and stock drops in one database transaction, so the last portion can never sell twice.",
    "The seller marks it ready. The buyer is notified, and walks over.",
    "The buyer pays in person, and the order is completed.",
    "When the seller taps Stop Selling, the pin leaves the buyer's map."]),
  ("voice", [
    "Sellers are often busy serving customers, so they can update the app by voice, in Indonesian.",
    "Gemini turns the sentence into proposed changes to stock and status.",
    "Nothing is saved until the seller checks the changes and confirms."]),
  ("location", [
    "Location updates itself. While walking, the phone sends a new position after every twenty meters, about every ten to fifteen seconds.",
    "When the seller is parked, a heartbeat re-sends the spot every four minutes.",
    "The buyer's phone keeps vendors within one kilometer, nearest first, and hides anyone silent for ten minutes. The buyer's own location never leaves the phone.",
    "Worst case, an eight-hour day is about fifteen hundred writes, well inside Firestore's free quota for a pilot."]),
  ("tech", [
    "Under the hood: Kotlin and Jetpack Compose on Android, with a serverless Firebase backend.",
    "Firestore pushes each change to listening phones within seconds, and security rules deny everything by default.",
    "Maps use MapLibre with free OpenFreeMap tiles. Gemini runs through Firebase AI Logic, with no API key inside the app."]),
  ("progress", [
    "Today, the full loop works end to end, tested on Android emulators.",
    "Next: a real-phone field test, ID checks for sellers, phone checks for buyers, and later, hotspot requests and ratings."]),
  ("outro", [f"{JY}. Built by team A, M, D, G."]),
]

k = Kokoro(os.path.join(HERE, "models/kokoro-v1.0.onnx"), os.path.join(HERE, "models/voices-v1.0.bin"))
cues, durs, sr = [], [], 24000
for name, sents in SCENES:
    clips = []
    for s in sents:
        a, sr = k.create(s, voice="af_heart", speed=1.0, lang="en-us")
        clips.append(a.astype(np.float32))
    t, starts, ends = LEAD, [], []
    for a in clips:
        starts.append(round(t, 3)); t += len(a) / sr; ends.append(round(t, 3)); t += GAP
    dur = round((t - GAP + TAIL) * FPS) / FPS
    buf = np.zeros(int(round(dur * sr)), np.float32)
    for st, a in zip(starts, clips):
        i = int(st * sr); buf[i:i + len(a)] += a
    sf.write(os.path.join(HERE, "audio", f"vo_{name}.wav"), buf, sr)
    cues.append({"name": name, "dur": dur, "starts": starts, "ends": ends})
    durs.append(dur)
    print(f"{name:9s} {dur:6.2f}s  starts={starts}")
json.dump(cues, open(os.path.join(HERE, "cues_full.json"), "w"), indent=1)
print("TOTAL", round(sum(durs), 2))
