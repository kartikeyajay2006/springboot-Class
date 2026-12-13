"""Generate README artwork with Python 3.10+ and Pillow.

Run: python docs/assets/generate_banner.py
Set README_FONT_DIR if DejaVu, Liberation or Noto fonts are installed elsewhere.
"""

import math
import os
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


OUTPUT = Path(__file__).resolve().parent
WIDTH, HEIGHT = 1200, 440
BACKGROUND = (10, 16, 29)
INK = (237, 243, 252)
MUTED = (151, 167, 190)
LIME = (196, 248, 99)
BLUE = (153, 180, 255)


def font(size, bold=False, mono=False):
    """Find portable fonts; fail explicitly instead of producing broken artwork."""
    if mono:
        filenames = ["DejaVuSansMono.ttf", "LiberationMono-Regular.ttf",
                     "NotoSansMono-Regular.ttf"]
    elif bold:
        filenames = ["DejaVuSans-Bold.ttf", "LiberationSans-Bold.ttf",
                     "NotoSans-Bold.ttf"]
    else:
        filenames = ["DejaVuSans.ttf", "LiberationSans-Regular.ttf",
                     "NotoSans-Regular.ttf"]
    directories = [
        os.environ.get("README_FONT_DIR", ""),
        "/usr/share/fonts/TTF",
        "/usr/share/fonts/truetype/dejavu",
        "/usr/share/fonts/liberation",
        "/usr/share/fonts/truetype/liberation2",
        "/usr/share/fonts/noto",
    ]
    for directory in directories:
        for filename in filenames:
            if directory and (Path(directory) / filename).is_file():
                return ImageFont.truetype(str(Path(directory) / filename), size)
    raise FileNotFoundError("Set README_FONT_DIR to a DejaVu, Liberation or Noto font folder")


TITLE = font(79, bold=True)
BODY = font(20)
SMALL = font(14, mono=True)
LABEL = font(15, bold=True)


def draw_base():
    image = Image.new("RGB", (WIDTH, HEIGHT), BACKGROUND)
    draw = ImageDraw.Draw(image)
    for x in range(720, WIDTH, 28):
        for y in range(40, 370, 28):
            draw.ellipse((x, y, x + 1, y + 1), fill=(33, 45, 64))
    draw.rounded_rectangle((1, 1, WIDTH - 2, HEIGHT - 2), radius=24,
                           outline=(41, 56, 76), width=2)
    draw.rounded_rectangle((58, 49, 63, 69), radius=2, fill=LIME)
    draw.text((77, 49), "SPRING BOOT CLASS / 01", font=SMALL, fill=LIME)
    draw.text((56, 115), "DevConnect", font=TITLE, fill=INK)
    draw.text((61, 224), "Developers. Skills. Projects.", font=BODY, fill=INK)
    draw.text((61, 259), "Learning backend engineering, one layer at a time.",
              font=font(17), fill=MUTED)
    draw.rounded_rectangle((61, 308, 278, 341), radius=16,
                           outline=(70, 86, 60), fill=(26, 40, 31))
    draw.ellipse((76, 320, 83, 327), fill=LIME)
    draw.text((94, 316), "CLASSROOM PROJECT", font=font(12, mono=True), fill=LIME)
    draw.line((61, 374, 1139, 374), fill=(40, 54, 73), width=1)
    draw.text((61, 397), "JAVA 17   /   SPRING MVC   /   JPA   /   POSTGRESQL",
              font=font(12, mono=True), fill=MUTED)
    draw.text((938, 397), "kartikeyajay2006", font=font(12, mono=True), fill=MUTED)
    return image


PATHS = [((843, 139), (1050, 235)), ((1050, 235), (843, 331)),
         ((843, 331), (843, 139))]
NODES = [(843, 139, "DEVELOPER", LIME), (1050, 235, "SKILL", BLUE),
         (843, 331, "PROJECT", LIME)]


def frame(base, progress):
    image = base.copy()
    draw = ImageDraw.Draw(image)
    for start, end in PATHS:
        draw.line((*start, *end), fill=(54, 76, 97), width=2)
        for offset in (0, 0.5):
            t = (progress + offset) % 1
            x = start[0] + (end[0] - start[0]) * t
            y = start[1] + (end[1] - start[1]) * t
            draw.ellipse((x - 4, y - 4, x + 4, y + 4), fill=LIME)
    for index, (x, y, label, color) in enumerate(NODES):
        pulse = int(5 + 3 * (1 + math.sin(progress * math.tau - index)))
        draw.rounded_rectangle((x - 77 - pulse, y - 26 - pulse,
                                x + 77 + pulse, y + 26 + pulse),
                               radius=16, outline=(33, 53, 57))
        draw.rounded_rectangle((x - 77, y - 26, x + 77, y + 26),
                               radius=13, fill=(16, 29, 44), outline=color, width=1)
        draw.text((x, y), label, font=LABEL, fill=color, anchor="mm")
    return image


def main():
    base = draw_base()
    frames = [frame(base, index / 40) for index in range(40)]
    frames[0].save(OUTPUT / "devconnect-cover.png", optimize=True)
    palette = frames[0].quantize(colors=128)
    indexed = [item.quantize(palette=palette, dither=Image.Dither.NONE)
               for item in frames]
    indexed[0].save(OUTPUT / "devconnect-cover.gif", save_all=True,
                    append_images=indexed[1:], duration=90, loop=0, optimize=True)
    print("Generated devconnect-cover.gif and devconnect-cover.png")


if __name__ == "__main__":
    main()
