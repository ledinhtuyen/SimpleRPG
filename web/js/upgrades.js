'use strict';
const MAIN = ["bow", "fan", "kunai", "blade", "shuriken"], TRAITS = ["Hạ 10 địch hồi 2% máu", "20% làm chậm khi đánh", "Chí mạng hồi lướt nhanh", "Đòn đánh thiêu đốt", "Lướt tăng 40% tốc đánh"];
const EVO_LEVEL = 4, MAX_PASSIVES = 4;
const UPG = {
  bow: { kind: 'weapon', name: 'Cung', icon: 'items/up/BowIcon.png', max: 3, desc: ["Bắn xuyên kẻ địch theo đường thẳng.", "Xuyên 2 địch, tăng tốc bắn.", "Xuyên 3 địch, tăng tầm bắn."] },
  fan: { kind: 'weapon', name: 'Quạt', icon: 'items/up/FanIcon.png', max: 3, desc: ["Bắn tỏa, luồng giữa mạnh gấp đôi.", "Bắn 5 luồng gió.", "Tăng sát thương và tầm quạt."] },
  kunai: { kind: 'weapon', name: 'Kunai Tự Dẫn', icon: 'items/up/Kunai.png', max: 3, desc: ["Bám mục tiêu đang di chuyển.", "Phóng 2 kunai cùng lúc.", "Phóng 3 kunai cùng lúc."] },
  blade: { kind: 'weapon', name: 'Đao', icon: 'items/up/BladeIcon.png', max: 3, desc: ["Quét tròn quanh người.", "Tăng tầm quét và sát thương.", "Quét rộng và nhanh hơn."] },
  shuriken: { kind: 'weapon', name: 'Phi Tiêu', icon: 'items/up/Shuriken.png', max: 3, desc: ["Tự ngắm, giữ chuột hoặc kéo để đổi hướng.", "Xuyên một kẻ địch.", "Ném hai phi tiêu mỗi lượt."] },
  orbit: { kind: 'effect', name: 'Hỏa Cầu Hộ Thể', icon: 'items/up/BookFire.png', max: 3, desc: ["Cầu lửa xoay quanh người.", "Thêm một cầu lửa.", "Ba cầu lửa xoay nhanh hơn."] },
  thunder: { kind: 'effect', name: 'Sấm Sét', icon: 'items/up/ScrollThunder.png', max: 3, desc: ["Sét đánh từ xa.", "Gọi sét nhanh hơn.", "Hai tia sét mỗi lần đánh."] },
  bomb: { kind: 'effect', name: 'Mìn Nổ', icon: 'items/up/BookFire.png', max: 3, tint2: true, desc: ["Đặt mìn tại vị trí đang đứng.", "Tăng bán kính nổ.", "Thả hai mìn liên tiếp."] },
  boomerang: { kind: 'effect', name: 'Phi Đao Quay Lại', icon: 'items/up/Kunai.png', max: 3, tint: true, desc: ["Phi đao gây sát thương cả hai chiều.", "Bay xa hơn.", "Hai phi đao bay nhanh hơn."] },
  might: { kind: 'passive', name: 'Sức Mạnh', icon: 'items/up/Meat.png', max: 3, desc: ["+10% sát thương."] },
  crit: { kind: 'passive', name: 'Bạo Kích', icon: 'items/up/Kunai.png', max: 3, tint2: true, desc: ["+8% chí mạng. Đòn chí mạng mạnh gấp 1,8 lần."] },
  tome: { kind: 'passive', name: 'Tốc Đánh', icon: 'items/up/Hourglass.png', max: 3, desc: ["Giảm 8% thời gian hồi đòn đánh."] },
  speed: { kind: 'passive', name: 'Giày Gió', icon: 'items/up/BootsWinged.png', max: 3, desc: ["+7% tốc độ chạy."] },
  heart: { kind: 'passive', name: 'Sinh Lực', icon: 'items/up/Heart.png', max: 3, desc: ["+20 máu tối đa và hồi 20 máu."] },
  armor: { kind: 'passive', name: 'Giáp Ninja', icon: 'items/up/ArmorNinja.png', max: 3, desc: ["Giảm 1 sát thương mỗi đòn nhận vào."] },
  area: { kind: 'passive', name: 'Phạm Vi', icon: 'items/up/PendantBlue.png', max: 3, tint: true, desc: ["+12% tầm và vùng đánh."] },
  agility: { kind: 'passive', name: 'Linh Hoạt', icon: 'items/up/BootsWinged.png', max: 3, tint: true, desc: ["Giảm 10% thời gian hồi lướt."] },
  volt: { kind: 'core', name: 'Lướt Sét', icon: 'items/up/ScrollThunder.png', max: 1, desc: ["Lướt qua địch gây 25 sát thương mỗi mục tiêu."] },
  burst: { kind: 'core', name: 'Bùng Nổ', icon: 'items/GemRed.png', max: 1, desc: ["25% khi hạ địch gây 20 sát thương trong 90 px."] },
  rage: { kind: 'core', name: 'Cuồng Chiến', icon: 'items/up/BladeIcon.png', max: 1, desc: ["Càng ít máu, tốc đánh càng tăng, tối đa 35%."] },
  guard: { kind: 'core', name: 'Bất Khuất', icon: 'items/up/PendantBlue.png', max: 1, desc: ["Nhận 30 khiên trong 5 giây mỗi 20 giây."] },
  revive: { kind: 'core', name: 'Hồi Sinh', icon: 'items/Heart.png', max: 1, desc: ["Hồi sinh một lần với 35% máu."] },
  thorns: { kind: 'core', name: 'Phản Đòn', icon: 'items/up/BookFire.png', max: 1, desc: ["Khi bị đánh, gây 22 sát thương lên địch ở gần."] },
  focus: { kind: 'core', name: 'Tụ Khí', icon: 'items/up/Hourglass.png', max: 1, desc: ["Nạp năng lượng nhẫn thuật nhanh hơn 50%."] },
  echo: { kind: 'core', name: 'Tàn Ảnh', icon: 'items/up/Kunai.png', max: 1, desc: ["Lướt để lại một phân thân đánh 3 lần trong 1 giây."] },
  bowA: { kind: 'evo', name: 'Xuyên Vân', icon: 'items/up/BowIcon.png', max: 1, tint: true, desc: ["Tên mạnh hơn 35%, xuyên mọi địch trên đường bay."] },
  bowB: { kind: 'evo', name: 'Mưa Tên', icon: 'items/up/BowIcon.png', max: 1, tint2: true, desc: ["Bắn ba hướng, mỗi tên xuyên 2 mục tiêu."] },
  fanA: { kind: 'evo', name: 'Băng Phong', icon: 'items/up/FanIcon.png', max: 1, tint: true, desc: ["Gió có 30% đóng băng quái trong 1 giây."] },
  fanB: { kind: 'evo', name: 'Cuồng Phong', icon: 'items/up/FanIcon.png', max: 1, tint2: true, desc: ["Mỗi lần quạt tạo lốc hút địch về mục tiêu và gây sát thương."] },
  kunaiA: { kind: 'evo', name: 'Vô Ảnh', icon: 'items/up/Kunai.png', max: 1, tint: true, desc: ["Mỗi kunai nảy thêm một lần sang địch gần."] },
  kunaiB: { kind: 'evo', name: 'Đoạt Mệnh', icon: 'items/up/Kunai.png', max: 1, tint2: true, desc: ["Dồn cả loạt vào một mục tiêu, tăng 35% sát thương."] },
  bladeA: { kind: 'evo', name: 'Huyết Đao', icon: 'items/up/BladeIcon.png', max: 1, tint: true, desc: ["Hút 2% sát thương thành máu, tối đa 5 máu mỗi lần quét."] },
  bladeB: { kind: 'evo', name: 'Viêm Đao', icon: 'items/up/BladeIcon.png', max: 1, tint2: true, desc: ["Mỗi nhát chém trúng tạo vụ nổ lửa quanh địch gần nhất."] },
  shurikenA: { kind: 'evo', name: 'Bão Phi Tiêu', icon: 'items/up/Shuriken.png', max: 1, tint: true, desc: ["Ném 5 phi tiêu hình quạt, mỗi chiếc xuyên 2 địch."] },
  shurikenB: { kind: 'evo', name: 'Lôi Tiêu', icon: 'items/up/Shuriken.png', max: 1, tint2: true, desc: ["Phi tiêu trúng địch giật sét sang tối đa 2 địch lân cận."] },
  food: { kind: 'extra', name: 'Cơm Nắm', icon: 'items/Onigiri.png', max: 1, desc: ["Hồi 50 máu."] },
  gold: { kind: 'extra', name: 'Túi Vàng', icon: 'items/up/MoneyBag.png', max: 1, desc: ["+100 điểm và +10 vàng."] },
};
const WSTAT = {
  bow: { dmg: [0, 23, 29, 36, 43], rng: [0, 420, 480, 540, 600], cd: [0, 62, 54, 46, 40], pierce: [0, 1, 2, 3, 5] },
  fan: { dmg: [0, 10, 14, 17, 21], rng: [0, 310, 365, 430, 495], cd: [0, 68, 61, 54, 46], cnt: [0, 3, 5, 5, 7] },
  kunai: { dmg: [0, 21, 16, 15, 15], cnt: [0, 1, 2, 3, 4], cd: [0, 48, 42, 39, 35] },
  blade: { dmg: [0, 26, 34, 45, 56], rng: [0, 125, 145, 168, 200], cd: [0, 84, 72, 60, 50] },
  shuriken: { dmg: [0, 9, 11, 12, 14], cnt: [0, 1, 1, 2, 3], pierce: [0, 0, 1, 1, 2], cd: [0, 21, 19, 18, 16] },
  orbit: { dmg: [0, 8, 8, 9], cnt: [0, 1, 2, 3], r: [0, 58, 58, 68] },
  thunder: { dmg: [0, 14, 16, 16], cnt: [0, 1, 1, 2], cd: [0, 82, 76, 72], rng: [0, 260, 300, 350] },
  bomb: { dmg: [0, 14, 18, 18], cnt: [0, 1, 1, 2], cd: [0, 96, 90, 88], r: [0, 56, 62, 68] },
  boomerang: { dmg: [0, 6, 8, 8], cnt: [0, 1, 1, 2], cd: [0, 74, 70, 68], rng: [0, 190, 210, 225] },
};
const WCOLS = {
  bow: [['dmg', 'Sát thương', 'd'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's'], ['pierce', 'Xuyên', 'n']],
  fan: [['dmg', 'Sát thương', 'd'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's'], ['cnt', 'Số luồng', 'n']],
  kunai: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số kunai', 'n'], ['cd', 'Hồi', 's']],
  blade: [['dmg', 'Sát thương', 'd'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's']],
  shuriken: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số tiêu', 'n'], ['pierce', 'Xuyên quái', 'n'], ['cd', 'Hồi', 's']],
  orbit: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số cầu', 'n'], ['r', 'Bán kính', 'n']],
  thunder: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số tia sét', 'n'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's']],
  bomb: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số mìn', 'n'], ['r', 'Bán kính nổ', 'n'], ['cd', 'Hồi', 's']],
  boomerang: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số phi đao', 'n'], ['rng', 'Tầm bay', 'n'], ['cd', 'Hồi', 's']],
};
const Build = {
  lv(run, k) { return run.build[k] || 0; },
  count(run, kind) { return Object.keys(run.build).filter(k => UPG[k].kind === kind).length; },
  cell(k, col, l, st) {
    const v = WSTAT[k][col[0]][l];
    if (col[0] === 'rng' || col[0] === 'r') return String(Math.round(v * st.area));
    if (col[2] === 'd') return String(Math.round(v * st.dmg));
    if (col[2] === 's') return (v * st.cd / 60).toFixed(2).replace('.', ',') + 's';
    return String(v);
  },
  lvText(l) { return l >= EVO_LEVEL ? '★' : String(l); },

  /** Các dòng chỉ số "hiện tại → sau nâng" cho thẻ lên cấp. */
  statLines(run, k) {
    const u = UPG[k], l = run.build[k] || 0, st = this.stats(run);
    if (u.kind === 'evo') {
      const base = run.weapon;
      return WCOLS[base].map(c => {
        let value = this.cell(base, c, EVO_LEVEL, st);
        if (c[0] === 'pierce' && base === 'bow') value = k === 'bowA' ? 'Tất cả' : '2';
        if (c[0] === 'cnt' && k === 'shurikenA') value = '5';
        if (c[0] === 'dmg' && (k === 'bowA' || k === 'kunaiB')) value = Math.round(Number(value) * 1.35);
        return c[1] + '  ' + this.cell(base, c, 3, st) + ' → ' + value;
      });
    }
    if (u.kind === 'weapon' || u.kind === 'effect') {
      return WCOLS[k].map(c => {
        const b = this.cell(k, c, l + 1, st);
        if (!l) return c[1] + ': ' + b;
        const a = this.cell(k, c, l, st);
        return c[1] + ': ' + (a === b ? b : a + ' → ' + b);
      });
    }
    return [];
  },
  stats(r) {
    const L = k => r.build[k] || 0, has = k => r.cores[k];
    return {
      maxHp: [120, 125, 115, 145, 120][r.skin] + 20 * L('heart'),
      dmg: 1 + 0.10 * L('might'), crit: (r.skin === 2 ? 0.12 : 0) + 0.08 * L('crit'),
      speed: 1 + 0.07 * L('speed'), cd: 1 - 0.08 * L('tome'), dashCd: 1 - 0.10 * L('agility'),
      area: 1 + 0.12 * L('area'), armor: L('armor'), magnet: 130,
      rage: has('rage') ? 35 : 0, volt: has('volt') ? 25 : 0, burst: has('burst') ? 25 : 0,
      thorns: has('thorns') ? 22 : 0, guard: has('guard') ? 30 : 0, revive: has('revive') ? 0.35 : 0,
    };
  },
  complete(r) {
    return this.count(r, 'passive') === MAX_PASSIVES && this.count(r, 'effect') > 0 &&
      Object.values(r.build).every(l => l >= 3);
  },
  xpNeed(level) { return Math.round((4 + level * 3) * 1.45 * (1 + 0.15 * Math.max(0, level - 8))); },
  milestone(r) {
    if (r.loops) return;
    switch (r.stage + 1) {
      case 1: r.reward = 'effect'; break;
      case 3: r.build[r.weapon] = 3; break;
      case 4: r.reward = 'evo'; break;
      case 2: case 5: case 6:
        if (Object.keys(r.cores).length < 3) r.reward = 'core';
        break;
    }
  },
  choices(r, rnd, n = 3, previous = []) {
    if (r.reward === 'evo') return [r.weapon + 'A', r.weapon + 'B'];
    if (r.reward) {
      const pool = Object.keys(UPG).filter(k => UPG[k].kind === r.reward && !r.cores[k]);
      if (r.reward === 'effect') return pool;
      shuffle(pool, rnd);
      return pool.slice(0, 3);
    }
    const free = this.count(r, 'passive') < MAX_PASSIVES;
    const pool = Object.keys(r.build).filter(k => UPG[k].kind !== 'passive' && r.build[k] < 3);
    const pass = Object.keys(UPG).filter(k => UPG[k].kind === 'passive' &&
      (free || r.build[k]) && this.lv(r, k) < 3);
    shuffle(pass, rnd);
    pool.push(...pass);
    if (!pool.length) return ['food', 'gold'];
    return pool.sort((a, b) => previous.includes(a) - previous.includes(b)).slice(0, n);
  },
  apply(r, p, k, w) {
    const u = UPG[k], l = this.lv(r, k);
    if (u.kind === 'core') {
      if (r.reward === 'core' && Object.keys(r.cores).length < 3) r.cores[k] = true;
    } else if (u.kind === 'evo') {
      if (r.reward !== 'evo' || !k.startsWith(r.weapon) || r.build[r.weapon] !== 3) return;
      r.branch = k;
      r.build[r.weapon] = EVO_LEVEL;
      Medals.earn(2);
      w.vfx('nova', p.x, p.y, 2);
    } else if (k === 'food') p.heal(w, 50);
    else if (k === 'gold') { r.coins += 10; r.score += 100; }
    else {
      if (l >= u.max || (!l && (u.kind === 'weapon' ||
        (u.kind === 'passive' && this.count(r, u.kind) >= MAX_PASSIVES) ||
        (u.kind === 'effect' && (r.reward !== u.kind || this.count(r, u.kind)) )))) return;
      r.build[k] = l + 1;
      if (k === 'heart') { p.maxHp = this.stats(r).maxHp; p.heal(w, 20, true); }
    }
  },
  nextDesc(run, k) {
    const d = UPG[k].desc;
    return d[Math.min(this.lv(run, k), d.length - 1)];
  },
  icon(k, size) {
    const u = UPG[k];
    const path = u.icon;
    return Assets.cached('icon' + k + path + size, () => {
      let im = Assets.img(path);
      if (u.tint) im = Assets.tint(im, 0.7, 1.1, 1.5);
      else if (u.tint2) im = Assets.tint(im, 1.5, 0.8, 0.7);
      else if (u.tint3) im = Assets.tint(im, 0.8, 1.4, 1.0);
      return Assets.scale(im, Math.max(1, Math.floor(size / Math.max(im.width, im.height))));
    });
  },
};

class Codex {
  constructor(run) {
    this.run = run || null; this.page = 0; this.pages = 5;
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

  render(g) {
    const X = 90, Y = 60, PW = 1100, PH = 600;
    g.fillStyle = 'rgba(0,0,0,0.78)'; g.fillRect(0, 0, W, H);
    Ui.panel(g, X, Y, PW, PH);
    const titles = ['NINJA', 'VŨ KHÍ PHỤ · SAU ẢI 1', 'TIẾN HÓA · SAU ẢI 4', 'NỘI TẠI · TỐI ĐA 4', 'LÕI · SAU ẢI 2, 5, 6'];
    const kind = ['weapon', 'effect', 'evo', 'passive', 'core'][this.page];
    Ui.centered(g, 'SỔ TAY · ' + titles[this.page], W / 2, Y + 50, Ui.font(true, 30), GOLD);
    const h = this.page === 2 ? 43 : this.page < 2 ? 82 : 54, run = this.run;
    Object.keys(UPG).filter(k => UPG[k].kind === kind).forEach((k, i) => {
      const u = UPG[k], y = 148 + i * h;
      const owned = run && (run.build[k] || run.cores[k] || run.branch === k);
      g.fillStyle = owned ? '#24524a' : 'rgba(255,255,255,0.06)';
      g.fillRect(166, y, 948, h - 4);
      this.icon(g, k, 180, y + h / 2 - 18, 32);
      let name = u.name;
      if (this.page === 0) name = SKIN_NAMES[i] + ' · ' + name;
      if (this.page === 2) name = UPG[MAIN[Math.floor(i / 2)]].name + ' · ' + name;
      if (owned && this.page === 3) name += '  ' + run.build[k] + '/3';
      Ui.shadowText(g, name, 226, y + h / 2 + 4, Ui.font(true, 16), owned ? GOLD : '#fff');
      Ui.shadowText(g, this.page === 0 ? TRAITS[i] : u.desc[0], 490, y + h / 2 + (this.page < 2 ? -7 : 4), Ui.font(false, 16), '#dedeee');
      if (this.page < 2) Ui.shadowText(g, this.page === 0 ? u.desc[0] : 'Cấp 3 · ' + u.desc[2], 490, y + h / 2 + 17, Ui.font(false, 16), '#ffbeff');
    });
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

}
