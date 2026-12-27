"""Draws the mod icon on a 32x32 grid. Usage: python art/icon.py"""
import pathlib, random
from PIL import Image

N = 32
random.seed(11)
img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
px = img.load()

# Backdrop: rounded dark tile with a lighter rim
for y in range(N):
    for x in range(N):
        edge = min(x, N - 1 - x) + min(y, N - 1 - y)
        if edge < 2: continue
        rim = edge == 2 or x in (0, N - 1) or y in (0, N - 1)
        px[x, y] = (74, 66, 104, 255) if rim else (34 - y // 4, 29 - y // 5, 54 - y // 3, 255)

SKIN = [(108, 188, 118)] * 5 + [(98, 176, 109)]
X0, Y0, SIZE = 4, 6, 20
# Eyes are thick X shapes so they survive at 32 px
EYES = {(ex + dx + t, 10 + dy) for ex in (6, 14) for t in (0, 1) for dx in range(5) for dy in range(5) if dx == dy or dx + dy == 4}
MOUTH = {(x, y) for x in range(8, 18) for y in (19, 20)}

def head(x, y):
    if (x, y) in EYES or (x, y) in MOUTH: return (24, 34, 38)
    if y == Y0 or x == X0: return (158, 224, 156)
    if y == Y0 + SIZE - 1: return (62, 124, 84)
    return random.choice(SKIN)

# Whole on the left, crumbling and drifting up and to the right
for y in range(Y0, Y0 + SIZE):
    for x in range(X0, X0 + SIZE):
        color = head(x, y)
        gone = 0 if (x, y) in EYES else max(0, (x - 17 + (Y0 + SIZE - y) * 0.12) / 7)
        if random.random() >= gone:
            px[x, y] = (*color, 255)
        elif random.random() < 0.55:
            nx, ny = x + random.randint(2, 7), y - random.randint(0, 4)
            if 2 <= nx < N - 2 and 2 <= ny < N - 2:
                a = 1 - gone * 0.45
                px[nx, ny] = tuple(round(c * a + b * (1 - a)) for c, b in zip(color, (30, 26, 48))) + (255,)

# Crosshair on top, outlined so it reads over anything
CX, CY = 22, 21
arms = {(CX + d, CY) for d in range(-5, 6)} | {(CX, CY + d) for d in range(-5, 6)}
for x, y in arms:
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            if (x + dx, y + dy) not in arms: px[x + dx, y + dy] = (20, 17, 34, 255)
for x, y in arms: px[x, y] = (255, 255, 255, 255)

out = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/stopdeadentities/icon.png"
img.resize((512, 512), Image.NEAREST).save(out, optimize=True)
