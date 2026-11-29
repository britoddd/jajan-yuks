"""Build the 2-minute JajanYuks video, with or without a recorded voice.

    python build.py           render the video; uses any recordings found in voice/
    python build.py script    (re)write script.txt: what to say in each recording

Recordings: one file per scene in voice/, named like 01_title.wav (see script.txt).
wav, mp3, m4a, ogg or flac. Scenes without a recording stay silent with their original timing.
For a scene with a recording, silence at both ends is trimmed and the scene's animation is
stretched or squeezed to the recording's length, so the visuals follow the speaker's pace.

Output (out/):
  JajanYuks_semifinal_2min.mp4          with voice (if any recording was found)
  JajanYuks_semifinal_2min_noaudio.mp4  silent (if no recording was found)
  JajanYuks_semifinal_2min.en.srt       English subtitles from the script
"""
import json, os, re, subprocess, sys, textwrap

HERE = os.path.dirname(os.path.abspath(__file__))
os.chdir(HERE)
FPS, LEAD, TAIL = 30, 0.5, 0.6      # seconds of quiet before / after the voice in each scene
LIMIT = 120.0                       # the competition's maximum video length
EXTS = (".wav", ".mp3", ".m4a", ".ogg", ".flac")
for d in ("voice", "work", "scenes", "out", "frames"):
    os.makedirs(d, exist_ok=True)

BASE = json.load(open("cues_2min.json"))


def scene_texts():
    """Narration sentences per scene, taken from narration_2min.py without running the voice model."""
    src = open("narration_2min.py", encoding="utf-8").read()
    ns = {}
    exec(src[src.index("JY ="):src.index("k = Kokoro")], ns)
    fix = lambda s: (s.replace("Jahjahn Yooks", "JajanYuks").replace("A, M, D, G", "amdg")
                     .replace("chee-lock", "cilok").replace("bahkso", "bakso"))
    return [(name, [fix(x) for x in sents]) for name, sents in ns["SCENES"]]


def file_stem(i, name):
    return f"{i + 1:02d}_{name}"


def write_script():
    lines = ["JajanYuks semifinal video: what to say",
             "",
             "Record each scene as its own file and put it in the voice folder,",
             "named exactly as shown (wav, mp3, m4a, ogg or flac all work).",
             "Speak in English. Pauses at the start and end are trimmed automatically.",
             f"The whole video must stay under {int(LIMIT)} seconds: aim for about the time shown.",
             ""]
    for i, ((name, sents), cu) in enumerate(zip(scene_texts(), BASE)):
        target = cu["ends"][-1] - cu["starts"][0]
        lines += [f"[{file_stem(i, name)}]   about {target:.0f} s", *[f"  {s}" for s in sents], ""]
    open("script.txt", "w", encoding="utf-8").write("\n".join(lines))
    print("Wrote script.txt")


def ffmpeg(*args):
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *args], check=True)


def duration(path):
    """Length of a media file in seconds (parsed from ffmpeg's own report, so no ffprobe is needed)."""
    out = subprocess.run(["ffmpeg", "-i", path], capture_output=True, text=True).stderr
    h, m, s = re.search(r"Duration: (\d+):(\d+):([\d.]+)", out).groups()
    return int(h) * 3600 + int(m) * 60 + float(s)


def find_recording(i, name):
    for ext in EXTS:
        p = os.path.join("voice", file_stem(i, name) + ext)
        if os.path.exists(p):
            return p
    return None


def clean(src, dst):
    """Mono 48 kHz WAV with silence trimmed at both ends (trim the start, reverse, trim again, reverse back)."""
    trim = "silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.15"
    ffmpeg("-i", src, "-af", f"{trim},areverse,{trim},areverse", "-ac", "1", "-ar", "48000", dst)


def stretch(cue, length):
    """Map the scene's original speech span onto the recording: sentence k keeps its relative position."""
    s0, e0 = cue["starts"][0], cue["ends"][-1]
    f = lambda t: round(LEAD + (t - s0) * length / (e0 - s0), 3)
    return dict(cue, starts=[f(x) for x in cue["starts"]], ends=[f(x) for x in cue["ends"]],
                dur=round((LEAD + length + TAIL) * FPS) / FPS)


def srt(cues, texts, path):
    def ts(x):
        ms = int(round(x * 1000)); h, ms = divmod(ms, 3600000); m, ms = divmod(ms, 60000); s, ms = divmod(ms, 1000)
        return f"{h:02}:{m:02}:{s:02},{ms:03}"
    out, n, off = [], 1, 0.0
    for (name, sents), cu in zip(texts, cues):
        for s, a, b in zip(sents, cu["starts"], cu["ends"]):
            # Long sentences become several subtitles, each timed by its share of the characters.
            chunks, cur = [], ""
            for p in [p for p in re.split(r"(?<=[.:])\s+", s) if p]:
                if cur and len(cur) + 1 + len(p) > 84:
                    chunks.append(cur); cur = p
                else:
                    cur = (cur + " " + p).strip()
            chunks.append(cur)
            total, t0 = sum(len(c) for c in chunks), off + a
            for c in chunks:
                t1 = t0 + (b - a) * len(c) / total
                out.append(f"{n}\n{ts(t0)} --> {ts(t1)}\n" + "\n".join(textwrap.wrap(c, 46)) + "\n")
                n += 1; t0 = t1
        off += cu["dur"]
    open(path, "w", encoding="utf-8").write("\n".join(out))


def main():
    texts = scene_texts()
    cues, voiced = [], {}
    for i, cu in enumerate(BASE):
        rec = find_recording(i, cu["name"])
        if rec:
            wav = os.path.join("work", f"voice_{i}.wav")
            clean(rec, wav)
            length = duration(wav)
            voiced[i] = wav
            cu = stretch(cu, length)
            print(f"  {file_stem(i, cu['name'])}: {os.path.basename(rec)}, {length:.1f} s of speech")
        else:
            print(f"  {file_stem(i, cu['name'])}: no recording, silent, original timing")
        cues.append(cu)

    total = sum(c["dur"] for c in cues)
    print(f"Total length: {total:.1f} s" + ("" if total <= LIMIT else
          f"  WARNING: over the {LIMIT:.0f} s limit. Speak a little faster or shorten a scene."))

    json.dump(cues, open(os.path.join("work", "cues_build.json"), "w"), indent=1)
    env = dict(os.environ, CUES_FILE=os.path.abspath(os.path.join("work", "cues_build.json")))
    print("Rendering scenes (a few minutes)...")
    subprocess.run([sys.executable, "render_2min.py", "video"], check=True, env=env)

    open(os.path.join("scenes", "list_2min.txt"), "w").write("".join(f"file '2min_{i}.mp4'\n" for i in range(len(cues))))
    video = os.path.join("work", "video_only.mp4")
    # Re-encode once to standard TV colour range so every player and upload site shows the right colours.
    ffmpeg("-f", "concat", "-safe", "0", "-i", os.path.join("scenes", "list_2min.txt"),
           "-vf", "scale=out_range=tv", "-pix_fmt", "yuv420p", "-c:v", "libx264", "-crf", "18", video)

    name = "JajanYuks_semifinal_2min"
    srt(cues, texts, os.path.join("out", name + ".en.srt"))
    if not voiced:
        ffmpeg("-i", video, "-c", "copy", "-movflags", "+faststart", os.path.join("out", name + "_noaudio.mp4"))
        print(f"Done: out/{name}_noaudio.mp4 (no recordings found in voice/) and out/{name}.en.srt")
        return

    # One audio piece per scene, exactly as long as the scene: the voice starts after LEAD seconds.
    parts = []
    for i, cu in enumerate(cues):
        part = os.path.join("work", f"audio_{i}.wav")
        if i in voiced:
            ffmpeg("-i", voiced[i], "-af", f"adelay={int(LEAD * 1000)}:all=1,apad", "-t", f"{cu['dur']:.3f}", "-ar", "48000", "-ac", "1", part)
        else:
            ffmpeg("-f", "lavfi", "-i", "anullsrc=r=48000:cl=mono", "-t", f"{cu['dur']:.3f}", part)
        parts.append(f"file 'audio_{i}.wav'\n")
    open(os.path.join("work", "audio_list.txt"), "w").write("".join(parts))
    voice = os.path.join("work", "voice_full.wav")
    ffmpeg("-f", "concat", "-safe", "0", "-i", os.path.join("work", "audio_list.txt"),
           "-af", "loudnorm=I=-16:TP=-1.5:LRA=11", "-ar", "48000", voice)   # even, broadcast-level loudness
    ffmpeg("-i", video, "-i", voice, "-map", "0:v", "-map", "1:a", "-c:v", "copy", "-c:a", "aac", "-b:a", "192k",
           "-shortest", "-movflags", "+faststart", os.path.join("out", name + ".mp4"))
    print(f"Done: out/{name}.mp4 and out/{name}.en.srt")


if __name__ == "__main__":
    if sys.argv[1:] == ["script"]:
        write_script()
    else:
        main()
