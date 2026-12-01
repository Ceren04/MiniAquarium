#!/usr/bin/env python3
"""Bakes a TrueType/OpenType font into a libGDX bitmap font (.fnt text file + .png page).

The game draws all text with baked bitmap fonts (see game/core/ui/UiFonts.java). To use
Nunito Sans, as the UI design guidelines ask:

  1. Download "Nunito Sans" from https://fonts.google.com/specimen/Nunito+Sans (free, OFL).
  2. Run from the project folder (needs Python 3 and Pillow: pip install pillow):

       python tools/bake_font.py NunitoSans-Regular.ttf assets/fonts/nunito-sans-regular
       python tools/bake_font.py NunitoSans-Bold.ttf    assets/fonts/nunito-sans-bold

     For the variable font file (NunitoSans[YTLC,opsz,wdth,wght].ttf) add --weight 400 / 700.

  3. Start the game: UiFonts picks the files up by itself. Without them, Poppins Bold is used.

The font is baked at 64 px; the game always draws it smaller, so text stays sharp.
"""
import argparse
import os
import sys

from PIL import Image, ImageDraw, ImageFont

SIZE = 64
PAD = 3            # empty pixels around every glyph, so mipmaps do not bleed
PAGE_WIDTH = 1024
# Printable ASCII, Latin-1, the German and Turkish letters, and the signs the games use.
CHARS = (
    [chr(c) for c in range(32, 127)]
    + [chr(c) for c in range(160, 256)]
    + list("ĞğİıŞşŒœŠšŽžŸ€–—‘’“”•…√·²³½¼¾×÷−")
)


def bake(font_path, out_base, weight=None):
    font = ImageFont.truetype(font_path, SIZE)
    if weight is not None:
        try:
            font.set_variation_by_axes([weight if a.get("name", b"") in (b"Weight", "Weight") else a["default"]
                                        for a in font.get_variation_axes()])
        except (OSError, AttributeError):
            print("note: the font has no weight axis; --weight ignored", file=sys.stderr)
    ascent, descent = font.getmetrics()
    line_height = ascent + descent

    glyphs = []
    for ch in CHARS:
        if font.getmask(ch).getbbox() is None and ch != " ":
            continue  # the font has no picture for this character
        left, top, right, bottom = font.getbbox(ch)
        advance = round(font.getlength(ch))
        glyphs.append((ch, left, top, right, bottom, advance))

    # Pack the glyphs row by row.
    x = y = PAD
    row = 0
    places = []
    for ch, left, top, right, bottom, advance in glyphs:
        w, h = max(0, right - left), max(0, bottom - top)
        if x + w + PAD > PAGE_WIDTH:
            x = PAD
            y += row + PAD * 2
            row = 0
        places.append((x, y))
        x += w + PAD * 2
        row = max(row, h)
    page_height = 1
    while page_height < y + row + PAD:
        page_height *= 2

    page = Image.new("RGBA", (PAGE_WIDTH, page_height), (255, 255, 255, 0))
    lines = []
    for (ch, left, top, right, bottom, advance), (px, py) in zip(glyphs, places):
        w, h = max(0, right - left), max(0, bottom - top)
        if w and h:
            mask = Image.new("L", (w, h), 0)
            ImageDraw.Draw(mask).text((-left, -top), ch, font=font, fill=255)
            white = Image.new("RGBA", (w, h), (255, 255, 255, 255))
            white.putalpha(mask)
            page.paste(white, (px, py))
        lines.append(
            f"char id={ord(ch)} x={px} y={py} width={w} height={h} xoffset={left} yoffset={top} "
            f"xadvance={advance} page=0 chnl=15"
        )

    name = os.path.basename(out_base)
    os.makedirs(os.path.dirname(out_base) or ".", exist_ok=True)
    page.save(out_base + ".png")
    family = " ".join(font.getname())
    with open(out_base + ".fnt", "w", encoding="utf-8") as fnt:
        fnt.write(f'info face="{family}" size={SIZE} bold=0 italic=0 charset="" unicode=1 stretchH=100 '
                  f"smooth=1 aa=1 padding=0,0,0,0 spacing=0,0\n")
        fnt.write(f"common lineHeight={line_height} base={ascent} scaleW={PAGE_WIDTH} scaleH={page_height} "
                  f"pages=1 packed=0\n")
        fnt.write(f'page id=0 file="{name}.png"\n')
        fnt.write(f"chars count={len(lines)}\n")
        fnt.write("\n".join(lines) + "\n")
    print(f"{out_base}.fnt: {len(lines)} characters, page {PAGE_WIDTH} x {page_height}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("font", help="the .ttf or .otf file")
    parser.add_argument("out", help="output path without extension, e.g. assets/fonts/nunito-sans-bold")
    parser.add_argument("--weight", type=float, help="weight for variable fonts, e.g. 400 or 700")
    args = parser.parse_args()
    bake(args.font, args.out, args.weight)
