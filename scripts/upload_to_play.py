#!/usr/bin/env python3
"""
Uploads a signed .aab to Google Play using the Play Developer API.

By default this publishes to every configured track - Internal, Closed testing, and
Production - as three independent attempts. Each track gets its own Play Console edit,
so a track that can't be published (e.g. Production still missing country targeting)
is reported as failed without blocking the others. A summary is printed at the end:
green for tracks that published, red for tracks that didn't.

One-time setup: see scripts/PLAY_UPLOAD_SETUP.md.

Usage:
    python scripts/upload_to_play.py
    python scripts/upload_to_play.py --dry-run
    python scripts/upload_to_play.py --track production --rollout 0.3
    python scripts/upload_to_play.py --aab path/to/app.aab --track internal --notes "Bug fixes"

This actually publishes by default - no flag needed. Pass --dry-run to validate and
discard instead (nothing goes live).

Unless --aab, --promote-version-code, --attach-to-version-code, or --no-build is given, this
also builds the release bundle itself first (`gradlew :app:exportPlayRelease`), so versionCode
in app/build.gradle.kts and the bundle actually uploaded can never drift apart.

Before that build, if the versioning defaults in app/build.gradle.kts look like
major.minor.patch, you'll be asked which part to bump (versionCode always goes up by 1
alongside it); the bump is committed on its own. Pass --bump to answer that non-interactively,
or --no-bump to build at the current version unchanged. Per AGENTS.md's versioning policy:
MINOR is for a new game, PATCH is for fixes/tweaks inside existing games.
"""

import argparse
import json
import os
import re
import subprocess
import sys
from pathlib import Path
from zipfile import is_zipfile

from export_play_artifacts import RELEASE_DIR, export_debug_artifacts, report_debug_artifacts
from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.http import MediaFileUpload

SCOPES = ["https://www.googleapis.com/auth/androidpublisher"]
VALID_TRACKS = ["internal", "alpha", "beta", "production"]
DEFAULT_CLOSED_TRACK = "alpha"
REPO_ROOT = Path(__file__).resolve().parent.parent
GRADLEW = REPO_ROOT / ("gradlew.bat" if sys.platform == "win32" else "gradlew")
GRADLE_PATH = REPO_ROOT / "app" / "build.gradle.kts"

# Matches the common app/build.gradle.kts convention of naming versioned bundle output
# "<name>-<versionName>-<versionCode>-<buildType>.aab" (e.g. "baraka-0.1.0-1-release.aab"),
# regardless of the app-specific prefix - versionName is only used for the git tag below;
# versionCode comes from the upload response instead, since that's the value Play accepted.
AAB_NAME_RE = re.compile(r"^.+-(?P<version_name>[\d][\w.]*)-\d+-[A-Za-z]+\.aab$")

# Fallback default release notes/tag prefix if the config file doesn't set its own - see
# play_upload_config.example.json for the per-app "default_notes" and "tag_prefix" keys.
FALLBACK_NOTES = {"en-US": "Bug fixes and improvements."}
FALLBACK_TAG_PREFIX = "v"

GREEN = "\033[32m"
RED = "\033[31m"
BOLD = "\033[1m"
RESET = "\033[0m"


def _enable_ansi_on_windows() -> None:
    # Enables ANSI/VT100 escape processing in the classic Windows console host. A no-op on
    # terminals that already support it (Windows Terminal, most POSIX shells).
    if sys.platform == "win32":
        os.system("")


def load_config(config_path: Path) -> dict:
    if not config_path.exists():
        sys.exit(
            f"Config file not found: {config_path}\n"
            "Create it from scripts/play_upload_config.example.json first - "
            "see scripts/PLAY_UPLOAD_SETUP.md."
        )
    return json.loads(config_path.read_text(encoding="utf-8"))


def build_release_bundle() -> None:
    """Runs :app:exportPlayRelease, streaming its output directly to the console.

    Builds the release bundle (app/build.gradle.kts's own renameBundleRelease task copies it
    into app/release/ under the versioned name find_default_bundle() expects) and exports its
    R8 mapping/native-symbols sidecars alongside it. Raises on a non-zero exit - a failed
    build must never fall through to uploading a stale bundle from a previous run.
    """
    if not GRADLEW.is_file():
        raise RuntimeError(f"Gradle wrapper not found at {GRADLEW}. Pass --aab or --no-build.")
    print(f"Building release bundle ({GRADLEW.name} :app:exportPlayRelease)... this can take a couple of minutes.")
    result = subprocess.run([str(GRADLEW), ":app:exportPlayRelease"], cwd=REPO_ROOT)
    if result.returncode != 0:
        raise RuntimeError(f"Gradle build failed (exit {result.returncode}). Fix the build errors above, then retry.")


# app/build.gradle.kts doesn't hold versionName/versionCode as literals (unlike a plain Android
# app) - it computes them from appMajor/appMinor/appPatch properties, each defaulting to a
# hand-maintained fallback int when no -P override is passed, plus a separately hand-bumped
# appVersionCode. These regexes bump those fallback defaults in place, which is what an
# unmodified `gradlew` invocation (no -P flags, as build_release_bundle() runs it) actually
# builds with.
_PART_PATTERN = {
    part: re.compile(
        rf'(val app{part.capitalize()} = \(project\.findProperty\("app{part.capitalize()}"\) as String\?\)'
        rf'\?\.toInt\(\) \?: )(\d+)'
    )
    for part in ("major", "minor", "patch")
}
_VERSION_CODE_PATTERN = re.compile(r"(^\s*val appVersionCode = )(\d+)(\s*$)", re.MULTILINE)


def _read_current_version(text: str) -> tuple[int, int, int, int]:
    parts = {}
    for part, pattern in _PART_PATTERN.items():
        match = pattern.search(text)
        if not match:
            raise ValueError(f"Could not find the app{part.capitalize()} default in {GRADLE_PATH}")
        parts[part] = int(match.group(2))
    code_match = _VERSION_CODE_PATTERN.search(text)
    if not code_match:
        raise ValueError(f"Could not find appVersionCode in {GRADLE_PATH}")
    return parts["major"], parts["minor"], parts["patch"], int(code_match.group(2))


def bump_version(gradle_path: Path, part: str) -> tuple[int, str]:
    """Bumps versionCode by 1 and the major/minor/patch default matching `part`, in place."""
    text = gradle_path.read_text(encoding="utf-8")
    major, minor, patch, version_code = _read_current_version(text)
    if part == "major":
        major, minor, patch = major + 1, 0, 0
    elif part == "minor":
        minor, patch = minor + 1, 0
    else:
        patch += 1
    new_code = version_code + 1

    for bump_part, pattern in _PART_PATTERN.items():
        new_value = {"major": major, "minor": minor, "patch": patch}[bump_part]
        text = pattern.sub(rf"\g<1>{new_value}", text, count=1)
    text = _VERSION_CODE_PATTERN.sub(rf"\g<1>{new_code}\g<3>", text, count=1)
    gradle_path.write_text(text, encoding="utf-8")

    new_name = f"{major}.{minor}.{patch}"
    return new_code, new_name


def prompt_bump_part() -> str | None:
    """Asks which part of the version to bump. Returns None (no bump) on a non-interactive
    stdin, since there's nobody to answer the prompt."""
    if not sys.stdin.isatty():
        return None
    answer = input(
        "Bump version before building? [major/minor/patch/none] (default: patch - "
        "minor is for a new game, per AGENTS.md): "
    ).strip().lower()
    if answer in ("none", "no", "n", "skip"):
        return None
    if answer in ("major", "minor", "patch"):
        return answer
    if answer == "":
        return "patch"
    print(f"Didn't recognize '{answer}' - building at the current version, unchanged.")
    return None


def commit_version_bump(repo_root: Path, version_name: str, version_code: int) -> None:
    subprocess.run(["git", "add", "app/build.gradle.kts"], cwd=repo_root, check=True)
    message = f"Bump version to {version_name} (versionCode {version_code})"
    result = subprocess.run(["git", "commit", "-m", message], cwd=repo_root, capture_output=True, text=True)
    if result.returncode != 0:
        print(f"Warning: could not commit version bump: {result.stderr.strip()}")


def find_default_bundle() -> Path:
    text = GRADLE_PATH.read_text(encoding="utf-8")
    try:
        major, minor, patch, version_code = _read_current_version(text)
    except ValueError as error:
        raise ValueError(f"{error}. Pass --aab.") from error
    filename = f"baraka-{major}.{minor}.{patch}-{version_code}-release.aab"
    bundle = RELEASE_DIR / filename
    if bundle.is_file():
        return bundle
    raise ValueError(
        f"Could not find {filename}. Run :app:exportPlayRelease in Android Studio, "
        "or pass --aab with the path to your signed bundle."
    )


def tag_release(aab_name: str, version_code: int, tracks: str, tag_prefix: str) -> None:
    """Tags the current commit so every published release has a permanent git marker.

    Only called after at least one track actually published. A failure here is a warning,
    not a fatal error - the release is already live on Play, so we must not raise after this.
    """
    match = AAB_NAME_RE.match(aab_name)
    version_name = match.group("version_name") if match else "unknown"
    tag = f"{tag_prefix}{version_name}-{version_code}"
    message = f"Released {version_name} (versionCode {version_code}) to Play Console track(s): {tracks}"

    status = subprocess.run(
        ["git", "status", "--porcelain"], cwd=REPO_ROOT, capture_output=True, text=True
    )
    if status.stdout.strip():
        print(
            f"Warning: working tree has uncommitted changes - tag {tag} will point at HEAD, "
            "which may not be exactly what was built into this AAB."
        )

    result = subprocess.run(
        ["git", "tag", "-a", tag, "-m", message], cwd=REPO_ROOT, capture_output=True, text=True
    )
    if result.returncode != 0:
        print(f"Warning: could not create git tag {tag}: {result.stderr.strip()}")
        return

    print(f"Tagged current commit as {tag}.")
    print(f"Push it so it isn't only local: git push origin {tag}")


def get_service(service_account_json: Path):
    if not service_account_json.exists():
        sys.exit(
            f"Service account key not found: {service_account_json}\n"
            "See scripts/PLAY_UPLOAD_SETUP.md for how to create one."
        )
    credentials = service_account.Credentials.from_service_account_file(
        str(service_account_json), scopes=SCOPES
    )
    return build("androidpublisher", "v3", credentials=credentials)


def upload_debug_file(edits, package_name, edit_id, version_code, file_type, path):
    mime_type = "text/plain" if file_type == "proguard" else "application/zip"
    print(f"Uploading {file_type} file {path.name} for versionCode {version_code}...")
    edits.deobfuscationfiles().upload(
        packageName=package_name,
        editId=edit_id,
        apkVersionCode=version_code,
        deobfuscationFileType=file_type,
        media_body=MediaFileUpload(str(path), mimetype=mime_type),
    ).execute()


def stage_release(edits, package_name, edit_id, track, version_code, release_notes, draft, rollout):
    """Builds and sends the release body for one track. Returns a short status string."""
    staged = track == "production" and rollout < 1.0
    status = "draft" if draft else ("inProgress" if staged else "completed")
    release = {"versionCodes": [str(version_code)], "status": status, "releaseNotes": release_notes}
    releases = [release]
    if staged:
        release["userFraction"] = rollout
        # Track updates replace the release list. Keep the completed Production release
        # available to users outside the staged rollout.
        current = edits.tracks().get(packageName=package_name, editId=edit_id, track=track).execute()
        for existing in current.get("releases", []):
            if existing.get("status") != "completed":
                continue
            retained_codes = [code for code in existing.get("versionCodes", []) if code != str(version_code)]
            if retained_codes:
                releases.append({**existing, "versionCodes": retained_codes})

    edits.tracks().update(
        packageName=package_name, editId=edit_id, track=track, body={"releases": releases}
    ).execute()
    return f"{rollout:.0%} rollout" if staged else status


def run_track(
    service, package_name, track, *, aab, version_code, mapping, native_symbols,
    release_notes, draft, rollout, dry_run,
):
    """Runs one track as its own Play Console edit, independent of every other track.

    If version_code is None, this call also uploads the bundle (and any debug files) and
    returns the versionCode Play assigned. Raises on any failure; the caller decides
    whether to keep going with other tracks.
    """
    edits = service.edits()
    edit = edits.insert(packageName=package_name, body={}).execute()
    edit_id = edit["id"]

    try:
        if version_code is None:
            print(f"Uploading {aab.name} ({aab.stat().st_size / 1024 / 1024:.1f} MB)...")
            media = MediaFileUpload(str(aab), mimetype="application/octet-stream")
            bundle_response = edits.bundles().upload(
                packageName=package_name, editId=edit_id, media_body=media
            ).execute()
            version_code = bundle_response["versionCode"]
            print(f"Uploaded as versionCode {version_code}")
            if mapping is not None:
                upload_debug_file(edits, package_name, edit_id, version_code, "proguard", mapping)
            if native_symbols is not None:
                upload_debug_file(edits, package_name, edit_id, version_code, "nativeCode", native_symbols)

        detail = stage_release(edits, package_name, edit_id, track, version_code, release_notes, draft, rollout)

        if dry_run:
            edits.delete(packageName=package_name, editId=edit_id).execute()
            return version_code, f"DRY RUN ({detail})"

        edits.commit(packageName=package_name, editId=edit_id).execute()
        return version_code, detail

    except Exception as error:
        try:
            edits.delete(packageName=package_name, editId=edit_id).execute()
        except Exception:
            pass
        raise RuntimeError(str(error)) from error


def print_summary(results: list[tuple[str, bool, str]]) -> None:
    print()
    print(f"{BOLD}Summary:{RESET}")
    for track, ok, detail in results:
        color = GREEN if ok else RED
        label = "OK" if ok else "FAILED"
        print(f"{color}[{label}] {track}: {detail}{RESET}")


def main():
    _enable_ansi_on_windows()
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument(
        "--aab",
        type=Path,
        help="Path to the signed .aab. If omitted in upload mode, use the versioned bundle "
        "matching app/build.gradle.kts.",
    )
    mode.add_argument(
        "--promote-version-code",
        type=int,
        help="Assign this already-uploaded versionCode to the selected tracks instead of uploading.",
    )
    mode.add_argument(
        "--attach-to-version-code",
        type=int,
        help="Upload debug files to an already-uploaded versionCode without updating any track.",
    )
    parser.add_argument(
        "--track", choices=VALID_TRACKS,
        help="Restrict to just this one track. Default: Internal, the configured Closed "
        "testing track, and Production - each attempted independently, so one track "
        "failing (e.g. Production needing country targeting) doesn't block the others.",
    )
    parser.add_argument(
        "--upload-debug-files",
        action="store_true",
        help="When uploading a bundle, export available embedded debug files to app/release/ and upload them separately.",
    )
    parser.add_argument(
        "--no-build",
        action="store_true",
        help="Skip running the Gradle release build. Use the versioned bundle already sitting "
        "in app/release/ (or --aab) instead of building a fresh one matching app/build.gradle.kts.",
    )
    bump_mode = parser.add_mutually_exclusive_group()
    bump_mode.add_argument(
        "--bump", choices=["major", "minor", "patch"],
        help="Bump the version in app/build.gradle.kts before building, and commit that change. "
        "Without this, you're prompted (unless stdin isn't interactive, or --no-build/--no-bump "
        "is given, in which case no bump happens). Per AGENTS.md: minor is for a new game, "
        "patch is for fixes/tweaks inside existing games.",
    )
    bump_mode.add_argument(
        "--no-bump", action="store_true",
        help="Build at the current version unchanged - skip the bump prompt.",
    )
    parser.add_argument("--mapping", type=Path, help="Upload this exact build's R8 mapping.txt")
    parser.add_argument("--native-symbols", type=Path, help="Upload this exact build's native debug symbols ZIP")
    parser.add_argument("--notes", help="Release notes (en-US) - overrides the default for this one upload")
    parser.add_argument(
        "--rollout",
        type=float,
        default=1.0,
        help="Production rollout fraction (greater than 0, at most 1). Testing tracks are not staged.",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Validate every track and discard - nothing is published. Without this flag, "
        "the script publishes for real.",
    )
    parser.add_argument(
        "--draft",
        action="store_true",
        help="Stage each release as a draft instead of completed/in-progress. Needed the first "
        "time a track (e.g. a brand-new closed testing track with no testers/countries set "
        "yet) hasn't been activated - Play rejects a 'completed' release on an inactive "
        "track. Finish the rollout manually in the Play Console afterward.",
    )
    parser.add_argument(
        "--config",
        type=Path,
        default=Path(__file__).parent / "play_upload_config.json",
        help="Path to the config file with package_name and service_account_json path",
    )
    args = parser.parse_args()

    attachments_only = args.attach_to_version_code is not None
    if attachments_only:
        if args.track is not None or args.notes is not None or args.draft or args.rollout != 1.0:
            parser.error("--attach-to-version-code does not take release or track options")
        if args.mapping is None and args.native_symbols is None:
            parser.error("--attach-to-version-code requires --mapping and/or --native-symbols")
    if not 0 < args.rollout <= 1:
        parser.error("--rollout must be greater than 0 and at most 1")
    if args.rollout < 1 and args.draft:
        parser.error("A staged rollout cannot be combined with --draft")
    if args.rollout < 1 and args.track not in (None, "production"):
        parser.error("--rollout only applies to the production track")
    uploading_bundle = not attachments_only and args.promote_version_code is None
    if args.upload_debug_files and not uploading_bundle:
        parser.error("--upload-debug-files requires a bundle upload; use explicit file paths for existing versions")
    if args.no_build and not uploading_bundle:
        parser.error("--no-build only applies to a bundle upload")
    if (args.bump or args.no_bump) and not uploading_bundle:
        parser.error("--bump/--no-bump only applies to a bundle upload")
    if uploading_bundle and args.aab is None:
        if not args.no_build:
            part = None if args.no_bump else (args.bump or prompt_bump_part())
            if part is not None:
                try:
                    new_code, new_name = bump_version(GRADLE_PATH, part)
                except ValueError as error:
                    parser.error(str(error))
                print(f"Bumped version to {new_name} (versionCode {new_code}).")
                commit_version_bump(REPO_ROOT, new_name, new_code)
            try:
                build_release_bundle()
            except RuntimeError as error:
                sys.exit(str(error))
        try:
            args.aab = find_default_bundle()
        except (OSError, ValueError) as error:
            parser.error(str(error))
    if args.aab is not None and not args.aab.is_file():
        parser.error(f"AAB not found: {args.aab}")

    mapping, native_symbols = args.mapping, args.native_symbols
    for path in (mapping, native_symbols):
        if path is not None and (not path.is_file() or path.stat().st_size == 0):
            parser.error(f"Debug artifact not found or empty: {path}")
    if native_symbols is not None and not is_zipfile(native_symbols):
        parser.error(f"Native debug symbols must be a ZIP: {native_symbols}")
    if args.upload_debug_files:
        artifacts = export_debug_artifacts(args.aab, RELEASE_DIR)
        report_debug_artifacts(artifacts)
        mapping = mapping or artifacts.mapping
        native_symbols = native_symbols or artifacts.native_symbols

    config = load_config(args.config)
    package_name = config["package_name"]
    service_account_json = Path(config["service_account_json"])
    default_notes = config.get("default_notes", FALLBACK_NOTES)
    tag_prefix = config.get("tag_prefix", FALLBACK_TAG_PREFIX)

    if attachments_only:
        tracks = []
    elif args.track is not None:
        tracks = [args.track]
    else:
        closed_track = config.get("closed_track", DEFAULT_CLOSED_TRACK)
        if (
            not isinstance(closed_track, str)
            or not closed_track
            or any(char.isspace() for char in closed_track)
            or closed_track.lower() in ("internal", "production", "beta")
        ):
            parser.error("closed_track must be a Closed testing track ID (default: alpha)")
        tracks = ["internal", closed_track, "production"]

    service = get_service(service_account_json)

    if attachments_only:
        edits = service.edits()
        edit = edits.insert(packageName=package_name, body={}).execute()
        edit_id = edit["id"]
        version_code = args.attach_to_version_code
        try:
            if mapping is not None:
                upload_debug_file(edits, package_name, edit_id, version_code, "proguard", mapping)
            if native_symbols is not None:
                upload_debug_file(edits, package_name, edit_id, version_code, "nativeCode", native_symbols)
            if args.dry_run:
                edits.delete(packageName=package_name, editId=edit_id).execute()
                print("DRY RUN ONLY - edit discarded. Re-run without --dry-run to keep the debug files.")
            else:
                edits.commit(packageName=package_name, editId=edit_id).execute()
                print(f"Committed debug files for versionCode {version_code}; no track was updated.")
        except Exception:
            print("Error occurred - discarding the draft edit so it doesn't linger as a stray draft.")
            try:
                edits.delete(packageName=package_name, editId=edit_id).execute()
            except Exception:
                pass
            raise
        return

    notes_en = args.notes or default_notes.get("en-US", FALLBACK_NOTES["en-US"])
    release_notes = [{"language": "en-US", "text": notes_en}]
    for lang, text in default_notes.items():
        if lang != "en-US":
            release_notes.append({"language": lang, "text": text})

    version_code = args.promote_version_code
    uploaded_new_bundle = version_code is None and args.aab is not None
    results: list[tuple[str, bool, str]] = []

    for track in tracks:
        was_uploading = version_code is None
        try:
            version_code, detail = run_track(
                service, package_name, track,
                aab=args.aab, version_code=version_code,
                mapping=mapping, native_symbols=native_symbols,
                release_notes=release_notes, draft=args.draft,
                rollout=args.rollout if track == "production" else 1.0,
                dry_run=args.dry_run,
            )
            results.append((track, True, detail))
        except Exception as error:
            results.append((track, False, str(error)))
            if was_uploading:
                # Never got a versionCode at all - nothing left for the remaining tracks to use.
                remaining = tracks[tracks.index(track) + 1:]
                results.extend((remaining_track, False, "skipped - bundle upload failed") for remaining_track in remaining)
                break

    print_summary(results)

    succeeded = [track for track, ok, _ in results if ok]
    if not args.dry_run and uploaded_new_bundle and succeeded and version_code is not None:
        tag_release(args.aab.name, version_code, ", ".join(succeeded), tag_prefix)
    elif not uploaded_new_bundle and args.promote_version_code is not None:
        print(f"(No --aab given, skipping git tag - versionCode {version_code} was already tagged on first upload.)")

    if not results or not results[0][1]:
        sys.exit(1)


if __name__ == "__main__":
    main()
