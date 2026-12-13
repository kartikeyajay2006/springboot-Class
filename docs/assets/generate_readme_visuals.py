"""Render the README's isometric diagrams and animated API walkthrough.

Requires Python 3.10+, Pillow, and the font helper in generate_banner.py.
Run from the repository root: python docs/assets/generate_readme_visuals.py
"""

import math
from pathlib import Path

from PIL import Image, ImageDraw

from generate_banner import font


OUT = Path(__file__).resolve().parent
WIDTH = 1200
BG = (10, 16, 29)
INK = (236, 243, 254)
MUTED = (150, 168, 192)
LIME = (196, 248, 99)
BLUE = (154, 182, 255)
CYAN = (104, 221, 224)


def canvas(height):
    image = Image.new("RGB", (WIDTH, height), BG)
    draw = ImageDraw.Draw(image, "RGBA")
    draw.rounded_rectangle((1, 1, WIDTH - 2, height - 2), radius=24,
                           outline=(46, 62, 85), width=2)
    return image


def grid(image, top, bottom):
    layer = Image.new("RGBA", image.size)
    draw = ImageDraw.Draw(layer)
    for start in range(-900, 1700, 68):
        draw.line((start, top, start + 750, bottom), fill=(92, 128, 154, 22), width=1)
        draw.line((start, top, start - 750, bottom), fill=(92, 128, 154, 22), width=1)
    image.paste(layer, (0, 0), layer)


def glow(draw, point, color, radius=4):
    x, y = point
    for size, alpha in ((radius + 8, 14), (radius + 4, 35), (radius, 255)):
        draw.ellipse((x - size, y - size, x + size, y + size), fill=(*color, alpha))


def slab(draw, cx, cy, width, height, depth, color, label, size=20):
    top = [(cx, cy - height), (cx + width, cy), (cx, cy + height), (cx - width, cy)]
    for spread in range(15, 0, -3):
        draw.ellipse((cx - width + 5 - spread, cy + height + depth - 9,
                      cx + width - 5 + spread, cy + height + depth + 12),
                     fill=(0, 0, 0, 12))
    draw.polygon([top[3], top[2], (cx, cy + height + depth),
                  (cx - width, cy + depth)], fill=(15, 29, 41), outline=(49, 75, 91))
    draw.polygon([top[2], top[1], (cx + width, cy + depth),
                  (cx, cy + height + depth)], fill=(23, 43, 54), outline=(63, 89, 105))
    draw.polygon(top, fill=(24, 39, 53), outline=color, width=2)
    draw.line([top[3], top[0], top[1]], fill=(*color, 220), width=2)
    draw.line((cx, cy + height + 5, cx, cy + height + depth - 4),
              fill=(*color, 100), width=1)
    draw.text((cx, cy), label, font=font(size, bold=True), fill=color, anchor="mm")


def along(points, progress):
    lengths = [math.dist(a, b) for a, b in zip(points, points[1:])]
    distance = progress % 1 * sum(lengths)
    for index, length in enumerate(lengths):
        if distance <= length:
            a, b = points[index], points[index + 1]
            t = distance / length
            return a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t
        distance -= length
    return points[-1]


def arrow(draw, a, b, color):
    x, y = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
    angle = math.atan2(b[1] - a[1], b[0] - a[0])
    points = [(x + math.cos(angle) * 6, y + math.sin(angle) * 6),
              (x + math.cos(angle + 2.5) * 7, y + math.sin(angle + 2.5) * 7),
              (x + math.cos(angle - 2.5) * 7, y + math.sin(angle - 2.5) * 7)]
    draw.polygon(points, fill=color)


def save(stem, frames, duration):
    frames[0].save(OUT / f"{stem}.png", optimize=True)
    palette = frames[0].quantize(colors=128)
    indexed = [frame.quantize(palette=palette, dither=Image.Dither.NONE) for frame in frames]
    indexed[0].save(OUT / f"{stem}.gif", save_all=True, append_images=indexed[1:],
                    duration=duration, loop=0, optimize=True, disposal=1)
    print(f"{stem}: {len(frames)} frames, {(OUT / (stem + '.gif')).stat().st_size:,} bytes")


def hero():
    base = canvas(460)
    grid(base, 72, 390)
    draw = ImageDraw.Draw(base, "RGBA")
    # A solid text panel gives the title room beside the isometric stack.
    draw.rectangle((29, 28, 700, 390), fill=BG)
    draw.rounded_rectangle((59, 49, 65, 70), radius=2, fill=LIME)
    draw.text((80, 50), "GROUP B  /  SPRING BOOT LAB 01", font=font(14, mono=True), fill=LIME)
    draw.text((57, 121), "DevConnect", font=font(86, bold=True), fill=INK)
    draw.text((62, 236), "Developers. Skills. Projects.", font=font(24), fill=INK)
    draw.text((62, 278), "A backend built one clear layer at a time.", font=font(20), fill=MUTED)
    draw.rounded_rectangle((62, 328, 322, 364), radius=18, fill=(29, 43, 34), outline=(72, 101, 62))
    draw.text((192, 346), "REQUEST IN. RESPONSE OUT.", font=font(12, mono=True), fill=LIME, anchor="mm")
    draw.line((62, 402, 1138, 402), fill=(43, 59, 80), width=1)
    draw.text((62, 425), "02 MODULES    /    13 ROUTES    /    18 TESTS", font=font(13, mono=True), fill=MUTED, anchor="lm")
    draw.text((1138, 425), "kartikeyajay2006", font=font(13, mono=True), fill=MUTED, anchor="rm")
    frames = []
    for index in range(48):
        t = index / 48
        image = base.copy()
        draw = ImageDraw.Draw(image, "RGBA")
        # The dotted spine and rising packets connect the three elevated slabs.
        for y in range(76, 369, 9):
            draw.ellipse((939, y, 941, y + 2), fill=(95, 131, 147, 110))
        glow(draw, (940, 96 + t * 280), CYAN, 3)
        draw.ellipse((755, 50, 1125, 390), outline=(*CYAN, 45), width=1)
        glow(draw, (940 + 185 * math.cos(t * math.tau),
                    220 + 170 * math.sin(t * math.tau)), CYAN, 3)
        for layer, (cy, label, color) in enumerate([(126, "REST API", LIME), (220, "SERVICE", BLUE), (314, "JPA + SQL", CYAN)]):
            bob = math.sin(t * math.tau - layer * 0.7) * 3
            slab(draw, 940, cy + bob, 145, 43, 25, color, label, 21)
            draw.text((819, cy + bob + 15), f"0{layer + 1}", font=font(10, mono=True), fill=(*color, 200))
            glow(draw, (1064, cy + bob + 7), color, 2)
        frames.append(image)
    save("devconnect-hero-3d", frames, 90)


def architecture():
    base = canvas(610)
    grid(base, 174, 395)
    draw = ImageDraw.Draw(base, "RGBA")
    draw.text((52, 35), "THE ARCHITECTURE", font=font(13, mono=True), fill=LIME)
    draw.text((50, 73), "Inside the API.", font=font(42, bold=True), fill=INK)
    draw.text((52, 133), "Five layers. A clear request path. A mapped response on the way back.", font=font(18), fill=MUTED)
    nodes = [(130, 265), (365, 225), (600, 265), (835, 225), (1070, 265)]
    labels = ["CLIENT", "HTTP", "SERVICE", "JPA", "POSTGRES"]
    colors = [CYAN, LIME, BLUE, LIME, CYAN]
    titles = ["API CLIENT", "CONTROLLER", "SERVICE", "REPOSITORY", "POSTGRESQL"]
    captions = [("Send a request", "Postman / HTTP"), ("Bind the DTO", "Select HTTP status"),
                ("Apply logic + mapping", "Resolve related IDs"), ("Entity operations", "Bound JPQL queries"),
                ("Relational records", "Persist across restarts")]
    forward = [(x, y - 20) for x, y in nodes]
    reverse = [(x, y + 92) for x, y in reversed(nodes)]
    draw.line(forward, fill=(*LIME, 135), width=2)
    draw.line(reverse, fill=(*BLUE, 150), width=2)
    for a, b in zip(forward, forward[1:]):
        arrow(draw, a, b, LIME)
    for a, b in zip(reverse, reverse[1:]):
        arrow(draw, a, b, BLUE)
    for index, ((x, y), title, caption) in enumerate(zip(nodes, titles, captions)):
        draw.line((x, y + 75, x, y + 92), fill=(*BLUE, 100), width=1)
        draw.text((x, 426), f"0{index + 1} / {title}", font=font(13, bold=True), fill=INK, anchor="mm")
        draw.text((x, 454), caption[0], font=font(13), fill=MUTED, anchor="mm")
        draw.text((x, 477), caption[1], font=font(12), fill=MUTED, anchor="mm")
    draw.line((52, 518, 1148, 518), fill=(43, 59, 80), width=1)
    draw.ellipse((54, 546, 64, 556), fill=LIME)
    draw.text((78, 551), "REQUEST  /  left to right", font=font(13, mono=True), fill=LIME, anchor="lm")
    draw.ellipse((625, 546, 635, 556), fill=BLUE)
    draw.text((649, 551), "RESPONSE  /  back through each layer", font=font(12, mono=True), fill=BLUE, anchor="lm")
    draw.text((600, 583), "Entity data is mapped to response DTOs in the service layer.", font=font(13), fill=MUTED, anchor="mm")
    frames = []
    for index in range(64):
        t = index / 64
        image = base.copy()
        draw = ImageDraw.Draw(image, "RGBA")
        for offset in (0, 0.43):
            glow(draw, along(forward, t + offset), LIME, 4)
            glow(draw, along(reverse, t + offset + 0.2), BLUE, 4)
        for (x, y), label, color in zip(nodes, labels, colors):
            slab(draw, x, y, 92, 39, 34, color, label, 17 if len(label) < 7 else 15)
        frames.append(image)
    save("architecture-3d", frames, 80)


def walkthrough():
    base = canvas(330)
    draw = ImageDraw.Draw(base, "RGBA")
    for index, color in enumerate((LIME, BLUE, CYAN)):
        draw.ellipse((33 + index * 20, 29, 41 + index * 20, 37), fill=color)
    draw.text((109, 33), "devconnect / request walkthrough", font=font(13, mono=True), fill=MUTED, anchor="lm")
    draw.text((1158, 33), "ILLUSTRATED FLOW", font=font(11, mono=True), fill=LIME, anchor="rm")
    draw.line((25, 58, 1175, 58), fill=(43, 59, 80), width=1)
    rows = [(91, "POST", "/api/v1/developers", "201 CREATED", "DeveloperResponseDTO", LIME),
            (157, "PATCH", "/api/v1/projects/{id}", "200 OK", "Omitted fields preserved", BLUE),
            (223, "GET", "Saved records after restart", "200 OK", "Persisted data unchanged", CYAN)]
    draw.line((40, 280, 1160, 280), fill=(43, 59, 80), width=1)
    draw.text((600, 305), "18 AUTOMATED TESTS   /   57 LIVE REQUESTS   /   29 POSTMAN REQUESTS",
              font=font(12, mono=True), fill=MUTED, anchor="mm")
    frames = []
    for index in range(60):
        t = index / 60
        active = min(int(t * 3), 2)
        local = t * 3 % 1
        image = base.copy()
        draw = ImageDraw.Draw(image, "RGBA")
        for row_index, (y, method, route, status, detail, color) in enumerate(rows):
            selected = row_index == active
            draw.rounded_rectangle((38, y - 17, 1162, y + 33), radius=10,
                                   fill=(19, 32, 45) if selected else (13, 23, 37),
                                   outline=(*color, 150) if selected else (32, 46, 65))
            draw.rounded_rectangle((54, y - 4, 124, y + 21), radius=6, fill=(*color, 23))
            draw.text((89, y + 9), method, font=font(12, bold=True), fill=color, anchor="mm")
            draw.text((143, y + 8), route, font=font(14, mono=True), fill=INK, anchor="lm")
            draw.text((670, y + 8), status, font=font(13, mono=True), fill=color, anchor="lm")
            draw.text((837, y + 8), detail, font=font(13), fill=MUTED, anchor="lm")
            if selected:
                glow(draw, (559 + local * 80, y + 8), color, 3)
        frames.append(image)
    save("api-walkthrough", frames, 100)


if __name__ == "__main__":
    hero()
    architecture()
    walkthrough()
