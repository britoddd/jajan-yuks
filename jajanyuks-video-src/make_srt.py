import json, re, textwrap, os
os.chdir(os.path.dirname(os.path.abspath(__file__)))
src = open("narration_2min.py").read()
# pull SCENES without running synthesis
ns = {}; exec(src[src.index('JY ='):src.index('k = Kokoro')], ns)
cues = json.load(open("cues_2min.json"))
fix = lambda s: s.replace("Jahjahn Yooks", "JajanYuks").replace("A, M, D, G", "amdg").replace("chee-lock", "cilok").replace("bahkso", "bakso")
def ts(x):
    ms = int(round(x * 1000)); h, ms = divmod(ms, 3600000); m, ms = divmod(ms, 60000); s, ms = divmod(ms, 1000)
    return f"{h:02}:{m:02}:{s:02},{ms:03}"
out, n, off = [], 1, 0.0
for (name, sents), cu in zip(ns["SCENES"], cues):
    assert name == cu["name"]
    for s, a, b in zip(sents, cu["starts"], cu["ends"]):
        s = fix(s)
        # split long sentences at sentence/colon boundaries into chunks <= 84 chars, timed by length
        parts = []
        for p in [p.strip() for p in re.split(r'(?<=\.)\s+', s) if p.strip()]:
            parts += [q.strip() for q in re.split(r'(?<=:)\s+', p)] if len(p) > 84 else [p]
        chunks, cur = [], ""
        for p in parts:
            if cur and len(cur) + 1 + len(p) > 84: chunks.append(cur); cur = p
            else: cur = (cur + " " + p).strip()
        chunks.append(cur)
        tot = sum(len(c) for c in chunks); t0 = off + a
        for c in chunks:
            t1 = t0 + (b - a) * len(c) / tot
            out.append(f"{n}\n{ts(t0)} --> {ts(t1)}\n" + "\n".join(textwrap.wrap(c, 46)) + "\n"); n += 1; t0 = t1
    off += cu["dur"]
open("out/JajanYuks_semifinal_2min.en.srt", "w").write("\n".join(out))
print(n - 1, "cues"); print("\n".join(out[:3]))
