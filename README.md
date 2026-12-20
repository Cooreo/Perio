# Perio

A calm, private, local-only Android period tracker built with Kotlin, Jetpack Compose, and Material 3. Designed around a translucent **glass orb on a cobalt-to-sky blue gradient**, dashed-pill controls, and Instrument Serif + Inter typography.

- **100% local storage** (`DataStore`) — no accounts, no cloud sync, no analytics, no ads, no trackers.
- **Fast & minimal** — tiny dependency footprint, R8 full-mode shrinking, resource shrinking, and a packaged ART Baseline Profile targeting sub-second cold starts.
- **Simple repo-hosted releases** — GitHub Actions runs unit tests, builds a versioned APK (`releases/perio-v<VERSION>.apk`), and commits it directly into the `releases/` folder in this repository. The Android app checks the filenames in `releases/` and updates whenever a newer version appears.

---

## Project Structure

```text
Perio/
├── domain/                                 # Pure Kotlin JVM module (zero Android dependencies)
│   └── src/
│       ├── main/kotlin/com/perio/domain/
│       │   ├── model/                      # PeriodRecord, BubbleStatus, CyclePrediction, CycleMetrics
│       │   ├── prediction/CyclePredictor.kt# Cycle/period averages, irregular windows, day toggling, validation
│       │   └── update/UpdateVersionComparator.kt # Semver/code checks, daily throttle, SHA-256 & JSON parser
│       └── test/kotlin/com/perio/domain/   # JUnit 4 unit tests for prediction & auto-update logic
├── app/                                    # Android application module (minSdk 26, targetSdk 35)
│   ├── proguard-rules.pro                  # R8 optimization & keep rules
│   └── src/main/
│       ├── baseline-prof.txt               # ART Baseline Profile rules compiled into release APKs
│       ├── AndroidManifest.xml             # FileProvider, REQUEST_INSTALL_PACKAGES, allowBackup=false
│       ├── res/
│       │   ├── font/                       # Bundled Instrument Serif & Inter static TTF fonts
│       │   ├── drawable/ & mipmap-anydpi-v26/ # Launch gradient & adaptive glass-orb launcher icon
│       │   └── xml/                        # FileProvider cache paths & strict backup exclusion rules
│       ├── assets/licenses/                # OFL font license copies packaged in APK
│       └── java/com/perio/app/
│           ├── data/                       # Local DataStore repository, DateFormatters, HTTPS UpdateManager
│           └── ui/
│               ├── theme/                  # Light/Dark cobalt & navy palettes, typography, calm motion
│               ├── components/             # GlassBubble, DashedPill, PrimaryButton, FloatingBottomNav, Cards
│               ├── onboarding/             # 5-step onboarding (Welcome marquee, Name, Last 3 periods, Active, Mint glow)
│               ├── home/                   # Home screen, swipeable Glass Bubble pager, week strip, bottom sheet
│               ├── detail/                 # Shared-element orb morph, Next period, 6-cycle bars, 4-column metrics
│               ├── prompt/                 # Blurred "Are you on your period?" overlay (once/day)
│               ├── calendar/               # Month view (solid rose logged, dashed rose predicted, tap-to-toggle)
│               ├── log/                    # Minimal dashed-pill logger (Period started, ended, edit a day)
│               ├── settings/               # Past periods editor, manual cycle length, prompt, theme, JSON export, wipe
│               └── update/                 # Dismissible update overlay, install permission explainer, progress ring
├── website/                                # Static GitHub Pages download site (pure CSS phone mockup + glass orb)
│   ├── index.html, styles.css, app.js, version.json
│   └── fonts/                              # Self-hosted Instrument Serif & Inter TTFs (zero third-party CDN calls)
├── licenses/                               # OFL license files for Instrument Serif & Inter
└── .github/workflows/release.yml           # CI test, signed APK build, artifact upload & GitHub Pages publish
```

---

## Running Locally

### Prerequisites
- **JDK 17** (Temurin / OpenJDK)
- **Android SDK** with Platform 35 (`compileSdk = 35`) and Build Tools installed (via Android Studio Ladybug+ or `sdkmanager`)

### Commands
```bash
# Run all pure-Kotlin unit tests (prediction logic + update version comparator)
./gradlew test

# Build a debug APK
./gradlew :app:assembleDebug

# Install debug build on a connected device or emulator
./gradlew :app:installDebug

# Build a minified release APK (unsigned unless keystore is configured)
./gradlew :app:assembleRelease
```

You can also open the root `Perio/` directory directly in Android Studio and run the `:app` configuration.

---

## Keystore Creation & GitHub Secrets Setup

Never commit a keystore (`*.jks` / `*.keystore`) or `keystore.properties` to Git (both are ignored in `.gitignore`).

### 1. Create a release keystore locally
```bash
keytool -genkeypair \
  -v \
  -keystore perio-release.jks \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias perio
```
Remember the keystore password, key alias (`perio`), and key password. Store `perio-release.jks` in a secure password manager or encrypted backup — losing it means future APKs cannot update existing installs in place.

### 2. Base64-encode the keystore for GitHub Secrets
```bash
# Linux
base64 -w 0 perio-release.jks > keystore.b64

# macOS
base64 -i perio-release.jks | tr -d '\n' > keystore.b64
```

### 3. Add GitHub Repository Secrets
In your GitHub repository, open **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret Name | Value |
|---|---|
| `KEYSTORE_BASE64` | Full single-line Base64 string from `keystore.b64` |
| `KEYSTORE_PASSWORD` | Your keystore password |
| `KEY_ALIAS` | Key alias (e.g., `perio`) |
| `KEY_PASSWORD` | Your key password |

Delete `keystore.b64` from your machine once uploaded.

### Optional: Local signed release builds
Create an untracked `keystore.properties` in the repository root:
```properties
storeFile=/absolute/path/to/perio-release.jks
storePassword=YOUR_KEYSTORE_PASSWORD
keyAlias=perio
keyPassword=YOUR_KEY_PASSWORD
```

---

## GitHub Actions & `releases/` Auto-Update

### How `.github/workflows/release.yml` works
- **On pull requests to `main`:**
  1. Runs `./gradlew test` (all unit tests in `:domain` and `:app`).
  2. Builds the release APK and uploads it as a workflow artifact (does not commit to `releases/`).
- **On push to `main` (ignoring `releases/**`), version tags (`v*`), or manual `workflow_dispatch`:**
  1. Resolves the release version:
     - Tag `v1.2.0` → `1.2.0` (`perio-v1.2.0.apk`)
     - Manual workflow dispatch with version input → uses that version
     - Push to `main` → auto-increments the patch version from the newest APK in `releases/` (starting at `1.0.0`)
  2. Runs `./gradlew test`.
  3. Builds the APK (signed with your keystore secrets when configured, or fallback debug signing so it remains immediately installable).
  4. Computes the SHA-256 checksum and uploads both files as workflow artifacts.
  5. Commits `releases/perio-v<VERSION>.apk` and `releases/perio-v<VERSION>.apk.sha256` directly to `main` with `[skip ci]` so it never triggers an infinite loop.

### How the App Checks for Updates
- On launch (at most once per day) or via **Settings → Check for updates**, the app fetches `https://api.github.com/repos/Cooreo/Perio/contents/releases`.
- `UpdateVersionComparator` parses the semantic version (`MAJOR.MINOR.PATCH`) out of every `.apk` filename in `releases/` (e.g., `perio-v1.2.0.apk`) and compares it numerically against the installed `BuildConfig.VERSION_NAME`.
- If a newer APK exists, Perio shows a calm update overlay, downloads the APK over HTTPS, verifies the matching `.sha256` file when present, and opens the Android system installer through `FileProvider`.

---

## Cutting a Release

You have three easy ways to publish a new APK into `releases/`:

1. **Push a version tag** (explicit version):
   ```bash
   git tag -a v1.1.0 -m "Release 1.1.0"
   git push origin v1.1.0
   ```
2. **Push directly to `main`** (auto-bumps the patch version from the latest APK in `releases/`).
3. **Run manually in GitHub Actions**: open **Actions → Build & Release APK → Run workflow** and optionally enter a version such as `1.2.0`.

> **Tip for in-place Android upgrades:** Add the 4 keystore secrets above (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) so every APK committed to `releases/` is signed with the same certificate and updates smoothly over existing installs without uninstalling.

---

## Bundled Fonts & Licenses

All fonts are bundled locally in the repository and APK — never downloaded at runtime:

| Font Family | Weights / Styles | App Path | Website Path | License File |
|---|---|---|---|---|
| **Instrument Serif** | Regular, Italic | `app/src/main/res/font/instrument_serif_*.ttf` | `website/fonts/instrument_serif_*.ttf` | `licenses/INSTRUMENT_SERIF_OFL.txt` (also in `app/src/main/assets/licenses/`) |
| **Inter** | Regular (400), Medium (500), SemiBold (600) | `app/src/main/res/font/inter_*.ttf` | `website/fonts/inter_*.ttf` | `licenses/INTER_OFL.txt` (also in `app/src/main/assets/licenses/`) |

Both fonts are licensed under the **SIL Open Font License 1.1 (OFL-1.1)**.
