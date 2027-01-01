"""Draw the site icon: the Bolo Bois mascot, at 16x16, in pixels.

Drawn here pixel by pixel in the same idiom as the block tiles, from the
mascot artwork rather than traced from it - a 64x64 soft-shaded character does
not survive being shrunk to a browser tab, so the shape is redrawn at the size
it is actually seen and scaled up from there.

Nothing here is extracted from the game. The mascot is the project's own.

Each candidate is written at 16x16, at 200x200 for the site, and at 512x512
for looking at.
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
STATIC = os.path.join(HERE, os.pardir, "static")      # what the site actually uses
OUT = os.path.join(HERE, "icons")                      # the other candidates, on request
S = 16

# Sampled from the mascot artwork, then flattened to a handful of flat tones.
BODY = (255, 246, 194)        # the pale bun yellow, its dominant colour
SHADE = (236, 219, 157)       # underside
BLUSH = (241, 171, 100)       # the cheek
EYE = (58, 43, 28)            # eye, warm rather than pure black
OUTLINE = (43, 35, 24)        # --edge, the site's near-black

PALETTE = {'C': BODY, 'c': SHADE, 'B': BLUSH, 'E': EYE, 'o': OUTLINE}

# Two lobes on top, a wide middle, two feet. Eyes set wide, blush below them.
BOLO = [
    "................",
    "...CC......CC...",
    "..CCCC....CCCC..",
    "..CCCCCCCCCCCC..",
    "..CCCCCCCCCCCC..",
    ".CCCCCCCCCCCCCC.",
    ".CCCEECCCCEECCC.",
    ".CCCEECCCCEECCC.",
    ".CBBCCCCCCCCBBC.",
    ".CBBCCCCCCCCBBC.",
    ".CCCCCCCCCCCCCC.",
    "..CccccccccccC..",
    "..cccccccccccc..",
    "...cccccccccc...",
    "...cc......cc...",
    "................",
]

# Backgrounds from the site's own palette.
VARIANTS = {
    'bolo-dark':  (43, 35, 24),          # --edge, matches the footer
    'bolo-grass': (109, 160, 62),        # the grass green
    'bolo-oak':   (150, 107, 60),        # the plank band
    'bolo-paper': (242, 234, 214),       # --light, for a pale tab
}


def validate():
    assert len(BOLO) == S, 'grid has %d rows' % len(BOLO)
    for i, row in enumerate(BOLO):
        assert len(row) == S, 'row %d is %d wide' % (i, len(row))


def draw(background, outline):
    """outline: trace the silhouette in --edge, needed on the pale background
    where cream on cream would vanish."""
    img = Image.new("RGBA", (S, S), background + (255,))
    px = img.load()
    solid = [[BOLO[y][x] != '.' for x in range(S)] for y in range(S)]
    for y in range(S):
        for x in range(S):
            ch = BOLO[y][x]
            if ch != '.':
                px[x, y] = PALETTE[ch] + (255,)
            elif outline and any(
                0 <= y + dy < S and 0 <= x + dx < S and solid[y + dy][x + dx]
                for dy in (-1, 0, 1) for dx in (-1, 0, 1)
            ):
                px[x, y] = OUTLINE + (255,)
    return img


def main(all_variants=False):
    validate()

    # The chosen one, straight to where the build picks it up. Quartz wants a
    # square PNG at static/icon.png and makes the small favicon from it.
    chosen = 'bolo-dark'
    img = draw(VARIANTS[chosen], outline=True)
    # 192, not 200: it is 16 x 12, and the 48px favicon Quartz derives from it is
    # 192 / 4. Both scalings are then whole numbers and every pixel stays square.
    img.resize((192, 192), Image.NEAREST).save(os.path.join(STATIC, "icon.png"))
    img.save(os.path.join(STATIC, "icon-16.png"))
    print("wrote static/icon.png and static/icon-16.png from", chosen)

    if not all_variants:
        return
    os.makedirs(OUT, exist_ok=True)
    for name, bg in VARIANTS.items():
        v = draw(bg, outline=True)
        v.save(os.path.join(OUT, name + "-16.png"))
        v.resize((512, 512), Image.NEAREST).save(os.path.join(OUT, name + "-512.png"))
        print("drew", name)


if __name__ == "__main__":
    import sys
    main(all_variants="--all" in sys.argv)
