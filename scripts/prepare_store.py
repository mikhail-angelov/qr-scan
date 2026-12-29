"""Export reviewed store files and local submission ZIPs. Build locally without submitting anything."""

import json
import shutil
import subprocess
from html import escape
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
BUILD = ROOT / "app/build"
META = ROOT / "fastlane/metadata/android"
OUT = ROOT / "build/publish"
POLICY = ROOT / "docs/privacy/index.html"
LOCALES = ("ru-RU", "en-US")


def policy_page():
    sections = []
    for lang, folder, title in (
        ("ru", "raw-ru", "Политика конфиденциальности"),
        ("en", "raw", "Privacy policy"),
    ):
        text = (ROOT / "app/src/main/res" / folder / "privacy.txt").read_text(encoding="utf-8")
        sections.append(f'<section id="{lang}" lang="{lang}"><h1>{title}</h1>')
        paragraphs = text.strip().split("\n\n")
        for index, block in enumerate(paragraphs):
            heading, _, body = escape(block).rpartition("\n")
            if heading:
                anchor = f' id="rights-{lang}"' if index == len(paragraphs) - 1 else ""
                sections.append(f"<h2{anchor}>{heading}</h2>")
            sections.append(f"<p>{body}</p>")
        sections.append("</section>")
    template = (ROOT / "store/privacy.html").read_text(encoding="utf-8")
    POLICY.parent.mkdir(parents=True, exist_ok=True)
    POLICY.write_text(template.replace("<!-- policy -->", "\n".join(sections)), encoding="utf-8")


def export_listing(locale, version_code):
    listing = META / locale
    fields = {"title.txt": 30, "short_description.txt": 80, "full_description.txt": 4000,
              f"changelogs/{version_code}.txt": 500}
    for name, limit in fields.items():
        value = (listing / name).read_text(encoding="utf-8").strip()
        if not 0 < len(value) <= limit:
            raise ValueError(f"{locale}/{name} must contain 1–{limit} characters")

    images = listing / "images"
    (images / "phoneScreenshots").mkdir(parents=True, exist_ok=True)
    files = [listing / name for name in fields]
    for name in ("icon", "featureGraphic", "01", "02", "03", "04"):
        source = BUILD / "store" / locale / f"{name}.png"
        target = (images / "phoneScreenshots" if name.isdigit() else images) / source.name
        shutil.copyfile(source, target)
        files.append(target)
    return files


def write_russian_listing(store, version, apk, files):
    output = OUT / f"QR-Scan-{version}-{store}-RU.zip"
    with ZipFile(output, "w", ZIP_DEFLATED) as archive:
        archive.write(apk, "app-release.apk")
        archive.write(ROOT / "store" / f"{store}.md", f"{store}.md")
        archive.write(POLICY, "privacy/index.html")
        for path in files:
            if path.parent.name == "phoneScreenshots":
                target = f"phoneScreenshots/{path.name}"
                if store == "RuStore":
                    archive.write(path, target)
                    continue
                png = subprocess.check_output([
                    "ffmpeg", "-nostdin", "-v", "error", "-i", str(path),
                    "-vf", "scale=450:800:flags=lanczos", "-pix_fmt", "rgb24",
                    "-frames:v", "1", "-f", "image2pipe", "-vcodec", "png", "-",
                ])
                archive.writestr(target, png)
            elif path.parent.name == "changelogs":
                archive.write(path, "new_features.txt")
            elif path.name != "featureGraphic.png":
                archive.write(path, path.name)
    return output


def main():
    subprocess.run([
        "./gradlew", ":app:testDebugUnitTest", "--rerun", ":app:lintRelease",
        ":app:assembleRelease", ":app:bundleRelease", "--console=plain",
    ], cwd=ROOT, check=True)
    directory = BUILD / "outputs/apk/release"
    apk, = json.loads((directory / "output-metadata.json").read_text())["elements"]
    if apk["outputFile"] != "app-release.apk":
        raise ValueError("Build a signed local release before preparing store submissions")
    version = apk["versionName"]
    bundle = BUILD / "outputs/bundle/release/app-release.aab"
    with ZipFile(bundle) as archive:
        if not any(path.startswith("META-INF/") and path.endswith(".SF") for path in archive.namelist()):
            raise ValueError("Missing bundle signature")
    OUT.mkdir(parents=True, exist_ok=True)
    policy_page()
    files = {lang: export_listing(lang, apk["versionCode"]) for lang in LOCALES}
    signed_apk = directory / apk["outputFile"]
    huawei = write_russian_listing("AppGallery", version, signed_apk, files["ru-RU"])
    rustore = write_russian_listing("RuStore", version, signed_apk, files["ru-RU"])
    play = OUT / f"QR-Scan-{version}-Google-Play.zip"
    with ZipFile(play, "w", ZIP_DEFLATED) as archive:
        archive.write(bundle, "app-release.aab")
        archive.write(ROOT / "store/GooglePlay.md", "GooglePlay.md")
        archive.write(POLICY, "privacy/index.html")
        for listing in files.values():
            for path in listing:
                archive.write(path, path.relative_to(ROOT))
    print(huawei, rustore, play, POLICY, sep="\n")


if __name__ == "__main__":
    main()
