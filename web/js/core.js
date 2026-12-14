'use strict';
/* Ninja Adventure - bản web (HTML5 Canvas). Đồ họa & âm thanh: Ninja Adventure Asset Pack (CC0, pixel-boy). */

const W = 1280, H = 720, HUD_H = 80, T = 32, FOG_R = 340, COLS = 60, ROWS = 34, S = 2;
const DOWN = 0, UP = 1, LEFT = 2, RIGHT = 3;
const MAX_HP = 100;
const SKINS = ['NinjaGreen', 'NinjaBlue', 'NinjaDark', 'NinjaFire', 'NinjaLeaf'];
const SKIN_NAMES = ['Lá Xanh', 'Lam Thủy', 'Hắc Ảnh', 'Hỏa Long', 'Thanh Phong'];

const GOLD = 'rgb(255,214,90)';
const EDGE = 'rgb(230,190,90)';
const rgba = (r, g, b, a = 255) => 'rgba(' + r + ',' + g + ',' + b + ',' + (a / 255).toFixed(3) + ')';
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));

/** Bộ sinh số ngẫu nhiên có seed (mulberry32). */
class Rand {
  constructor(seed) { this.s = (seed >>> 0) || 1; }
  nextDouble() {
    let t = (this.s += 0x6D2B79F5);
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  }
  nextInt(n) { return Math.floor(this.nextDouble() * n); }
}

function shuffle(a, rnd) {
  for (let i = a.length - 1; i > 0; i--) {
    const j = rnd.nextInt(i + 1);
    const t = a[i]; a[i] = a[j]; a[j] = t;
  }
}

// ======================= Assets =======================
const Assets = {
  imgs: {},
  _cache: {},
  _white: new WeakMap(),
  _tint: new WeakMap(),

  async load(onProgress) {
    const list = MANIFEST.images;
    let done = 0;
    await Promise.all(list.map(p => new Promise((res, rej) => {
      const im = new Image();
      im.onload = () => { this.imgs[p] = im; onProgress && onProgress(++done / list.length); res(); };
      im.onerror = () => rej(new Error('Không tải được ' + p));
      im.src = 'res/' + p;
    })));
    try {
      const f = new FontFace('PixelFont', 'url(res/ui/NormalFont.ttf)');
      await f.load();
      document.fonts.add(f);
    } catch (e) { /* dùng font dự phòng */ }
  },

  img(p) { return this.imgs[p]; },

  canvas(w, h) {
    const c = document.createElement('canvas');
    c.width = w; c.height = h;
    return c;
  },

  /** Cắt vùng (x,y,w,h) của src rồi phóng s lần (nearest). */
  crop(src, x, y, w, h, s) {
    const c = this.canvas(w * s, h * s);
    const g = c.getContext('2d');
    g.imageSmoothingEnabled = false;
    g.drawImage(src, x, y, w, h, 0, 0, w * s, h * s);
    return c;
  },

  scale(src, s) { return this.crop(src, 0, 0, src.width, src.height, s); },

  frames(src, w, h, row, count, s) {
    const out = [];
    for (let i = 0; i < count; i++) out.push(this.crop(src, i * w, row * h, w, h, s));
    return out;
  },

  /** Phiên bản có nhớ đệm của frames() theo khóa. */
  cached(key, fn) {
    if (!(key in this._cache)) this._cache[key] = fn();
    return this._cache[key];
  },

  whiten(src) {
    let w = this._white.get(src);
    if (!w) {
      w = this.canvas(src.width, src.height);
      const g = w.getContext('2d');
      g.drawImage(src, 0, 0);
      g.globalCompositeOperation = 'source-in';
      g.fillStyle = '#fff';
      g.fillRect(0, 0, w.width, w.height);
      this._white.set(src, w);
    }
    return w;
  },

  tint(src, r, gr, b) {
    const key = r + ',' + gr + ',' + b;
    let m = this._tint.get(src);
    if (!m) { m = {}; this._tint.set(src, m); }
    if (!m[key]) {
      const c = this.canvas(src.width, src.height);
      const g = c.getContext('2d');
      g.drawImage(src, 0, 0);
      const d = g.getImageData(0, 0, c.width, c.height), p = d.data;
      for (let i = 0; i < p.length; i += 4) {
        p[i] = Math.min(255, p[i] * r);
        p[i + 1] = Math.min(255, p[i + 1] * gr);
        p[i + 2] = Math.min(255, p[i + 2] * b);
      }
      g.putImageData(d, 0, 0);
      m[key] = c;
    }
    return m[key];
  },

  tile(sheet, c, r) { return this.crop(this.img('tiles/' + sheet + '.png'), c * 16, r * 16, 16, 16, S); },
  tile2(sheet, c, r) { return this.crop(this.img('tiles/' + sheet + '.png'), c * 16, r * 16, 32, 32, S); },

  over(base, top) {
    const c = this.canvas(base.width, base.height);
    const g = c.getContext('2d');
    g.drawImage(base, 0, 0);
    g.drawImage(top, 0, 0);
    return c;
  },

  /** Sheet nhân vật/quái 4x4: mỗi CỘT là một hướng (xuống, lên, trái, phải), mỗi HÀNG là một khung bước. */
  column(sheet, d) { const o = []; for (let r = 0; r < 4; r++) o.push(this.crop(sheet, d * 16, r * 16, 16, 16, S)); return o; },

  playerWalk(skin) {
    return this.cached('walk' + skin, () => {
      const sheet = this.img('actors/player/' + SKINS[skin] + '/Walk.png');
      const out = [];
      for (let d = 0; d < 4; d++) out.push(this.column(sheet, d));
      return out;
    });
  },
  playerIdle(skin) {
    const w = this.playerWalk(skin);
    return [w[DOWN][0], w[UP][0], w[LEFT][0], w[RIGHT][0]];
  },
  playerDead(skin) { return this.cached('dead' + skin, () => this.scale(this.img('actors/player/' + SKINS[skin] + '/Dead.png'), S)); },
  face(skin, s) { return this.cached('face' + skin + '_' + s, () => this.scale(this.img('actors/player/' + SKINS[skin] + '/Faceset.png'), s)); },
  monster(name) {
    return this.cached('mon' + name, () => {
      const sheet = this.img('actors/monster/' + name + '.png');
      const out = [];
      for (let d = 0; d < 4; d++) out.push(this.column(sheet, d));
      return out;
    });
  },
  scaled(path, s) { return this.cached('sc' + path + s, () => this.scale(this.img(path), s)); },
  strip(path, w, h, count) { return this.cached('st' + path, () => this.frames(this.img(path), w, h, 0, count, S)); },
};

/** Hoạt ảnh theo tick 60 UPS. */
class Anim {
  constructor(frames, ticksPerFrame, loop) {
    this.frames = frames; this.tpf = Math.max(1, ticksPerFrame); this.loop = loop; this.tick = 0;
  }
  update() { this.tick++; }
  index() {
    const i = Math.floor(this.tick / this.tpf);
    return this.loop ? i % this.frames.length : Math.min(i, this.frames.length - 1);
  }
  frame() { return this.frames[this.index()]; }
  finished() { return !this.loop && Math.floor(this.tick / this.tpf) >= this.frames.length; }
}

// ======================= Audio =======================
const Audio_ = {
  ctx: null, bufs: {}, muted: false, musicEl: null, musicName: null, unlocked: false,

  async init() {
    try {
      const AC = window.AudioContext || window.webkitAudioContext;
      this.ctx = new AC();
      this.master = this.ctx.createGain();
      this.master.gain.value = 0.7;
      this.master.connect(this.ctx.destination);
    } catch (e) { this.ctx = null; }
    try { this.muted = localStorage.getItem('ninja_muted') === '1'; } catch (e) { /* bỏ qua */ }
  },

  /** Phải gọi trong một cú chạm/bấm của người dùng (yêu cầu của iOS). */
  unlock() {
    if (this.unlocked) return;
    this.unlocked = true;
    if (this.ctx) {
      if (this.ctx.state === 'suspended') this.ctx.resume();
      // phát một tiếng im lặng để mở khóa
      const b = this.ctx.createBuffer(1, 1, 22050);
      const s = this.ctx.createBufferSource();
      s.buffer = b; s.connect(this.ctx.destination); s.start(0);
      this.loadSfx();
    }
    this.musicEl = document.createElement('audio');
    this.musicEl.loop = true;
    this.musicEl.volume = 0.4;
    this.musicEl.setAttribute('playsinline', '');
    if (this.musicName) this.playMusic(this.musicName, true);
  },

  async loadSfx() {
    await Promise.all(MANIFEST.sfx.map(async n => {
      try {
        const r = await fetch('audio/sfx/' + n + '.mp3');
        const data = await r.arrayBuffer();
        this.bufs[n] = await new Promise((res, rej) => this.ctx.decodeAudioData(data, res, rej));
      } catch (e) { /* bỏ qua tiếng lỗi */ }
    }));
  },

  play(name) {
    if (this.muted || !this.ctx || !this.bufs[name]) return;
    // tránh một tiếng bị phát chồng quá dày (vũ khí tự động đánh liên tục)
    const now = performance.now(), last = (this._last || (this._last = {}))[name] || 0;
    if (now - last < 45) return;
    this._last[name] = now;
    const s = this.ctx.createBufferSource();
    s.buffer = this.bufs[name];
    s.connect(this.master);
    s.start(0);
  },

  playMusic(name, force) {
    if (!force && this.musicName === name) return;
    this.musicName = name;
    const el = this.musicEl;
    if (!el) return;
    el.src = 'audio/music/' + name + '.mp3';
    el.loop = true;
    if (!this.muted) { const p = el.play(); if (p && p.catch) p.catch(() => {}); }
  },

  toggleMute() {
    this.muted = !this.muted;
    try { localStorage.setItem('ninja_muted', this.muted ? '1' : '0'); } catch (e) { /* bỏ qua */ }
    if (this.musicEl) {
      if (this.muted) this.musicEl.pause();
      else { const p = this.musicEl.play(); if (p && p.catch) p.catch(() => {}); }
    }
  },
  isMuted() { return this.muted; },
};
const Audio$ = Audio_; // bí danh

// ======================= Input =======================
class Input {
  constructor(canvas) {
    this.canvas = canvas;
    this.down = new Set(); this.pending = new Set(); this.pressed = new Set();
    this.mouseX = 0; this.mouseY = 0; this.mouseDown = false;
    this.clickPending = false; this.mouseClicked = false;
    this.touchMode = window.matchMedia && window.matchMedia('(pointer: coarse)').matches;
    this.joysticks = false; // PlayScreen bật khi cần cần điều khiển cảm ứng
    this.uiRects = [];      // vùng nút giao diện (không kích hoạt bắn/joystick)
    this.jutsuRect = { x: W - 170, y: H - 318, r: 52 };
    this.dashRect = { x: W - 170, y: H - 170, r: 62 };
    this.move = null; this.aim = null; this.dashId = null;
    this.dashPending = false; this.dashTap = false;

    const pos = e => {
      const r = canvas.getBoundingClientRect();
      return { x: (e.clientX - r.left) * W / r.width, y: (e.clientY - r.top) * H / r.height };
    };
    const inRect = (p, r) => p.x >= r.x && p.x <= r.x + r.w && p.y >= r.y && p.y <= r.y + r.h;

    window.addEventListener('keydown', e => {
      if (['Space', 'ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight'].indexOf(e.code) >= 0) e.preventDefault();
      if (!this.down.has(e.code)) this.pending.add(e.code);
      this.down.add(e.code);
    });
    window.addEventListener('keyup', e => this.down.delete(e.code));
    window.addEventListener('blur', () => { this.down.clear(); this.mouseDown = false; });

    canvas.addEventListener('pointerdown', e => {
      e.preventDefault();
      try { canvas.setPointerCapture(e.pointerId); } catch (x) { /* bỏ qua */ }
      Audio_.unlock();
      const p = pos(e);
      const touch = e.pointerType === 'touch' || e.pointerType === 'pen';
      if (touch) this.touchMode = true;
      this.mouseX = p.x; this.mouseY = p.y;
      let onUi = false;
      for (const r of this.uiRects) if (inRect(p, r)) onUi = true;
      if (onUi || !this.joysticks) {
        this.clickPending = true;
        if (!touch && !onUi && e.button === 0) this.mouseDown = true;
        return;
      }
      if (!touch) { if (e.button === 0) { this.mouseDown = true; this.clickPending = true; } return; }
      const q = this.jutsuRect;
      if (Math.hypot(p.x - q.x, p.y - q.y) < q.r + 10) { this.pending.add('KeyQ'); return; }
      const d = this.dashRect;
      if (Math.hypot(p.x - d.x, p.y - d.y) < d.r + 14 && this.dashId === null) {
        this.dashId = e.pointerId; this.dashPending = true; return;
      }
      const st = { id: e.pointerId, ox: p.x, oy: p.y, x: p.x, y: p.y };
      if (p.x < W / 2) { if (!this.move) this.move = st; }
      else if (!this.aim) this.aim = st;
    });
    canvas.addEventListener('pointermove', e => {
      const p = pos(e);
      if (e.pointerType === 'mouse') { this.mouseX = p.x; this.mouseY = p.y; return; }
      for (const s of [this.move, this.aim]) {
        if (s && s.id === e.pointerId) {
          s.x = p.x; s.y = p.y;
          // joystick nổi: kéo ra xa thì đẩy gốc theo để không bị kẹt
          const dx = s.x - s.ox, dy = s.y - s.oy, d = Math.hypot(dx, dy), R = 90;
          if (d > R) { s.ox = s.x - dx / d * R; s.oy = s.y - dy / d * R; }
        }
      }
      this.mouseX = p.x; this.mouseY = p.y;
    });
    const up = e => {
      if (e.pointerType === 'mouse') { this.mouseDown = false; return; }
      if (this.move && this.move.id === e.pointerId) this.move = null;
      if (this.aim && this.aim.id === e.pointerId) this.aim = null;
      if (this.dashId === e.pointerId) this.dashId = null;
    };
    canvas.addEventListener('pointerup', up);
    canvas.addEventListener('pointercancel', up);
    canvas.addEventListener('contextmenu', e => e.preventDefault());
  }

  /** Gọi đầu mỗi tick logic: chốt các sự kiện một lần. */
  poll() {
    this.pressed = this.pending; this.pending = new Set();
    this.mouseClicked = this.clickPending; this.clickPending = false;
    this.dashTap = this.dashPending; this.dashPending = false;
  }

  wasPressed(code) { return this.pressed.has(code); }
  anyPressed(...codes) { return codes.some(c => this.pressed.has(c)); }
  left() { return this.down.has('KeyA') || this.down.has('ArrowLeft'); }
  right() { return this.down.has('KeyD') || this.down.has('ArrowRight'); }
  up() { return this.down.has('KeyW') || this.down.has('ArrowUp'); }
  downKey() { return this.down.has('KeyS') || this.down.has('ArrowDown'); }
  confirmPressed() { return this.anyPressed('Enter', 'NumpadEnter'); }
  pausePressed() { return this.anyPressed('KeyP', 'Escape'); }
  clickedIn(r) {
    return this.mouseClicked && this.mouseX >= r.x && this.mouseX <= r.x + r.w && this.mouseY >= r.y && this.mouseY <= r.y + r.h;
  }
  /** Vector joystick di chuyển (độ dài 0..1). */
  moveVec() {
    if (!this.move) return null;
    const dx = this.move.x - this.move.ox, dy = this.move.y - this.move.oy, R = 90;
    return { x: dx / R, y: dy / R, len: Math.min(1, Math.hypot(dx, dy) / R) };
  }
}

// ======================= Ui =======================
const Ui = {
  pixel(px) { return px + 'px PixelFont, monospace'; },
  font(bold, px) { return (bold ? 'bold ' : '') + px + 'px "Helvetica Neue", Arial, "Segoe UI", sans-serif'; },

  shadowText(g, s, x, y, font, color) {
    g.font = font; g.textAlign = 'left';
    g.fillStyle = 'rgba(0,0,0,0.75)'; g.fillText(s, x + 2, y + 2);
    g.fillStyle = color; g.fillText(s, x, y);
  },
  centered(g, s, cx, y, font, color) {
    g.font = font;
    const w = g.measureText(s).width;
    this.shadowText(g, s, Math.round(cx - w / 2), y, font, color);
  },
  rightAligned(g, s, rx, y, font, color) {
    g.font = font;
    const w = g.measureText(s).width;
    this.shadowText(g, s, Math.round(rx - w), y, font, color);
  },
  rr(g, x, y, w, h, r) {
    g.beginPath();
    g.moveTo(x + r, y);
    g.arcTo(x + w, y, x + w, y + h, r); g.arcTo(x + w, y + h, x, y + h, r);
    g.arcTo(x, y + h, x, y, r); g.arcTo(x, y, x + w, y, r);
    g.closePath();
  },
  panel(g, x, y, w, h) {
    this.rr(g, x, y, w, h, 14); g.fillStyle = 'rgba(18,16,28,0.84)'; g.fill();
    g.strokeStyle = EDGE; g.lineWidth = 1; g.stroke();
    this.rr(g, x + 3, y + 3, w - 6, h - 6, 10); g.strokeStyle = 'rgba(230,190,90,0.31)'; g.stroke();
  },
  bar(g, x, y, w, h, frac, fill, back) {
    frac = clamp(frac, 0, 1);
    g.fillStyle = 'rgba(0,0,0,0.78)'; g.fillRect(x - 2, y - 2, w + 4, h + 4);
    g.fillStyle = back; g.fillRect(x, y, w, h);
    g.fillStyle = fill; g.fillRect(x, y, Math.round(w * frac), h);
    g.fillStyle = 'rgba(255,255,255,0.24)'; g.fillRect(x, y, Math.round(w * frac), Math.max(1, Math.floor(h / 3)));
  },
  dimmedBackdrop(g, level, alpha) {
    g.drawImage(level, 0, (H - level.height) / 2);
    g.fillStyle = rgba(8, 6, 16, alpha); g.fillRect(0, 0, W, H);
  },
  /** Nút chữ nhật có nhãn. */
  button(g, r, label, hot) {
    this.rr(g, r.x, r.y, r.w, r.h, 12);
    g.fillStyle = hot ? 'rgba(80,60,20,0.92)' : 'rgba(18,16,28,0.88)'; g.fill();
    g.strokeStyle = hot ? GOLD : EDGE; g.lineWidth = 2; g.stroke();
    this.centered(g, label, r.x + r.w / 2, r.y + r.h / 2 + 8, this.font(true, 24), hot ? GOLD : '#fff');
  },
  /** Nút tròn nhỏ có biểu tượng (tạm dừng / âm thanh). */
  iconButton(g, r, kind, on) {
    this.rr(g, r.x, r.y, r.w, r.h, 10);
    g.fillStyle = 'rgba(18,16,28,0.7)'; g.fill();
    g.strokeStyle = 'rgba(230,190,90,0.8)'; g.lineWidth = 2; g.stroke();
    g.fillStyle = '#fff';
    const cx = r.x + r.w / 2, cy = r.y + r.h / 2;
    if (kind === 'pause') {
      g.fillRect(cx - 9, cy - 10, 6, 20); g.fillRect(cx + 3, cy - 10, 6, 20);
    } else {
      g.beginPath(); g.moveTo(cx - 11, cy - 4); g.lineTo(cx - 5, cy - 4); g.lineTo(cx + 2, cy - 10);
      g.lineTo(cx + 2, cy + 10); g.lineTo(cx - 5, cy + 4); g.lineTo(cx - 11, cy + 4); g.closePath(); g.fill();
      if (on) {
        g.strokeStyle = '#fff'; g.lineWidth = 2;
        g.beginPath(); g.arc(cx + 3, cy, 6, -0.9, 0.9); g.stroke();
        g.beginPath(); g.arc(cx + 3, cy, 11, -0.9, 0.9); g.stroke();
      } else {
        g.strokeStyle = '#ff7070'; g.lineWidth = 3;
        g.beginPath(); g.moveTo(cx + 5, cy - 8); g.lineTo(cx + 14, cy + 8); g.moveTo(cx + 14, cy - 8); g.lineTo(cx + 5, cy + 8); g.stroke();
      }
    }
  },
};
