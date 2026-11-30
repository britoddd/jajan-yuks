JajanYuks semifinal video: render it yourself
==============================================

Needs: Windows 10 or 11 (Microsoft Edge is used to draw the frames). Nothing to install.

1. Unzip this folder somewhere with a short path, for example C:\JajanYuks-video.
2. Silent version: double-click render.bat. After a few minutes the video is in out\.
   (Windows may warn about an unknown file the first time: More info > Run anyway.)

Adding your voice
-----------------
1. Open script.txt. Each scene has a name (01_title, 02_problem, ...) and the sentences to say.
2. Record each scene as its own file and save it in the voice folder with exactly that name,
   for example voice\01_title.wav. wav, mp3, m4a, ogg and flac all work.
   - Any phone voice recorder is fine. Record somewhere quiet.
   - Pauses at the start and end are cut automatically.
   - You can redo one scene: just replace its file.
3. Double-click render.bat again.
   Each scene's animation is stretched or squeezed to match how long you speak, so the visuals
   follow your pace. A scene without a recording stays silent.
4. Results in out\:
   - JajanYuks_semifinal_2min.mp4      the video with your voice
   - JajanYuks_semifinal_2min.en.srt   English subtitles (from script.txt)

Too long? The competition limit is 2 minutes. If your recordings would go over it, render.bat
speeds your voice up just enough to fit (same pitch, at most 20 % faster) and the animation follows.
The window prints the speed it used and the total length.

To choose the speed yourself, open a command prompt in this folder and run, for example:
    render.bat --speed 1.05     (5 % faster)
    render.bat --speed 1        (never change the speed)
If it still says WARNING, re-record the longest scene a little shorter.

Changing the words
------------------
The subtitles come from the sentences in narration_2min.py (the SCENES list). If you say
something different, change it there too, then run "render.bat script" from a command prompt
to refresh script.txt.
