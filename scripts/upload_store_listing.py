#!/usr/bin/env python3
"""
Uploads store-listing graphics (icon, feature graphic, phone screenshots) to Google Play
using the Play Developer API - the same service account already used by upload_to_play.py.

By default this looks in store-assets/ (this repo's convention - unlike some sibling
projects, assets aren't kept in a per-version subfolder) and uploads whatever it finds there:
app_icon_512.png, feature_graphic_1024x500.png, and screenshots/*.png (sorted by filename,
replacing any existing phone screenshots on Play).

Usage:
    python scripts/upload_store_listing.py
    python scripts/upload_store_listing.py --dry-run
    python scripts/upload_store_listing.py --assets-dir store-assets --language en-US

This publishes for real by default - no flag needed. Pass --dry-run to validate and discard
instead (nothing changes on Play).
"""

import argparse
import sys
from pathlib import Path

from googleapiclient.http import MediaFileUpload
from upload_to_play import get_service, load_config

REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_ASSETS_DIR = REPO_ROOT / "store-assets"

GREEN = "\033[32m"
RED = "\033[31m"
BOLD = "\033[1m"
RESET = "\033[0m"


def upload_image(edits, package_name, edit_id, language, image_type, path) -> str:
    edits.images().deleteall(
        packageName=package_name, editId=edit_id, language=language, imageType=image_type
    ).execute()
    media = MediaFileUpload(str(path), mimetype="image/png")
    edits.images().upload(
        packageName=package_name, editId=edit_id, language=language, imageType=image_type, media_body=media
    ).execute()
    return path.name


def upload_screenshots(edits, package_name, edit_id, language, screenshots_dir) -> list[str]:
    files = sorted(p for p in screenshots_dir.glob("*.png"))
    if not files:
        return []
    edits.images().deleteall(
        packageName=package_name, editId=edit_id, language=language, imageType="phoneScreenshots"
    ).execute()
    for path in files:
        media = MediaFileUpload(str(path), mimetype="image/png")
        edits.images().upload(
            packageName=package_name, editId=edit_id, language=language,
            imageType="phoneScreenshots", media_body=media,
        ).execute()
    return [path.name for path in files]


def print_summary(results: list[tuple[str, bool, str]]) -> None:
    print()
    print(f"{BOLD}Summary:{RESET}")
    for label, ok, detail in results:
        color = GREEN if ok else RED
        status = "OK" if ok else "FAILED"
        print(f"{color}[{status}] {label}: {detail}{RESET}")


def main():
    if sys.platform == "win32":
        import os
        os.system("")  # enable ANSI escapes on the classic Windows console host

    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument(
        "--assets-dir", type=Path, default=DEFAULT_ASSETS_DIR,
        help=f"Folder containing app_icon_512.png, feature_graphic_1024x500.png, and "
        f"screenshots/. Default: {DEFAULT_ASSETS_DIR}",
    )
    parser.add_argument("--language", default="en-US", help="Store listing language (default: en-US)")
    parser.add_argument(
        "--dry-run", action="store_true",
        help="Validate and discard - nothing changes on Play. Without this flag, uploads for real.",
    )
    parser.add_argument(
        "--config", type=Path, default=Path(__file__).parent / "play_upload_config.json",
        help="Path to the config file with package_name and service_account_json path",
    )
    args = parser.parse_args()

    if not args.assets_dir.is_dir():
        parser.error(f"No such folder: {args.assets_dir}")

    config = load_config(args.config)
    package_name = config["package_name"]
    service_account_json = Path(config["service_account_json"])
    service = get_service(service_account_json)

    edits = service.edits()
    edit = edits.insert(packageName=package_name, body={}).execute()
    edit_id = edit["id"]

    results: list[tuple[str, bool, str]] = []
    try:
        icon = args.assets_dir / "app_icon_512.png"
        if icon.is_file():
            name = upload_image(edits, package_name, edit_id, args.language, "icon", icon)
            results.append(("icon", True, name))
        else:
            results.append(("icon", False, f"not found: {icon}"))

        feature_graphic = args.assets_dir / "feature_graphic_1024x500.png"
        if feature_graphic.is_file():
            name = upload_image(edits, package_name, edit_id, args.language, "featureGraphic", feature_graphic)
            results.append(("featureGraphic", True, name))
        else:
            results.append(("featureGraphic", False, f"not found: {feature_graphic}"))

        screenshots_dir = args.assets_dir / "screenshots"
        if screenshots_dir.is_dir():
            names = upload_screenshots(edits, package_name, edit_id, args.language, screenshots_dir)
            if names:
                results.append(("phoneScreenshots", True, f"{len(names)} file(s): {', '.join(names)}"))
            else:
                results.append(("phoneScreenshots", False, f"no .png files in {screenshots_dir}"))
        else:
            results.append(("phoneScreenshots", False, f"not found: {screenshots_dir}"))

        if args.dry_run:
            edits.delete(packageName=package_name, editId=edit_id).execute()
        else:
            edits.commit(packageName=package_name, editId=edit_id).execute()
    except Exception as error:
        results.append(("edit", False, str(error)))
        try:
            edits.delete(packageName=package_name, editId=edit_id).execute()
        except Exception:
            pass

    print_summary(results)
    if args.dry_run:
        print("\nDRY RUN ONLY - edit discarded, nothing changed on Play.")

    if not all(ok for _, ok, _ in results):
        sys.exit(1)


if __name__ == "__main__":
    main()
