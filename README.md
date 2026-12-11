# MinManage

**Developer:** Narotech India  
**Platform:** Android (Min SDK 26 / Target SDK 35)  
**Initial Version:** `26.11.12.1` (`versionCode` `26111201`)

MinManage is a modern, minimal, native Android file manager and archive suite built with Kotlin, Jetpack Compose, and Material 3. Its visual identity and color system are derived directly from the official MinManage logo (`Assets/logo.png`).

## Core Capabilities
- **File Management:** Internal storage, SD cards, and USB OTG browsing; list/grid layouts; copy, cut, paste, rename, move, share, favorites, recent files, Recycle Bin, and built-in image/text/PDF previews.
- **Archive Engine:** Browse, compress, and extract `ZIP` (including AES-256 encrypted), `7Z`, `TAR`, `TAR.GZ`, `TAR.BZ2`, `TAR.XZ`, `TAR.ZST`, `TAR.LZ4`, and `RAR` extraction with real-time progress, speed, ETA, pause/resume, and cancel.
- **Tools & Storage Analytics:** APK Manager, SHA-256 Duplicate Finder, Batch Rename, AES-256 File Encryption, Storage Donut Chart, Large File Scanner, and Cleanup Suggestions.
- **Dynamic GitHub Updater:** Checks `narotechindia-code/MinManage` GitHub Releases API, downloads release APKs over HTTPS, verifies SHA-256 checksums and signing-certificate continuity, and launches the official Android package installer.

## Versioning & Releases
- Single version source: [`version.properties`](version.properties)
- Release publishing script: [`scripts/publish-release.ps1`](scripts/publish-release.ps1)
- Release metadata: `releases/v<version>/release-metadata.json`
