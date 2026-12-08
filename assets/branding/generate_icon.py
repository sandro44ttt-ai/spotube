import io
import os
from pathlib import Path

import resvg_py
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
BRAND = Path(__file__).resolve().parent
OUT = ROOT / "composeApp" / "src" / "androidMain" / "res"
MASTER = 2048

DEFS = """
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#16241e"/>
      <stop offset="0.55" stop-color="#0a1210"/>
      <stop offset="1" stop-color="#040807"/>
    </linearGradient>
    <radialGradient id="glow" cx="0.5" cy="0.34" r="0.52">
      <stop offset="0" stop-color="#1ed760" stop-opacity="0.30"/>
      <stop offset="0.55" stop-color="#1ed760" stop-opacity="0.09"/>
      <stop offset="1" stop-color="#1ed760" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="band" x1="0" y1="0.18" x2="0" y2="0.95">
      <stop offset="0" stop-color="#5cffa1"/>
      <stop offset="0.42" stop-color="#22e06a"/>
      <stop offset="1" stop-color="#0a8b43"/>
    </linearGradient>
    <linearGradient id="cup" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#46f68d"/>
      <stop offset="0.5" stop-color="#1ed760"/>
      <stop offset="1" stop-color="#0a6e37"/>
    </linearGradient>
    <linearGradient id="play" x1="0" y1="0" x2="0.8" y2="1">
      <stop offset="0" stop-color="#ffffff"/>
      <stop offset="1" stop-color="#d9e7df"/>
    </linearGradient>
    <linearGradient id="gloss" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#ffffff" stop-opacity="0.55"/>
      <stop offset="1" stop-color="#ffffff" stop-opacity="0"/>
    </linearGradient>
    <filter id="soft" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="3"/>
    </filter>
    <filter id="shadow" x="-25%" y="-25%" width="150%" height="160%">
      <feDropShadow dx="0" dy="14" stdDeviation="14" flood-color="#000000" flood-opacity="0.55"/>
    </filter>
    <filter id="playShadow" x="-40%" y="-40%" width="180%" height="190%">
      <feDropShadow dx="0" dy="12" stdDeviation="10" flood-color="#000000" flood-opacity="0.45"/>
    </filter>
"""

ART = """
  <g filter="url(#shadow)">
    <path d="M 239.5 619.2 A 290 290 0 1 1 784.5 619.2" fill="none"
          stroke="#061c14" stroke-width="100" stroke-linecap="round"/>
    <path d="M 239.5 619.2 A 290 290 0 1 1 784.5 619.2" fill="none"
          stroke="url(#band)" stroke-width="84" stroke-linecap="round"/>
    <path d="M 265.7 586.0 A 255 255 0 1 1 758.3 586.0" fill="none"
          stroke="#072318" stroke-width="9" stroke-linecap="round" opacity="0.55"/>
    <path d="M 254.1 427.9 A 306 306 0 0 1 445.9 255.6" fill="none"
          stroke="#ebfff2" stroke-width="8" stroke-linecap="round" opacity="0.35" filter="url(#soft)"/>

    <g>
      <rect x="130" y="535" width="160" height="310" rx="80"
            fill="url(#cup)" stroke="#061c14" stroke-width="12"/>
      <rect x="164" y="569" width="92" height="242" rx="46"
            fill="#081310" stroke="#113325" stroke-width="6"/>
      <rect x="150" y="569" width="16" height="150" rx="8"
            fill="url(#gloss)" filter="url(#soft)"/>
    </g>
    <g>
      <rect x="734" y="535" width="160" height="310" rx="80"
            fill="url(#cup)" stroke="#061c14" stroke-width="12"/>
      <rect x="768" y="569" width="92" height="242" rx="46"
            fill="#081310" stroke="#113325" stroke-width="6"/>
      <rect x="858" y="576" width="16" height="132" rx="8"
            fill="url(#gloss)" opacity="0.7" filter="url(#soft)"/>
    </g>

    <path d="M 460 500 L 460 700 L 630 600 Z" fill="url(#play)" stroke="url(#play)"
          stroke-width="18" stroke-linejoin="round" filter="url(#playShadow)"/>
  </g>
"""

MONO_MASK = """
    <mask id="mono" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024">
      <rect width="1024" height="1024" fill="#000000"/>
      <path d="M 239.5 619.2 A 290 290 0 1 1 784.5 619.2" fill="none"
            stroke="#ffffff" stroke-width="84" stroke-linecap="round"/>
      <rect x="130" y="535" width="160" height="310" rx="80" fill="#ffffff"/>
      <rect x="734" y="535" width="160" height="310" rx="80" fill="#ffffff"/>
      <rect x="164" y="569" width="92" height="242" rx="46" fill="#000000"/>
      <rect x="768" y="569" width="92" height="242" rx="46" fill="#000000"/>
      <path d="M 460 500 L 460 700 L 630 600 Z" fill="#ffffff" stroke="#ffffff"
            stroke-width="18" stroke-linejoin="round"/>
    </mask>
"""

FULL_SVG = f"""<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">
  <defs>
    <clipPath id="bgClip"><rect width="1024" height="1024" rx="230"/></clipPath>
    {DEFS}
  </defs>
  <g clip-path="url(#bgClip)">
    <rect width="1024" height="1024" fill="url(#bg)"/>
    <rect width="1024" height="1024" fill="url(#glow)"/>
  </g>
  <rect x="6" y="6" width="1012" height="1012" rx="224" fill="none"
        stroke="#4fe89a" stroke-opacity="0.16" stroke-width="4"/>
  {ART}
</svg>
"""

FOREGROUND_SVG = f"""<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">
  <defs>{DEFS}</defs>
  <g transform="translate(512 512) scale(0.84) translate(-512 -527)">
    {ART}
  </g>
</svg>
"""

MONO_SVG = f"""<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">
  <defs>{MONO_MASK}</defs>
  <rect width="1024" height="1024" fill="#ffffff" mask="url(#mono)"/>
</svg>
"""


def render(svg: str) -> Image.Image:
    data = resvg_py.svg_to_bytes(svg_string=svg, width=MASTER, height=MASTER)
    return Image.open(io.BytesIO(bytes(data))).convert("RGBA")


def save(img: Image.Image, path: Path, size: int):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.resize((size, size), Image.Resampling.LANCZOS).save(path, optimize=True)


def circular(img: Image.Image) -> Image.Image:
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, img.width - 1, img.height - 1), fill=255)
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


def main():
    full_svg_path = BRAND / "spotube-icon.svg"
    foreground_svg_path = BRAND / "spotube-icon-foreground.svg"
    mono_svg_path = BRAND / "spotube-icon-monochrome.svg"
    full_svg_path.write_text(FULL_SVG, encoding="utf-8")
    foreground_svg_path.write_text(FOREGROUND_SVG, encoding="utf-8")
    mono_svg_path.write_text(MONO_SVG, encoding="utf-8")

    full = render(FULL_SVG)
    round_full = circular(full)
    foreground = render(FOREGROUND_SVG)
    mono = render(MONO_SVG)

    save(full, BRAND / "icon-full.png", 1024)
    save(foreground, BRAND / "icon-foreground.png", 1024)
    save(mono, BRAND / "icon-monochrome.png", 1024)
    save(full, BRAND / "icon-preview.png", 512)

    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    fg_densities = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
    for name, px in densities.items():
        save(full, OUT / f"mipmap-{name}" / "ic_launcher.png", px)
        save(round_full, OUT / f"mipmap-{name}" / "ic_launcher_round.png", px)
    for name, px in fg_densities.items():
        save(foreground, OUT / f"mipmap-{name}" / "ic_launcher_foreground.png", px)
        save(mono, OUT / f"mipmap-{name}" / "ic_launcher_monochrome.png", px)
    save(full, ROOT / "composeApp" / "src" / "androidMain" / "ic_launcher-playstore.png", 512)
    print("icon assets written")


if __name__ == "__main__":
    main()
