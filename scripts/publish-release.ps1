param(
    [switch]$SkipBuild,
    [switch]$Prerelease
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# Read single version source
$props = @{}
Get-Content "$root\version.properties" | ForEach-Object {
    if ($_ -match "^([^=]+)=(.+)$") {
        $props[$matches[1].Trim()] = $matches[2].Trim()
    }
}
$versionName = $props["VERSION_NAME"]
$versionCode = $props["VERSION_CODE"]
$tag = "v$versionName"

if (-not $SkipBuild) {
    $env:GRADLE_USER_HOME = "X:\NaroLibSpace\.gradle"
    $env:ANDROID_HOME = "X:\NaroLibSpace\AndroidSDK\Sdk"
    $gradleBat = "X:\NaroLibSpace\.gradle\wrapper\dists\gradle-9.3.1-bin\1lr60u2wcv4ipx629oikumpo\gradle-9.3.1\bin\gradle.bat"
    & $gradleBat testDebugUnitTest assembleRelease bundleRelease --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed" }
}

$apkSrc = "$root\app\build\outputs\apk\release\app-release.apk"
$aabSrc = "$root\app\build\outputs\bundle\release\app-release.aab"
if (-not (Test-Path $apkSrc)) { throw "Signed release APK not found at $apkSrc" }

$releaseDir = "$root\releases\$tag"
New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null

$apkOutName = "MinManage-$tag.apk"
$apkOutPath = "$releaseDir\$apkOutName"
$shaFilePath = "$releaseDir\$apkOutName.sha256"

Copy-Item -Force $apkSrc $apkOutPath
$sha256 = (Get-FileHash -Algorithm SHA256 $apkOutPath).Hash.ToLower()
"$sha256  $apkOutName" | Out-File -Encoding ascii -NoNewline $shaFilePath

$buildDate = (Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")
$notesPath = "$releaseDir\RELEASE_NOTES.md"
if (-not (Test-Path $notesPath)) {
@"
## MinManage $versionName

### New Features
- Complete Android file manager & multi-format archive suite by Narotech India.
- Official MinManage blue-and-white design system derived from the official logo.
- Full-featured Archive Engine (ZIP, 7Z, TAR, GZIP, BZIP2, XZ, Zstandard, LZ4, and RAR extraction).
- Storage Analytics, APK Manager, SHA-256 Duplicate Finder, Batch Rename, and AES-256 File Encryption.
- Dynamic GitHub Releases update checker with SHA-256 and signing-certificate verification.

### Verification
- **Version Name:** $versionName
- **Version Code:** $versionCode
- **Build Date:** $buildDate
- **APK SHA-256:** ``$sha256``
"@ | Out-File -Encoding utf8 $notesPath
}

$metadata = [ordered]@{
    appName = "MinManage"
    developer = "Narotech India"
    versionName = $versionName
    versionCode = [int]$versionCode
    tag = $tag
    buildDate = $buildDate
    apkAsset = $apkOutName
    sha256 = $sha256
    minSupportedVersion = "26.11.12.1"
    downloadUrl = "https://github.com/narotechindia-code/MinManage/releases/download/$tag/$apkOutName"
}
$metadata | ConvertTo-Json -Depth 4 | Out-File -Encoding utf8 "$releaseDir\release-metadata.json"

Write-Host "Prepared release metadata in $releaseDir"
Write-Host "APK: $apkOutPath"
Write-Host "SHA-256: $sha256"

# Publish GitHub Release
$ghArgs = @("release", "create", $tag, $apkOutPath, $shaFilePath, "--title", "MinManage $versionName", "--notes-file", $notesPath)
if ($Prerelease) { $ghArgs += "--prerelease" }
& gh @ghArgs
if ($LASTEXITCODE -ne 0) { throw "gh release create failed" }
Write-Host "Published GitHub Release $tag successfully!"
