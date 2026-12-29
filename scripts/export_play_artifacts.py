#!/usr/bin/env python3
"""Export Play Console debug artifacts from the exact AAB they belong to."""

import argparse
import re
import shutil
from dataclasses import dataclass
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile

RELEASE_DIR = Path(__file__).resolve().parent.parent / "app" / "release"
MAPPING_ENTRY = "BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map"
NATIVE_PREFIX = "BUNDLE-METADATA/com.android.tools.build.debugsymbols/"
NATIVE_ENTRY = re.compile(r"(?:armeabi-v7a|arm64-v8a|x86|x86_64|riscv64)/[\w.+-]+\.so(?:\.(?:dbg|sym))?")


@dataclass(frozen=True)
class DebugArtifacts:
    mapping: Path | None
    native_symbols: Path | None


def export_debug_artifacts(aab: Path, output_dir: Path) -> DebugArtifacts:
    output_dir.mkdir(parents=True, exist_ok=True)
    mapping = None
    native_symbols = None
    # Stage the extracted files so corrupt ZIP members don't leave partial sidecars behind.
    with ZipFile(aab) as bundle, TemporaryDirectory(dir=output_dir) as temp:
        temp_dir = Path(temp)
        entries = {info.filename: info for info in bundle.infolist() if not info.is_dir() and info.file_size > 0}
        if MAPPING_ENTRY in entries:
            filename = f"{aab.stem}-mapping.txt"
            staged = temp_dir / filename
            with bundle.open(entries[MAPPING_ENTRY]) as source, staged.open("wb") as destination:
                shutil.copyfileobj(source, destination)
            mapping = output_dir / filename

        native_entries = {
            name[len(NATIVE_PREFIX):]: info
            for name, info in entries.items()
            if name.startswith(NATIVE_PREFIX) and NATIVE_ENTRY.fullmatch(name[len(NATIVE_PREFIX):])
        }
        if native_entries:
            filename = f"{aab.stem}-native-debug-symbols.zip"
            staged = temp_dir / filename
            with ZipFile(staged, "w", compression=ZIP_DEFLATED) as symbols:
                for relative_name, info in sorted(native_entries.items()):
                    with bundle.open(info) as source, symbols.open(relative_name, "w", force_zip64=True) as destination:
                        shutil.copyfileobj(source, destination)
            native_symbols = output_dir / filename

        for path in (mapping, native_symbols):
            if path is not None:
                (temp_dir / path.name).replace(path)
    return DebugArtifacts(mapping, native_symbols)


def report_debug_artifacts(artifacts: DebugArtifacts) -> None:
    if artifacts.mapping:
        print(f"R8 mapping: {artifacts.mapping}")
    else:
        print("No R8 mapping found in this AAB.")
    if artifacts.native_symbols:
        print(f"Native debug symbols: {artifacts.native_symbols}")
    else:
        print("No native debug symbols found in this AAB. Already-stripped libraries cannot be recovered from it.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--aab", type=Path, required=True, help="Path to the exact release AAB")
    parser.add_argument("--output-dir", type=Path, default=RELEASE_DIR)
    parser.add_argument("--copy-aab", action="store_true", help="Copy the input AAB into the output folder too")
    args = parser.parse_args()
    if not args.aab.is_file():
        parser.error(f"AAB not found: {args.aab}")

    artifacts = export_debug_artifacts(args.aab, args.output_dir)
    report_debug_artifacts(artifacts)
    if args.copy_aab:
        target = args.output_dir / args.aab.name
        if args.aab.resolve() != target.resolve():
            shutil.copy2(args.aab, target)
        print(f"App bundle: {target}")


if __name__ == "__main__":
    main()
