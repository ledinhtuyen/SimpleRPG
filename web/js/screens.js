'use strict';

const MUTE_RECT_TOP = { x: W - 52, y: 8, w: 44, h: 44 };

/** Nền chung: bấm biểu tượng loa để tắt/bật tiếng. */
function muteButtonCommon(inp, g, rect) {
  Ui.iconButton(g, rect, 'sound', !Audio_.isMuted());
}

// ======================= Boot (chờ chạm để mở khóa âm thanh) =======================
class BootScreen {
  constructor() { this.tick = 0; this.progress = 0; this.ready = false; }
  onEnter() { Game.input.uiRects = []; Game.input.joysticks = false; }
  update() {
    this.tick++;
    const inp = Game.input;
    if (this.ready && (inp.mouseClicked || inp.confirmPressed() || inp.wasPressed('Space'))) {
      Audio_.unlock();
      Game.setScreen(new MenuScreen());
    }
  }
  render(g) {
    g.fillStyle = 'rgb(10,8,20)'; g.fillRect(0, 0, W, H);
    Ui.centered(g, 'NINJA ADVENTURE', W / 2, 270, Ui.pixel(84), GOLD);
    Ui.centered(g, 'Truy Quét Yêu Quái', W / 2, 330, Ui.font(true, 34), '#fff');
    if (!this.ready) {
      Ui.bar(g, W / 2 - 200, 420, 400, 16, this.progress, 'rgb(230,190,90)', 'rgb(40,30,20)');
      Ui.centered(g, 'Đang tải...', W / 2, 470, Ui.font(false, 20), 'rgb(200,200,215)');
    } else if (Math.floor(this.tick / 30) % 2 === 0) {
      Ui.centered(g, Game.input.touchMode ? 'Chạm để bắt đầu' : 'Nhấn chuột hoặc Enter để bắt đầu', W / 2, 440, Ui.font(true, 28), GOLD);
    }
    Ui.centered(g, 'Đồ họa & âm thanh: Ninja Adventure Asset Pack (CC0) - pixel-boy', W / 2, 690, Ui.font(false, 15), 'rgb(150,150,170)');
  }
}

// ======================= Menu =======================
const Medals = {
  bits: 0,
  earn(flag) {
    if (Game.coreDemo || (this.bits & flag)) return;
    this.bits |= flag;
    try { localStorage.setItem('ninja_medals', this.bits); } catch (_) {}
  },
};
try { Medals.bits = Number(localStorage.getItem('ninja_medals')) & 7; } catch (_) {}

class MenuScreen {
  constructor() { this.sel = 0; this.howTo = false; this.items = ['Bắt đầu', 'Sổ tay nâng cấp', 'Cách chơi']; this.codex = null; }
  onEnter() {
    this.infinite = {x: 912, y: 438, w: 272, h: 54};
    Game.input.uiRects = [MUTE_RECT_TOP, this.infinite]; Game.input.joysticks = false;
    this.backdrop = LevelGenerator.generate(Stages.get(0).theme, 424242, false).image;
    this.hero = SKINS.map((s, i) => Assets.cached('menuHero' + i, () =>
      Assets.frames(Assets.img('actors/player/' + s + '/Walk.png'), 16, 16, 0, 1, 6)[0]));
    Audio_.playMusic('menu');
  }
  itemY(i) { return 432 + i * 58; }
  arrows() { return [{ x: W / 2 - 250, y: 322, w: 90, h: 50 }, { x: W / 2 + 160, y: 322, w: 90, h: 50 }]; }

  update() {
    const inp = Game.input;
    if (inp.clickedIn(MUTE_RECT_TOP)) { Audio_.toggleMute(); return; }
    if (this.codex) { if (this.codex.update(inp)) this.codex = null; return; }
    if (this.howTo) {
      if (inp.confirmPressed() || inp.pausePressed() || inp.mouseClicked) { this.howTo = false; Audio_.play('cancel'); }
      return;
    }
    if ((Medals.bits & 4) && (inp.wasPressed('KeyV') || inp.clickedIn(this.infinite))) {
      Game.endless = true;
      Game.setScreen(new WeaponScreen(Game.skin));
      return;
    }
    const n = this.items.length;
    if (inp.anyPressed('ArrowUp', 'KeyW')) { this.sel = (this.sel + n - 1) % n; Audio_.play('move'); }
    if (inp.anyPressed('ArrowDown', 'KeyS')) { this.sel = (this.sel + 1) % n; Audio_.play('move'); }
    const k = SKINS.length;
    if (inp.anyPressed('ArrowLeft', 'KeyA')) { Game.skin = (Game.skin + k - 1) % k; Audio_.play('move'); }
    if (inp.anyPressed('ArrowRight', 'KeyD')) { Game.skin = (Game.skin + 1) % k; Audio_.play('move'); }
    const ar = this.arrows();
    if (inp.clickedIn(ar[0])) { Game.skin = (Game.skin + k - 1) % k; Audio_.play('move'); return; }
    if (inp.clickedIn(ar[1])) { Game.skin = (Game.skin + 1) % k; Audio_.play('move'); return; }
    let clicked = false;
    for (let i = 0; i < n; i++) {
      if (Math.abs(inp.mouseX - 640) < 170 && Math.abs(inp.mouseY - (this.itemY(i) - 14)) < 26) {
        if (this.sel !== i) Audio_.play('move');
        this.sel = i;
        clicked = inp.mouseClicked;
      }
    }
    if (inp.confirmPressed() || clicked) this.choose(this.sel);
  }

  choose(i) {
    Audio_.play('accept');
    if (i === 0) { Game.endless = false; Game.setScreen(new StoryScreen(Game.skin)); }
    else if (i === 1) this.codex = new Codex(null);
    else this.howTo = true;
  }

  render(g) {
    Ui.dimmedBackdrop(g, this.backdrop, 150);
    const cx = W / 2;
    Ui.centered(g, 'NINJA ADVENTURE', cx, 150, Ui.pixel(84), GOLD);
    Ui.centered(g, 'Truy Quét Yêu Quái', cx, 205, Ui.font(true, 34), '#fff');
    g.drawImage(this.hero[Game.skin], cx - 48, 230);
    Ui.centered(g, SKIN_NAMES[Game.skin], cx, 355, Ui.font(true, 22), 'rgb(190,235,255)');
    Ui.centered(g, ['+10% kinh nghiệm', '−15% hồi lướt', '+8% chí mạng', '+10% sát thương', '+10% tốc độ chạy'][Game.skin], cx, 383, Ui.font(true, 18), '#8df2ce');
    const ar = this.arrows();
    Ui.centered(g, '◀', ar[0].x + 45, 358, Ui.font(true, 34), 'rgb(190,235,255)');
    Ui.centered(g, '▶', ar[1].x + 45, 358, Ui.font(true, 34), 'rgb(190,235,255)');
    for (let i = 0; i < this.items.length; i++) {
      const on = i === this.sel;
      Ui.centered(g, (on ? '▶ ' : '') + this.items[i], cx, this.itemY(i), Ui.font(true, on ? 34 : 30), on ? GOLD : 'rgb(220,220,230)');
    }
    Ui.panel(g, 74, 227, 316, 288);
    Ui.centered(g, 'NHẪN THUẬT', 232, 271, Ui.font(true, 23), GOLD);
    Ui.centered(g, JUTSU_NAMES[Game.skin], 232, 333, Ui.font(true, 25), '#8df2ce');
    Ui.centered(g, JUTSU_HELP[Game.skin], 232, 368, Ui.font(false, 16), '#fff');
    Ui.centered(g, 'Tích năng lượng khi giao chiến', 232, 436, Ui.font(false, 16), '#c2cbe0');
    Ui.centered(g, Game.input.touchMode ? 'Chạm TẤT SÁT khi đầy' : 'Nhấn Q khi đầy', 232, 471, Ui.font(true, 18), GOLD);
    Ui.panel(g, 890, 227, 316, 288);
    Ui.centered(g, 'THÀNH TỰU', 1048, 271, Ui.font(true, 23), GOLD);
    ['Hạ quái tinh anh', 'Tiến hoá vũ khí', 'Vượt 7 ải'].forEach((label, i) => {
      const done = Medals.bits & (1 << i);
      Ui.shadowText(g, (done ? '★  ' : '○  ') + label, 930, 318 + 40 * i, Ui.font(true, 19), done ? '#89f4ce' : '#b4b4c9');
    });
    if (Medals.bits & 4) Ui.button(g, this.infinite, 'Vô tận (V)', true);
    else Ui.centered(g, 'Vượt 7 ải để mở Vô tận', 1048, 471, Ui.font(false, 17), '#c2cbe0');
    Ui.centered(g, 'Điểm cao nhất: ' + Game.bestScore, cx, 640, Ui.font(true, 20), 'rgb(255,230,150)');
    Ui.centered(g, Game.input.touchMode ? 'Chạm vào mục để chọn · ◀ ▶ đổi ninja'
      : 'W/S chọn · A/D đổi ninja · Enter hoặc bấm chuột để xác nhận · M tắt/bật tiếng', cx, 690, Ui.font(false, 16), 'rgb(200,200,215)');
    muteButtonCommon(Game.input, g, MUTE_RECT_TOP);
    if (this.howTo) this.renderHowTo(g);
    if (this.codex) this.codex.render(g);
  }

  renderHowTo(g) {
    const x = 200, y = 100, w = 880, h = 520;
    Ui.panel(g, x, y, w, h);
    Ui.centered(g, 'CÁCH CHƠI', W / 2, y + 56, Ui.font(true, 34), GOLD);
    const touch = Game.input.touchMode;
    const lines = touch ? [
      'Cần trái  -  Di chuyển', 'Nút LƯỚT  -  Lướt né (bất tử trong chốc lát)',
      'Nút ⏸ tạm dừng, nút loa bật/tắt âm thanh',
    ] : [
      'W A S D / Phím mũi tên  -  Di chuyển      Space / Shift  -  Lướt né',
      'P hoặc Esc  -  Tạm dừng      M  -  Tắt/bật âm thanh',
    ];
    lines.push(touch ? 'Nút TẤT SÁT  -  Thi triển nhẫn thuật khi đầy năng lượng' : 'Q  -  Thi triển nhẫn thuật khi đầy năng lượng');
    lines.push('Chọn 1 vũ khí chính đầu trận và 1 vũ khí phụ (chọn một lần ở cấp 3).');
    lines.push('Mỗi cấp được chọn 1 trong 3 KỸ NĂNG: nâng vũ khí chính, phụ hoặc chỉ số.');
    lines.push('Tới cấp 4 / 9 / 15 / 22 chọn LÕI (Bạc / Vàng / Kim cương).');
    lines.push('Tiến hoá cần nội tại ghép và vũ khí chính cấp 5 hoặc phụ cấp 2.');
    lines.push('Hạ đủ quái và trùm để mở cổng. Theo mũi tên vàng để đi tiếp.');
    lines.push('Hạ tinh anh để nhặt rương. Mua đồ giữa các ải bằng vàng.');
    lines.push('Vòng đỏ / vệt đỏ là dấu hiệu chiêu của quái - hãy né!');
    let ly = y + 104;
    for (const s of lines) { Ui.centered(g, s, W / 2, ly, Ui.font(false, 19), '#fff'); ly += 36; }
    Ui.centered(g, touch ? 'Chạm để quay lại' : 'Nhấn Enter để quay lại', W / 2, y + h - 22, Ui.font(false, 18), 'rgb(200,200,215)');
  }
}

// ======================= Story =======================
const STORY_TEXT = ['Làng Lá chìm trong bóng tối.', 'Đền Quỷ đã thả yêu quái tràn ra khắp vùng đất:',
  'rừng sâu, đầm nước, hang tối, sa mạc và cả núi lửa.', '', 'Chỉ còn một ninja trẻ dám băng qua bảy ải',
  'để phong ấn Tướng Quân Quỷ Đỏ.', '', 'Hành trình bắt đầu!'];

class StoryScreen {
  constructor(skin) {
    this.skin = skin; this.chars = 0; this.tick = 0;
    this.total = STORY_TEXT.reduce((n, s) => n + s.length, 0);
  }
  onEnter() {
    Game.input.uiRects = [MUTE_RECT_TOP]; Game.input.joysticks = false;
    this.face = Assets.face(this.skin, 4);
    Audio_.playMusic('menu');
  }
  update() {
    this.tick++;
    this.chars = Math.min(this.total, Math.floor(this.tick / 2));
    const inp = Game.input;
    if (inp.clickedIn(MUTE_RECT_TOP)) { Audio_.toggleMute(); return; }
    if (inp.confirmPressed() || inp.mouseClicked) {
      if (this.chars < this.total) this.tick = this.total * 2;
      else { Audio_.play('accept'); Game.setScreen(new WeaponScreen(this.skin)); }
    }
  }
  render(g) {
    g.fillStyle = 'rgb(10,8,20)'; g.fillRect(0, 0, W, H);
    Ui.panel(g, 140, 120, 1000, 480);
    g.drawImage(this.face, 190, 190);
    Ui.centered(g, 'NINJA', 190 + this.face.width / 2, 190 + this.face.height + 40, Ui.pixel(28), GOLD);
    let left = this.chars, y = 190;
    for (const s of STORY_TEXT) {
      const n = Math.min(left, s.length);
      left -= n;
      Ui.shadowText(g, s.substring(0, n), 420, y, Ui.font(true, 26), '#fff');
      y += 44;
    }
    if (this.chars >= this.total && Math.floor(this.tick / 30) % 2 === 0)
      Ui.centered(g, Game.input.touchMode ? 'Chạm để bắt đầu' : 'Nhấn Enter hoặc bấm chuột để bắt đầu', W / 2, 560, Ui.font(false, 20), GOLD);
    muteButtonCommon(Game.input, g, MUTE_RECT_TOP);
  }
}

/** Chia chữ xuống dòng theo bề rộng tối đa, trả về y kế tiếp. */
function wrapText(g, txt, cx, y, maxW, font, color, step) {
  g.font = font;
  let line = '';
  for (const wd of txt.split(' ')) {
    const t = line ? line + ' ' + wd : wd;
    if (g.measureText(t).width > maxW && line) { Ui.centered(g, line, cx, y, font, color); y += step; line = wd; } else line = t;
  }
  if (line) { Ui.centered(g, line, cx, y, font, color); y += step; }
  return y;
}

class WeaponScreen {
  constructor(skin) {
    this.skin = skin; this.sel = 0; this.tick = 0;
    this.cards = Object.keys(STARTERS).map((k, i) => ({ k, x: 82 + (i % 3) * 380, y: 122 + Math.floor(i / 3) * 250, w: 356, h: 228 }));
    this.back = { x: 40, y: H - 70, w: 160, h: 44 };
  }
  onEnter() {
    Game.input.uiRects = this.cards.concat([MUTE_RECT_TOP, this.back]); Game.input.joysticks = false;
    Audio_.playMusic('menu');
  }
  update() {
    this.tick++;
    const inp = Game.input, n = this.cards.length;
    if (inp.clickedIn(MUTE_RECT_TOP)) { Audio_.toggleMute(); return; }
    if (inp.clickedIn(this.back) || inp.pausePressed()) { Audio_.play('cancel'); Game.setScreen(new MenuScreen()); return; }
    if (inp.anyPressed('ArrowLeft', 'KeyA')) { this.sel = (this.sel + n - 1) % n; Audio_.play('move'); }
    if (inp.anyPressed('ArrowRight', 'KeyD')) { this.sel = (this.sel + 1) % n; Audio_.play('move'); }
    if (inp.anyPressed('ArrowUp', 'KeyW')) { this.sel = (this.sel + n - 3) % n; Audio_.play('move'); }
    if (inp.anyPressed('ArrowDown', 'KeyS')) { this.sel = (this.sel + 3) % n; Audio_.play('move'); }
    let pick = -1;
    this.cards.forEach((c, i) => {
      if (!inp.touchMode && inp.mouseX >= c.x && inp.mouseX <= c.x + c.w && inp.mouseY >= c.y && inp.mouseY <= c.y + c.h) this.sel = i;
      if (inp.clickedIn(c)) pick = i;
      if (inp.wasPressed('Digit' + (i + 1)) || inp.wasPressed('Numpad' + (i + 1))) pick = i;
    });
    if (pick < 0 && (inp.confirmPressed() || inp.wasPressed('Space'))) pick = this.sel;
    if (pick >= 0) { Audio_.play('accept'); const run = new Run(this.skin, this.cards[pick].k); run.endless = !!Game.endless; Game.setScreen(new PlayScreen(run)); }
  }
  render(g) {
    g.fillStyle = 'rgb(10,8,20)'; g.fillRect(0, 0, W, H);
    Ui.centered(g, 'CHỌN VŨ KHÍ CHÍNH', W / 2, 78, Ui.font(true, 44), GOLD);
    this.cards.forEach((c, i) => {
      const u = UPG[c.k], profile = STARTERS[c.k], cx = c.x + c.w / 2;
      Ui.panel(g, c.x, c.y, c.w, c.h);
      if (i === this.sel) { g.strokeStyle = GOLD; g.lineWidth = 4; g.strokeRect(c.x - 3, c.y - 3, c.w + 6, c.h + 6); }
      const ic = Build.icon(c.k, 56); g.drawImage(ic, cx - ic.width / 2, c.y + 16);
      Ui.centered(g, u.name, cx, c.y + 98, Ui.font(true, 22), '#fff');
      Ui.centered(g, ROLE[c.k] + (u.aim ? '' : '  ·  Tự động'), cx, c.y + 120, Ui.font(true, 14), u.aim ? 'rgb(255,200,120)' : 'rgb(120,255,160)');
      Ui.centered(g, u.desc[0], cx, c.y + 150, Ui.font(false, 16), '#dedeee');
      let text = profile.hp + ' máu';
      if (profile.speed) text += ' · ' + (profile.speed > 0 ? '+' : '') + profile.speed + '% tốc chạy';
      if (profile.crit) text += ' · +' + profile.crit + '% chí mạng';
      if (profile.haste) text += ' · -' + profile.haste + '% hồi chiêu';
      if (profile.area) text += ' · +' + profile.area + '% tầm đánh';
      Ui.centered(g, UPG[EVO[c.k].passive].name + ' → ' + EVO[c.k].name, cx, c.y + 199, Ui.font(true, 15), '#ffbeff');
      Ui.centered(g, text, cx, c.y + 176, Ui.font(true, 18), 'rgb(150,230,255)');
      Ui.centered(g, String(i + 1), cx, c.y + c.h - 10, Ui.pixel(14), 'rgb(150,150,170)');
    });
    Ui.button(g, this.back, 'Quay lại', false);
    Ui.centered(g, Game.input.touchMode ? 'Chạm vào một vũ khí để bắt đầu' : 'Phím 1-6, mũi tên + Enter, hoặc bấm chuột để chọn', W / 2, H - 40, Ui.font(false, 18), GOLD);
    muteButtonCommon(Game.input, g, MUTE_RECT_TOP);
  }
}

// ======================= End =======================
class EndScreen {
  constructor(run, win) {
    this.run = run; this.win = win; this.tick = 0; this.newBest = false;
    this.seconds = Math.floor((Date.now() - run.startedAt) / 1000);
    this.more = {x: 480, y: 631, w: 320, h: 54};
    this.btnAgain = { x: W / 2 - 290, y: 560, w: 270, h: 56 };
    this.btnMenu = { x: W / 2 + 20, y: 560, w: 270, h: 56 };
  }
  onEnter() {
    if (this.win) Medals.earn(4);
    Game.input.uiRects = [MUTE_RECT_TOP, this.btnAgain, this.btnMenu, this.more]; Game.input.joysticks = false;
    this.backdrop = LevelGenerator.generate(Stages.get(this.win ? Stages.COUNT - 1 : Math.min(this.run.stage, Stages.COUNT - 1)).theme, 99, false).image;
    if (!Game.coreDemo && this.run.score > Game.bestScore) {
      Game.bestScore = this.run.score; HighScore.save(this.run.score); this.newBest = true;
    }
    Audio_.playMusic(this.win ? 'victory' : 'gameover');
  }
  update() {
    this.tick++;
    const inp = Game.input;
    if (inp.clickedIn(MUTE_RECT_TOP)) { Audio_.toggleMute(); return; }
    if (this.tick <= 30) return;
    if (this.win && (inp.wasPressed('KeyV') || inp.clickedIn(this.more))) {
      this.run.nextLoop(); Game.endless = true;
      Game.setScreen(new PlayScreen(this.run)); return;
    }
    if (inp.confirmPressed() || inp.wasPressed('KeyR') || inp.clickedIn(this.btnAgain)) Game.setScreen(new StoryScreen(this.run.skin));
    else if (inp.pausePressed() || inp.clickedIn(this.btnMenu)) Game.setScreen(new MenuScreen());
  }
  render(g) {
    Ui.dimmedBackdrop(g, this.backdrop, this.win ? 150 : 185);
    const cx = W / 2, run = this.run;
    const mint = '#83edca', soft = '#c2cbe0';
    Ui.centered(g, this.win ? 'CHIẾN THẮNG' : 'THẤT BẠI', cx, 75, Ui.font(true, 52), this.win ? GOLD : '#ff867b');
    Ui.centered(g, (this.win ? 'Phong ấn thành công' : 'Ải ' + (run.stage + 1) + ' · ' + run.cause) +
      '   /   ' + run.score + ' điểm   /   ' + (this.newBest ? 'Kỷ lục mới!' : 'Kỷ lục ' + Game.bestScore), cx, 111, Ui.font(true, 20), '#fff');
    Ui.panel(g, 100, 137, 520, 330);
    Ui.panel(g, 640, 137, 540, 330);
    const line = (txt, x, y, color = soft, size = 18) => Ui.shadowText(g, txt, x, y, Ui.font(true, size), color);
    line('SÁT THƯƠNG   ' + run.totalDamage, 134, 183, GOLD, 24);
    const side = Object.keys(run.build).find(k => UPG[k].kind === 'effect');
    const values = [run.mainDamage, run.sideDamage, run.totalDamage - run.mainDamage - run.sideDamage];
    [UPG[run.weapon].name, side ? UPG[side].name : 'Vũ khí phụ', 'Hiệu ứng khác'].forEach((name, i) => {
      const y = 222 + 45 * i;
      line(name, 134, y);
      Ui.rightAligned(g, String(values[i]), 584, y, Ui.font(true, 18), '#fff');
      Ui.bar(g, 134, y + 8, 450, 7, values[i] / Math.max(1, run.totalDamage), [mint, '#93bcff', GOLD][i], '#33384d');
    });
    line('Chịu ' + run.taken + '   ·   Hồi ' + run.healed + '   ·   Lướt ' + run.dashes, 134, 378);
    line('Hạ ' + run.kills + '   ·   Tinh anh ' + run.elites + '   ·   Vàng ' + run.coins, 134, 421, mint);
    line(SKIN_NAMES[run.skin] + '   /   CẤP ' + run.level, 670, 183, GOLD, 24);
    const build = Object.keys(run.build);
    build.forEach((k, i) => {
      const x = 670 + i % 2 * 246, y = 224 + Math.floor(i / 2) * 36;
      const lv = run.build[k];
      line(lv === EVO_LEVEL ? '★ ' + EVO[k].name : UPG[k].name + ' · ' + lv, x, y, lv === EVO_LEVEL ? '#f6b6ff' : '#fff', 16);
    });
    const b = run.build;
    const combos = [b.crit && b.might && '+5% chí mạng', b.heart && b.armor && '+1 giáp', b.speed && b.agility && '−10% hồi lướt'].filter(Boolean);
    line('Cộng hưởng   ' + (combos.join(' · ') || '—'), 670, 373, mint, 16);
    const cores = Object.keys(run.cores).map(k => CORES[k].name);
    for (let i = 0; i < cores.length; i += 2) line(cores.slice(i, i + 2).join('   /   '), 670, 410 + i * 12, soft, 16);
    const clock = t => Math.floor(t / 3600) + ':' + String(Math.floor(t / 60) % 60).padStart(2, '0');
    Ui.centered(g, run.times.map((t, i) => t ? 'Ải ' + (i + 1) + '  ' + clock(t) : '').filter(Boolean).join('    ·    '),
      cx, 510, Ui.font(true, 17), '#fff');
    const inp = Game.input;
    const over = r => inp.mouseX >= r.x && inp.mouseX <= r.x + r.w && inp.mouseY >= r.y && inp.mouseY <= r.y + r.h;
    if (this.win) Ui.button(g, this.more, 'Tiếp tục vô tận (V)', true);
    if (run.endless) Ui.centered(g, 'Vô tận · Vòng ' + (run.loops + 1) + ' · Thời gian cộng dồn', cx, 540, Ui.font(true, 16), GOLD);
    Ui.button(g, this.btnAgain, 'Chơi lại', over(this.btnAgain));
    Ui.button(g, this.btnMenu, 'Về menu', over(this.btnMenu));
    muteButtonCommon(inp, g, MUTE_RECT_TOP);
  }
}

// ======================= Play =======================
/** Hệ số số quái mỗi đợt theo ải: nhẹ ở đầu, nặng dần về sau. */
const WAVE_MUL = [1.35, 1.8, 2.5, 3.0, 3.5, 4.0, 4.5];
class PlayScreen {
  constructor(run) {
    this.run = run; this.paused = false; this.fade = 0; this.banner = ''; this.bannerSub = ''; this.bannerTicks = 0;
    this.wave = -1; this.stateTicks = 0; this.stageTicks = 0; this.waveTotal = 0; this.state = 'INTRO';
    this.pauseRect = { x: W - 52, y: HUD_H + 8, w: 44, h: 44 };
    this.muteRect = { x: W - 104, y: HUD_H + 8, w: 44, h: 44 };
    this.btnResume = { x: W / 2 - 160, y: 244, w: 320, h: 56 };
    this.btnCodex = { x: W / 2 - 160, y: 314, w: 320, h: 56 };
    this.btnMenu = { x: W / 2 - 160, y: 384, w: 320, h: 56 };
    this.codex = null;
    this.btnReroll = { x: W / 2 + 132, y: 624, w: 260, h: 46 };
    this.btnCodexLv = { x: W / 2 - 110, y: 624, w: 220, h: 46 };
  }

  onEnter() {
    this.face = Assets.face(this.run.skin, 2);
    this.heart = Assets.scaled('items/Heart.png', 3);
    this.buildStage();
  }

  buildStage() {
    const run = this.run;
    this.def = Stages.get(run.stage);
    // cổng vào của ải này ở tường đối diện cổng ra của ải trước
    const prev = run.exitSide >= 0 ? { side: run.exitSide, a: run.exitA } : null;
    const lv = LevelGenerator.generate(this.def.theme, run.seed + run.loops * 104729 + run.stage * 7919 + 13, Stages.hasArena(run.stage), prev);
    run.exitSide = lv.exit.side; run.exitA = lv.exit.a;
    this.world = new World(lv, run);
    if (run.stage > 0 || run.loops > 0) {
      const restored = Math.min(30, Build.stats(run).maxHp - run.hp);
      run.hp += restored; run.healed += restored;
    }
    this.world.player = new Player(run.skin, run.hp, lv.startX(), lv.startY(), run);
    const wp = lv.entry.inner(4.5);
    this.world.player.walkTo(wp[0], wp[1]);        // tự bước vào trong rồi cổng đóng lại
    this.doorsShut = false;
    this.choices = null;
    this.state = 'INTRO'; this.stateTicks = 0; this.stageTicks = 0; this.wave = -1; this.fade = 60;
    this.showBanner('Ải ' + (run.stage + 1) + ': ' + this.def.name, this.def.story, 150);
    Audio_.playMusic(this.def.music);
  }

  showBanner(t, sub, ticks) { this.banner = t; this.bannerSub = sub; this.bannerTicks = ticks; }

  setUi() {
    const inp = Game.input;
    if (this.codex) { inp.uiRects = this.codex.rects(); inp.joysticks = false; inp.move = null; inp.aim = null; return; }
    if (this.choices) {
      inp.uiRects = this.cardRects().concat([this.muteRect, this.btnCodexLv, this.btnReroll]);
      inp.joysticks = false; inp.move = null; inp.aim = null;
      return;
    }
    if (this.shop) {
      inp.uiRects = this.shop.rects; inp.joysticks = false; inp.move = inp.aim = null;
      return;
    }
    inp.uiRects = this.paused ? [this.btnResume, this.btnCodex, this.btnMenu, this.muteRect, this.pauseRect] : [this.pauseRect, this.muteRect];
    inp.joysticks = !this.paused && this.state !== 'FADEOUT';
    if (this.paused) { inp.move = null; inp.aim = null; }
  }

  update() {
    const inp = Game.input;
    this.setUi();
    if (inp.clickedIn(this.muteRect)) Audio_.toggleMute();
    if (this.codex) { if (this.codex.update(inp)) this.codex = null; return; }
    if (this.choices) {
      if (inp.wasPressed('KeyH') || inp.clickedIn(this.btnCodexLv)) { this.codex = new Codex(this.run); return; }
      this.updateChoices(inp); return;
    }
    if (this.shop) {
      if (this.shop.update(inp)) { this.shop = null; this.nextStage(); }
      else if (this.run.pending || this.run.pendingCore) this.openChoices();
      return;
    }
    if (this.paused) {
      if (inp.wasPressed('KeyH') || inp.clickedIn(this.btnCodex)) { this.codex = new Codex(this.run); Audio_.play('accept'); return; }
      if (inp.pausePressed() || inp.confirmPressed() || inp.clickedIn(this.btnResume) || inp.clickedIn(this.pauseRect)) {
        this.paused = false; Audio_.play('accept');
      } else if (inp.wasPressed('Backspace') || inp.clickedIn(this.btnMenu)) Game.setScreen(new MenuScreen());
      return;
    }
    if ((inp.pausePressed() || inp.clickedIn(this.pauseRect)) && this.state !== 'FADEOUT') {
      this.paused = true; Audio_.play('cancel'); return;
    }

    this.stateTicks++;
    if (this.fade > 0 && this.state !== 'FADEOUT') this.fade--;
    if (this.bannerTicks > 0) this.bannerTicks--;
    this.stageTicks++;
    this.run.times[this.run.stage]++;
    const world = this.world;
    if (this.state === 'FIGHT') world.player.jutsu.update(world, inp.wasPressed('KeyQ'));
    world.update();

    const p = world.player;
    if ((this.run.pending > 0 || this.run.pendingCore > 0) && !p.dead && !this.choices) this.openChoices();
    if (p.dead) {
      if (p.deathTicks > 80) { this.run.hp = MAX_HP; Game.setScreen(new EndScreen(this.run, false)); }
      return;
    }

    switch (this.state) {
      case 'INTRO': {
        const lv = world.level;
        if (!this.doorsShut && this.stateTicks > 10 && (!p.autoActive || this.stateTicks > 110)) {
          this.doorsShut = true; p.autoActive = false;
          lv.introOpen = false;                      // cổng vào và cổng ra cùng đóng sập lại
          this.gateFx(lv.entry, lv.exit);
        }
        if (this.stateTicks > 150) this.startWave(0);
        break;
      }
      case 'FIGHT': if (this.waveDone()) this.waveCleared(); break;
      case 'BREAK': if (this.stateTicks > 90) this.startWave(this.wave + 1); break;
      case 'CLEARED':
        if (world.level.exitReached(p.x, p.y)) { this.state = 'FADEOUT'; this.stateTicks = 0; }
        break;
      case 'FADEOUT':
        this.fade = Math.min(60, this.stateTicks * 2);
        if (this.stateTicks >= 30 && !this.choices) {
          if (!this.run.endless && this.run.stage === Stages.COUNT - 1) this.nextStage();
          else this.shop = new Shop(this.world);
        }
        break;
    }
  }

  // ---------- Lên cấp kiểu Vampire Survivors ----------
  openChoices() {
    this.coreMode = this.run.pendingCore > 0;
    if (this.coreMode) {
      const cc = Build.coreChoices(this.run, this.world.rnd);
      this.choices = cc.map(c => c.k); this.tiers = cc.map(c => c.tier);
    } else {
      this.choices = Build.choices(this.run, this.world.rnd);
      this.tiers = this.choices.map(() => 0);
    }
    this.noAlternatives = false;
    this.sel = 0; this.choiceTicks = 0;
    Audio_.play('powerup');
  }

  cardRects() {
    const n = this.choices.length, cw = 300, ch = this.coreMode ? 430 : 400, gap = 40;
    const x0 = (W - (n * cw + (n - 1) * gap)) / 2;
    return this.choices.map((_, i) => ({ x: x0 + i * (cw + gap), y: 150, w: cw, h: ch }));
  }

  updateChoices(inp) {
    this.choiceTicks++;
    const n = this.choices.length, rects = this.cardRects();
    if (inp.anyPressed('ArrowLeft', 'KeyA')) { this.sel = (this.sel + n - 1) % n; Audio_.play('move'); }
    if (inp.anyPressed('ArrowRight', 'KeyD')) { this.sel = (this.sel + 1) % n; Audio_.play('move'); }
    for (let i = 0; i < rects.length; i++) {
      const r = rects[i];
      if (inp.mouseX >= r.x && inp.mouseX <= r.x + r.w && inp.mouseY >= r.y && inp.mouseY <= r.y + r.h && !inp.touchMode) this.sel = i;
    }
    if (this.choiceTicks < 20) return;   // tránh bấm nhầm khi đang ném phi tiêu
    if (!this.coreMode && (inp.wasPressed('KeyR') || inp.clickedIn(this.btnReroll))) {
      if (!this.run.rerolls || this.noAlternatives) return;
      const next = Build.choices(this.run, this.world.rnd, 3, this.choices);
      this.noAlternatives = next.every(k => this.choices.includes(k));
      if (!this.noAlternatives) {
        this.run.rerolls--;
        this.choices = next;
        this.sel = this.choiceTicks = 0;
        Audio_.play('move');
      }
      return;
    }
    let pick = -1;
    for (let i = 0; i < n; i++) {
      if (inp.wasPressed('Digit' + (i + 1)) || inp.wasPressed('Numpad' + (i + 1))) pick = i;
      if (inp.clickedIn(rects[i])) pick = i;
    }
    if (pick < 0 && (inp.confirmPressed() || inp.wasPressed('Space'))) pick = this.sel;
    if (pick < 0) return;
    const k = this.choices[pick], run = this.run;
    if (this.coreMode) { Build.applyCore(run, this.world.player, k, this.tiers[pick], this.world); run.pendingCore--; }
    else { Build.apply(run, this.world.player, k, this.world); run.pending--; }
    this.choices = null;
    Audio_.play('accept');
    if (run.pending > 0 || run.pendingCore > 0) this.openChoices();
  }

  renderChoices(g) {
    const run = this.run, inp = Game.input;
    g.fillStyle = 'rgba(0,0,0,0.7)'; g.fillRect(0, 0, W, H);
    Ui.centered(g, this.coreMode ? 'CHỌN LÕI  (' + (run.corePicked + 1) + '/' + CORE_LEVELS.length + ')' : Build.extraLevel(run) ? 'CHỌN VŨ KHÍ PHỤ' : 'LÊN CẤP!  Cấp ' + (run.level - run.pending + 1), W / 2, 110, Ui.font(true, 46), GOLD);
    if (!this.coreMode) {
      const hint = Build.extraLevel(run) ? 'Chọn một vai trò · Đổi thẻ để xem ba món còn lại'
        : 'Chính  ' + UPG[run.weapon].name + '   ·   Nội tại  ' + Build.count(run, 'passive') + '/5';
      Ui.centered(g, hint, W / 2, 136, Ui.font(true, 16), '#8df2ce');
    }
    const rects = this.cardRects();
    const wrap = (txt, x, y, maxW, font, color, step) => {
      g.font = font;
      let line = '';
      for (const wd of txt.split(' ')) {
        const t = line ? line + ' ' + wd : wd;
        if (g.measureText(t).width > maxW && line) { Ui.centered(g, line, x, y, font, color); y += step; line = wd; } else line = t;
      }
      if (line) { Ui.centered(g, line, x, y, font, color); y += step; }
      return y;
    };
    const now = performance.now() / 1000;
    const gem = (x, y, sz, col) => {
      g.fillStyle = col; g.beginPath(); g.moveTo(x, y - sz); g.lineTo(x + sz, y); g.lineTo(x, y + sz); g.lineTo(x - sz, y); g.closePath(); g.fill();
      g.fillStyle = 'rgba(255,255,255,0.55)'; g.beginPath(); g.moveTo(x, y - sz); g.lineTo(x + sz * 0.45, y - sz * 0.1); g.lineTo(x, y); g.lineTo(x - sz * 0.45, y - sz * 0.1); g.closePath(); g.fill();
      g.strokeStyle = 'rgba(0,0,0,0.55)'; g.lineWidth = 1.5; g.beginPath(); g.moveTo(x, y - sz); g.lineTo(x + sz, y); g.lineTo(x, y + sz); g.lineTo(x - sz, y); g.closePath(); g.stroke();
    };
    rects.forEach((r, i) => {
      const k = this.choices[i], cx = r.x + r.w / 2;
      if (this.coreMode) { this.renderCoreCard(g, r, i, k, now, gem, wrap); return; }
      const u = UPG[k], lv = Build.lv(run, k), evo = u.kind === 'evo';
      Ui.panel(g, r.x, r.y, r.w, r.h);
      if (evo) { g.fillStyle = 'rgba(255,120,255,0.12)'; g.fillRect(r.x + 6, r.y + 6, r.w - 12, r.h - 12); }
      if (i === this.sel || evo) {
        g.strokeStyle = evo ? 'rgb(255,150,255)' : GOLD; g.lineWidth = i === this.sel ? 4 : 2;
        g.strokeRect(r.x - 3, r.y - 3, r.w + 6, r.h + 6);
      }
      const ic = Build.icon(k, 72);
      if (ic) g.drawImage(ic, r.x + (r.w - ic.width) / 2, r.y + 20);
      Ui.centered(g, u.name, cx, r.y + 128, Ui.font(true, 25), evo ? 'rgb(255,200,255)' : '#fff');
      const tag = evo ? '★ TIẾN HOÁ ★' : u.kind === 'weapon' ? 'Vũ khí chính' : u.kind === 'effect' ? 'Phụ · ' + ROLE[k] : u.kind === 'passive' ? 'Nội tại' : 'Phần thưởng';
      const lvl = u.kind === 'extra' || evo ? '' : lv === 0 ? '' : 'Cấp ' + lv + ' → ' + (lv + 1);
      Ui.centered(g, tag + (lvl ? '  ·  ' + lvl : ''), cx, r.y + 156, Ui.font(true, 17),
        evo ? 'rgb(255,150,255)' : lv === 0 && u.kind !== 'extra' ? 'rgb(120,255,140)' : 'rgb(255,220,120)');
      let y = wrap(Build.nextDesc(run, k), cx, r.y + 188, 260, Ui.font(false, 17), 'rgb(220,220,235)', 22);
      y = Math.max(y, r.y + 232) + 6;
      g.fillStyle = 'rgba(255,255,255,0.18)'; g.fillRect(r.x + 24, y - 14, r.w - 48, 1);
      for (const ln of Build.statLines(run, k)) {
        g.font = Ui.font(true, 16);
        const size = Math.min(16, Math.floor(16 * 272 / g.measureText(ln).width));
        Ui.centered(g, ln, cx, y + 6, Ui.font(true, size), 'rgb(150,230,255)');
        y += 22;
      }
      const hint = Build.evoHint(run, k);
      if (hint) wrap(hint, cx, r.y + r.h - 58, 262, Ui.font(false, 14), 'rgb(255,190,255)', 18);
      Ui.centered(g, String(i + 1), cx, r.y + r.h - 14, Ui.pixel(20), 'rgb(150,150,170)');
    });
    Ui.centered(g, inp.touchMode ? 'Chạm vào một thẻ để chọn' : 'Chọn: phím 1 / 2 / 3, mũi tên + Enter, hoặc bấm chuột  ·  H: sổ tay công thức',
      W / 2, 602, Ui.font(false, 19), 'rgb(200,200,215)');
    Ui.button(g, this.btnCodexLv, 'Sổ tay', false);
    if (!this.coreMode) {
      const label = this.noAlternatives ? 'Không còn thẻ khác' : 'Đổi thẻ (R) · ' + run.rerolls;
      Ui.button(g, this.btnReroll, label, run.rerolls > 0 && !this.noAlternatives);
    }
  }

  /** Thẻ LÕI kiểu TFT: dải phẩm cấp Bạc / Vàng / Kim cương. */
  renderCoreCard(g, r, i, k, now, gem, wrap) {
    const tier = this.tiers[i], T_ = TIERS[tier], c = CORES[k], cx = r.x + r.w / 2, O = 34;
    const main = tier === 2 ? 'hsl(' + Math.floor((now * 90 + i * 70) % 360) + ',95%,70%)' : T_.main;
    Ui.panel(g, r.x, r.y, r.w, r.h);
    const bg = g.createLinearGradient(0, r.y, 0, r.y + r.h);
    bg.addColorStop(0, T_.glow.replace(/[\d.]+\)$/, '0.45)')); bg.addColorStop(0.35, T_.glow); bg.addColorStop(1, 'rgba(0,0,0,0)');
    g.fillStyle = bg; g.fillRect(r.x + 4, r.y + 4, r.w - 8, r.h - 8);
    const band = g.createLinearGradient(r.x, 0, r.x + r.w, 0);
    band.addColorStop(0, T_.dark); band.addColorStop(0.5, main); band.addColorStop(1, T_.dark);
    g.fillStyle = band; g.fillRect(r.x + 4, r.y + 4, r.w - 8, 30);
    gem(r.x + 28, r.y + 19, 9, main); gem(r.x + r.w - 28, r.y + 19, 9, main);
    Ui.centered(g, T_.name, cx, r.y + 26, Ui.font(true, 19), tier === 1 ? '#3a2400' : tier === 0 ? '#1d2230' : '#06223a');
    g.strokeStyle = main; g.lineWidth = i === this.sel ? 5 : 3;
    g.strokeRect(r.x - 3, r.y - 3, r.w + 6, r.h + 6);
    if (i === this.sel) { g.strokeStyle = '#fff'; g.lineWidth = 1.5; g.strokeRect(r.x - 7, r.y - 7, r.w + 14, r.h + 14); }
    const ic = Build.coreIcon(k, 72); g.drawImage(ic, r.x + (r.w - ic.width) / 2, r.y + 20 + O);
    Ui.centered(g, c.name, cx, r.y + 128 + O, Ui.font(true, 25), '#fff');
    Ui.centered(g, 'LÕI', cx, r.y + 156 + O, Ui.font(true, 16), main);
    wrap(c.d(c.v[tier]), cx, r.y + 192 + O, 260, Ui.font(false, 18), 'rgb(230,230,245)', 24);
    // so sánh ba phẩm cấp
    const y0 = r.y + r.h - 96;
    g.fillStyle = 'rgba(255,255,255,0.18)'; g.fillRect(r.x + 24, y0 - 12, r.w - 48, 1);
    for (let t = 0; t < 3; t++) {
      const on = t === tier;
      Ui.centered(g, TIERS[t].name + ': ' + String(c.v[t]).replace('.', ','), cx, y0 + 8 + t * 22, Ui.font(on, on ? 16 : 14), on ? TIERS[t].main : 'rgb(130,130,150)');
    }
    Ui.centered(g, String(i + 1), cx, r.y + r.h - 12, Ui.pixel(20), 'rgb(150,150,170)');
  }

  /** Khói + rung + tiếng khi cổng mở/đóng. */
  gateFx(...gates) {
    for (const gt of gates) {
      const q = gt.inner(0.35);
      for (let k = 0; k < 1; k++) {
        const ox = gt.vertical ? 0 : (k - 0) * T, oy = gt.vertical ? (k - 0) * T : 0;
        this.world.effect('SMOKE', q[0] + ox, q[1] + oy);
      }
    }
    this.world.shake = 10;
    Audio_.play('bounce');
  }

  waveDone() {
    if (this.world.boss()) return false;
    return this.world.liveMobs() <= Math.floor(this.waveTotal * 0.3);
  }

  startWave(i) {
    const world = this.world, def = this.def;
    this.wave = i; this.state = 'FIGHT'; this.stateTicks = 0;
    const last = i === def.waves.length - 1;
    const count = Math.round(def.waves[i] * WAVE_MUL[Math.min(WAVE_MUL.length - 1, this.run.stage)]);   // đông dần theo ải: x1,35 ở ải 1 tới x4,5 ở ải 7
    Audio_.play('alert');
    this.showBanner('Đợt ' + (i + 1) + '/' + def.waves.length, '', 90);

    // Bầy quái kéo ra từ bóng tối: chia thành nhiều đàn, mỗi đàn gồm phần lớn cùng một loại,
    // xuất hiện ngoài vùng sáng quanh người chơi rồi đồng loạt dồn tới.
    const px0 = world.player.x, py0 = world.player.y;
    const all = LevelGenerator.openCells(world.level).map(c => [c[0] * T + T / 2, c[1] * T + T / 2]);
    let ring = all.filter(c => { const d = Math.hypot(c[0] - px0, c[1] - py0); return d >= 560 && d <= 820; });
    if (ring.length < 60) ring = all.filter(c => Math.hypot(c[0] - px0, c[1] - py0) >= 300);
    shuffle(ring, world.rnd);
    const size = 14, nPacks = Math.max(1, Math.ceil(count / size));
    const centers = [];
    for (const c of ring) {
      if (centers.length >= nPacks) break;
      if (centers.every(o => Math.hypot(o[0] - c[0], o[1] - c[1]) > 220)) centers.push(c);
    }
    for (const c of ring) if (centers.length < nPacks) centers.push(c);   // map chật: cho phép đàn gần nhau
    let left = count;
    centers.forEach((ctr, i) => {
      const packType = def.roster[world.rnd.nextInt(def.roster.length)];
      const near = all.filter(c => Math.hypot(c[0] - ctr[0], c[1] - ctr[1]) < 120);
      shuffle(near, world.rnd);
      const placed = [];
      for (const c of near) {
        if (left <= 0 || placed.length >= Math.ceil(count / nPacks)) break;
        if (placed.some(o => Math.hypot(o[0] - c[0], o[1] - c[1]) < 26)) continue;
        placed.push(c); left--;
        const t = world.rnd.nextDouble() < 0.75 ? packType : def.roster[world.rnd.nextInt(def.roster.length)];
        const e = new Enemy(t, c[0], c[1]);
        e.hunt = true; e.applyStage(this.run.stage + 7 * this.run.loops);
        if (this.run.stage >= 1 && left === count - 1) e.promote(1 + (this.run.stage + this.wave - 1) % 5);
        e.spawnTimer = 36 + i * 150;   // các đàn kéo tới lần lượt, cách nhau 2,5 giây
        world.mobs.push(e);
      }
    });
    if (last && def.boss !== 'NONE') {
      const bx = world.level.arenaC * T, by = world.level.arenaR * T;
      const boss = def.boss === 'GIANT_SLIME' ? new GiantSlime(bx, by) : new RedSamurai(bx, by);
      boss.hp = boss.maxHp = Math.round(boss.hp * (1 + this.run.loops * 0.5));
      world.mobs.push(boss);
      world.effect('SMOKE', bx, by);
      world.shake = 20;
      Audio_.play('boss_roar');
      this.showBanner('TRÙM: ' + boss.displayName(), 'Hạ gục nó để mở cổng!', 150);
    }
    this.waveTotal = world.liveMobs();
  }

  waveCleared() {
    this.world.player.jutsu.ticks = 0;
    if (this.wave + 1 < this.def.waves.length) {
      this.state = 'BREAK'; this.stateTicks = 0; Audio_.play('stage_clear'); return;
    }
    this.state = 'CLEARED'; this.stateTicks = 0;
    this.world.level.exitOpen = true;
    this.world.xpVacuum = true;
    this.world.guide = true;                       // mũi tên nháy chỉ đường tới cổng ra
    this.gateFx(this.world.level.exit);
    Audio_.play('stage_clear');
    const seconds = Math.floor(this.stageTicks / 60);
    const bonus = 150 + Math.max(0, 150 - seconds) * 3;
    this.run.score += bonus;
    this.showBanner('Cổng đã mở!', 'Thưởng ải +' + bonus, 210);
  }

  nextStage() {
    this.run.hp = this.world.player.hp;
    if (this.run.stage >= Stages.COUNT - 1) {
      if (!this.run.endless) { Game.setScreen(new EndScreen(this.run, true)); return; }
      this.run.nextLoop();
    } else this.run.stage++;
    this.buildStage();
  }

  render(g) {
    const world = this.world, inp = Game.input;
    world.render(g, HUD_H);
    this.renderHud(g);
    this.renderBossBar(g);
    this.renderBanner(g);
    if (this.fade > 0) { g.fillStyle = 'rgba(0,0,0,' + Math.min(1, this.fade / 60).toFixed(3) + ')'; g.fillRect(0, 0, W, H); }

    if (this.codex) { this.codex.render(g); return; }
    if (this.choices) { this.renderChoices(g); Ui.iconButton(g, this.muteRect, 'sound', !Audio_.isMuted()); return; }
    if (this.shop) { this.shop.render(g); return; }
    if (inp.touchMode && !this.paused) this.renderTouch(g);
    Ui.iconButton(g, this.pauseRect, 'pause');
    Ui.iconButton(g, this.muteRect, 'sound', !Audio_.isMuted());

    if (this.paused) {
      g.fillStyle = 'rgba(0,0,0,0.63)'; g.fillRect(0, 0, W, H);
      Ui.panel(g, 440, 170, 400, 290);
      Ui.centered(g, 'TẠM DỪNG', W / 2, 224, Ui.font(true, 40), GOLD);
      const over = r => inp.mouseX >= r.x && inp.mouseX <= r.x + r.w && inp.mouseY >= r.y && inp.mouseY <= r.y + r.h;
      Ui.button(g, this.btnResume, 'Tiếp tục', over(this.btnResume));
      Ui.button(g, this.btnCodex, 'Sổ tay (H)', over(this.btnCodex));
      Ui.button(g, this.btnMenu, inp.touchMode ? 'Về menu' : 'Về menu (Backspace)', over(this.btnMenu));
    }
  }

  renderTouch(g) {
    const inp = Game.input;
    const stick = (s, defX, defY, label) => {
      const ox = s ? s.ox : defX, oy = s ? s.oy : defY;
      g.globalAlpha = s ? 0.45 : 0.22;
      g.fillStyle = '#fff'; g.beginPath(); g.arc(ox, oy, 70, 0, Math.PI * 2); g.fill();
      g.strokeStyle = '#fff'; g.lineWidth = 3; g.beginPath(); g.arc(ox, oy, 70, 0, Math.PI * 2); g.stroke();
      let kx = ox, ky = oy;
      if (s) { const dx = s.x - s.ox, dy = s.y - s.oy, d = Math.hypot(dx, dy) || 1, m = Math.min(70, d); kx = ox + dx / d * m; ky = oy + dy / d * m; }
      g.globalAlpha = s ? 0.8 : 0.35;
      g.beginPath(); g.arc(kx, ky, 30, 0, Math.PI * 2); g.fill();
      g.globalAlpha = 1;
      if (!s) Ui.centered(g, label, ox, oy + 98, Ui.font(true, 16), 'rgba(255,255,255,0.7)');
    };
    stick(inp.move, 190, H - 140, 'DI CHUYỂN');
    if (this.run.weapon === 'shuriken') stick(inp.aim, W - 420, H - 140, 'NÉM (giữ)');
    const q = inp.jutsuRect, full = this.run.energy === JUTSU_FULL;
    g.fillStyle = 'rgba(10,36,51,0.75)'; g.beginPath(); g.arc(q.x, q.y, q.r, 0, 2 * Math.PI); g.fill();
    g.strokeStyle = '#61ffdc'; g.lineWidth = 6; g.beginPath();
    g.arc(q.x, q.y, q.r, -Math.PI / 2, Math.PI * (2 * this.run.energy / JUTSU_FULL - 0.5)); g.stroke();
    Ui.centered(g, full ? 'TẤT SÁT' : Math.floor(this.run.energy / JUTSU_FULL * 100) + '%', q.x, q.y + 7, Ui.font(true, 20), full ? '#61ffdc' : '#fff');
    const d = inp.dashRect, ready = this.world.player.dashCooldownFraction() >= 1;
    g.globalAlpha = inp.dashId !== null ? 0.9 : (ready ? 0.6 : 0.28);
    g.fillStyle = 'rgb(80,170,255)'; g.beginPath(); g.arc(d.x, d.y, d.r, 0, Math.PI * 2); g.fill();
    g.strokeStyle = '#fff'; g.lineWidth = 4; g.stroke();
    g.globalAlpha = 1;
    Ui.centered(g, 'LƯỚT', d.x, d.y + 7, Ui.font(true, 22), '#fff');
    if (this.stageTicks < 420 && this.run.stage === 0)
      Ui.centered(g, (this.run.weapon === 'shuriken' ? 'Giữ bên phải để ném' : 'Tự động tấn công') + '  ·  LƯỚT để né  ·  TẤT SÁT khi đầy', W / 2, H - 18, Ui.font(true, 18), 'rgba(255,230,150,0.9)');
  }

  renderHud(g) {
    const p = this.world.player, run = this.run, def = this.def;
    g.fillStyle = 'rgb(20,16,30)'; g.fillRect(0, 0, W, HUD_H);
    g.fillStyle = EDGE; g.fillRect(0, HUD_H - 3, W, 3);
    g.drawImage(this.face, 8, 2);
    g.drawImage(this.heart, 96, 12);
    Ui.bar(g, 130, 14, 280, 20, p.hp / p.maxHp, 'rgb(215,55,55)', 'rgb(70,20,25)');
    Ui.shadowText(g, Math.ceil(p.hp) + '/' + p.maxHp, 140, 31, Ui.pixel(18), '#fff');
    if (run.shield > 0) {
      Ui.bar(g, 130, 35, 280, 9, run.shield / this.world.stats.guard, '#71faff', '#123553');
      Ui.shadowText(g, 'Khiên +' + run.shield, 420, 36, Ui.font(true, 14), '#71faff');
    }
    Ui.bar(g, 130, 46, 280, 10, p.dashCooldownFraction(), 'rgb(80,170,255)', 'rgb(20,40,70)');
    if (!Game.input.touchMode) {
      const full = run.energy === JUTSU_FULL;
      Ui.bar(g, 18, 92, 180, 8, run.energy / JUTSU_FULL, '#61ffdc', '#183544');
      Ui.shadowText(g, 'Q  ' + JUTSU_NAMES[run.skin] + (full ? '  ✓' : '  ' + Math.floor(run.energy * 100 / JUTSU_FULL) + '%'),
        18, 119, Ui.font(true, 16), full ? '#61ffdc' : '#fff');
    }
    Ui.shadowText(g, 'Lướt', 420, 56, Ui.font(false, 14), 'rgb(170,210,255)');
    if (p.tripleTicks > 0) {
      Ui.bar(g, 130, 62, 280, 8, p.tripleTicks / 600, 'rgb(255,215,70)', 'rgb(70,55,10)');
      Ui.shadowText(g, 'Cuồng nộ +30%', 420, 70, Ui.font(false, 14), 'rgb(255,235,140)');
    }
    const cx = W / 2 + 20;
    Ui.centered(g, (run.endless ? '∞ ' + (run.loops + 1) + ' · ' : '') + 'Ải ' + (run.stage + 1) + '/' + Stages.COUNT + ' · ' + def.name, cx, 30, Ui.font(true, 22), '#fff');
    const w = this.wave < 0 ? 'Chuẩn bị...' : 'Đợt ' + (this.wave + 1) + '/' + def.waves.length;
    const left = this.state === 'CLEARED' ? 'Đã dọn sạch!' : 'Quái còn: ' + this.world.liveMobs();
    Ui.centered(g, w + '  ·  ' + left + '  ·  Cấp ' + run.level, cx, 58, Ui.font(false, 18), 'rgb(210,210,225)');
    // thanh kinh nghiệm
    Ui.bar(g, 96, 74, W - 116, 6, run.xp / Build.xpNeed(run.level), 'rgb(90,200,255)', 'rgb(20,35,60)');
    // vũ khí và nội tại đang có
    let wx = 820, px = 820;
    for (const k in run.build) {
      const u = UPG[k]; if (!u) continue;
      const ic = Build.icon(k, 22); if (!ic) continue;
      const isW = u.kind === 'weapon' || u.kind === 'effect', x = isW ? wx : px, y = isW ? 6 : 38;
      g.fillStyle = 'rgba(0,0,0,0.45)'; g.fillRect(x - 2, y - 2, 28, 28);
      g.drawImage(ic, x + (24 - ic.width) / 2, y + (24 - ic.height) / 2);
      Ui.shadowText(g, Build.lvText(run.build[k]), x + 18, y + 26, Ui.pixel(13), run.build[k] >= EVO_LEVEL ? 'rgb(255,200,255)' : '#fff');
      if (isW) wx += 32; else px += 32;
    }
    // lõi đã chọn (viền màu theo phẩm cấp)
    let cxp = 900;
    for (const k in run.cores) {
      const t = run.cores[k], ic = Build.coreIcon(k, 20); if (!ic) continue;
      g.fillStyle = TIERS[t].main; g.fillRect(cxp - 3, 5, 30, 30);
      g.fillStyle = 'rgba(0,0,0,0.6)'; g.fillRect(cxp - 1, 7, 26, 26);
      g.drawImage(ic, cxp + (24 - ic.width) / 2, 8 + (24 - ic.height) / 2);
      cxp += 36;
    }
    Ui.rightAligned(g, String(run.score), W - 20, 36, Ui.pixel(34), GOLD);
    Ui.rightAligned(g, 'Vàng ' + run.coins + '   Hạ ' + run.kills, W - 20, 62, Ui.font(false, 16), 'rgb(210,210,225)');
  }

  renderBossBar(g) {
    const boss = this.world.boss();
    if (!boss) return;
    const w = 640, x = (W - w) / 2, y = HUD_H + 56;
    Ui.bar(g, x, y, w, 16, boss.hp / boss.maxHp, 'rgb(190,40,60)', 'rgb(50,14,20)');
    Ui.centered(g, boss.displayName(), W / 2, y - 4, Ui.font(true, 18), '#fff');
  }

  renderBanner(g) {
    if (this.bannerTicks <= 0) return;
    const a = Math.min(255, this.bannerTicks * 8);
    g.fillStyle = rgba(0, 0, 0, a * 130 / 255); g.fillRect(0, 250, W, 130);
    g.font = Ui.font(true, 46); g.textAlign = 'left';
    const w = g.measureText(this.banner).width;
    g.fillStyle = rgba(0, 0, 0, a); g.fillText(this.banner, Math.round((W - w) / 2) + 2, 322);
    g.fillStyle = rgba(255, 214, 90, a); g.fillText(this.banner, Math.round((W - w) / 2), 320);
    if (this.bannerSub) {
      g.font = Ui.font(false, 22);
      const sw = g.measureText(this.bannerSub).width;
      g.fillStyle = rgba(255, 255, 255, a); g.fillText(this.bannerSub, Math.round((W - sw) / 2), 360);
    }
  }
}

// ======================= Run / HighScore / Game =======================
class Run {
  nextLoop() {
    this.endless = true;
    this.loops++;
    this.stage = 0;
    this.exitSide = -1;
  }
  constructor(skin, weapon = 'shuriken') {
    this.energy = JUTSU_FULL / 2;
    this.stage = 0; this.score = 0; this.coins = 0; this.kills = 0; this.skin = skin; this.weapon = weapon; this.hp = STARTERS[weapon].hp; this.startedAt = Date.now();
    this.exitSide = -1; this.exitA = 0; this.seed = Math.floor(Math.random() * 1e6);
    this.mainDamage = this.sideDamage = this.totalDamage = this.taken = this.healed = this.dashes = this.elites = this.loops = 0;
    this.endless = false;
    this.cause = ''; this.times = Array(7).fill(0);
    this.build = { [weapon]: 1 }; this.xp = 0; this.level = 1; this.pending = 0;
    this.cores = {}; this.corePicked = 0; this.pendingCore = 0; this.reviveUsed = false; this.rerolls = 3;
    this.shield = this.shieldTicks = this.guardCd = 0;
  }
}

const HighScore = {
  load() { try { return parseInt(localStorage.getItem('ninja_best') || '0', 10) || 0; } catch (e) { return 0; } },
  save(s) { try { localStorage.setItem('ninja_best', String(s)); } catch (e) { /* bỏ qua */ } },
};

const Game = {
  canvas: null, ctx: null, input: null, screen: null, skin: 0, bestScore: 0,

  setScreen(s) {
    this.input.move = null; this.input.aim = null;
    s.onEnter();
    this.screen = s;
  },

  async start() {
    const canvas = this.canvas = document.getElementById('game');
    canvas.width = W; canvas.height = H;
    this.ctx = canvas.getContext('2d');
    this.ctx.imageSmoothingEnabled = false;
    this.input = new Input(canvas);
    this.bestScore = HighScore.load();
    window.addEventListener('keydown', () => Audio_.unlock());
    await Audio_.init();

    const boot = new BootScreen();
    this.screen = boot;
    boot.onEnter();
    this.loop();
    try {
      await Assets.load(p => { boot.progress = p; });
      boot.ready = true;
    } catch (e) {
      document.getElementById('err').textContent = String(e.message || e);
    }
  },

  loop() {
    let last = performance.now(), acc = 0;
    const STEP = 1000 / 60;
    const frame = now => {
      acc += Math.min(250, now - last); last = now;
      let n = 0;
      while (acc >= STEP && n < 5) {
        acc -= STEP; n++;
        this.input.poll();
        if (this.input.wasPressed('KeyM')) Audio_.toggleMute();
        try { this.screen.update(); } catch (e) { this.fail(e); return; }
      }
      if (n === 5) acc = 0;
      try { this.screen.render(this.ctx); } catch (e) { this.fail(e); return; }
      this.ctx.textAlign = 'left';
      requestAnimationFrame(frame);
    };
    requestAnimationFrame(frame);
  },

  fail(e) {
    console.error(e);
    const el = document.getElementById('err');
    if (el) el.textContent = 'Lỗi: ' + (e && e.stack ? e.stack : e);
  },
};
