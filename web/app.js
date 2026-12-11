const FALLBACK_RELEASE = {
  version: "26.11.12.1",
  tag: "v26.11.12.1",
  apkUrl: "https://github.com/narotechindia-code/MinManage/releases/download/v26.11.12.1/MinManage-v26.11.12.1.apk",
  sizeBytes: 6320000,
  sha256: "Verified on GitHub Releases (.sha256 asset)"
};

let currentSha256 = FALLBACK_RELEASE.sha256;

function formatMB(bytes) {
  if (!bytes || bytes <= 0) return "~6 MB";
  return (bytes / (1024 * 1024)).toFixed(1) + " MB";
}

function showToast(msg) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.add("show");
  setTimeout(() => el.classList.remove("show"), 2600);
}

// 3D Depth-of-Field Parallax Stage
const stage = document.getElementById("dofStage");
if (stage) {
  const layers = stage.querySelectorAll(".dof-layer");
  stage.addEventListener("mousemove", (e) => {
    const rect = stage.getBoundingClientRect();
    const nx = (e.clientX - rect.left) / rect.width - 0.5;
    const ny = (e.clientY - rect.top) / rect.height - 0.5;
    layers.forEach((layer) => {
      const depth = parseFloat(layer.getAttribute("data-depth") || "0.05");
      const tx = nx * depth * 320;
      const ty = ny * depth * 320;
      const rx = -ny * depth * 120;
      const ry = nx * depth * 120;
      layer.style.transform = `translate3d(${tx}px, ${ty}px, 0) rotateX(${rx}deg) rotateY(${ry}deg)`;
    });
  });
  stage.addEventListener("mouseleave", () => {
    layers.forEach((layer) => {
      layer.style.transform = "translate3d(0, 0, 0) rotateX(0deg) rotateY(0deg)";
    });
  });
}

// Scroll Reveal
const observer = new IntersectionObserver(
  (entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add("visible");
      }
    });
  },
  { threshold: 0.12 }
);
document.querySelectorAll(".reveal").forEach((el) => observer.observe(el));

// Fetch live latest release from GitHub API
async function loadLatestRelease() {
  try {
    const res = await fetch("https://api.github.com/repos/narotechindia-code/MinManage/releases/latest", {
      headers: { Accept: "application/vnd.github+json" }
    });
    if (!res.ok) throw new Error("GitHub API status " + res.status);
    const data = await res.json();
    const tag = data.tag_name || FALLBACK_RELEASE.tag;
    const version = tag.replace(/^v/, "");
    const assets = Array.isArray(data.assets) ? data.assets : [];
    const apk = assets.find((a) => a.name && a.name.endsWith(".apk"));
    const shaAsset = assets.find((a) => a.name && a.name.endsWith(".sha256"));

    const apkUrl = apk ? apk.browser_download_url : FALLBACK_RELEASE.apkUrl;
    const sizeText = apk ? formatMB(apk.size) : formatMB(FALLBACK_RELEASE.sizeBytes);

    document.getElementById("versionPillText").textContent = `${tag} • Android 8.0+`;
    document.getElementById("metaVersion").textContent = version;
    document.getElementById("metaTag").textContent = tag;
    document.getElementById("apkSizeBadge").textContent = sizeText;
    document.getElementById("downloadBtn").setAttribute("href", apkUrl);
    if (data.html_url) {
      document.getElementById("githubReleaseLink").setAttribute("href", data.html_url);
    }

    // Try extracting SHA-256 from release body or .sha256 asset
    const bodyMatch = (data.body || "").match(/([a-fA-F0-9]{64})/);
    if (bodyMatch) {
      currentSha256 = bodyMatch[1].toLowerCase();
      document.getElementById("metaSha").textContent = currentSha256;
    } else if (shaAsset) {
      document.getElementById("metaSha").textContent = "Available in .sha256 asset";
    } else {
      document.getElementById("metaSha").textContent = FALLBACK_RELEASE.sha256;
    }
  } catch {
    document.getElementById("metaSha").textContent = FALLBACK_RELEASE.sha256;
  }
}

document.getElementById("copyShaBtn")?.addEventListener("click", async () => {
  try {
    await navigator.clipboard.writeText(currentSha256);
    showToast("SHA-256 copied to clipboard");
  } catch {
    showToast("SHA-256: " + currentSha256);
  }
});

loadLatestRelease();
