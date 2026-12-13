'use strict';
/* Sinh tự động bởi tools/pvfx_import.py - hiệu ứng từ PVFX Foundry (nerijs, CC0). */
/** w,h: ô khung; n: số khung; ms: thời gian mỗi khung; px,py: điểm neo; loop: lặp. */
const VFX = {
  strike: { w: 96, h: 128, n: 18, ms: 80, px: 38, py: 118, loop: false },
  shuriken: { w: 36, h: 24, n: 8, ms: 60, px: 22, py: 12, loop: true },
  shuriken_hit: { w: 46, h: 48, n: 12, ms: 60, px: 34, py: 18, loop: false },
  fireball: { w: 72, h: 32, n: 6, ms: 70, px: 58, py: 16, loop: true },
  fireball_hit: { w: 64, h: 56, n: 13, ms: 70, px: 42, py: 32, loop: false },
  ice_shard: { w: 68, h: 32, n: 6, ms: 70, px: 50, py: 16, loop: true },
  ice_hit: { w: 70, h: 66, n: 14, ms: 70, px: 48, py: 31, loop: false },
  hit_spark: { w: 64, h: 64, n: 8, ms: 80, px: 32, py: 32, loop: false },
  sanctuary: { w: 132, h: 114, n: 40, ms: 60, px: 66, py: 80, loop: true },
  ring: { w: 120, h: 52, n: 16, ms: 70, px: 60, py: 30, loop: false },
  nova: { w: 128, h: 108, n: 25, ms: 70, px: 64, py: 48, loop: false },
  spin_slash: { w: 120, h: 72, n: 14, ms: 60, px: 62, py: 38, loop: false },
  thrust: { w: 72, h: 32, n: 10, ms: 60, px: 12, py: 16, loop: false },
  wave: { w: 84, h: 64, n: 14, ms: 60, px: 14, py: 32, loop: false },
};
