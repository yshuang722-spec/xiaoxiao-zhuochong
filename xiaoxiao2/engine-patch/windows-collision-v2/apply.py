#!/usr/bin/env python3
"""Materialize the Windows collision overlay into a new helper directory."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import shutil

MODIFIED = {
    "index.html", "main.js", "preload.js", "renderer.js", "sprite.js", "collision-link.cjs",
}
ADDED = {"collision-frame.js", "flight-presenter.cjs", "flight-presenter.cs"}
TESTS = {"collision-original.test.cjs", "collision-relative.test.cjs"}


def normalized(path):
    return path.read_text(encoding="utf-8").encode("utf-8")


def check(data, expected, message):
    if sha256(data).hexdigest() != expected:
        raise ValueError(message)


def build(source, target):
    kit = Path(__file__).resolve().parent
    source = source.resolve(strict=True)
    target = target.resolve()
    if not source.is_dir() or target.exists() or target.is_relative_to(source):
        raise ValueError("Choose a new output directory outside the source helper.")
    manifest = json.loads((kit / "patch.json").read_text(encoding="utf-8"))
    if manifest["format"] != 1 or set(manifest["files"]) != MODIFIED or set(manifest["adds"]) != ADDED:
        raise ValueError("Unexpected patch manifest.")
    if (source / "flight-presenter.exe").exists():
        raise ValueError("Refusing an existing native executable; compile it from reviewed source after building.")
    raw_dependencies = {
        "role-traits.js": "985a0dbc1de4845e49f4781200571506a34844a2d3ce6dbfd1d94e00cca924f4",
        "canvas-layout.js": "d6d61e288ac733d161d43182c0cd073a1665a0ac033e5b62266c176adec41529",
        "playback-guard.js": "d2f9bc9903357f4f849817a89d20fbbab8f4ea2b13c8ec0d8d92b1442d32c768",
        "shared-core.js": "fc92da165268be1c6da952d81806f3d145c62c9357c528aa913396332663e6bf",
    }
    for name, expected in raw_dependencies.items():
        check((source / name).read_bytes(), expected, f"Incompatible release dependency: {name}")
    if any(entry.is_symlink() for entry in source.iterdir()):
        raise ValueError("Use an ordinary unlinked copy of the release helper.")
    overlay = {}
    for name, patch in manifest["files"].items():
        data = normalized(source / name)
        check(data, patch["base"], f"Incompatible release file: {name}")
        lines = data.decode().splitlines(keepends=True)
        for edit in reversed(patch["edits"]):
            at, remove = edit["at"], edit["remove"]
            lines[at:at + remove] = edit["insert"]
        output = "".join(lines).encode("utf-8")
        check(output, patch["result"], f"Wrong patched digest: {name}")
        overlay[name] = output
    for name, expected in manifest["adds"].items():
        if (source / name).exists():
            raise ValueError(f"Existing overlay files: {name}")
        data = normalized(kit / name)
        check(data, expected, f"Bad overlay source digest: {name}")
        overlay[name] = data
    for name in TESTS:
        overlay[name] = (kit / name).read_bytes()
    target.mkdir()
    for entry in source.iterdir():
        if entry.is_file() and entry.name not in overlay:
            shutil.copyfile(entry, target / entry.name)
    for name, data in overlay.items():
        (target / name).write_bytes(data)
    print(f"Built {len(overlay)} verified files in {target}")


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("source", type=Path, help="Clean public v1.1.0 electron-helper directory")
    cli.add_argument("output", type=Path, help="New output directory, never the installed helper")
    args = cli.parse_args()
    try:
        build(args.source, args.output)
    except (OSError, ValueError, KeyError) as error:
        cli.exit(1, f"{error}\n")
