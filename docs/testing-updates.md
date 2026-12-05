# Testing updates

Update UI only, from a dev run (also `up-to-date`, `check-error`, `download-error`, `checksum-error`):

```sh
./gradlew :composeApp:run -Pnucleus.updater.simulate=update
```

Full install over an installed copy:

1. Package and install an old version with `-Papp.updateTesting=true -Papp.version=1.0.0 -Papp.packageVersion=1.0.0` (`packageGraalvmDeb`, or `packageGraalvmNsis` on Windows).
2. Package a newer version the same way (`1.0.1`) and copy its output folder (`composeApp/build/compose/binaries/main/graalvm-deb` or `graalvm-nsis`) to the test machine.
3. Quit the app from the tray and start it with `NUCLEUS_UPDATER_FEED_URL=<that folder>`, then check, download and install.

Only `app.updateTesting` builds (and debug builds) accept the feed override. Use the environment variable, not `-D`, for installed builds.
