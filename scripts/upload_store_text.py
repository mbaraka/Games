#!/usr/bin/env python3
"""
Syncs Play Store listing text (title, short description, full description) between
store-assets/store_listing.json and the live Play Console listing, using the same service
account as upload_to_play.py / upload_store_listing.py.

store_listing.json holds one entry per language, e.g.:
    {
      "en-US": {"title": "...", "shortDescription": "...", "fullDescription": "..."},
      "ar": {...},
      "ur": {...}
    }

Usage:
    python scripts/upload_store_text.py --pull          # overwrite the local file from Play
    python scripts/upload_store_text.py                 # publish the local file to Play
    python scripts/upload_store_text.py --dry-run        # validate and discard, nothing changes
    python scripts/upload_store_text.py --language en-US  # only that one language

Publishing is for real by default - no flag needed. Pass --dry-run to validate and discard
instead. Each language is applied to the same edit; if one is rejected (e.g. over Play's length
limits) none of them commit, since a single edit either commits whole or not at all.
"""

import argparse
import json
import sys
from pathlib import Path

from upload_to_play import get_service, load_config

REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_FILE = REPO_ROOT / "store-assets" / "store_listing.json"
FIELDS = ("title", "shortDescription", "fullDescription")

GREEN = "\033[32m"
RED = "\033[31m"
BOLD = "\033[1m"
RESET = "\033[0m"


def print_summary(results: list[tuple[str, bool, str]]) -> None:
    print()
    print(f"{BOLD}Summary:{RESET}")
    for language, ok, detail in results:
        color = GREEN if ok else RED
        status = "OK" if ok else "FAILED"
        print(f"{color}[{status}] {language}: {detail}{RESET}")


def pull(service, package_name, file_path: Path) -> None:
    edits = service.edits()
    edit = edits.insert(packageName=package_name, body={}).execute()
    edit_id = edit["id"]
    try:
        listings = edits.listings().list(packageName=package_name, editId=edit_id).execute()
        data = {
            listing["language"]: {field: listing.get(field, "") for field in FIELDS}
            for listing in listings.get("listings", [])
        }
    finally:
        edits.delete(packageName=package_name, editId=edit_id).execute()

    file_path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Pulled {len(data)} language(s) into {file_path}")


def push(service, package_name, file_path: Path, languages: list[str] | None, dry_run: bool) -> None:
    if not file_path.is_file():
        sys.exit(f"{file_path} not found - run --pull first, or create it by hand.")
    data = json.loads(file_path.read_text(encoding="utf-8"))

    selected = languages or list(data.keys())
    missing = [language for language in selected if language not in data]
    if missing:
        sys.exit(f"Not in {file_path}: {', '.join(missing)}")

    edits = service.edits()
    edit = edits.insert(packageName=package_name, body={}).execute()
    edit_id = edit["id"]

    results: list[tuple[str, bool, str]] = []
    try:
        for language in selected:
            entry = data[language]
            body = {field: entry.get(field, "") for field in FIELDS}
            edits.listings().update(
                packageName=package_name, editId=edit_id, language=language, body=body
            ).execute()
            results.append((language, True, "staged"))

        if dry_run:
            edits.delete(packageName=package_name, editId=edit_id).execute()
            print_summary(results)
            print("\nDRY RUN ONLY - edit discarded, nothing changed on Play.")
            return

        edits.commit(packageName=package_name, editId=edit_id).execute()
        results = [(language, True, "published") for language, _, _ in results]
    except Exception as error:
        try:
            edits.delete(packageName=package_name, editId=edit_id).execute()
        except Exception:
            pass
        results = [(language, False, str(error)) for language in selected]

    print_summary(results)
    if not all(ok for _, ok, _ in results):
        sys.exit(1)


def main():
    if sys.platform == "win32":
        import os
        os.system("")  # enable ANSI escapes on the classic Windows console host

    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument(
        "--pull", action="store_true",
        help="Overwrite --file with the current live listing text instead of publishing.",
    )
    parser.add_argument("--language", action="append", help="Only this language (repeatable). Default: every language in the file.")
    parser.add_argument("--file", type=Path, default=DEFAULT_FILE, help=f"Listing text JSON file (default: {DEFAULT_FILE})")
    parser.add_argument("--dry-run", action="store_true", help="Validate and discard - nothing changes on Play.")
    parser.add_argument(
        "--config", type=Path, default=Path(__file__).parent / "play_upload_config.json",
        help="Path to the config file with package_name and service_account_json path",
    )
    args = parser.parse_args()
    if args.pull and (args.language or args.dry_run):
        parser.error("--pull does not take --language or --dry-run")

    config = load_config(args.config)
    package_name = config["package_name"]
    service_account_json = Path(config["service_account_json"])
    service = get_service(service_account_json)

    if args.pull:
        pull(service, package_name, args.file)
    else:
        push(service, package_name, args.file, args.language, args.dry_run)


if __name__ == "__main__":
    main()
