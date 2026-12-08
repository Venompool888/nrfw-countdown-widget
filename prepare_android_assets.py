"""Optional local asset-extraction helper for nrfw-widget-app.

Optimized mobile fonts and art PNGs are already committed under app/src/main/assets/,
so this script is not required to build the repository.
"""
from __future__ import annotations

import shutil
import sys
from pathlib import Path

sys.dont_write_bytecode = True

from PIL import Image, ImageDraw

KIT_ROOT = Path(__file__).resolve().parents[1]
SRC_ASSETS = KIT_ROOT / "assets"
APP_MAIN = Path(__file__).resolve().parent / "app" / "src" / "main"
DST_FONTS = APP_MAIN / "assets" / "fonts"
DST_ART = APP_MAIN / "assets" / "art"
DST_RES = APP_MAIN / "res"


def resize_max_width(src: Path, dst: Path, max_w: int, fmt: str = "PNG") -> None:
    with Image.open(src) as im:
        out = im.convert("RGB") if fmt == "JPEG" else im.convert("RGBA")
        if out.width > max_w:
            new_h = max(1, round(out.height * (max_w / out.width)))
            out = out.resize((max_w, new_h), Image.Resampling.LANCZOS)
        if fmt == "JPEG":
            out.save(dst, format="JPEG", quality=92, optimize=True)
        else:
            out.save(dst, format="PNG", optimize=True)


def build_launcher_icons() -> None:
    src_icon = Image.open(SRC_ASSETS / "icons" / "app_icon_many_hands.png").convert("RGBA")
    sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, dim in sizes.items():
        mdir = DST_RES / folder
        mdir.mkdir(parents=True, exist_ok=True)

        # Standard rounded-square obsidian launcher icon
        sq = Image.new("RGBA", (dim, dim), (15, 13, 14, 255))
        pad = round(dim * 0.1)
        fg = src_icon.resize((dim - 2 * pad, dim - 2 * pad), Image.Resampling.LANCZOS)
        sq.paste(fg, (pad, pad), fg)
        sq.save(mdir / "ic_launcher.png")

        # Circular launcher icon
        rnd = Image.new("RGBA", (dim, dim), (0, 0, 0, 0))
        mask = Image.new("L", (dim, dim), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, dim - 1, dim - 1), fill=255)
        rnd.paste(sq, (0, 0), mask)
        rnd.save(mdir / "ic_launcher_round.png")


def main() -> None:
    DST_FONTS.mkdir(parents=True, exist_ok=True)
    DST_ART.mkdir(parents=True, exist_ok=True)

    fonts = [
        "NotoSerifSC-Bold.otf",
        "FrizQuadrataStd-Bold.otf",
        "FrizQuadrataStd-Medium.otf",
        "MarcellusSC-Regular.otf",
        "Arcon-Regular.otf",
        "Inconsolata-Regular.ttf",
    ]
    for fn in fonts:
        shutil.copy2(SRC_ASSETS / "fonts" / fn, DST_FONTS / fn)

    # Exact art copies
    direct_copies = [
        (SRC_ASSETS / "fonts" / "textures" / "uiGoldFontMaterial.png", DST_ART / "uiGoldFontMaterial.png"),
        (SRC_ASSETS / "icons" / "app_icon_many_hands.png", DST_ART / "app_icon_many_hands.png"),
        (SRC_ASSETS / "icons" / "CerimWhispersMapIcon.png", DST_ART / "CerimWhispersMapIcon.png"),
        (SRC_ASSETS / "icons" / "uiHardcoreEmblemDeath.png", DST_ART / "uiHardcoreEmblemDeath.png"),
        (SRC_ASSETS / "icons" / "uiBountyHourGlass.png", DST_ART / "uiBountyHourGlass.png"),
        (SRC_ASSETS / "logos" / "steam_logo_together.png", DST_ART / "steam_logo_together.png"),
        (SRC_ASSETS / "logos" / "uiNRFTWlogoFireSpark.png", DST_ART / "uiNRFTWlogoFireSpark.png"),
        (SRC_ASSETS / "ornaments" / "uiOrnamentTopCentre.png", DST_ART / "uiOrnamentTopCentre.png"),
        (SRC_ASSETS / "ornaments" / "uiOrnamentBottomCentre.png", DST_ART / "uiOrnamentBottomCentre.png"),
        (SRC_ASSETS / "ornaments" / "uiBoonScreenTitleOrnament.png", DST_ART / "uiBoonScreenTitleOrnament.png"),
        (SRC_ASSETS / "ornaments" / "uiBurnScreenHeaderTitleUnderline.png", DST_ART / "uiBurnScreenHeaderTitleUnderline.png"),
    ]
    for src, dst in direct_copies:
        shutil.copy2(src, dst)

    # Downscaled sharp copies for fast mobile Bitmap rendering & small APK
    resized_copies = [
        (SRC_ASSETS / "icons" / "uiLoadingImage.png", DST_ART / "uiLoadingImage.png", 512, "PNG"),
        (SRC_ASSETS / "icons" / "uiPathOfTormentIcon.png", DST_ART / "uiPathOfTormentIcon.png", 384, "PNG"),
        (SRC_ASSETS / "logos" / "logo_nrftw_wide_1line.png", DST_ART / "logo_nrftw_wide_1line.png", 1100, "PNG"),
        (SRC_ASSETS / "logos" / "logo_nrftw_wide_2line.png", DST_ART / "logo_nrftw_wide_2line.png", 900, "PNG"),
        (SRC_ASSETS / "logos" / "logo_nrftw_wide_inline.png", DST_ART / "logo_nrftw_wide_inline.png", 1100, "PNG"),
        (SRC_ASSETS / "logos" / "logo_breach_trimmed.png", DST_ART / "logo_breach_trimmed.png", 512, "PNG"),
        (SRC_ASSETS / "icons" / "uiMainMenuWheel.png", DST_ART / "uiMainMenuWheel.png", 512, "PNG"),
        (SRC_ASSETS / "icons" / "uiDeathScreenHandOrnaments.png", DST_ART / "uiDeathScreenHandOrnaments.png", 800, "PNG"),
        (SRC_ASSETS / "backgrounds" / "uiPopupWindowBackground.png", DST_ART / "uiPopupWindowBackground.png", 800, "PNG"),
        (SRC_ASSETS / "backgrounds" / "steam_library_hero.jpg", DST_ART / "steam_library_hero.jpg", 1080, "JPEG"),
        (SRC_ASSETS / "ornaments" / "uiWickedDivider.png", DST_ART / "uiWickedDivider.png", 900, "PNG"),
    ]
    for src, dst, max_w, fmt in resized_copies:
        resize_max_width(src, dst, max_w, fmt)

    build_launcher_icons()
    print("Prepared Android assets and launcher mipmaps cleanly.")


if __name__ == "__main__":
    main()
