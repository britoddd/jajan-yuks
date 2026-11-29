import sys, subprocess, os, json
from pathlib import Path
from playwright.sync_api import sync_playwright

HERE = os.path.dirname(os.path.abspath(__file__))
FPS = 30
# CUES_FILE lets build.py pass timing stretched to a recorded voice; default is the original timing.
CUES = json.load(open(os.environ.get("CUES_FILE") or os.path.join(HERE, "cues_2min.json")))
V2 = json.load(open(os.path.join(HERE, "cues_full.json")))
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

def launch(p):
    """CHROME=path wins; otherwise Microsoft Edge (on every Windows 10/11 PC), then Chrome, then Playwright's own."""
    args = ["--no-sandbox"]
    if os.environ.get("CHROME"):
        return p.chromium.launch(executable_path=os.environ["CHROME"], args=args)
    for channel in ("msedge", "chrome"):
        try:
            return p.chromium.launch(channel=channel, args=args)
        except Exception:
            pass
    return p.chromium.launch(args=args)

with sync_playwright() as p:
    b = launch(p)
    pg = b.new_page(viewport={"width": 1920, "height": 1080})
    pg.goto(Path(HERE, "anim.html").as_uri())  # as_uri() makes a valid file:// URL on Windows too
    pg.evaluate("([s,v]) => { SHORT = s; CUES_V2 = v; CUES = v; NUMS = {'The problem':'01','The solution':'02','How it works':'03','Voice update':'04','Live location':'05','Tech stack':'06','Progress':'07'}; }", [CUES, V2])
    # Load the bundled fonts before the first frame, so text widths are measured with the right font.
    pg.evaluate("Promise.all(['400 20px Inter','600 20px Inter','700 20px Inter','800 20px Inter','700 20px Poppins'].map(f => document.fonts.load(f)))")
    pg.evaluate("document.fonts.ready")
    pg.wait_for_timeout(400)
    if mode == "still":
        for spec in sys.argv[2:]:
            i, t = spec.split(":")
            pg.evaluate(f"renderShort({i},{t})")
            pg.screenshot(path=os.path.join(HERE, f"frames/2min_{i}_{t}.png"), type="png")
    elif mode == "check":
        for i, cu in enumerate(CUES):
            n = int(round(cu["dur"] * FPS))
            bad = set()
            for f in range(0, n, 3):
                pg.evaluate(f"renderShort({i},{f / FPS})")
                for x in pg.evaluate(CHECK_JS):
                    bad.add(x)
            print(i, cu["name"], "OK" if not bad else "\n   " + "\n   ".join(sorted(bad)[:12]))
    else:
        scenes = [int(x) for x in sys.argv[2:]] or list(range(len(CUES)))
        for i in scenes:
            n = int(round(CUES[i]["dur"] * FPS))
            tmp = os.path.join(HERE, f"scenes/2min_{i}.tmp.mp4")
            ff = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "image2pipe", "-framerate", str(FPS),
                                   "-c:v", "mjpeg", "-i", "-", "-c:v", "libx264", "-crf", "18", "-preset", "veryfast",
                                   "-pix_fmt", "yuv420p", "-r", str(FPS), tmp], stdin=subprocess.PIPE)
            for f in range(n):
                pg.evaluate(f"renderShort({i},{f / FPS})")
                ff.stdin.write(pg.screenshot(type="jpeg", quality=92))
            ff.stdin.close()
            if ff.wait() == 0:
                os.replace(tmp, os.path.join(HERE, f"scenes/2min_{i}.mp4"))
                print("scene", i, CUES[i]["name"], "done", n, "frames", flush=True)
    b.close()
