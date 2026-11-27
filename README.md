# Critters

Native Android app (Kotlin, Jetpack Compose, Material 3). Everything builds inside Docker; nothing but Docker
(and `make`) is needed on the host.

## Screenshots

### Classic

| Home | Mini-games | Shop |
| --- | --- | --- |
| <img src="docs/screenshots/classic-home.png" width="240" alt="Classic: Child critter in its decorated room, with meters and care buttons"> | <img src="docs/screenshots/classic-games.png" width="240" alt="Classic: List of mini-games, each with a Play button"> | <img src="docs/screenshots/classic-shop.png" width="240" alt="Classic: Shop with coins, wallpapers and decorations"> |

### Life

| Home | Routines | Journal |
| --- | --- | --- |
| <img src="docs/screenshots/life-home.png" width="240" alt="Life: Child critter with meters, today's habits and actions"> | <img src="docs/screenshots/life-routines.png" width="240" alt="Life: Daily routines with Done and History buttons"> | <img src="docs/screenshots/life-journal.png" width="240" alt="Life: Weekly mood calendar, gratitude jar and past check-ins"> |

More in [docs/screenshots.md](docs/screenshots.md).

## Commands

```bash
make image      # build the dev image (once, and after Dockerfile changes)
make check      # unit tests and lint
make dev        # debug APKs of both editions (dev-classic / dev-life for one) in dist/<app>-<edition>-<version>-<yyyymmddhhmm>.apk (versionName `<version>-YYYYMMDDHHmm`, versionCode `yyMMddHH`)
make install    # install both editions on a device/emulator (side by side)
make release    # signed APK and AAB (needs signing, see below)
make help       # every target
```

Without `make`: `docker compose run --rm dev ./gradlew :core:sim:test :core:creatures:test testDebugUnitTest testClassicDebugUnitTest testLifeDebugUnitTest lint`.
CI runs the same targets with `RUN=` (no Docker wrapper). `.github/workflows/ci.yml` runs `make check` and `make debug` on pushes to `main` and on pull requests.

## App parameters

The name, id and URL are build parameters. Precedence: `-P` Gradle property, then environment variable, then the
tracked `app.properties`, then the default in `app/build.gradle.kts`.

| Parameter | `app.properties` |
|---|---|
| `APP_NAME` | `Critters` |
| `APP_ID` | `io.github.desvelao.critters` |
| `APP_URL` | `https://github.com/Desvelao/critters` |
| `APP_VERSION_NAME` / `APP_VERSION_CODE` | not set (the release workflow sets them; defaults `0.1.0` / `1`) |

```bash
APP_NAME="My App" APP_ID=com.example.myapp make dev
```

## Release signing

Create a keystore inside the container (kept out of git) and `keystore.properties`:

```bash
docker compose run --rm dev bash -c '
  PW=$(head -c 24 /dev/urandom | base64 | tr -dc A-Za-z0-9 | head -c 24)
  keytool -genkeypair -keystore release.jks -alias release -keyalg RSA -keysize 4096 -validity 10000 \
    -dname "CN=Release" -storepass "$PW" -keypass "$PW"
  printf "storeFile=release.jks\nstorePassword=%s\nkeyAlias=release\nkeyPassword=%s\n" "$PW" "$PW" > keystore.properties'
```

Or pass `SIGNING_KEYSTORE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` as environment
variables. A release build without signing details fails on purpose. Back up the keystore: losing it means you
cannot update an installed app.

## Releases

`.github/workflows/release.yml` tests, signs and builds the app on GitHub and publishes a GitHub Release.

1. Add repository secrets: `SIGNING_KEYSTORE_BASE64` (`base64 -w0 release.jks`), `SIGNING_STORE_PASSWORD`,
   `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`.
2. Move the `Unreleased` entries in `CHANGELOG.md` under a new `## [x.y.z] - date` heading.
3. Tag and push: `git tag v1.2.3 && git push origin v1.2.3`. Pre-release tags (`v1.2.3-rc.1`, `-beta.N`, `-alpha.N`)
   create a GitHub pre-release.

Release tags use `versionCode = major*10000 + minor*100 + patch` and `versionName` `1.2.3+<sha>`.

## License

The code is released under the [MIT License](LICENSE). The bundled Fredoka font is licensed separately under the
[SIL Open Font License 1.1](licenses/Fredoka-OFL.txt).
