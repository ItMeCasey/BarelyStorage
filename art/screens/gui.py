"""Draws screens the way Barely Core does, at real GUI pixels: its themes, glyphs and widget sizes, with the game's font and item textures.
The game's textures are read from a Minecraft jar on this PC and are not kept here."""
import io, json, os, re, sys, zipfile
from functools import lru_cache
from pathlib import Path
from PIL import Image, ImageDraw
S = 4  # screen pixels for one GUI pixel
ROOT = Path(__file__).parents[2]; CORE = Path(os.environ.get("BARELYCORE") or ROOT.parent/"BarelyCore")  # BARELYCORE: where Core is, for a worktree
JAR = zipfile.ZipFile(Path.home()/"AppData/Roaming/.minecraft/versions/1.19.4/1.19.4.jar")
KEYS = "panel border button slot slot_border text muted hover accent track".split()
THEMES = {"dark": "1A1830 625C8E 322E50 0B0A14 34304F F4F2FF A9A4C8 3A3752 F2B33D 3B3758", "light": "E6E6EF 8C8CA6 CBCBDA C6C6D6 9A9AB2 1A1830 5A5A76 F4F4F8 C07F12 B4B4C6",
          "medium": "55546E 8583A4 67668A 3C3B52 76749A F4F2FF C9C5E4 6E6D8C F2B33D 33324A"}
THEMES["monolith"] = " ".join("3F4145" if k == "hover" else v[1:] for k, v in json.loads((ROOT/"common/src/main/resources/assets/barelycore/themes/monolith.json").read_text())["colors"].items())
RED, ORANGE, GREEN, BLUE = (224, 74, 70), (240, 150, 60), (92, 214, 146), (92, 150, 240)
ON_LIGHT = {RED: (176, 32, 32), ORANGE: (168, 84, 8), GREEN: (20, 122, 66)}  # status words on a light panel
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def tex(p): return Image.open(io.BytesIO(JAR.read(f"assets/minecraft/textures/{p}.png"))).convert("RGBA")
FONT = tex("font/ascii")
ATLAS = Image.open(CORE/"common/src/main/resources/assets/barelycore/textures/gui/glyphs.png").convert("RGBA")
DOC = (CORE/"docs/GLYPHS.md").read_text(encoding="utf-8")
@lru_cache(None)
def letter(ch):
    n = ord(ch); g = FONT.crop((n % 16*8, n//16*8, n % 16*8+8, n//16*8+8)).getchannel("A"); b = g.getbbox(); return g, (4 if ch == " " else (b[2] if b else 5)+1)
@lru_cache(None)
def glyph(name, size):
    n = int(re.search(r"`Glyph\." + name + r"` \| (\d+)", DOC).group(1)); return ATLAS.crop((n % 8*32, n//8*32, n % 8*32+32, n//8*32+32)).getchannel("A").resize((size, size), Image.LANCZOS)
ANVIL = [((2, 0, 2), (14, 4, 14), "anvil"), ((4, 4, 3), (12, 5, 13), "anvil"), ((6, 5, 4), (10, 10, 12), "anvil"), ((3, 10, 0), (13, 16, 16), "anvil_top")]
def boxes(parts, n):
    """A block made of boxes, listed from the bottom up, seen from above like an item in a slot."""
    im = Image.new("RGBA", (n, n)); at = lambda x, y, z: ((x-z)/32*n+n/2, ((x+z)/64+(16-y)/32)*n)
    for (a, b, c), (A, B, C), top in parts:
        for t, k, uv, pts in ((top, 1, (a, c, A, C), (at(a, B, c), at(A, B, c), at(a, B, C))), ("anvil", .8, (a, 16-B, A, 16-b), (at(a, B, C), at(A, B, C), at(a, b, C))), ("anvil", .6, (c, 16-B, C, 16-b), (at(A, B, C), at(A, B, c), at(A, b, C)))):
            f = tex("block/"+t).crop(uv); w, h = f.size; (x0, y0), (x1, y1), (x2, y2) = pts; p, q, r, s = (x1-x0)/w, (x2-x0)/h, (y1-y0)/w, (y2-y0)/h; d = p*s-q*r
            f = Image.merge("RGBA", [ch.point(lambda v, k=k: min(255, int(v*k*1.8))) for ch in f.split()[:3]]+[Image.new("L", f.size, 255)])
            im.alpha_composite(f.transform((n, n), Image.AFFINE, (s/d, -q/d, (q*y0-s*x0)/d, -r/d, p/d, (r*x0-p*y0)/d), Image.NEAREST))
    return im
@lru_cache(None)
def item(name, size):
    """An item icon: our own (own:x), a block drawn in 3D (block:side[:top]) or a flat item texture."""
    if name.startswith("own:"): im = Image.open(ROOT/"art/icons/out"/f"{name[4:]}.png").convert("RGBA")
    elif name == "anvil": im = boxes(ANVIL, 128)
    elif name.startswith("block:"):
        side, top = (name[6:].split(":")*2)[:2]; n = 128; im = Image.new("RGBA", (n, n)); q = n/2; h = n/4
        for t, k, pts in ((top, 1, [(0, h), (q, 0), (q, q)]), (side, .8, [(0, h), (q, q), (0, n-h)]), (side, .6, [(q, q), (n, h), (q, n)])):
            f = tex("block/"+t).crop((0, 0, 16, 16)); (x0, y0), (x1, y1), (x2, y2) = pts
            a, b, c, d = (x1-x0)/16, (x2-x0)/16, (y1-y0)/16, (y2-y0)/16; det = a*d-b*c; m = (d/det, -b/det, (b*y0-d*x0)/det, -c/det, a/det, (c*x0-a*y0)/det)
            f = Image.merge("RGBA", [ch.point(lambda v, k=k: int(v*k)) for ch in f.split()[:3]]+[f.getchannel("A")]); im.alpha_composite(f.transform((n, n), Image.AFFINE, m, Image.NEAREST))
        return im.resize((size, size), Image.LANCZOS)
    else: im = tex("item/"+name).crop((0, 0, 16, 16))
    return im.resize((size, size), Image.NEAREST)
def fmt(n):
    for d, s in ((10**9, "G"), (10**6, "M"), (10**3, "k")):
        if n >= d: return f"{n/d:.1f}".rstrip("0").rstrip(".")[:4]+s
    return str(n)
class Gui:
    def __init__(self, w, h, theme="dark", back=None):
        self.im = Image.new("RGBA", (w*S, h*S), (18, 20, 24, 255)); self.c = {k: rgb(v) for k, v in zip(KEYS, THEMES[theme].split())}; self.x = self.y = 0
        if back: b = Image.open(back).convert("RGBA"); k = max(w*S/b.width, h*S/b.height); b = b.resize((int(b.width*k)+1, int(b.height*k)+1)).crop((0, 0, w*S, h*S)); self.im = Image.blend(b, Image.new("RGBA", b.size, (0, 0, 0, 255)), .55)
        self.d = ImageDraw.Draw(self.im)
    def col(self, c): return self.c[c] if isinstance(c, str) else ON_LIGHT.get(c, c) if self.c["panel"][0] > 128 else c
    def px(self, v): return round(v*S)
    def fill(self, x, y, w, h, c, a=255):
        x, y = self.px(x+self.x), self.px(y+self.y); box = [x, y, x+self.px(w)-1, y+self.px(h)-1]
        if a == 255: self.d.rectangle(box, fill=self.col(c)+(255,))
        else: self.im.alpha_composite(Image.new("RGBA", (box[2]-x+1, box[3]-y+1), self.col(c)+(a,)), (x, y))
    def frame(self, x, y, w, h, c): self.fill(x, y, w, 1, c); self.fill(x, y+h-1, w, 1, c); self.fill(x, y+1, 1, h-2, c); self.fill(x+w-1, y+1, 1, h-2, c)
    def panel(self, x, y, w, h): self.fill(x, y, w, h, "panel"); self.fill(x, y, w, 2, "accent")
    def width(self, t, k=1): return sum(letter(c)[1] for c in t)*k-k
    def text(self, t, x, y, c="text", k=1, align=0, shadow=False):
        """k is the text size (1 is the game's); align 0 left, .5 middle, 1 right."""
        x -= self.width(t, k)*align; z = round(8*S*k)
        for ch in t:
            g, w = letter(ch); g = g.resize((z, z), Image.NEAREST)
            if shadow: self.im.paste((20, 20, 24, 255), (self.px(x+self.x+k), self.px(y+self.y+k)), g)
            self.im.paste(self.col(c)+(255,), (self.px(x+self.x), self.px(y+self.y)), g); x += w*k
    def cut(self, t, w, k=1):
        while self.width(t, k) > w: t = t[:-1]
        return t
    def glyph(self, n, x, y, c="text", s=12): self.im.paste(self.col(c)+(255,), (self.px(x+self.x), self.px(y+self.y)), glyph(n, s*S))
    def button(self, x, y, g, on=False, s=12, c=None, w=None):
        self.fill(x, y, w or s, s, "button"); self.frame(x, y, w or s, s, "accent" if on else "border"); p = 8 if s < 16 else 10; self.glyph(g, x+((w or s)-p)/2, y+(s-p)/2, c or ("accent" if on else "text"), p)
    def theme(self, x, y):
        """Core's color mode button: a gradient of 2 px squares."""
        self.fill(x, y, 12, 12, "button"); self.frame(x, y, 12, 12, "border")
        for k in range(16): v = (k % 4+k//4)/6; self.fill(x+2+k % 4*2, y+2+k//4*2, 2, 2, tuple(int(255+(e-255)*v) for e in (16, 16, 24)))
    def header(self, w, title, menu=None):
        """Core's title bar: settings on the left when there are any, then the title; close at the top right with the color mode button left of it. The player drags the window by it."""
        if menu is not None: self.button(4, 4, "MENU", menu)
        self.text(title, 12 if menu is None else 22, 6); self.theme(w-29, 4); self.button(w-15, 4, "MODE_BLOCKED")
    def tbutton(self, x, y, w, t, on=False, c=None): self.fill(x, y, w, 12, "button"); self.frame(x, y, w, 12, "accent" if on else "border"); self.text(t, x+w/2, y+2, c or "text", align=.5)
    def slot(self, x, y, it=None, n=None, mark=None, ghost=False, tint=None):
        """An 18 x 18 slot at its outer corner."""
        self.fill(x, y, 18, 18, "slot"); self.frame(x, y, 18, 18, "slot_border")
        if it:
            i = item(it, 16*S)
            if ghost: i = Image.merge("RGBA", [*i.split()[:3], i.getchannel("A").point(lambda v: v*2//5)])
            self.im.alpha_composite(i, (self.px(x+1+self.x), self.px(y+1+self.y)))
        if tint: self.fill(x+1, y+1, 16, 16, tint, 90)
        if mark: self.frame(x, y, 18, 18, mark)
        if n is not None: t = n if isinstance(n, str) else fmt(n); self.text(t, x+17, y+12.5, (255, 255, 255), k=.5, align=1, shadow=True)
    def icon(self, it, x, y, s=16): self.im.alpha_composite(item(it, round(s*S)), (self.px(x+self.x), self.px(y+self.y)))
    def field(self, x, y, w, h, t="", c="text"): self.fill(x, y, w, h, "slot"); self.frame(x, y, w, h, "slot_border"); self.text(t, x+4, y+(h-8)/2, c)
    def bar(self, x, y, w, v, c="accent", h=3): self.fill(x, y, w, h, "track"); self.fill(x, y, w*v, h, c) if v else None
    def scroll(self, x, y, h, a, b): self.fill(x, y, 4, h, "track"); self.fill(x, y+h*a, 4, h*(b-a), "border")
    def rule(self, x, y, w): self.fill(x, y, w, 1, "slot_border")
