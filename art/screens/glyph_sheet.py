"""Every Barely Core glyph with its name. python art/screens/glyph_sheet.py <out file>"""
import re, sys
from PIL import Image, ImageDraw, ImageFont
from gui import DOC, glyph
names = list(dict.fromkeys(n for n, _ in re.findall(r"`Glyph\.(\w+)` \| (\d+)", DOC)))
W, w, h = 10, 236, 112; f = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 19)
s = Image.new("RGB", (W*w, -(-len(names)//W)*h+10), (26, 24, 48)); d = ImageDraw.Draw(s)
for i, n in enumerate(names): x, y = i % W*w, i//W*h; s.paste((244, 242, 255), (x+w//2-32, y+10), glyph(n, 64)); d.text((x+w//2, y+92), n, font=f, fill=(169, 164, 200), anchor="mm")
s.save(sys.argv[1]); print(len(names))
