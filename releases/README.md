# Perio Releases

Signed release APKs are committed here automatically by GitHub Actions (`.github/workflows/release.yml`) with the semantic version embedded directly in the filename:

```text
releases/perio-v<MAJOR>.<MINOR>.<PATCH>.apk
releases/perio-v<MAJOR>.<MINOR>.<PATCH>.apk.sha256
```

Example:
- `releases/perio-v1.0.0.apk`
- `releases/perio-v1.1.0.apk`

## How In-App Auto-Update Works

1. On launch (at most once per day) or when tapping **Check for updates** in Settings, Perio queries the GitHub Contents API for this folder (`https://api.github.com/repos/Cooreo/Perio/contents/releases`).
2. It extracts the version (`MAJOR.MINOR.PATCH`) from each `.apk` filename and compares it against the installed app's `versionName`.
3. If an APK in this folder has a strictly newer version, Perio prompts the user to update, downloads the APK over HTTPS, verifies the matching `.sha256` file when present, and hands the APK to the Android system installer.
