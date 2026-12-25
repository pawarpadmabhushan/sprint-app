# Sprint Photo Finish – v1.2

Android app for a two-phone sprint timer with camera-triggered start and finish.

## v1.2 update: camera start + camera finish
- START phone: mount it on a tripod at the start line, turn on its camera, align the red vertical guide with the start line, then tap **Arm start line**. The timer starts when motion crosses the camera scan line.
- FINISH phone: mount it on a tripod at the finish line, turn on its camera, and align the red vertical guide with the finish line. After the START phone detects the runner, the FINISH phone monitors the finish line and stops the race when it detects the runner crossing.
- The two phones must be connected to the same Wi-Fi/hotspot as in the existing app.
- The finish photo strip and manual correction remain available.

## Important testing note
Detection uses motion changes in a narrow vertical scan column at the centre of each camera image. It does not identify a human body or chest. Shadows, lighting changes, spectators, camera movement, or other motion can cause false/missed triggers. Keep both phones fixed, clear the scan line before arming, test several times in controlled conditions, and do not rely on this app as certified official race timing.

## GitHub Actions
Upload/commit the project files to the repository's `main` branch. The workflow in `.github/workflows/apk.yml` builds the debug APK. Download it from the workflow run's Artifacts section.
