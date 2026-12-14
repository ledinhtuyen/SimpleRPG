#!/usr/bin/env python3
"""Cắt hiệu ứng từ gói PVFX Foundry (nerijs, CC0) thành dải khung ngang và sinh bảng thông số cho Java + web.

Cách dùng: python3 tools/pvfx_import.py <thư mục gói đã giải nén>
Ghi: res/fx/vfx/*.png, web/res/fx/vfx/*.png, web/js/vfx.js, src/game/gfx/VfxData.java
"""
import json, os, shutil, sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# tên dùng trong game -> (id hiệu ứng, biến thể màu hoặc None)
PICK = {
    'strike': ('lightning/lightning-strike', None),
    'shuriken': ('projectiles/shuriken-flight', None),
    'shuriken_hit': ('projectiles/shuriken-impact', None),
    'fireball': ('projectiles/fireball-flight', None),
    'fireball_hit': ('projectiles/fireball-impact', None),
    'ice_shard': ('projectiles/ice-shard-flight', None),
    'ice_hit': ('projectiles/ice-shard-impact', None),
    'hit_spark': ('impacts/hit-spark', None),
    'sanctuary': ('holy/sanctuary', None),
    'ring': ('impacts/shockwave-ring', 'solar'),
    'nova': ('holy/holy-nova', None),
    'spin_slash': ('melee/spin-slash', None),
    'thrust': ('melee/spear-thrust', None),
    'wave': ('wind/wind-slash-wave', None),
}

# điểm neo ghi đè: vòng chém neo ở tâm vòng (không phải chân nhân vật)
PIVOT = {'spin_slash': (62, 38)}

def main(pack):
    out_dirs = [os.path.join(ROOT, 'res/fx/vfx'), os.path.join(ROOT, 'web/res/fx/vfx')]
    for d in out_dirs:
        shutil.rmtree(d, ignore_errors=True); os.makedirs(d)
    meta = {}
    for name, (eid, var) in PICK.items():
        base = os.path.join(pack, 'effects', eid)
        if var: base = os.path.join(base, 'variants', var)
        base = os.path.join(base, 'lit', 'grid')
        m = json.load(open(os.path.join(base, 'manifest.json')))
        sheet = Image.open(os.path.join(base, 'sprite-sheet.png')).convert('RGBA')
        w, h = m['source_size']; n = len(m['frames'])
        strip = Image.new('RGBA', (w * n, h), (0, 0, 0, 0))
        for i, f in enumerate(m['frames']):
            s = f['sheet']
            strip.paste(sheet.crop((s['x'], s['y'], s['x'] + s['width'], s['y'] + s['height'])), (i * w, 0))
        for d in out_dirs: strip.save(os.path.join(d, name + '.png'))
        ms = round(sum(f['duration']['numerator_ms'] / f['duration']['denominator'] for f in m['frames']) / n)
        px, py = PIVOT.get(name, m['pivot'])
        meta[name] = dict(w=w, h=h, n=n, ms=ms, px=px, py=py, loop=m['loop_mode'] == 'loop')
    # JS
    js = ["'use strict';", '/* Sinh tự động bởi tools/pvfx_import.py - hiệu ứng từ PVFX Foundry (nerijs, CC0). */',
          '/** w,h: ô khung; n: số khung; ms: thời gian mỗi khung; px,py: điểm neo; loop: lặp. */', 'const VFX = {']
    for k, v in meta.items():
        js.append("  %s: { w: %d, h: %d, n: %d, ms: %d, px: %d, py: %d, loop: %s }," % (k, v['w'], v['h'], v['n'], v['ms'], v['px'], v['py'], str(v['loop']).lower()))
    js.append('};')
    open(os.path.join(ROOT, 'web/js/vfx.js'), 'w', encoding='utf-8').write('\n'.join(js) + '\n')
    # Java
    j = ['package game.gfx;', '', 'import java.util.HashMap;', 'import java.util.Map;', '',
         '/** Sinh tự động bởi tools/pvfx_import.py - thông số hiệu ứng từ PVFX Foundry (nerijs, CC0). */',
         'final class VfxData {', '\tstatic final Map<String, int[]> INFO = new HashMap<String, int[]>();',
         '\t// {w, h, n, ms, px, py, loop}', '\tstatic {']
    for k, v in meta.items():
        j.append('\t\tINFO.put("%s", new int[] { %d, %d, %d, %d, %d, %d, %d });' % (k, v['w'], v['h'], v['n'], v['ms'], v['px'], v['py'], 1 if v['loop'] else 0))
    j += ['\t}', '}', '']
    open(os.path.join(ROOT, 'src/game/gfx/VfxData.java'), 'w', encoding='utf-8').write('\n'.join(j))
    print(json.dumps(meta, indent=1))

if __name__ == '__main__':
    main(sys.argv[1])
