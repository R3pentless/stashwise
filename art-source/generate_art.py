#!/usr/bin/env python3
"""Generuje wszystkie grafiki Stashwise (pixel art) z map ASCII w tym pliku.

Uzycie:  python3 art-source/generate_art.py
Wymaga:  Pillow (pip install pillow). Czcionka do banera: DejaVu Sans Bold (licencja Bitstream Vera/DejaVu,
         dozwolona w grafikach); gdy jej brak, baner powstaje z czcionka domyslna Pillow.

Wynik:
  common/src/main/resources/assets/stashwise/icon.png              512x512 ikona moda
  common/src/main/resources/assets/stashwise/logo.png              128x128 logo (NeoForge)
  common/src/main/resources/assets/stashwise/textures/gui/sprites/ sprite'y GUI (przyciski 12x12, pole wyszukiwania, klodka)
  art/icon_32.png, art/button_sheet.png (16x16, stany: normalny, najechany, wcisniety, wylaczony), art/banner.png 1920x1080
Wszystko narysowane od zera, bez zasobow Mojanga.
"""
import json
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "common/src/main/resources/assets/stashwise")
SPRITES = os.path.join(ASSETS, "textures/gui/sprites")
ART = os.path.join(ROOT, "art")

# Ograniczona paleta: cieple drewno, zloty akcent, ciemny kontur 1 px.
PAL = {
    ".": None,
    "K": (34, 22, 12, 255),      # kontur
    "d": (92, 58, 28, 255),      # drewno ciemne
    "m": (138, 88, 42, 255),     # drewno srednie
    "l": (184, 126, 64, 255),    # drewno jasne
    "h": (214, 162, 92, 255),    # drewno blask
    "G": (242, 193, 78, 255),    # zloto
    "g": (184, 134, 43, 255),    # zloto ciemne
    "Y": (255, 232, 150, 255),   # zloto blask
    "s": (70, 70, 78, 255),      # stal ciemna
    "S": (196, 198, 206, 255),   # stal jasna
    "b": (120, 190, 214, 255),   # szklo
    "B": (200, 238, 250, 255),   # szklo blask
    "w": (255, 255, 255, 255),
    "r": (176, 46, 38, 255),
    "e": (90, 170, 80, 255),     # zielony (wlaczone)
    "E": (150, 220, 120, 255),
}

# Ikona 32x32: skrzynia z lupa.
ICON_32 = """
................................
................................
................................
................................
.....KKKKKKKKKKKKKKKKKKKK.......
....KhhhhhhhhhhhhhhhhhhhhK......
....KhllllllllllllllllllmK......
....KlmmmmmmmmmmmmmmmmmmdK......
....KlmmmmmmmmmmmmmmmmmmdK......
....KlmmmmmmmmmmmmmmmmmmdK......
....KKKKKKKKKKKGGKKKKKKKKK......
....KgggggggggKYGgKggggggK......
....KhllllllllKGGgKllllmmK......
....KlmmmmmmmmKKKKKmmmmmdK......
....KlmmmmmmmmmmmmmmmmKKKKKK....
....KlmmmmmmmmmmmmmmmKSSSSSSK...
....KlmmmmmmmmmmmmmmKSBBbbbbSK..
....KhllllllllllllllKSBbbbbbbSK.
....KlmmmmmmmmmmmmmKSBbbbbbbbbSK
....KlmmmmmmmmmmmmmKSbbbbbbbbbSK
....KlmmmmmmmmmmmmmKSbbbbbbbbbSK
....KlmmmmmmmmmmmmmKSbbbbbbbbbSK
....KhllllllllllllllKSbbbbbbbSK.
....KlmmmmmmmmmmmmmmKSSbbbbbSSK.
....KddddddddddddddKgKSSSSSSSK..
....KKKKKKKKKKKKKKKgGgKKKKKKK...
..................KgGgK.........
.................KgGgK..........
................KgGgK...........
...............KgGgK............
...............KKKK.............
................................
"""

# Ikony 8x8 (srodek przycisku 12x12).
ICONS = {
    "sort": """
........
KKKKKKKK
KGGGGGGK
KKKKKKK.
KGGGGK..
KKKKKK..
KGGK....
KKKK....
""",
    "deposit": """
...KK...
...GG...
...GG...
.GGGGGG.
..GGGG..
...GG...
K......K
KKKKKKKK
""",
    "take": """
...GG...
..GGGG..
.GGGGGG.
...GG...
...GG...
...KK...
K......K
KKKKKKKK
""",
    "search": """
.KKKK...
KBBbbK..
KBbbbK..
KbbbbK..
.KKKKG..
....KGG.
.....KGG
......KG
""",
    "craft": """
KKKKKKKK
KlKlKlKK
KKKKKKKK
KlKGKlKK
KKKKKKKK
KlKlKlKK
KKKKKKKK
........
""",
    "deposit_nearby": """
...GG...
..GGGG..
KKKKKKKK
KhllllmK
KKKGGKKK
KlmGGmdK
KddddddK
KKKKKKKK
""",
}

# Klodka zablokowanego slotu 7x8.
LOCK = """
..KKK..
.K...K.
.K...K.
KKKKKKK
KGGGGGK
KGGKGGK
KgggggK
KKKKKKK
"""


def grid(art):
    rows = [r for r in art.strip("\n").split("\n")]
    w = max(len(r) for r in rows)
    img = Image.new("RGBA", (w, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            c = PAL.get(ch)
            if c:
                img.putpixel((x, y), c)
    return img


def tint(img, factor, alpha=255):
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (int(r * factor), int(g * factor), int(b * factor), min(a, alpha))
    return out


def button_frame(size, state, on=False):
    """Ramka przycisku w stylu vanilli: kontur, faza jasna gora-lewo, ciemna dol-prawo."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    face = {"normal": (111, 111, 111), "hover": (126, 132, 170), "pressed": (84, 84, 84), "disabled": (60, 60, 60)}[state]
    if on and state != "disabled":
        face = (72, 128, 64) if state != "hover" else (92, 150, 82)
    light = tuple(min(255, c + 60) for c in face)
    dark = tuple(max(0, c - 50) for c in face)
    if state == "pressed":
        light, dark = dark, light
    d.rectangle([0, 0, size - 1, size - 1], fill=(0, 0, 0, 255))
    d.rectangle([1, 1, size - 2, size - 2], fill=face + (255,))
    d.line([1, 1, size - 2, 1], fill=light + (255,))
    d.line([1, 1, 1, size - 2], fill=light + (255,))
    d.line([1, size - 2, size - 2, size - 2], fill=dark + (255,))
    d.line([size - 2, 1, size - 2, size - 2], fill=dark + (255,))
    if state == "hover":
        d.rectangle([0, 0, size - 1, size - 1], outline=(255, 255, 255, 255))
    return img


def button(icon_name, size, state, on=False):
    frame = button_frame(size, state, on)
    icon = grid(ICONS[icon_name])
    if state == "disabled":
        icon = tint(icon, 0.45)
    off = (size - icon.width) // 2
    shift = 1 if state == "pressed" else 0
    frame.alpha_composite(icon, (off + shift, off + shift))
    return frame


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def search_field(focused):
    """Pole wyszukiwania 32x14 (nine-slice): ciemne tlo, ramka, lupa po lewej."""
    img = Image.new("RGBA", (32, 14), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 13], fill=(160, 160, 160, 255) if not focused else (255, 255, 255, 255))
    d.rectangle([1, 1, 30, 12], fill=(16, 16, 16, 255))
    lens = grid(ICONS["search"])
    img.alpha_composite(lens, (3, 3))
    return img


def main():
    # Ikona i logo
    icon32 = grid(ICON_32)
    save(icon32, os.path.join(ART, "icon_32.png"))
    save(icon32.resize((512, 512), Image.NEAREST), os.path.join(ASSETS, "icon.png"))
    save(icon32.resize((128, 128), Image.NEAREST), os.path.join(ASSETS, "logo.png"))
    save(icon32.resize((512, 512), Image.NEAREST), os.path.join(ART, "icon.png"))

    # Przyciski w grze: 12x12, stany normal/hover/disabled (WidgetSprites nie ma stanu "wcisniety").
    for name in ["sort", "deposit", "take", "search", "craft"]:
        for state in ["normal", "hover", "disabled"]:
            save(button(name, 12, state), os.path.join(SPRITES, "button", f"{name}_{state}.png"))
    for state in ["normal", "hover", "disabled"]:
        save(button("craft", 12, state, on=True), os.path.join(SPRITES, "button", f"craft_on_{state}.png"))

    # Arkusz zrodlowy 16x16: kolumny = normalny, najechany, wcisniety, wylaczony; wiersze = ikony.
    names = ["search", "deposit", "take", "sort", "deposit_nearby", "craft"]
    sheet = Image.new("RGBA", (64, 16 * len(names)), (0, 0, 0, 0))
    for row, name in enumerate(names):
        for col, state in enumerate(["normal", "hover", "pressed", "disabled"]):
            sheet.alpha_composite(button(name, 16, state), (col * 16, row * 16))
    save(sheet, os.path.join(ART, "button_sheet.png"))

    # Pole wyszukiwania (nine-slice) i klodka
    meta = {"gui": {"scaling": {"type": "nine_slice", "width": 32, "height": 14,
                                "border": {"left": 13, "top": 2, "right": 2, "bottom": 2}}}}
    for focused, name in [(False, "search_field"), (True, "search_field_focused")]:
        path = os.path.join(SPRITES, name + ".png")
        save(search_field(focused), path)
        with open(path + ".mcmeta", "w") as f:
            json.dump(meta, f, indent=4)
    save(grid(LOCK), os.path.join(SPRITES, "slot_locked.png"))

    banner()
    print("ok")


def font(size):
    for path in ["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf"]:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def banner():
    """Baner 1920x1080 na strone Modrinth: ikona, nazwa, cztery funkcje z ikonami."""
    w, h = 1920, 1080
    img = Image.new("RGBA", (w, h), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    top, bottom = (58, 36, 20), (24, 15, 9)
    for y in range(h):
        t = y / (h - 1)
        d.line([0, y, w, y], fill=tuple(int(top[i] * (1 - t) + bottom[i] * t) for i in range(3)) + (255,))
    # delikatne deski w tle
    for x in range(0, w, 96):
        d.line([x, 0, x, h], fill=(0, 0, 0, 40), width=3)
    icon = grid(ICON_32).resize((448, 448), Image.NEAREST)
    img.alpha_composite(icon, (170, 300))
    d.text((700, 300), "Stashwise", font=font(150), fill=(242, 193, 78, 255))
    d.text((706, 470), "Find it. Sort it. Stash it.", font=font(56), fill=(236, 220, 190, 255))
    features = [("search", "Search inside chests and across your base"),
                ("sort", "One-click sorting and stack merging"),
                ("deposit_nearby", "Quick-stack your inventory to nearby chests"),
                ("craft", "Craft straight from nearby chests")]
    y = 590
    for name, text in features:
        ic = button(name, 16, "normal").resize((64, 64), Image.NEAREST)
        img.alpha_composite(ic, (706, y))
        d.text((800, y + 10), text, font=font(40), fill=(245, 245, 245, 255))
        y += 96
    d.text((706, 990), "Fabric & NeoForge  -  Minecraft 26.3  -  MIT", font=font(30), fill=(200, 180, 150, 255))
    save(img.convert("RGB"), os.path.join(ART, "banner.png"))


if __name__ == "__main__":
    main()
