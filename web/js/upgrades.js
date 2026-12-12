'use strict';
/* Hệ thống lên cấp kiểu Vampire Survivors: quái rơi ngọc kinh nghiệm, đủ kinh nghiệm thì lên cấp
   và chọn 1 trong 3 nâng cấp (vũ khí mới, tăng cấp vũ khí, hoặc chỉ số nội tại). */

const UPG = {
  shuriken: { kind: 'weapon', name: 'Phi Tiêu', icon: 'items/up/Shuriken.png', max: 5,
    desc: ['Ném phi tiêu theo hướng ngắm.', '+4 sát thương.', '+1 phi tiêu mỗi lần ném.', 'Phi tiêu xuyên qua 1 quái.', '+1 phi tiêu, ném nhanh hơn, +4 sát thương.'] },
  kunai: { kind: 'weapon', name: 'Kunai Tự Dẫn', icon: 'items/up/Kunai.png', max: 5,
    desc: ['Tự phóng kunai vào quái gần nhất.', 'Phóng nhanh hơn, +3 sát thương.', '+1 kunai mỗi lượt.', '+5 sát thương, phóng nhanh hơn.', '+1 kunai, phóng nhanh hơn nữa.'] },
  orbit: { kind: 'weapon', name: 'Hỏa Cầu Hộ Thể', icon: 'items/up/BookFire.png', max: 5,
    desc: ['Một quả cầu lửa xoay quanh người.', '+1 quả cầu lửa.', '+4 sát thương, vòng xoay rộng hơn.', '+1 quả cầu lửa.', '+1 quả cầu lửa, +4 sát thương.'] },
  aura: { kind: 'weapon', name: 'Hào Quang', icon: 'items/up/Sun.png', max: 5,
    desc: ['Vòng sáng liên tục đốt quái ở gần.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rất rộng, +2 sát thương.'] },
  thunder: { kind: 'weapon', name: 'Sấm Sét', icon: 'items/up/ScrollThunder.png', max: 5,
    desc: ['Sét đánh ngẫu nhiên vào quái quanh bạn.', '+6 sát thương, đánh nhanh hơn.', '+1 tia sét mỗi lượt.', '+6 sát thương, đánh nhanh hơn.', '+1 tia sét, +8 sát thương.'] },
  might: { kind: 'passive', name: 'Sức Mạnh', icon: 'items/up/Meat.png', max: 5, desc: ['+10% sát thương của mọi vũ khí.'] },
  speed: { kind: 'passive', name: 'Giày Gió', icon: 'items/up/BootsWinged.png', max: 5, desc: ['+8% tốc độ chạy.'] },
  heart: { kind: 'passive', name: 'Tim Bền', icon: 'items/up/Heart.png', max: 5, desc: ['+20 máu tối đa (hồi luôn 20 máu).'] },
  armor: { kind: 'passive', name: 'Giáp Ninja', icon: 'items/up/ArmorNinja.png', max: 5, desc: ['Giảm 1 sát thương mỗi đòn nhận vào.'] },
  tome: { kind: 'passive', name: 'Đồng Hồ Cát', icon: 'items/up/Hourglass.png', max: 5, desc: ['Giảm 8% thời gian hồi của vũ khí.'] },
  magnet: { kind: 'passive', name: 'Bùa Hút', icon: 'items/up/PendantBlue.png', max: 5, desc: ['+35% tầm hút ngọc và vật phẩm.'] },
  regen: { kind: 'passive', name: 'Hồi Phục', icon: 'items/up/Medipack.png', max: 5, desc: ['Tự hồi máu dần theo thời gian.'] },
  // khi mọi thứ đã tối đa
  gold: { kind: 'extra', name: 'Túi Vàng', icon: 'items/up/MoneyBag.png', max: 99, desc: ['+100 điểm và +10 vàng.'] },
  food: { kind: 'extra', name: 'Cơm Nắm', icon: 'items/Onigiri.png', max: 99, desc: ['Hồi 50 máu.'] },
};
const MAX_WEAPONS = 4, MAX_PASSIVES = 4;

/** Chỉ số từng cấp của vũ khí. Chỉ số [1..5] là cấp thường, [6] là dạng TIẾN HOÁ. */
const WSTAT = {
  shuriken: { dmg: [0, 14, 18, 18, 18, 22, 30], cnt: [0, 1, 1, 2, 2, 3, 5], pierce: [0, 0, 0, 0, 1, 1, 3], cd: [0, 14, 14, 14, 14, 11, 8] },
  kunai:    { dmg: [0, 12, 15, 15, 20, 20, 28], cnt: [0, 1, 1, 2, 2, 3, 5], cd: [0, 70, 58, 52, 44, 36, 22] },
  orbit:    { dmg: [0, 10, 10, 14, 14, 18, 26], cnt: [0, 1, 2, 2, 3, 4, 6], r: [0, 60, 60, 70, 70, 78, 96] },
  aura:     { dmg: [0, 5, 6, 7, 8, 10, 16], r: [0, 52, 60, 68, 76, 92, 130], cd: [0, 36, 36, 36, 36, 36, 30] },
  thunder:  { dmg: [0, 20, 26, 26, 32, 40, 60], cnt: [0, 1, 1, 2, 2, 3, 6], cd: [0, 110, 95, 85, 72, 60, 40] },
};
/** Các cột hiển thị: [khoá, nhãn, kiểu] - d: sát thương (nhân Sức Mạnh), s: giây (nhân hồi chiêu), n: số. */
const WCOLS = {
  shuriken: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số tiêu', 'n'], ['pierce', 'Xuyên quái', 'n'], ['cd', 'Hồi', 's']],
  kunai: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số kunai', 'n'], ['cd', 'Hồi', 's']],
  orbit: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số cầu', 'n'], ['r', 'Bán kính', 'n']],
  aura: [['dmg', 'Sát thương', 'd'], ['r', 'Bán kính', 'n'], ['cd', 'Nhịp đốt', 's']],
  thunder: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số tia sét', 'n'], ['cd', 'Hồi', 's']],
};
/** Tiến hoá: vũ khí đạt cấp 5 + có nội tại ghép (bất kỳ cấp) -> thẻ TIẾN HOÁ khi lên cấp. */
const EVO = {
  shuriken: { passive: 'might', name: 'Bão Phi Tiêu', desc: 'Tung 5 phi tiêu xuyên 3 quái, ném cực nhanh.' },
  kunai: { passive: 'tome', name: 'Kunai Vô Ảnh', desc: 'Mưa 5 kunai tự dẫn, phóng gần như liên tục.' },
  orbit: { passive: 'armor', name: 'Hỏa Long Hộ Giáp', desc: '6 cầu lửa xoay trên vòng rộng, đốt rất đau.' },
  aura: { passive: 'heart', name: 'Thái Dương', desc: 'Vòng sáng khổng lồ, đốt nhanh, hồi 1 máu mỗi nhịp.' },
  thunder: { passive: 'speed', name: 'Thiên Lôi', desc: '6 tia sét mỗi lượt, đánh gần như liên tục.' },
};
const EVO_LEVEL = 6;
/** Giá trị ngắn của nội tại theo cấp l (dùng cho thẻ và sổ tay). */
const PFMT = {
  might: l => '+' + 10 * l + '% sát thương', speed: l => '+' + 8 * l + '% tốc độ chạy', heart: l => '+' + 20 * l + ' máu tối đa',
  armor: l => '-' + l + ' sát thương nhận', tome: l => '-' + 8 * l + '% hồi chiêu', magnet: l => '+' + 35 * l + '% tầm hút',
  regen: l => '1 máu / ' + (Math.max(40, 240 - 40 * l) / 60).toFixed(1).replace('.', ',') + ' giây',
};
for (const k in EVO) UPG['evo_' + k] = { kind: 'evo', base: k, name: EVO[k].name, icon: UPG[k].icon, max: 1, desc: [EVO[k].desc] };
const PARTNER = {};   // nội tại -> vũ khí ghép
for (const k in EVO) PARTNER[EVO[k].passive] = k;

/** Phẩm cấp thẻ nâng cấp (như chọn lõi trong TFT): Bạc +1 cấp, Vàng +2 cấp, Kim cương +3 cấp (tối đa tới cấp 5). */
const TIERS = [
  { name: 'BẠC', gain: 1, main: '#cdd5e3', dark: '#59627a', glow: 'rgba(205,213,227,0.14)' },
  { name: 'VÀNG', gain: 2, main: '#ffd24a', dark: '#8a5a00', glow: 'rgba(255,210,74,0.16)' },
  { name: 'KIM CƯƠNG', gain: 3, main: '#7df3ff', dark: '#2a5bd7', glow: 'rgba(125,243,255,0.18)' },
];

const Build = {
  lv(run, k) { return run.build[k] || 0; },

  /** Gieo phẩm cấp cho một thẻ: lên cấp càng cao càng dễ ra Vàng / Kim cương. */
  rollTier(run, rnd) {
    const L = run.level || 1, dia = Math.min(0.16, 0.04 + 0.006 * L), gold = Math.min(0.42, 0.24 + 0.01 * L), r = rnd.nextDouble();
    return r < dia ? 2 : r < dia + gold ? 1 : 0;
  },
  /** Số cấp thực tế thẻ k phẩm cấp tier cộng được. */
  gain(run, k, tier) {
    const u = UPG[k], l = run.build[k] || 0;
    if (u.kind === 'extra' || u.kind === 'evo') return 1;
    return Math.max(1, Math.min(TIERS[tier].gain, u.max - l));
  },

  stats(run) {
    const L = k => run.build[k] || 0;
    return {
      dmg: 1 + 0.1 * L('might'),
      cd: 1 - 0.08 * L('tome'),
      speed: 1 + 0.08 * L('speed'),
      maxHp: MAX_HP + 20 * L('heart'),
      armor: L('armor'),
      magnet: 80 * (1 + 0.35 * L('magnet')),
      regenEvery: L('regen') ? Math.max(40, 240 - 40 * L('regen')) : 0,
    };
  },

  /** Kinh nghiệm cần để lên từ `level` lên level+1. */
  xpNeed(level) { return 4 + level * 3; },

  count(run, kind) { return Object.keys(run.build).filter(k => UPG[k].kind === kind).length; },

  choices(run, rnd, n = 3) {
    const w = this.count(run, 'weapon'), p = this.count(run, 'passive');
    const pool = [], evos = [], boost = [];
    for (const k in UPG) {
      const u = UPG[k], l = run.build[k] || 0;
      if (u.kind === 'evo') continue;
      if (u.kind === 'extra' || l >= u.max) continue;
      if (!l && (u.kind === 'weapon' ? w >= MAX_WEAPONS : p >= MAX_PASSIVES)) continue;
      pool.push(k);
    }
    for (const k in EVO) {
      if ((run.build[k] || 0) === 5 && (run.build[EVO[k].passive] || 0) >= 1) evos.push('evo_' + k);
      else if ((run.build[k] || 0) >= 4 && !(run.build[EVO[k].passive] || 0) && pool.includes(EVO[k].passive)) boost.push(EVO[k].passive);
    }
    shuffle(pool, rnd);
    let out = evos.slice(0, n).concat(pool.slice(0, n - Math.min(n, evos.length)));
    // vũ khí gần tối đa: ưu tiên đưa nội tại ghép vào thẻ để người chơi biết đường tiến hoá
    if (boost.length && !out.includes(boost[0]) && rnd.nextDouble() < 0.6 && out.length) out[out.length - 1] = boost[0];
    if (out.length === 0) out = ['gold', 'food'];
    return out;
  },

  apply(run, player, k, w, tier = 0) {
    if (k === 'gold') { run.score += 100; run.coins += 10; return; }
    if (k === 'food') { player.heal(w, 50); return; }
    if (UPG[k].kind === 'evo') { run.build[UPG[k].base] = EVO_LEVEL; player.hp = Math.min(player.maxHp, player.hp + 30); w.text(player.x, player.y - 34, 'TIẾN HOÁ!', 'rgb(255,140,255)'); w.shake = 14; return; }
    const g = this.gain(run, k, tier);
    run.build[k] = (run.build[k] || 0) + g;
    if (k === 'heart') {
      player.maxHp = this.stats(run).maxHp;
      player.hp = Math.min(player.maxHp, player.hp + 20 * g);
    }
    if (tier > 0) w.text(player.x, player.y - 34, TIERS[tier].name + '! +' + g + ' cấp', TIERS[tier].main);
  },

  /** Dòng mô tả cho lần nâng cấp kế tiếp của k. */
  nextDesc(run, k, tier = 0) {
    const u = UPG[k], l = run.build[k] || 0, g = this.gain(run, k, tier);
    return u.kind === 'weapon' ? u.desc[Math.min(l + g - 1, u.desc.length - 1)] : u.desc[0];
  },

  /** Giá trị một ô trong bảng chỉ số của vũ khí k ở cấp l. */
  cell(k, col, l, st) {
    const v = WSTAT[k][col[0]][l];
    if (col[2] === 'd') return String(Math.round(v * st.dmg));
    if (col[2] === 's') return (v * st.cd / 60).toFixed(2).replace('.', ',') + 's';
    return String(v);
  },
  lvText(l) { return l >= EVO_LEVEL ? '★' : String(l); },

  /** Các dòng chỉ số "hiện tại → sau nâng" cho thẻ lên cấp. */
  statLines(run, k, tier = 0) {
    const u = UPG[k], l = run.build[k] || 0, st = this.stats(run), g = this.gain(run, k, tier);
    if (u.kind === 'weapon') {
      return WCOLS[k].map(c => {
        const b = this.cell(k, c, l + g, st);
        if (!l) return c[1] + ': ' + b;
        const a = this.cell(k, c, l, st);
        return c[1] + ': ' + (a === b ? b : a + ' → ' + b);
      });
    }
    if (u.kind === 'passive') return [l ? PFMT[k](l) + ' → ' + PFMT[k](l + g) : PFMT[k](l + g)];
    if (u.kind === 'evo') return WCOLS[u.base].map(c => c[1] + ': ' + this.cell(u.base, c, 5, st) + ' → ' + this.cell(u.base, c, EVO_LEVEL, st));
    return [];
  },
  /** Gợi ý ghép tiến hoá hiển thị cuối thẻ. */
  evoHint(run, k) {
    const u = UPG[k];
    if (u.kind === 'weapon' && EVO[k]) return 'Tiến hoá: cấp 5 + ' + UPG[EVO[k].passive].name;
    if (u.kind === 'passive' && PARTNER[k]) return 'Ghép ' + UPG[PARTNER[k]].name + ' cấp 5 → ' + EVO[PARTNER[k]].name;
    if (u.kind === 'evo') return 'Cần: ' + UPG[u.base].name + ' cấp 5 + ' + UPG[EVO[u.base].passive].name;
    return '';
  },

  /** Ảnh biểu tượng phóng nguyên lần sao cho cạnh lớn nhất ~ size px. */
  icon(k, size) {
    const path = UPG[k].icon;
    return Assets.cached('icon' + path + size, () => {
      const im = Assets.img(path);
      return Assets.scale(im, Math.max(1, Math.floor(size / Math.max(im.width, im.height))));
    });
  },
};

// ======================= Sổ tay nâng cấp =======================
/** Bảng hướng dẫn: công thức tiến hoá, chỉ số từng cấp của vũ khí và nội tại. Dùng làm lớp phủ trong menu / lúc tạm dừng. */
class Codex {
  constructor(run) {
    this.run = run || null; this.page = 0; this.pages = 7;
    this.prev = { x: 96, y: 330, w: 56, h: 90 }; this.next = { x: 1128, y: 330, w: 56, h: 90 };
    this.close = { x: W / 2 - 110, y: 604, w: 220, h: 44 };
  }
  rects() { return [this.prev, this.next, this.close]; }

  /** Trả về true khi người chơi đóng sổ tay. */
  update(inp) {
    if (inp.anyPressed('ArrowLeft', 'KeyA') || inp.clickedIn(this.prev)) { this.page = (this.page + this.pages - 1) % this.pages; Audio_.play('move'); }
    if (inp.anyPressed('ArrowRight', 'KeyD') || inp.clickedIn(this.next)) { this.page = (this.page + 1) % this.pages; Audio_.play('move'); }
    if (inp.confirmPressed() || inp.pausePressed() || inp.wasPressed('KeyH') || inp.clickedIn(this.close)) { Audio_.play('cancel'); return true; }
    return false;
  }

  stats() { return this.run ? Build.stats(this.run) : { dmg: 1, cd: 1 }; }

  render(g) {
    const X = 90, Y = 60, PW = 1100, PH = 600;
    g.fillStyle = 'rgba(0,0,0,0.78)'; g.fillRect(0, 0, W, H);
    Ui.panel(g, X, Y, PW, PH);
    const titles = ['SỔ TAY · TIẾN HOÁ VŨ KHÍ'].concat(Object.keys(EVO).map(k => 'SỔ TAY · ' + UPG[k].name.toUpperCase())).concat(['SỔ TAY · NỘI TẠI']);
    Ui.centered(g, titles[this.page], W / 2, Y + 50, Ui.font(true, 32), GOLD);
    if (this.page === 0) this.renderOverview(g);
    else if (this.page <= 5) this.renderWeapon(g, Object.keys(EVO)[this.page - 1]);
    else this.renderPassives(g);
    // mũi tên + chấm trang + nút đóng
    Ui.centered(g, '◀', this.prev.x + 28, this.prev.y + 58, Ui.font(true, 40), 'rgb(190,235,255)');
    Ui.centered(g, '▶', this.next.x + 28, this.next.y + 58, Ui.font(true, 40), 'rgb(190,235,255)');
    for (let i = 0; i < this.pages; i++) {
      g.fillStyle = i === this.page ? GOLD : 'rgba(255,255,255,0.3)';
      g.fillRect(W / 2 - this.pages * 11 + i * 22, Y + 66, 14, 6);
    }
    Ui.button(g, this.close, 'Đóng', false);
    Ui.centered(g, Game.input.touchMode ? 'Chạm ◀ ▶ để chuyển trang' : '◀ ▶ hoặc A / D chuyển trang · H / Esc / Enter đóng', W / 2, Y + PH - 4 + 22, Ui.font(false, 15), 'rgb(200,200,215)');
  }

  icon(g, k, x, y, size) {
    const im = Build.icon(k, size);
    g.drawImage(im, x + (size - im.width) / 2, y + (size - im.height) / 2);
  }

  renderOverview(g) {
    const run = this.run;
    Ui.centered(g, 'Vũ khí đạt CẤP 5 + có nội tại ghép (cấp nào cũng được) → khi lên cấp sẽ xuất hiện thẻ TIẾN HOÁ.', W / 2, 168, Ui.font(false, 19), '#fff');
    Ui.centered(g, 'Thẻ tiến hoá luôn được ưu tiên hiện ra. Vũ khí cấp 4+ sẽ hay gợi ý nội tại ghép của nó.', W / 2, 194, Ui.font(false, 17), 'rgb(200,200,215)');
    let y = 214;
    for (const k in EVO) {
      const e = EVO[k], have = run ? (run.build[k] || 0) : 0, hp = run ? (run.build[e.passive] || 0) : 0;
      g.fillStyle = have === EVO_LEVEL ? 'rgba(255,215,90,0.14)' : 'rgba(255,255,255,0.05)'; g.fillRect(130, y, 1020, 66);
      this.icon(g, k, 142, y + 8, 40);
      Ui.shadowText(g, UPG[k].name, 192, y + 28, Ui.font(true, 21), '#fff');
      Ui.shadowText(g, 'cấp 5', 192, y + 52, Ui.font(false, 15), have >= 5 ? 'rgb(120,255,140)' : 'rgb(170,170,190)');
      Ui.shadowText(g, '+', 400, y + 40, Ui.font(true, 30), GOLD);
      this.icon(g, e.passive, 436, y + 8, 40);
      Ui.shadowText(g, UPG[e.passive].name, 486, y + 28, Ui.font(true, 21), '#fff');
      Ui.shadowText(g, hp ? 'đang có cấp ' + hp : 'cấp bất kỳ', 486, y + 52, Ui.font(false, 15), hp ? 'rgb(120,255,140)' : 'rgb(170,170,190)');
      Ui.shadowText(g, '=', 680, y + 40, Ui.font(true, 30), GOLD);
      this.icon(g, k, 716, y + 8, 40);
      Ui.shadowText(g, '★ ' + e.name, 766, y + 28, Ui.font(true, 21), 'rgb(255,200,255)');
      Ui.shadowText(g, e.desc, 766, y + 52, Ui.font(false, 14), 'rgb(210,210,225)');
      y += 74;
    }
  }

  renderWeapon(g, k) {
    const run = this.run, st = this.stats(), cols = WCOLS[k], have = run ? (run.build[k] || 0) : 0;
    this.icon(g, k, 130, 128, 40);
    Ui.shadowText(g, UPG[k].name, 182, 160, Ui.font(true, 24), '#fff');
    Ui.shadowText(g, UPG[k].desc[0], 182 + 260, 160, Ui.font(false, 17), 'rgb(210,210,225)');
    const x0 = 130, cw = 130, noteX = x0 + 90 + cols.length * cw;
    let y = 206;
    Ui.shadowText(g, 'Cấp', x0 + 10, y, Ui.font(true, 17), 'rgb(255,230,150)');
    cols.forEach((c, i) => Ui.shadowText(g, c[1], x0 + 90 + i * cw, y, Ui.font(true, 17), 'rgb(255,230,150)'));
    Ui.shadowText(g, 'Thay đổi', noteX, y, Ui.font(true, 17), 'rgb(255,230,150)');
    y += 16;
    for (let l = 1; l <= EVO_LEVEL; l++) {
      const evo = l === EVO_LEVEL;
      g.fillStyle = evo ? 'rgba(255,140,255,0.13)' : l === have ? 'rgba(255,215,90,0.18)' : (l % 2 ? 'rgba(255,255,255,0.05)' : 'rgba(255,255,255,0.0)');
      g.fillRect(x0, y, 1020, 42);
      const cy = y + 28, col = evo ? 'rgb(255,200,255)' : '#fff';
      Ui.shadowText(g, (evo ? '★ Tiến hoá' : 'Cấp ' + l) + (l === have ? ' ◀' : ''), x0 + 10, cy, Ui.font(true, evo ? 14 : 18), col);
      cols.forEach((c, i) => Ui.shadowText(g, Build.cell(k, c, l, st), x0 + 90 + i * cw, cy, Ui.font(false, 19), col));
      Ui.shadowText(g, evo ? EVO[k].name + ': ' + EVO[k].desc : UPG[k].desc[l - 1], noteX, cy, Ui.font(false, 15), evo ? 'rgb(255,200,255)' : 'rgb(210,210,225)');
      y += 46;
    }
    const pk = EVO[k].passive;
    this.icon(g, pk, 130, y + 12, 32);
    Ui.shadowText(g, 'Tiến hoá: ' + UPG[k].name + ' cấp 5 + ' + UPG[pk].name + ' (' + PFMT[pk](1) + ' ở cấp 1)  →  ' + EVO[k].name, 172, y + 34, Ui.font(true, 18), 'rgb(255,200,255)');
    if (st.dmg !== 1) Ui.shadowText(g, 'Sát thương / thời gian hồi trong bảng đã tính nội tại của bạn.', 130, y + 66, Ui.font(false, 14), 'rgb(170,170,190)');
  }

  renderPassives(g) {
    const run = this.run;
    const hdr = Ui.font(true, 17), c = 'rgb(255,230,150)';
    Ui.shadowText(g, 'Nội tại', 190, 164, hdr, c);
    Ui.shadowText(g, 'Mỗi cấp', 400, 164, hdr, c);
    Ui.shadowText(g, 'Tối đa (cấp 5)', 690, 164, hdr, c);
    Ui.shadowText(g, 'Ghép tiến hoá', 900, 164, hdr, c);
    let y = 176;
    for (const k in UPG) {
      if (UPG[k].kind !== 'passive') continue;
      const have = run ? (run.build[k] || 0) : 0;
      g.fillStyle = have ? 'rgba(255,215,90,0.16)' : 'rgba(255,255,255,0.05)'; g.fillRect(130, y, 1020, 50);
      this.icon(g, k, 140, y + 9, 32);
      Ui.shadowText(g, UPG[k].name, 190, y + 25, Ui.font(true, 19), '#fff');
      if (have) Ui.shadowText(g, 'đang có cấp ' + have, 190, y + 43, Ui.font(false, 13), GOLD);
      Ui.shadowText(g, UPG[k].desc[0], 400, y + 30, Ui.font(false, 15), 'rgb(210,210,225)');
      Ui.shadowText(g, PFMT[k](5), 690, y + 30, Ui.font(true, 16), 'rgb(120,255,140)');
      const w = PARTNER[k];
      Ui.shadowText(g, w ? UPG[w].name + ' → ' + EVO[w].name : '- (chỉ tăng chỉ số)', 900, y + 30, Ui.font(false, 13), w ? 'rgb(255,200,255)' : 'rgb(150,150,170)');
      y += 56;
    }
  }
}
