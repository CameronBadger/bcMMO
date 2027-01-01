"""Draw 16x16 pixel tiles in the visual language of Minecraft block textures.

These are drawn here from scratch, pixel by pixel, with a fixed seed so they are
reproducible. They are not extracted from the game and are not copies of any
Mojang texture; they are original tiles that read as wood, grass and stone in a
16x16 pixel idiom.

Each tile is saved twice: the 16x16 original, and a x4 nearest-neighbour upscale
so it stays crisp in browsers that ignore image-rendering: pixelated.
"""
import os
import random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "tiles")
os.makedirs(OUT, exist_ok=True)
S = 16


def new(base):
    return Image.new("RGB", (S, S), base)


def jitter(rnd, colour, amount):
    return tuple(max(0, min(255, c + rnd.randint(-amount, amount))) for c in colour)


def planks(seed, light, mid, dark, seam):
    """Four horizontal boards, seams staggered, a little grain on each."""
    rnd = random.Random(seed)
    img = new(mid)
    px = img.load()
    shades = [mid, light, mid, dark]
    for board in range(4):
        y0 = board * 4
        tone = shades[board]
        for y in range(y0, y0 + 4):
            for x in range(S):
                px[x, y] = jitter(rnd, tone, 4)
        for x in range(S):                      # thin line between boards
            px[x, y0] = jitter(rnd, seam, 4)
        if board % 2 == 1:                      # end-joint on every other board
            cut = (board * 5 + 2) % S
            for y in range(y0 + 1, y0 + 4):
                px[cut, y] = jitter(rnd, seam, 4)
        for _ in range(4):                      # grain along the board
            gy = y0 + rnd.randint(1, 3)
            gx = rnd.randrange(S - 4)
            for d in range(rnd.randint(2, 4)):
                r, g, b = px[(gx + d) % S, gy]
                px[(gx + d) % S, gy] = (max(0, r - 14), max(0, g - 12), max(0, b - 9))
    return img


def noise(seed, colours, weights, speckles=0, speckle=(0, 0, 0)):
    rnd = random.Random(seed)
    img = new(colours[0])
    px = img.load()
    for y in range(S):
        for x in range(S):
            px[x, y] = jitter(rnd, rnd.choices(colours, weights)[0], 5)
    for _ in range(speckles):
        px[rnd.randrange(S), rnd.randrange(S)] = speckle
    return img


def grass_side(seed):
    """Dirt with a ragged green cap, the way a grass block edge reads."""
    rnd = random.Random(seed)
    img = noise(seed, [(134, 96, 67), (120, 85, 58), (146, 108, 77)], [5, 3, 2])
    px = img.load()
    for x in range(S):
        depth = 3 + rnd.choice([0, 0, 1, 1, 2])
        for y in range(depth):
            px[x, y] = jitter(rnd, (106, 160, 63) if y < depth - 1 else (88, 136, 52), 7)
        px[x, depth] = jitter(rnd, (96, 146, 56), 5)
    return img


def cobble(seed):
    """Rounded clumps with dark mortar between them."""
    rnd = random.Random(seed)
    img = new((110, 110, 110))
    px = img.load()
    for y in range(S):
        for x in range(S):
            px[x, y] = jitter(rnd, (96, 96, 96), 5)
    clumps = [(3, 3, 3), (10, 2, 3), (4, 9, 3), (11, 9, 3), (7, 13, 2), (14, 6, 2)]
    for cx, cy, r in clumps:
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                d = (x - cx) ** 2 + (y - cy) ** 2
                if d <= r * r:
                    tone = (126, 126, 126) if d > 1 else (142, 142, 142)
                    px[x % S, y % S] = jitter(rnd, tone, 7)
    return img


TILES = {
    "oak": planks(11, (178, 139, 86), (163, 124, 73), (146, 110, 64), (110, 80, 44)),
    "dark_oak": planks(23, (86, 60, 34), (74, 51, 28), (64, 43, 23), (44, 29, 15)),
    "spruce": planks(31, (124, 94, 56), (110, 82, 48), (98, 72, 41), (70, 50, 27)),
    "grass_top": noise(41, [(106, 160, 63), (94, 146, 55), (118, 172, 70)], [5, 3, 2]),
    "grass_side": grass_side(47),
    "dirt": noise(53, [(134, 96, 67), (120, 85, 58), (146, 108, 77)], [5, 3, 2]),
    "stone": noise(59, [(128, 128, 128), (118, 118, 118), (138, 138, 138)], [5, 3, 2], 10, (104, 104, 104)),
    "deepslate": noise(61, [(74, 74, 79), (66, 66, 71), (84, 84, 89)], [5, 3, 2], 12, (56, 56, 61)),
    "cobblestone": cobble(67),
}

for name, img in TILES.items():
    img.save(os.path.join(OUT, name + "-16.png"))
    img.resize((S * 4, S * 4), Image.NEAREST).save(os.path.join(OUT, name + ".png"))

print("wrote", len(TILES) * 2, "files to", OUT)
