# Copies this project's canonical Play-publishing scripts out to sibling app projects that use
# the same scripts. Run this after editing any of them here.
#
# Not a symlink/hardlink on purpose: those silently break the moment either project's copy is
# saved by a normal editor (atomic write-then-rename replaces the link), so a plain copy - run
# deliberately after a real change - is the more honest sync mechanism.
#
# upload_to_play.py and upload_store_listing.py are NOT included here: both are tied to
# per-project conventions (this repo computes versionName/versionCode from appMajor/appMinor/
# appPatch properties rather than literals, and keeps store-assets/ flat instead of in a
# per-version subfolder), so they have to be kept in sync by hand, diffing the two copies,
# rather than overwritten wholesale. export_play_artifacts.py and upload_store_text.py are
# fully generic (driven only by play_upload_config.json and app/build.gradle.kts/store-assets
# conventions each script already reads at runtime), so those are safe to copy verbatim.
$sharedScripts = @("export_play_artifacts.py", "upload_store_text.py")
$targetDirs = @(
    "D:\Project\PrayerCompanion\scripts"
)

foreach ($targetDir in $targetDirs) {
    if (-not (Test-Path $targetDir)) {
        Write-Warning "Skipped (directory not found): $targetDir"
        continue
    }
    foreach ($script in $sharedScripts) {
        Copy-Item "$PSScriptRoot\$script" "$targetDir\$script" -Force
        Write-Output "Synced $script to $targetDir"
    }
}
