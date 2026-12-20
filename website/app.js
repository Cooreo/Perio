(() => {
  const THEME_KEY = "perio_site_theme";
  const RELEASES_API_URL = "https://api.github.com/repos/Cooreo/Perio/contents/releases";
  const modes = ["auto", "light", "dark"];
  const labels = { auto: "Theme: Auto", light: "Theme: Light", dark: "Theme: Dark" };

  const root = document.documentElement;
  const toggleBtn = document.getElementById("theme-toggle");
  const toggleLabel = document.getElementById("theme-toggle-label");

  function applyTheme(mode) {
    if (mode === "light" || mode === "dark") {
      root.setAttribute("data-theme", mode);
    } else {
      root.removeAttribute("data-theme");
    }
    if (toggleLabel) {
      toggleLabel.textContent = labels[mode] || labels.auto;
    }
  }

  let currentMode = "auto";
  try {
    const saved = localStorage.getItem(THEME_KEY);
    if (modes.includes(saved)) currentMode = saved;
  } catch (_) {}
  applyTheme(currentMode);

  if (toggleBtn) {
    toggleBtn.addEventListener("click", () => {
      currentMode = modes[(modes.indexOf(currentMode) + 1) % modes.length];
      applyTheme(currentMode);
      try {
        localStorage.setItem(THEME_KEY, currentMode);
      } catch (_) {}
    });
  }

  function parseApkVersion(filename) {
    if (!/\.apk$/i.test(filename)) return null;
    const match = filename.match(/(?:^|[^0-9])v?(\d+)\.(\d+)(?:\.(\d+))?(?:[^0-9]|$)/i);
    if (!match) return null;
    return [Number(match[1]), Number(match[2]), Number(match[3] || 0)];
  }

  function compareSemver(a, b) {
    for (let i = 0; i < 3; i++) {
      if (a[i] !== b[i]) return a[i] - b[i];
    }
    return 0;
  }

  async function hydrateFromReleasesFolder() {
    try {
      const response = await fetch(RELEASES_API_URL, {
        headers: { Accept: "application/vnd.github+json" },
        cache: "no-store",
      });
      if (!response.ok) return false;
      const entries = await response.json();
      if (!Array.isArray(entries)) return false;

      let best = null;
      const shaMap = new Map();

      for (const item of entries) {
        if (!item || item.type !== "file" || !item.name || !item.download_url) continue;
        if (/\.apk\.sha256$/i.test(item.name)) {
          shaMap.set(item.name.replace(/\.sha256$/i, "").toLowerCase(), item.download_url);
          continue;
        }
        const ver = parseApkVersion(item.name);
        if (!ver) continue;
        if (!best || compareSemver(ver, best.version) > 0) {
          best = { version: ver, versionName: ver.join("."), file: item };
        }
      }

      if (!best) return false;

      const versionText = document.getElementById("version-text");
      const changelogVersion = document.getElementById("changelog-version");
      const downloadBtn = document.getElementById("download-btn");
      if (versionText) versionText.textContent = `Version ${best.versionName} · Android 8.0+`;
      if (changelogVersion) changelogVersion.textContent = `v${best.versionName}`;
      if (downloadBtn) {
        downloadBtn.setAttribute("href", best.file.download_url);
        downloadBtn.setAttribute("download", best.file.name);
      }

      const shaUrl = shaMap.get(best.file.name.toLowerCase());
      if (shaUrl) {
        const shaRes = await fetch(shaUrl, { cache: "no-store" });
        if (shaRes.ok) {
          const shaHex = (await shaRes.text()).trim().split(/\s+/)[0];
          if (/^[0-9a-f]{64}$/i.test(shaHex)) {
            const checksumLine = document.getElementById("checksum-line");
            const checksumValue = document.getElementById("checksum-value");
            if (checksumLine && checksumValue) {
              checksumValue.textContent = shaHex;
              checksumLine.hidden = false;
            }
          }
        }
      }

      return true;
    } catch (_) {
      return false;
    }
  }

  hydrateFromReleasesFolder();
})();
