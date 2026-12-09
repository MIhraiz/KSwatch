"""Adds the repository's assets/ folder to the site, so pages and README.MD share one copy of the images."""

from pathlib import Path

from mkdocs.structure.files import File

ASSETS = Path(__file__).resolve().parent.parent / "assets"


def on_files(files, config):
    for path in sorted(ASSETS.rglob("*")):
        if path.is_file():
            files.append(
                File(
                    path.relative_to(ASSETS.parent).as_posix(),
                    src_dir=str(ASSETS.parent),
                    dest_dir=config["site_dir"],
                    use_directory_urls=config["use_directory_urls"],
                )
            )
    return files
