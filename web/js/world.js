'use strict';

// ======================= Level =======================
const TYPE_GROUND = 0, TYPE_OBSTACLE = 1, TYPE_WALL = 2, TYPE_HAZARD = 3;

// Cổng nằm trên một trong 4 bức tường: 0 trái, 1 phải, 2 trên, 3 dưới
const SIDE_LEFT = 0, SIDE_RIGHT = 1, SIDE_TOP = 2, SIDE_BOTTOM = 3;
const SIDE_DIR = [[1, 0], [-1, 0], [0, 1], [0, -1]];      // hướng đi VÀO trong bản đồ từ cổng đó
const SIDE_OPP = [1, 0, 3, 2];

/** Một cổng nhỏ rộng 2 ô trên viền bản đồ, có hoạt ảnh mở/đóng. */
class Gate {
  constructor(side, a) {
    this.side = side; this.a = a;                       // a: ô đầu tiên của cổng dọc theo tường
    if (side === SIDE_LEFT) { this.c0 = this.c1 = 0; this.r0 = a; this.r1 = a; }
    else if (side === SIDE_RIGHT) { this.c0 = this.c1 = COLS - 1; this.r0 = a; this.r1 = a; }
    else if (side === SIDE_TOP) { this.r0 = this.r1 = 0; this.c0 = a; this.c1 = a; }
    else { this.r0 = this.r1 = ROWS - 1; this.c0 = a; this.c1 = a; }
    this.open = true; this.openness = 1;
  }
  contains(c, r) { return c >= this.c0 && c <= this.c1 && r >= this.r0 && r <= this.r1; }
  get cx() { return (this.c0 + this.c1 + 1) * T / 2; }
  get cy() { return (this.r0 + this.r1 + 1) * T / 2; }
  get vertical() { return this.side < 2; }               // cổng ở tường trái/phải
  /** Ô trống đầu tiên ngay phía trong cổng. */
  innerCell() {
    const d = SIDE_DIR[this.side];
    return this.vertical ? [this.c0 + d[0], this.a] : [this.a, this.r0 + d[1]];
  }
  /** Điểm cách tâm cổng k ô về phía trong bản đồ. */
  inner(k) { const d = SIDE_DIR[this.side]; return [this.cx + d[0] * k * T, this.cy + d[1] * k * T]; }
  blocking() { return this.openness < 0.6; }
  update() {
    const target = this.open ? 1 : 0;
    if (this.openness < target) this.openness = Math.min(target, this.openness + 1 / 40);
    else if (this.openness > target) this.openness = Math.max(target, this.openness - 1 / 30);
  }
}

class Level {
  constructor() {
    this.cols = COLS; this.rows = ROWS;
    this.type = [];
    for (let c = 0; c < COLS; c++) this.type.push(new Array(ROWS).fill(TYPE_GROUND));
    this.image = null;
    this.entry = new Gate(SIDE_LEFT, 20);              // do bộ sinh bản đồ chọn lại
    this.exit = new Gate(SIDE_RIGHT, 20);
    this.introOpen = true;       // lúc vào ải cả hai cổng đang mở; nhân vật đi vào rồi chúng đóng sập lại
    this.exitOpen = false;       // cổng ra mở khi dọn xong ải
    this.arenaC = COLS / 2; this.arenaR = ROWS / 2;    // tâm đấu trường (nơi trùm xuất hiện)
    this.dark = false;           // hang động: tầm nhìn bị giới hạn trong vòng sáng quanh nhân vật
  }
  /** Chạy hoạt ảnh mở/đóng cổng mỗi tick. */
  update() {
    this.entry.open = this.introOpen;
    this.exit.open = this.introOpen || this.exitOpen;
    this.entry.update(); this.exit.update();
  }
  /** Nhân vật đã bước vào ô cổng ra. */
  exitReached(px, py) { return this.exit.contains(Math.floor(px / T), Math.floor(py / T)); }
  gateSolid(c, r) {
    return (this.entry.contains(c, r) && this.entry.blocking()) || (this.exit.contains(c, r) && this.exit.blocking());
  }
  isSolidCell(c, r) {
    if (c < 0 || r < 0 || c >= this.cols || r >= this.rows) return true;
    const t = this.type[c][r];
    if (t === TYPE_OBSTACLE || t === TYPE_WALL) return true;
    return this.gateSolid(c, r);
  }
  solidAt(px, py) { return this.isSolidCell(Math.floor(px / T), Math.floor(py / T)); }
  wallAt(px, py) {
    const c = Math.floor(px / T), r = Math.floor(py / T);
    if (c < 0 || r < 0 || c >= this.cols || r >= this.rows) return true;
    return this.type[c][r] === TYPE_WALL || this.gateSolid(c, r);
  }
  wallBlocked(cx, cy, hw, hh) {
    return this.wallAt(cx - hw, cy - hh) || this.wallAt(cx + hw, cy - hh) || this.wallAt(cx - hw, cy + hh) || this.wallAt(cx + hw, cy + hh);
  }
  blocked(cx, cy, hw, hh) {
    return this.solidAt(cx - hw, cy - hh) || this.solidAt(cx + hw, cy - hh) || this.solidAt(cx - hw, cy + hh) || this.solidAt(cx + hw, cy + hh);
  }
  hazardAt(px, py) {
    const c = Math.floor(px / T), r = Math.floor(py / T);
    return c >= 0 && r >= 0 && c < this.cols && r < this.rows && this.type[c][r] === TYPE_HAZARD;
  }
  startX() { return this.entry.cx; }
  startY() { return this.entry.cy; }

  /** Cổng nhỏ của TilesetTemple: ô (9,9) = vòm mở, ô (8,9) = cửa sổ chớp đóng. */
  static arch() { return Assets.tile('Temple', 9, 9); }
  static shut() { return Assets.tile('Temple', 8, 9); }

  render(g, offY) {
    g.drawImage(this.image, 0, offY);
    const t = performance.now() / 1000;
    this.renderGate(g, this.entry, offY, t);
    this.renderGate(g, this.exit, offY, t);
  }

  /** Cổng nhỏ: mỗi ô đóng là cửa chớp, mở là vòm tối; chuyển cảnh bằng cách trộn mờ. */
  renderGate(g, gate, offY, t) {
    const p = gate.openness, open = Level.arch(), shut = Level.shut();
    for (let c = gate.c0; c <= gate.c1; c++) for (let r = gate.r0; r <= gate.r1; r++) {
      const x = c * T, y = offY + r * T;
      g.drawImage(shut, x, y);
      if (p > 0) { g.globalAlpha = Math.min(1, p); g.drawImage(open, x, y); g.globalAlpha = 1; }
    }
  }
}

// ======================= LevelGenerator =======================
const LevelGenerator = {
  /** prev: {side, a} của cổng ra ải trước (null nếu là ải đầu). */
  generate(th, seed, arena, prev) {
    const lv = new Level();
    const rnd = new Rand(seed);
    const C = lv.cols, R = lv.rows;
    const lenOf = side => side < 2 ? R : C;
    const rndA = side => 5 + rnd.nextInt(lenOf(side) - 13);          // 5 .. len-9 (cổng rộng 4 ô)
    // Cổng VÀO nằm ở tường đối diện cổng RA của ải trước (cùng vị trí dọc tường), để có cảm giác sang map mới
    let es, ea;
    if (prev) { es = SIDE_OPP[prev.side]; ea = Math.min(prev.a, lenOf(es) - 9); }
    else { es = rnd.nextInt(4); ea = rndA(es); }
    const entry = new Gate(es, ea);
    // Hai cổng cách nhau ít nhất nửa chiều rộng bản đồ.
    let exit = null;
    for (let i = 0; i < 80 && !exit; i++) {
      const xs = rnd.nextInt(4), g2 = new Gate(xs, rndA(xs));
      if (Math.hypot(g2.cx - entry.cx, g2.cy - entry.cy) / T >= C / 2) exit = g2;
    }
    if (!exit) { const xs = SIDE_OPP[es]; exit = new Gate(xs, rndA(xs)); }
    lv.entry = entry; lv.exit = exit; lv.dark = !!th.dark;
    const grid = () => { const a = []; for (let c = 0; c < C; c++) a.push(new Array(R).fill(false)); return a; };

    let solid = grid();
    const dens = arena ? th.obstacleDensity * 0.8 : th.obstacleDensity;
    for (let c = 1; c < C - 1; c++) for (let r = 1; r < R - 1; r++) solid[c][r] = rnd.nextDouble() < dens;
    for (let it = 0; it < 3; it++) {
      const n = grid();
      for (let c = 1; c < C - 1; c++) for (let r = 1; r < R - 1; r++) {
        let k = 0;
        for (let dc = -1; dc <= 1; dc++) for (let dr = -1; dr <= 1; dr++)
          if ((dc !== 0 || dr !== 0) && solid[c + dc][r + dr]) k++;
        n[c][r] = solid[c][r] ? k >= 3 : k >= 5;
      }
      solid = n;
    }

    lv.fireflies = th.fireflies;
    if (th.ramparts) {
      for (let i = 1; i <= 3; i++) {
        const c = Math.floor(C * i / 4), gap = (i === 2 ? 8 : R - 9) + rnd.nextInt(5) - 2;
        for (let r = 3; r < R - 3; r++) solid[c][r] = Math.abs(r - gap) > 2;
        this.clear(solid, c - 2, gap - 2, c + 2, gap + 2);
      }
    }
    this.clearGate(solid, entry); this.clearGate(solid, exit);
    const left = lv.arenaC - 12, right = lv.arenaC + 12, top = lv.arenaR - 10, bottom = lv.arenaR + 9;
    if (arena) this.clear(solid, left, top, right, bottom);

    const ei = entry.innerCell(), xi = exit.innerCell();
    if (!this.flood(solid, ei[0], ei[1])[xi[0]][xi[1]]) this.carve(solid, rnd, ei[0], ei[1], xi[0], xi[1]);
    if (arena && !this.flood(solid, ei[0], ei[1])[lv.arenaC][lv.arenaR]) this.carve(solid, rnd, ei[0], ei[1], lv.arenaC, lv.arenaR);

    const seen = this.flood(solid, ei[0], ei[1]);
    for (let c = 1; c < C - 1; c++) for (let r = 1; r < R - 1; r++)
      if (!solid[c][r] && !seen[c][r]) solid[c][r] = true;

    const img = Assets.canvas(C * T, R * T);
    const g = img.getContext('2d');
    const used = grid();
    for (let c = 0; c < C; c++) for (let r = 0; r < R; r++) {
      const isGate = entry.contains(c, r) || exit.contains(c, r);
      const border = !isGate && (c === 0 || r === 0 || c === C - 1 || r === R - 1);
      g.drawImage(this.pick(th.ground, rnd, th.variantChance), c * T, r * T);
      if (border) lv.type[c][r] = TYPE_WALL;
      else if (solid[c][r]) lv.type[c][r] = TYPE_OBSTACLE;
    }
    for (let c = 0; c < C; c++) for (let r = 0; r < R; r++)
      if (lv.type[c][r] === TYPE_WALL) g.drawImage(th.wall, c * T, r * T);
    for (let c = 1; c < C - 2; c++) for (let r = 1; r < R - 2; r++) {
      if (th.big.length === 0 || used[c][r]) continue;
      if (solid[c][r] && solid[c + 1][r] && solid[c][r + 1] && solid[c + 1][r + 1] && !used[c + 1][r] &&
        !used[c][r + 1] && !used[c + 1][r + 1] && rnd.nextDouble() < 0.8) {
        g.drawImage(th.big[rnd.nextInt(th.big.length)], c * T, r * T);
        used[c][r] = used[c + 1][r] = used[c][r + 1] = used[c + 1][r + 1] = true;
      }
    }
    for (let c = 1; c < C - 1; c++) for (let r = 1; r < R - 1; r++) {
      if (!solid[c][r] || used[c][r]) continue;
      // hang động: khối đá đen, chỉ ô trên cùng (giáp nền) có viền nâu
      const tile = th.rim ? ((r > 0 && solid[c][r - 1]) ? th.fill : th.rim) : this.pick(th.obstacles, rnd, 0);
      g.drawImage(tile, c * T, r * T);
    }

    for (let c = 1; c < C - 1; c++) for (let r = 1; r < R - 1; r++) {
      if (lv.type[c][r] !== TYPE_GROUND) continue;
      const nearGate = [entry, exit].some(gt => Math.hypot(c - (gt.c0 + gt.c1) / 2, r - (gt.r0 + gt.r1) / 2) < 9);
      const safe = nearGate || (arena && c >= left && c <= right && r >= top && r <= bottom);
      if (!safe && th.hazard && rnd.nextDouble() < th.hazardDensity) {
        lv.type[c][r] = TYPE_HAZARD;
        g.drawImage(th.hazard, c * T, r * T);
      } else if (th.deco.length > 0 && rnd.nextDouble() < th.decoDensity) {
        g.drawImage(th.deco[rnd.nextInt(th.deco.length)], c * T, r * T);
      }
    }
    lv.image = img;
    lv.gateClosed = th.wall;
    return lv;
  },

  pick(a, rnd, rareBias) {
    if (a.length === 1 || rnd.nextDouble() >= rareBias) return a[0];
    return a[1 + rnd.nextInt(a.length - 1)];
  },

  /** Chừa một vùng trống 6 ô trước cổng. */
  clearGate(s, gt) {
    const a = gt.a, C = s.length, R = s[0].length;
    if (gt.side === SIDE_LEFT) this.clear(s, 1, a - 2, 6, a + 3);
    else if (gt.side === SIDE_RIGHT) this.clear(s, C - 7, a - 2, C - 2, a + 3);
    else if (gt.side === SIDE_TOP) this.clear(s, a - 2, 1, a + 3, 6);
    else this.clear(s, a - 2, R - 7, a + 3, R - 2);
  },

  clear(s, c0, r0, c1, r1) {
    for (let c = Math.max(1, c0); c <= Math.min(s.length - 2, c1); c++)
      for (let r = Math.max(1, r0); r <= Math.min(s[0].length - 2, r1); r++) s[c][r] = false;
  },

  flood(s, sc, sr) {
    const seen = s.map(col => new Array(col.length).fill(false));
    const q = [[sc, sr]];
    seen[sc][sr] = true;
    const dc = [1, -1, 0, 0], dr = [0, 0, 1, -1];
    for (let h = 0; h < q.length; h++) {
      const p = q[h];
      for (let i = 0; i < 4; i++) {
        const nc = p[0] + dc[i], nr = p[1] + dr[i];
        if (nc < 1 || nr < 1 || nc >= s.length - 1 || nr >= s[0].length - 1 || seen[nc][nr] || s[nc][nr]) continue;
        seen[nc][nr] = true;
        q.push([nc, nr]);
      }
    }
    return seen;
  },

  carve(s, rnd, sc, sr, tc, tr) {
    let c = sc, r = sr;
    while (c !== tc || r !== tr) {
      if (c !== tc && (r === tr || rnd.nextInt(3) !== 0)) c += Math.sign(tc - c);
      else r += Math.sign(tr - r);
      this.clear(s, c - 1, r - 1, c + 1, r + 1);
    }
  },

  openCells(lv) {
    const out = [];
    for (let c = 1; c < lv.cols - 1; c++) for (let r = 1; r < lv.rows - 1; r++)
      if (lv.type[c][r] === TYPE_GROUND) out.push([c, r]);
    return out;
  },
};

// ======================= Stages =======================
const ShotKind = {
  FIRE: { sprite: 'Fireball.png', damage: 12, speed: 3.4 },
  WATER: { sprite: 'EnergyBall.png', damage: 10, speed: 3.2, slow: 110 },
};

const AI = { CHASER: 'CHASER', FLYER: 'FLYER', HOPPER: 'HOPPER', SHOOTER: 'SHOOTER', CHARGER: 'CHARGER' };
// sprite, hp, speed, damage, ai, score, shot
const E = (sprite, hp, speed, contactDamage, ai, score, shot) => ({ sprite, hp, speed, contactDamage, ai, score, shot: shot || null });
const EnemyType = {
  SLIME: E('Slime', 30, 0.9, 8, AI.CHASER, 10),
  SLIME_B: E('Slime2', 36, 1.0, 9, AI.CHASER, 12),
  BAT: E('BlueBat', 18, 1.9, 6, AI.FLYER, 12),
  MUSHROOM: E('Mushroom', 40, 1.0, 8, AI.HOPPER, 15),
  MUSHROOM_B: E('Mushroom2', 48, 1.1, 9, AI.HOPPER, 18),
  KAPPA: E('KappaGreen', 36, 0.9, 8, AI.SHOOTER, 20, ShotKind.WATER),
  OCTOPUS: E('Octopus', 46, 0.8, 8, AI.SHOOTER, 22, ShotKind.WATER),
  SNAKE: E('Snake', 36, 1.6, 10, AI.CHASER, 15),
  RACOON: E('Racoon', 52, 1.2, 10, AI.CHARGER, 22),
  MOLE: E('Mole', 44, 1.1, 10, AI.HOPPER, 18),
  FLAM: E('Flam', 40, 0.9, 8, AI.SHOOTER, 25, ShotKind.FIRE),
  SPIRIT: E('Spirit', 30, 1.6, 9, AI.FLYER, 25),
  SKULL: E('Skull', 56, 1.1, 11, AI.CHASER, 25),
  LANTERN: E('LanternRed', 46, 0.7, 8, AI.SHOOTER, 25, ShotKind.FIRE),
  SKULL_B: E('SkullBlue', 72, 1.3, 12, AI.CHASER, 35),
  CYCLOPE: E('Cyclope', 84, 1.0, 14, AI.CHARGER, 40),
  BEAST: E('Beast', 92, 1.1, 14, AI.CHARGER, 45),
  DRAGON: E('Dragon', 72, 0.9, 10, AI.SHOOTER, 45, ShotKind.FIRE),
};

// Chiêu thức riêng của từng loại quái (cũng dùng để phản đòn khi bị trúng)
const SKILLS = {
  SLAM: ['SLIME', 'SLIME_B', 'SNAKE', 'SKULL_B'],
  SHIELD: ['RACOON', 'MOLE'],  // dựng khiên giảm 65% sát thương
  RALLY: ['CYCLOPE', 'BEAST'], // gầm thét: đồng bọn xung quanh chạy nhanh hơn
  SPORES: ['MUSHROOM'],
  HEAL: ['MUSHROOM_B'],        // chữa lành quái xung quanh
  DETONATE: ['SKULL'],         // kamikaze tự nổ
  BLINK: ['SPIRIT'],           // dịch chuyển sát người chơi
  FAN: ['KAPPA', 'OCTOPUS'],
  FIRE_FAN: ['FLAM'],
  BARRAGE: ['DRAGON'],         // ba loạt đạn lửa liên tiếp
  LUNGE: ['BAT'],
  SUMMON: ['LANTERN'],
};
for (const k in EnemyType) EnemyType[k].skill = 'NONE';
for (const sk in SKILLS) for (const n of SKILLS[sk]) EnemyType[n].skill = sk;

const Stages = {
  COUNT: 10,
  defs: null,
  get(i) { if (!this.defs) this.build(); return this.defs[i]; },
  hasArena(i) { return this.get(i).boss !== 'NONE'; },

  build() {
    const t = (s, c, r) => Assets.tile(s, c, r);
    const on = (ground, s, c, r) => Assets.over(ground, t(s, c, r));
    const two = (ground, s, c, r) => Assets.over(Assets.scale(ground, 2), Assets.tile2(s, c, r));
    const theme = () => ({
      ground: [], deco: [], obstacles: [], big: [], wall: null, hazard: null,
      obstacleDensity: 0.30, hazardDensity: 0, decoDensity: 0.07, variantChance: 0.35,
    });
    const d = [];

    const forest = theme();
    const grass = t('Floor', 0, 12);
    forest.ground = [grass, t('Floor', 1, 12), t('Floor', 2, 12), t('Floor', 3, 12)];
    forest.deco = [on(grass, 'Nature', 2, 11), on(grass, 'Nature', 0, 11), on(grass, 'Nature', 1, 11), on(grass, 'Nature', 6, 11)];
    forest.obstacles = [on(grass, 'Nature', 12, 13), on(grass, 'Nature', 13, 13)];
    forest.big = [two(grass, 'Nature', 0, 0), two(grass, 'Nature', 2, 0), two(grass, 'Nature', 6, 0)];
    forest.wall = on(grass, 'Nature', 1, 1);
    forest.decoDensity = 0.05;
    d.push({ name: 'Rừng Lá', story: 'Khu rừng ngoài làng đã bị yêu quái chiếm đóng.', music: 'stage1', theme: forest,
      roster: [EnemyType.SLIME, EnemyType.BAT, EnemyType.MUSHROOM, EnemyType.KAPPA], waves: [12, 16], boss: 'NONE' });

    const lake = theme();
    const dark = t('Floor', 11, 12);
    lake.ground = [dark, t('Floor', 12, 12), t('Floor', 13, 12), t('Floor', 14, 12)];
    lake.deco = [on(dark, 'Nature', 2, 11), on(dark, 'Nature', 7, 11)];
    lake.obstacles = [t('Water', 11, 0), t('Water', 11, 1)];
    lake.wall = on(dark, 'Nature', 1, 1);
    lake.obstacleDensity = 0.34;
    lake.decoDensity = 0.04;
    d.push({ name: 'Đầm Nước', story: 'Bọn thủy quái phá đê, nước tràn lên khắp nơi.', music: 'stage2', theme: lake,
      roster: [EnemyType.KAPPA, EnemyType.OCTOPUS, EnemyType.SLIME_B, EnemyType.MUSHROOM_B], waves: [14, 18], boss: 'NONE' });

    // --- Hang động: nền đá xanh sẫm, khối đá đen viền nâu (TilesetHole), chỉ nhìn thấy quanh nhân vật ---
    const caveTheme = (tintC, lava) => {
      const th = theme();
      const bases = [t('Volcano', 0, 3), t('Volcano', 1, 3), t('Volcano', 0, 4)].map(x => Assets.tint(x, tintC[0], tintC[1], tintC[2]));
      th.ground = bases; th.variantChance = 0.3;
      th.deco = [on(bases[0], 'Temple', 12, 11), on(bases[0], 'Temple', 13, 11), on(bases[0], 'Temple', 14, 11)];
      th.rim = t('Hole', 1, 0); th.fill = t('Hole', 1, 1);
      th.obstacles = [th.fill];
      th.wall = th.fill;
      th.obstacleDensity = 0.36; th.decoDensity = 0.09;
      if (lava) { th.hazard = t('Volcano', 1, 9); th.hazardDensity = 0.05; }
      th.dark = true;
      return th;
    };
    const cave1 = caveTheme([0.62, 0.7, 0.95], false);
    const cave2 = caveTheme([0.85, 0.62, 0.7], true);

    d.push({ name: 'Hang Dơi', story: 'Lối tắt xuyên núi tối đen như mực... chỉ thấy đường quanh mình.', music: 'cave', theme: cave1,
      roster: [EnemyType.BAT, EnemyType.MOLE, EnemyType.SNAKE, EnemyType.SLIME_B, EnemyType.OCTOPUS], waves: [14, 18], boss: 'NONE' });

    const desert = theme();
    const sand = t('Floor', 1, 1);
    desert.ground = [sand];
    desert.deco = [on(sand, 'Nature', 15, 18), on(sand, 'Nature', 16, 18), on(sand, 'Nature', 17, 18)];
    desert.obstacles = [on(sand, 'Nature', 15, 9), on(sand, 'Nature', 17, 13), on(sand, 'Nature', 18, 13)];
    desert.big = [two(sand, 'Nature', 15, 10), two(sand, 'Nature', 15, 12)];
    desert.wall = t('Temple', 7, 6);
    desert.obstacleDensity = 0.36;
    desert.decoDensity = 0.10;
    d.push({ name: 'Sa Mạc Cát', story: 'Một con slime khổng lồ đang nuốt chửng cả đoàn lữ hành.', music: 'stage3', theme: desert,
      roster: [EnemyType.SNAKE, EnemyType.RACOON, EnemyType.MOLE, EnemyType.BAT, EnemyType.OCTOPUS], waves: [14, 10], boss: 'GIANT_SLIME' });

    const volcano = theme();
    const stone = t('Volcano', 0, 3);
    volcano.ground = [stone, t('Volcano', 1, 3), t('Volcano', 0, 4)];
    volcano.obstacles = [on(stone, 'Nature', 18, 9), on(stone, 'Nature', 17, 17), on(stone, 'Nature', 18, 17)];
    volcano.big = [two(stone, 'Nature', 15, 14), two(stone, 'Nature', 15, 16)];
    volcano.wall = t('Volcano', 5, 1);
    volcano.hazard = t('Volcano', 1, 9);
    volcano.hazardDensity = 0.07;
    d.push({ name: 'Núi Lửa', story: 'Dung nham sôi sục, lũ hỏa quái canh giữ lối vào Đền Quỷ.', music: 'stage4', theme: volcano,
      roster: [EnemyType.FLAM, EnemyType.SPIRIT, EnemyType.SKULL, EnemyType.LANTERN], waves: [16, 20], boss: 'NONE' });

    d.push({ name: 'Hang Dung Nham', story: 'Sâu dưới lòng đất, dung nham rực đỏ le lói trong bóng tối.', music: 'crypt', theme: cave2,
      roster: [EnemyType.SKULL, EnemyType.SPIRIT, EnemyType.BAT, EnemyType.RACOON, EnemyType.FLAM], waves: [16, 20], boss: 'NONE' });

    const temple = theme();
    const floor = t('Temple', 8, 0);
    temple.ground = [floor, t('Temple', 8, 2)];
    temple.variantChance = 0.04;
    temple.deco = [on(floor, 'Temple', 13, 11), on(floor, 'Temple', 14, 11)];
    temple.obstacles = [on(floor, 'Temple', 17, 12), on(floor, 'Temple', 1, 0), on(floor, 'Temple', 1, 1)];
    temple.big = [two(floor, 'Temple', 17, 13)];
    temple.wall = t('Temple', 7, 6);
    temple.obstacleDensity = 0.36;

    const ice = theme();
    ice.ground = [Assets.tint(stone, 0.8, 1.35, 1.8)];
    ice.obstacles = lake.obstacles;
    ice.wall = temple.wall;
    ice.deco = [on(ice.ground[0], 'Temple', 13, 11)];
    ice.obstacleDensity = 0.35;
    d.push({ name: 'Hồ Băng', story: 'Lách qua các hồ băng để tiếp cận thủy quái.', music: 'stage2', theme: ice,
      roster: [EnemyType.SLIME_B, EnemyType.KAPPA, EnemyType.OCTOPUS, EnemyType.SPIRIT], waves: [12, 16], boss: 'NONE' });

    const night = theme();
    night.ground = [dark];
    night.obstacles = forest.obstacles;
    night.wall = forest.wall;
    night.deco = lake.deco;
    night.big = forest.big;
    night.obstacleDensity = 0.32;
    night.dark = true;
    night.fireflies = true;
    d.push({ name: 'Rừng Đom Đóm', story: 'Trong rừng tối, hãy giữ khoảng cách với đàn dơi.', music: 'cave', theme: night,
      roster: [EnemyType.BAT, EnemyType.MUSHROOM_B, EnemyType.LANTERN, EnemyType.RACOON], waves: [9, 10, 11], boss: 'NONE' });

    const fort = theme();
    fort.ground = [sand];
    fort.obstacles = temple.obstacles;
    fort.wall = temple.wall;
    fort.deco = desert.deco;
    fort.big = desert.big;
    fort.obstacleDensity = 0.28;
    fort.ramparts = true;
    d.push({ name: 'Thành Đá', story: 'Phá ba lớp phòng thủ trước cửa Đền Quỷ.', music: 'stage3', theme: fort,
      roster: [EnemyType.BEAST, EnemyType.SKULL_B, EnemyType.CYCLOPE, EnemyType.DRAGON], waves: [9, 10, 12], boss: 'NONE' });

    d.push({ name: 'Đền Quỷ', story: 'Tướng Quân Quỷ Đỏ đang chờ ở gian cuối cùng.', music: 'stage5', theme: temple,
      roster: [EnemyType.SKULL_B, EnemyType.CYCLOPE, EnemyType.BEAST, EnemyType.DRAGON], waves: [16, 12], boss: 'RED_SAMURAI' });

    this.defs = d;
  },
};

// ======================= World =======================
const DIR8 = [[1, 0], [-1, 0], [0, 1], [0, -1], [1, 1], [1, -1], [-1, 1], [-1, -1]];
class World {
  constructor(level, run) {
    this.level = level; this.run = run;
    this.rnd = new Rand((Date.now() & 0x7fffffff) || 1);
    this.player = null;
    this.mobs = []; this.projectiles = []; this.pickups = []; this.fx = [];
    this.shake = 0;
    this.camX = 0; this.camY = 0;
    this.stats = Build.stats(run);
    this.xpVacuum = false;            // hút hết ngọc về người chơi (khi dọn xong ải)
    this.flow = new Int16Array(COLS * ROWS).fill(-1);
    this.flowKey = -1; this.flowTimer = 0;
    this.guide = false; this.exitFlow = null; this.guidePts = []; this.guideTimer = 0;
  }
  text(x, y, s, color) { this.fx.push(new FloatText(x, y, s, color)); }
  effect(kind, x, y) { this.fx.push(new Effect(kind, x, y)); }
  vfx(name, x, y, scale, alpha, angle, sy) { this.fx.push(new VfxEffect(name, x, y, scale, alpha, angle, sy)); }

  dropLoot(x, y, boss) {
    if (boss) {
      for (let i = 0; i < 8; i++) this.pickups.push(new Pickup('COIN', x + this.rnd.nextInt(80) - 40, y + this.rnd.nextInt(60) - 30));
      this.pickups.push(new Pickup('ONIGIRI', x - 24, y + 24));
      this.pickups.push(new Pickup('HEART', x + 24, y + 24));
      return;
    }
    const r = this.rnd.nextDouble();
    if (r < 0.50) this.pickups.push(new Pickup('COIN', x, y));
    else if (r < 0.60) this.pickups.push(new Pickup('HEART', x, y));
    else if (r < 0.64) this.pickups.push(new Pickup('ONIGIRI', x, y));
    else if (r < 0.69) this.pickups.push(new Pickup('GEM', x, y));
  }

  dropXp(x, y, v) {
    if (v >= 40) {   // trùm: một chùm ngọc lớn
      for (let i = 0; i < 6; i++) this.pickups.push(new Pickup('XP', x + this.rnd.nextInt(70) - 35, y + this.rnd.nextInt(50) - 25, Math.round(v / 6)));
      this.pickups.push(new Pickup('XP', x, y, 20));
      return;
    }
    this.pickups.push(new Pickup('XP', x + this.rnd.nextInt(9) - 4, y + this.rnd.nextInt(9) - 4, v));
  }

  // ---------- tìm đường theo bản đồ ----------
  /** BFS 8 hướng từ ô của người chơi; flow[ô] = số bước tới người chơi (-1: không tới được). */
  updateFlow() {
    const p = this.player, lv = this.level;
    const pc = Math.floor(p.x / T), pr = Math.floor(p.y / T), key = pc * 1000 + pr;
    if (key === this.flowKey && --this.flowTimer > 0) return;
    this.flowKey = key; this.flowTimer = 30;      // tính lại khi người chơi sang ô khác, hoặc mỗi 0,5 giây (cổng mở/đóng)
    const f = this.flow;
    f.fill(-1);
    if (pc < 0 || pr < 0 || pc >= COLS || pr >= ROWS) return;
    const q = new Int32Array(COLS * ROWS);
    let h = 0, t = 0;
    f[pc * ROWS + pr] = 0; q[t++] = pc * ROWS + pr;
    while (h < t) {
      const i = q[h++], c = (i / ROWS) | 0, r = i % ROWS, d = f[i] + 1;
      for (let k = 0; k < 8; k++) {
        const dc = DIR8[k][0], dr = DIR8[k][1], nc = c + dc, nr = r + dr;
        if (lv.isSolidCell(nc, nr)) continue;
        if (dc && dr && (lv.isSolidCell(c + dc, r) || lv.isSolidCell(c, r + dr))) continue;  // không cắt góc
        const j = nc * ROWS + nr;
        if (f[j] >= 0) continue;
        f[j] = d; q[t++] = j;
      }
    }
  }
  /** BFS 8 hướng từ ô trong cổng ra (dựng một lần) - dùng cho mũi tên chỉ đường. */
  buildExitFlow() {
    const lv = this.level, ei = lv.exit.innerCell(), f = new Int16Array(COLS * ROWS).fill(-1);
    const q = new Int32Array(COLS * ROWS); let h = 0, t = 0;
    f[ei[0] * ROWS + ei[1]] = 0; q[t++] = ei[0] * ROWS + ei[1];
    while (h < t) {
      const i = q[h++], c = (i / ROWS) | 0, r = i % ROWS, d = f[i] + 1;
      for (let k = 0; k < 8; k++) {
        const dc = DIR8[k][0], dr = DIR8[k][1], nc = c + dc, nr = r + dr;
        if (lv.isSolidCell(nc, nr)) continue;
        if (dc && dr && (lv.isSolidCell(c + dc, r) || lv.isSolidCell(c, r + dr))) continue;
        const j = nc * ROWS + nr;
        if (f[j] >= 0) continue;
        f[j] = d; q[t++] = j;
      }
    }
    this.exitFlow = f;
  }

  /** Đường đi từ người chơi tới cổng ra, lấy mẫu mỗi ~60px: chỉ gồm đoạn PHÍA TRƯỚC người chơi. */
  updateGuide() {
    if (!this.exitFlow) this.buildExitFlow();
    if (--this.guideTimer > 0) return;
    this.guideTimer = 6;
    const f = this.exitFlow, lv = this.level, p = this.player;
    let c = Math.floor(p.x / T), r = Math.floor(p.y / T);
    const pts = [[p.x, p.y]];
    for (let n = 0; n < 400; n++) {
      const here = f[c * ROWS + r];
      if (here <= 0) break;
      let best = null, bv = here;
      for (let k = 0; k < 8; k++) {
        const dc = DIR8[k][0], dr = DIR8[k][1], nc = c + dc, nr = r + dr;
        if (nc < 0 || nr < 0 || nc >= COLS || nr >= ROWS) continue;
        const v = f[nc * ROWS + nr];
        if (v < 0 || v >= bv) continue;
        if (dc && dr && (lv.isSolidCell(c + dc, r) || lv.isSolidCell(c, r + dr))) continue;
        bv = v; best = [nc, nr];
      }
      if (!best) break;
      c = best[0]; r = best[1];
      pts.push([(c + 0.5) * T, (r + 0.5) * T]);
    }
    const g = lv.exit; pts.push([g.cx, g.cy]);
    // lấy mẫu đều theo chiều dài
    const out = []; let acc = 70;      // bỏ ~70px đầu để mũi tên không đè lên nhân vật
    for (let i = 1; i < pts.length; i++) {
      const ax = pts[i - 1][0], ay = pts[i - 1][1], bx = pts[i][0], by = pts[i][1], seg = Math.hypot(bx - ax, by - ay);
      if (seg < 0.01) continue;
      while (acc <= seg) { out.push({ x: ax + (bx - ax) * acc / seg, y: ay + (by - ay) * acc / seg, i }); acc += 60; }
      acc -= seg;
    }
    // góc: hướng tới điểm kế tiếp (làm mượt)
    for (let i = 0; i < out.length; i++) {
      const a = out[i], b = out[Math.min(out.length - 1, i + 1)], bb = i === out.length - 1 ? { x: g.cx, y: g.cy } : b;
      a.ang = Math.atan2(bb.y - a.y, bb.x - a.x);
    }
    this.guidePts = out;
  }

  renderGuide(g) {
    const t = performance.now() / 1000, pts = this.guidePts, n = pts.length;
    const blink = 0.55 + 0.45 * Math.sin(t * 7);
    for (let i = 0; i < n; i++) {
      const a = pts[i];
      // sóng sáng chạy từ người chơi tới cổng
      const wave = 0.5 + 0.5 * Math.sin(t * 6 - i * 0.7);
      g.save();
      g.translate(a.x, a.y); g.rotate(a.ang);
      g.globalAlpha = Math.min(1, 0.4 + 0.6 * wave * blink + 0.1);
      g.fillStyle = '#fff04a'; g.strokeStyle = '#1a0f00'; g.lineWidth = 4; g.lineJoin = 'round';
      g.beginPath(); g.moveTo(16, 0); g.lineTo(-10, -14); g.lineTo(-3, 0); g.lineTo(-10, 14); g.closePath();
      g.stroke(); g.fill();
      g.restore();
    }
  }

  flowAt(c, r) { return (c < 0 || r < 0 || c >= COLS || r >= ROWS) ? -1 : this.flow[c * ROWS + r]; }
  flowDist(x, y) { return this.flowAt(Math.floor(x / T), Math.floor(y / T)); }

  /** Đường thẳng (x0,y0)->(x1,y1) không vướng vật cản (hộp nửa cạnh pad; pad=0: chỉ xét điểm). */
  lineClear(x0, y0, x1, y1, pad) {
    const lv = this.level, n = Math.ceil(Math.hypot(x1 - x0, y1 - y0) / 8);
    for (let i = 1; i < n; i++) {
      const x = x0 + (x1 - x0) * i / n, y = y0 + (y1 - y0) * i / n;
      if (pad > 0 ? lv.blocked(x, y, pad, pad) : lv.solidAt(x, y)) return false;
    }
    return true;
  }

  /** Hướng đi (vector đơn vị) để quái m tới người chơi theo bản đồ, hoặc null nếu không có đường. */
  pathDir(m) {
    const p = this.player;
    if (this.lineClear(m.x, m.y, p.x, p.y, m.hw)) {
      const dx = p.x - m.x, dy = p.y - m.y, d = Math.hypot(dx, dy) || 1;
      return { x: dx / d, y: dy / d };
    }
    const lv = this.level, c = Math.floor(m.x / T), r = Math.floor(m.y / T);
    const here = this.flowAt(c, r);
    let best = null, bv = here < 0 ? 1e9 : here;
    for (let k = 0; k < 8; k++) {
      const dc = DIR8[k][0], dr = DIR8[k][1], v = this.flowAt(c + dc, r + dr);
      if (v < 0 || v >= bv) continue;
      if (dc && dr && (lv.isSolidCell(c + dc, r) || lv.isSolidCell(c, r + dr))) continue;
      bv = v; best = [c + dc, r + dr];
    }
    if (!best) return null;
    const dx = (best[0] + 0.5) * T - m.x, dy = (best[1] + 0.5) * T - m.y, d = Math.hypot(dx, dy) || 1;
    return { x: dx / d, y: dy / d };
  }

  /** Đòn của người chơi: có thể chí mạng (x1,8). */
  hit(m, dmg, dx, dy, provoke = true, side = false) {
    const before = m.hp;
    let crit = false;
    if (this.stats.crit > 0 && this.rnd.nextDouble() < this.stats.crit) { dmg = Math.round(dmg * 1.8); crit = true; }
    m.damage(this, dmg, dx, dy, provoke, crit);
    const actual = Math.max(0, before - Math.max(0, m.hp));
    this.run[side ? 'sideDamage' : 'mainDamage'] += actual;
    if (!actual) return;
    const {skin, branch} = this.run;
    if (skin === 1 && !m.isBoss() && this.rnd.nextDouble() < 0.2) m.chill = 90;
    if (skin === 2 && crit) this.player.dashCd = Math.max(0, this.player.dashCd - 8);
    if (skin === 3) m.burn = 90;
    if (side) return;
    if (branch === 'fanA' && !m.isBoss() && this.rnd.nextDouble() < 0.3) {
      m.freeze = Math.max(60, m.freeze);
      this.vfx('ice_hit', m.x, m.y, 0.8);
    }
    if (branch === 'shurikenB') {
      let count = 0;
      for (const next of this.mobs) {
        if (next === m || !next.targetable() || Math.hypot(m.x - next.x, m.y - next.y) > 140) continue;
        this.vfx('strike', next.x, next.y, 0.5);
        next.damage(this, 10, 0, 0, false);
        if (++count === 2) break;
      }
    }
  }

  liveMobs() { let n = 0; for (const m of this.mobs) if (m.alive) n++; return n; }
  boss() { for (const m of this.mobs) if (m.alive && m.isBoss()) return m; return null; }

  update() {
    if (this.shake > 0) this.shake--;
    this.stats = Build.stats(this.run);
    if (this.player && this.player.tripleTicks > 0) this.stats.dmg *= 1.3;   // Cuồng nộ (ngọc vàng)
    this.level.update();
    this.player.update(this);
    this.updateFlow();
    if (this.guide) this.updateGuide();
    for (let i = 0; i < this.mobs.length; i++) {
      const m = this.mobs[i];
      if (m.chill > 0) m.chill--;
      if (m.burn > 0 && --m.burn % 30 === 0 && m.targetable()) {
        this.vfx('fireball_hit', m.x, m.y, 0.45);
        m.damage(this, 4, 0, 0, false);
      }
      if (!m.alive) continue;
      if (m.freeze > 0) m.freeze--;
      else m.update(this);
      if (m.root > 0) m.root--;
      if (m.alive && m.freeze + m.root > 0 && (m.freeze + m.root) % 40 === 0)
        this.vfx(m.freeze ? 'ice_hit' : 'sanctuary', m.x, m.y, 0.65, 0.55);
    }
    for (let i = 0; i < this.projectiles.length; i++) this.projectiles[i].update(this);
    for (let i = 0; i < this.pickups.length; i++) this.pickups[i].update(this);
    for (let i = 0; i < this.fx.length; i++) this.fx[i].update(this);
    this.separate();
    this.mobs = this.mobs.filter(e => e.alive);
    this.projectiles = this.projectiles.filter(e => e.alive);
    this.pickups = this.pickups.filter(e => e.alive);
    this.fx = this.fx.filter(e => e.alive);
  }

  separate() {
    const ms = this.mobs;
    for (let i = 0; i < ms.length; i++) {
      const a = ms[i];
      if (!a.targetable() || a.isBoss()) continue;
      for (let j = i + 1; j < ms.length; j++) {
        const b = ms[j];
        if (!b.targetable() || b.isBoss()) continue;
        const dx = b.x - a.x, dy = b.y - a.y, d = Math.hypot(dx, dy), min = 18;
        if (d < min && d > 0.001) {
          const push = (min - d) * 0.15;
          a.moveBy(this, -dx / d * push, -dy / d * push);
          b.moveBy(this, dx / d * push, dy / d * push);
        }
      }
    }
  }

  /**
   * Camera bám nhân vật (luôn ở giữa khung hình, như Vampire Survivors).
   * Trong hang động: chỉ thấy vòng sáng quanh nhân vật. Ngoài rìa bản đồ là màu đen.
   */
  render(g, offY) {
    const vw = W, vh = H - offY, p = this.player;
    this.camX = Math.round(p.x) - vw / 2; this.camY = Math.round(p.y) - vh / 2;
    let sx = 0, sy = 0;
    if (this.shake > 0) { sx = this.rnd.nextInt(5) - 2; sy = this.rnd.nextInt(5) - 2; }
    g.save();
    g.beginPath(); g.rect(0, offY, vw, vh); g.clip();
    g.fillStyle = '#000'; g.fillRect(0, offY, vw, vh);
    g.translate(-this.camX + sx, -this.camY + offY + sy);
    this.level.render(g, 0);
    if (this.level.fireflies) {
      const t = this.run.times[this.run.stage] / 60;
      for (let i = 0; i < 180; i++) {
        const x = 52 + i * 193 % ((COLS - 4) * T) + 16 * Math.cos(t + i);
        const y = 52 + i * 109 % ((ROWS - 4) * T) + 12 * Math.sin(t * 1.4 + i);
        g.fillStyle = 'rgba(224,255,98,0.22)'; g.fillRect(x - 3, y - 3, 10, 10);
        g.fillStyle = '#faff98'; g.fillRect(x, y, 4, 4);
      }
    }
    if (this.guide) this.renderGuide(g);
    const list = [this.player].concat(this.mobs, this.projectiles, this.pickups, this.fx);
    list.sort((a, b) => a.depth() - b.depth());
    for (const e of list) e.render(g, 0);
    g.restore();
    if (this.level.dark) g.drawImage(World.fog(vw, vh), 0, offY);
  }

  /** Lớp sương đen với một vòng sáng ở giữa (dựng một lần) - chỉ dùng trong hang. */
  static fog(vw, vh) {
    return Assets.cached('fog', () => {
      const c = Assets.canvas(vw, vh), g = c.getContext('2d');
      const gr = g.createRadialGradient(vw / 2, vh / 2, 0, vw / 2, vh / 2, FOG_R);
      gr.addColorStop(0, 'rgba(0,0,0,0)');
      gr.addColorStop(0.42, 'rgba(0,0,0,0)');
      gr.addColorStop(0.72, 'rgba(4,2,14,0.72)');
      gr.addColorStop(1, 'rgba(0,0,0,1)');
      g.fillStyle = gr; g.fillRect(0, 0, vw, vh);
      return c;
    });
  }
}
