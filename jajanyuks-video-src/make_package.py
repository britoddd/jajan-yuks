"""Make dist/JajanYuks-video.zip: everything needed to render the video on a Windows PC with nothing installed.

    python make_package.py path\\to\\ffmpeg.exe

Bundles: portable Python (python.org "embeddable" build) with Playwright, an ffmpeg.exe that has libx264,
the fonts, and the source. The browser is Microsoft Edge, which ships with Windows 10/11.
Needs internet once (Python + Playwright download). Run with Python 3.13 so the wheels match.
"""
import io, os, shutil, subprocess, sys, urllib.request, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
PY_VER = "3.13.4"
PY_URL = f"https://www.python.org/ftp/python/{PY_VER}/python-{PY_VER}-embed-amd64.zip"
FILES = ["anim.html", "build.py", "render_2min.py", "narration_2min.py", "cues_2min.json", "cues_full.json",
         "render.bat", "fonts/Inter.ttf", "fonts/Poppins-Bold.ttf"]

ffmpeg_exe = sys.argv[1]
stage = os.path.join(HERE, "dist", "JajanYuks-video")
shutil.rmtree(stage, ignore_errors=True)
for f in FILES:
    os.makedirs(os.path.dirname(os.path.join(stage, f)) or stage, exist_ok=True)
    shutil.copy(os.path.join(HERE, f), os.path.join(stage, f))
shutil.copy(os.path.join(HERE, "PACKAGE_README.txt"), os.path.join(stage, "README.txt"))
os.makedirs(os.path.join(stage, "voice"))
open(os.path.join(stage, "voice", "PUT_RECORDINGS_HERE.txt"), "w").write(
    "Put one recording per scene here, named as in script.txt (for example 01_title.wav).\n")
subprocess.run([sys.executable, "build.py", "script"], cwd=HERE, check=True)
shutil.copy(os.path.join(HERE, "script.txt"), os.path.join(stage, "script.txt"))

# Portable Python: unzip, then let it find packages in Lib\site-packages.
py = os.path.join(stage, "runtime", "python")
os.makedirs(py)
zipfile.ZipFile(io.BytesIO(urllib.request.urlopen(PY_URL).read())).extractall(py)
pth = next(f for f in os.listdir(py) if f.endswith("._pth"))
open(os.path.join(py, pth), "w").write(f"python{PY_VER.replace('.', '')[:3]}.zip\n.\nLib\\site-packages\nimport site\n")
subprocess.run([sys.executable, "-m", "pip", "install", "-q", "--target", os.path.join(py, "Lib", "site-packages"),
                "--platform", "win_amd64", "--python-version", PY_VER[:4], "--only-binary=:all:", "playwright"], check=True)
shutil.copy(ffmpeg_exe, os.path.join(stage, "runtime", "ffmpeg.exe"))

out = os.path.join(HERE, "dist", "JajanYuks-video")
shutil.make_archive(out, "zip", os.path.dirname(stage), "JajanYuks-video")
print("Made", out + ".zip", f"({os.path.getsize(out + '.zip') / 1e6:.0f} MB)")
