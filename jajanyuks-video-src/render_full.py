import sys, subprocess, os, json
from pathlib import Path
from playwright.sync_api import sync_playwright

HERE = os.path.dirname(os.path.abspath(__file__))
FPS = 30
CUES = json.load(open(os.path.join(HERE, "cues_full.json")))
mode = sys.argv[1]  # still | check | video

CHECK_JS = """() => {
  const out = [];
  const add = (el, kind) => { const r = el.getBoundingClientRect(); if (r.width < 1 || r.height < 1) return;
    const op = parseFloat(getComputedStyle(el).opacity || 1); if (op < 0.05) return;
    if (r.left < 100 || r.right > 1820 || r.top < 40 || r.bottom > 1020)
      out.push(kind + ' ' + (el.textContent || '').trim().slice(0, 40) + ' @ ' + [r.left, r.top, r.right, r.bottom].map(Math.round).join(','));
  };
  document.querySelectorAll('#html .t').forEach(e => add(e, 'html'));
  document.querySelectorAll('#svg text').forEach(e => add(e, 'svgtext'));
  return out;
}"""

with sync_playwright() as p:
    b = p.chromium.launch(executable_path=os.environ.get("CHROME") or None, args=["--no-sandbox"])
    pg = b.new_page(viewport={"width": 1920, "height": 1080})
    pg.goto(Path(HERE, "anim.html").as_uri())  # as_uri() makes a valid file:// URL on Windows too
    pg.evaluate("c => { CUES = c; }", CUES)
    pg.evaluate("document.fonts.ready")
    pg.wait_for_timeout(400)
    if mode == "still":
        for spec in sys.argv[2:]:
            i, t = spec.split(":")
            pg.evaluate(f"render({i},{t})")
            pg.screenshot(path=os.path.join(HERE, f"frames/full_{i}_{t}.png"), type="png")
    elif mode == "check":
        for i, cu in enumerate(CUES):
            n = int(round(cu["dur"] * FPS))
            bad = set()
            for f in range(0, n, 3):
                pg.evaluate(f"render({i},{f / FPS})")
                for x in pg.evaluate(CHECK_JS):
                    bad.add(x)
            print(i, cu["name"], "OK" if not bad else "\n   " + "\n   ".join(sorted(bad)[:12]))
    else:
        scenes = [int(x) for x in sys.argv[2:]] or list(range(len(CUES)))
        for i in scenes:
            n = int(round(CUES[i]["dur"] * FPS))
            tmp = os.path.join(HERE, f"scenes/full_{i}.tmp.mp4")
            ff = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "image2pipe", "-framerate", str(FPS),
                                   "-c:v", "mjpeg", "-i", "-", "-c:v", "libx264", "-crf", "18", "-preset", "veryfast",
                                   "-pix_fmt", "yuv420p", "-r", str(FPS), tmp], stdin=subprocess.PIPE)
            for f in range(n):
                pg.evaluate(f"render({i},{f / FPS})")
                ff.stdin.write(pg.screenshot(type="jpeg", quality=92))
            ff.stdin.close()
            if ff.wait() == 0:
                os.replace(tmp, os.path.join(HERE, f"scenes/full_{i}.mp4"))
                print("scene", i, CUES[i]["name"], "done", n, "frames", flush=True)
    b.close()
