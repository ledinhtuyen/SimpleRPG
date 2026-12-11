# Ghép atlas 16x16 từ Ninja Adventure (CC0, pixel-boy) cho các id tile của SimpleRPG.
from PIL import Image
import sys
P = sys.argv[1] + '/Backgrounds/Tilesets/Tileset%s.png'
def t(sheet, c, r):
    return Image.open(P % sheet).convert('RGBA').crop((c*16, r*16, c*16+16, r*16+16))
def tint(im, r, g, b):
    px = im.load()
    out = im.copy(); q = out.load()
    for y in range(im.height):
        for x in range(im.width):
            R, G, B, A = px[x, y]
            q[x, y] = (min(255, int(R*r)), int(G*g), int(B*b), A)
    return out
def over(base, top):
    b = base.copy(); b.alpha_composite(top); return b
grass = t('Floor', 0, 12)
grass2 = t('Floor', 11, 12)
# thứ tự = id tile trong game
tiles = {
  0: t('Volcano', 5, 1),             # tường (ván tối)
  1: tint(t('Volcano', 1, 9), 0.85, 0.35, 0.3),  # lửa / dung nham (nhuộm đỏ cho khác cát)
  2: t('Water', 11, 0),              # nước
  3: grass,                          # cỏ
  4: t('Floor', 1, 1),               # đất (be)
  5: t('Floor', 0, 5),               # cát
  6: t('Volcano', 12, 0),            # đất 2 (lát đá)
  7: over(grass, t('Nature', 0, 11)),# hoa
  9: t('Dungeon', 1, 0),             # cổng (thay bí ngô)
  10: t('Dungeon', 5, 1),            # gạch
  11: tint(t('Water', 0, 12), 0.7, 0.5, 0.4),  # gạch 2 (ván gỗ sẫm)
  12: grass2,                        # cỏ 2
  13: over(grass2, t('Nature', 1, 10)), # bụi cây (thay xương rồng)
}
atlas = Image.new('RGBA', (16*16, 16), (0,0,0,0))
for i, im in tiles.items():
    atlas.paste(im, (i*16, 0))
atlas.save(sys.argv[2]); print('saved', sys.argv[2])
prev = atlas.resize((atlas.width*3, 48), Image.NEAREST)
bg = Image.new('RGBA', prev.size, (60,60,60,255)); bg.alpha_composite(prev); bg.save('atlas_prev.png')
