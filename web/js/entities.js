'use strict';

class Entity {
  constructor() { this.x = 0; this.y = 0; this.hw = 8; this.hh = 8; this.alive = true; }
  depth() { return this.y + this.hh; }
  overlaps(o) { return Math.abs(this.x - o.x) < this.hw + o.hw && Math.abs(this.y - o.y) < this.hh + o.hh; }
}

const FACE_DIRS = [[0, 1], [0, -1], [-1, 0], [1, 0]];
function faceOf(dx, dy) {
  if (Math.abs(dx) > Math.abs(dy)) return dx < 0 ? LEFT : RIGHT;
  return dy < 0 ? UP : DOWN;
}
/** Hướng nhìn có "trễ": chỉ đổi trục ngang <-> dọc khi trục kia trội hẳn (x1.35),
    tránh việc sprite đổi hướng liên tục trông như xoay vòng. */
function faceOfH(dx, dy, prev) {
  const ax = Math.abs(dx), ay = Math.abs(dy);
  if (ax < 0.01 && ay < 0.01) return prev;
  const wasH = prev === LEFT || prev === RIGHT;
  const horiz = wasH ? !(ay > ax * 1.35) : ax > ay * 1.35;
  if (horiz) return dx < 0 ? LEFT : RIGHT;
  return dy < 0 ? UP : DOWN;
}

// ---------- Effect ----------
class Effect extends Entity {
  constructor(kind, x, y) {
    super();
    this.x = x; this.y = y;
    let f, speed;
    if (kind === 'EXPLOSION') { f = Assets.cached('fxExp', () => Assets.frames(Assets.img('fx/Explosion.png'), 40, 40, 0, 9, S)); speed = 3; }
    else if (kind === 'CUT') { f = Assets.cached('fxCut', () => Assets.frames(Assets.img('fx/Cut.png'), 32, 32, 0, 4, S)); speed = 3; }
    else { f = Assets.cached('fxSmoke', () => Assets.frames(Assets.img('fx/Smoke.png'), 32, 32, 0, 6, S)); speed = 5; }
    this.anim = new Anim(f, speed, false);
  }
  update() { this.anim.update(); if (this.anim.finished()) this.alive = false; }
  render(g, offY) {
    const f = this.anim.frame();
    g.drawImage(f, (this.x | 0) - f.width / 2, offY + (this.y | 0) - f.height / 2);
  }
  depth() { return this.y + 1000; }
}

// ---------- Hiệu ứng PVFX (gói PVFX Foundry của nerijs, CC0) ----------
function vfxFrames(name) {
  return Assets.cached('vfx_' + name, () => Assets.frames(Assets.img('fx/vfx/' + name + '.png'), VFX[name].w, VFX[name].h, 0, VFX[name].n, 1));
}
/** Vẽ khung `frame` của hiệu ứng `name`, neo tại (x,y), có thể phóng to và xoay. */
function drawVfx(g, name, frame, x, y, scale, angle, sy) {
  const v = VFX[name], fr = vfxFrames(name)[Math.min(v.n - 1, frame)];
  g.save(); g.translate(x, y);
  if (angle) g.rotate(angle);
  const syy = scale * (sy || 1);
  g.drawImage(fr, -v.px * scale, -v.py * syy, v.w * scale, v.h * syy);
  g.restore();
}
/** Hiệu ứng chạy một lần (sét, nổ, vòng sóng...). */
class VfxEffect extends Entity {
  constructor(name, x, y, scale, alpha, angle, sy) { super(); this.sy = sy || 1; this.name = name; this.x = x; this.y = y; this.scale = scale || 1; this.alpha = alpha == null ? 1 : alpha; this.angle = angle || 0; this.t = 0; }
  update() { this.t++; if (this.t * 16.667 >= VFX[this.name].ms * VFX[this.name].n) this.alive = false; }
  render(g, offY) {
    g.save(); g.globalAlpha = this.alpha;
    drawVfx(g, this.name, Math.floor(this.t * 16.667 / VFX[this.name].ms), this.x, offY + this.y, this.scale, this.angle, this.sy);
    g.restore();
  }
  depth() { return this.y + 1000; }
}

// ---------- FloatText ----------
class FloatText extends Entity {
  constructor(x, y, text, color) { super(); this.x = x; this.y = y; this.text = text; this.color = color; this.life = 45; }
  update() { this.y -= 0.7; if (--this.life <= 0) this.alive = false; }
  render(g, offY) {
    g.font = Ui.pixel(18); g.textAlign = 'left';
    const w = g.measureText(this.text).width;
    const a = Math.min(1, this.life * 12 / 255);
    g.globalAlpha = a;
    g.fillStyle = '#000'; g.fillText(this.text, Math.round(this.x - w / 2) + 1, offY + (this.y | 0) + 1);
    g.fillStyle = this.color; g.fillText(this.text, Math.round(this.x - w / 2), offY + (this.y | 0));
    g.globalAlpha = 1;
  }
  depth() { return this.y + 2000; }
}

// ---------- Projectile ----------
class Projectile extends Entity {
  constructor(fromPlayer, x, y, dirX, dirY, speed, damage, sprite, count, spin, life, fw = 16, fh = 16) {
    super();
    this.fromPlayer = fromPlayer;
    this.x = x; this.y = y;
    this.hw = this.hh = fromPlayer ? 8 : 9;
    const len = Math.max(0.0001, Math.hypot(dirX, dirY));
    this.vx = dirX / len * speed; this.vy = dirY / len * speed;
    this.damage = damage; this.spin = spin; this.life = life;
    this.angle = Math.atan2(this.vy, this.vx);
    this.tick = 0; this.pierce = 0; this.slow = 0; this.hitSet = null; this.vfx = null; this.vscale = 1; this.hitFx = null; this.hitScale = 1;
    const f = Assets.cached('proj' + sprite, () => Assets.frames(Assets.img('fx/' + sprite), fw, fh, 0, count, S));
    this.anim = new Anim(f, 6, true);
  }
  static shuriken(x, y, dx, dy, damage) {
    const p = new Projectile(true, x, y, dx, dy, 9.0, damage, 'Shuriken.png', 2, true, 70);
    p.vfx = 'shuriken'; p.vscale = 1.15; p.hitFx = 'shuriken_hit'; p.hitScale = 1.1;
    return p;
  }
  static kunai(x, y, target, damage, evo) {
    const p = new Projectile(true, x, y, target.x - x, target.y - y, evo ? 9.5 : 8.5, damage, 'Kunai.png', 1, false, 80, 14, 5);
    p.target = target;
    if (evo) { p.pierce = 1; p.vfx = 'ice_shard'; p.vscale = 0.8; p.hitFx = 'ice_hit'; p.hitScale = 0.9; }
    else { p.hitFx = 'hit_spark'; p.hitScale = 0.6; }
    return p;
  }
  static enemyShot(k, x, y, dx, dy) { const p = new Projectile(false, x, y, dx, dy, k.speed, k.damage, k.sprite, 4, false, 240); p.slow = k.slow || 0; return p; }
  static bossShot(x, y, dx, dy, damage) { return new Projectile(false, x, y, dx, dy, 3.4, damage, 'EnergyBall.png', 4, false, 260); }

  update(w) {
    this.tick++; this.anim.update();
    if (this.target?.targetable()) {
      const speed = Math.hypot(this.vx, this.vy);
      this.angle = Math.atan2(this.target.y - this.y, this.target.x - this.x);
      this.vx = Math.cos(this.angle) * speed;
      this.vy = Math.sin(this.angle) * speed;
    }
    this.x += this.vx; this.y += this.vy;
    if (--this.life <= 0 || w.level.solidAt(this.x, this.y)) {
      if (w.level.solidAt(this.x, this.y) && this.fromPlayer) Audio_.play('hit');
      this.alive = false;
      return;
    }
    if (this.fromPlayer) {
      for (const m of w.mobs) {
        if (m.targetable() && this.overlaps(m) && !(this.hitSet && this.hitSet.has(m))) {
          w.hit(m, this.damage, this.vx, this.vy);
          if (this.hitFx) w.vfx(this.hitFx, this.x, this.y, this.hitScale);
          if (this.pierce > 0) {
            this.pierce--;
            (this.hitSet || (this.hitSet = new Set())).add(m);
            if (this.target) {
              this.target = null;
              let near = 160;
              for (const next of w.mobs) {
                const d = Math.hypot(next.x - this.x, next.y - this.y);
                if (next.targetable() && !this.hitSet.has(next) && d <= near) {
                  this.target = next;
                  near = d;
                }
              }
              if (!this.target) this.alive = false;
              return;
            }
          } else { this.alive = false; return; }
        }
      }
    } else {
      const p = w.player;
      const scale = w.run.loops || w.run.stage > 1 ? 1 : w.run.stage === 0 ? 0.7 : 0.85;
      if (p.alive && this.overlaps(p)) { if (p.hurt(w, Math.round(this.damage * scale), this.x - this.vx, this.y - this.vy, "Đạn của quái")) { this.alive = false; if (this.slow) p.slow = Math.max(p.slow, this.slow); } }
    }
  }
  render(g, offY) {
    if (this.vfx) { drawVfx(g, this.vfx, Math.floor(this.tick * 16.667 / VFX[this.vfx].ms) % VFX[this.vfx].n, this.x, offY + this.y, this.vscale, this.angle); return; }
    const f = this.anim.frame();
    g.save();
    g.translate(this.x, offY + this.y);
    g.rotate(this.spin ? this.tick * 0.5 : this.angle);
    g.drawImage(f, -f.width / 2, -f.height / 2);
    g.restore();
  }
}

// ---------- Phi đao quay lại ----------
class Boomerang extends Entity {
  constructor(x, y, dx, dy, damage, range, evo) {
    super();
    this.x = x; this.y = y; this.hw = this.hh = 11;
    const l = Math.hypot(dx, dy) || 1; this.dx = dx / l; this.dy = dy / l;
    this.damage = damage; this.range = range; this.speed = evo ? 6.4 : 5.4; this.out = true; this.dist = 0; this.tick = 0; this.hitAt = new Map();
    this.life = 400;
  }
  update(w) {
    this.tick++;
    const p = w.player;
    if (this.out) {
      this.x += this.dx * this.speed; this.y += this.dy * this.speed; this.dist += this.speed;
      if (this.dist >= this.range || w.level.solidAt(this.x, this.y)) this.out = false;
    } else {
      const ax = p.x - this.x, ay = p.y - this.y, d = Math.hypot(ax, ay) || 1;
      this.speed = Math.min(9, this.speed + 0.12);
      this.x += ax / d * this.speed; this.y += ay / d * this.speed;
      if (d < 14) { this.alive = false; return; }
    }
    if (--this.life <= 0) { this.alive = false; return; }
    for (const m of w.mobs) {
      if (!m.targetable() || !this.overlaps(m)) continue;
      if ((this.hitAt.get(m) || 0) > this.tick) continue;
      this.hitAt.set(m, this.tick + 22);
      w.hit(m, this.damage, this.dx, this.dy, true, true);
      w.vfx('shuriken_hit', m.x, m.y, 0.9);
    }
  }
  render(g, offY) {
    drawVfx(g, 'shuriken', Math.floor(this.tick * 16.667 / VFX.shuriken.ms) % VFX.shuriken.n, this.x, offY + this.y, 1.7, this.tick * 0.5);
  }
  depth() { return this.y + 200; }
}

// ---------- Mìn nổ ----------
class Bomb extends Entity {
  constructor(x, y, damage, radius, fuse) {
    super();
    this.x = x; this.y = y; this.damage = damage; this.radius = radius; this.fuse = this.fuse0 = fuse; this.tick = 0;
  }
  update(w) {
    this.tick++;
    if (--this.fuse > 0) return;
    this.alive = false;
    for (const m of w.mobs) if (m.targetable() && Math.hypot(m.x - this.x, m.y - this.y) < this.radius + m.hw) w.hit(m, this.damage, m.x - this.x, m.y - this.y, false, true);
    w.effect('EXPLOSION', this.x, this.y);
    w.vfx('fireball_hit', this.x, this.y, this.radius / 36, 0.9);
    w.shake = Math.max(w.shake, 6);
    Audio_.play('explode');
  }
  render(g, offY) {
    const f = 1 - this.fuse / this.fuse0, blink = Math.floor(this.tick / (this.fuse < 18 ? 3 : 6)) % 2 === 0;
    g.fillStyle = 'rgba(255,90,40,' + (0.10 + 0.18 * f).toFixed(2) + ')';
    g.beginPath(); g.arc(this.x, offY + this.y, this.radius * f, 0, Math.PI * 2); g.fill();
    g.strokeStyle = 'rgba(255,120,60,0.7)'; g.lineWidth = 2;
    g.beginPath(); g.arc(this.x, offY + this.y, this.radius, 0, Math.PI * 2); g.stroke();
    g.fillStyle = '#222'; g.beginPath(); g.arc(this.x, offY + this.y, 7, 0, Math.PI * 2); g.fill();
    g.fillStyle = blink ? '#ff4030' : '#ffd040'; g.beginPath(); g.arc(this.x + 2, offY + this.y - 7, 3, 0, Math.PI * 2); g.fill();
    g.strokeStyle = '#000'; g.lineWidth = 1.5; g.beginPath(); g.arc(this.x, offY + this.y, 7, 0, Math.PI * 2); g.stroke();
  }
  depth() { return this.y - 100; }
}

// ---------- Pickup ----------
const PICKUP_SPRITE = { COIN: 'items/Coin2.png', HEART: 'items/LifePot.png', ONIGIRI: 'items/Onigiri.png', GEM: 'items/GemYellow.png' };
const XP_SPRITE = v => v >= 20 ? 'items/GemRed.png' : v >= 4 ? 'items/GemPurple.png' : 'items/GemGreen.png';
class Pickup extends Entity {
  constructor(kind, x, y, value) {
    super();
    this.kind = kind; this.x = x; this.y = y; this.hw = this.hh = 9;
    this.life = 60 * 12; this.tick = 0; this.value = value || 0;
    if (kind === 'CHEST') this.life = Infinity;
    else if (kind === 'XP') { this.img = Assets.scaled(XP_SPRITE(this.value), 1); this.life = 60 * 45; this.hw = this.hh = 7; }
    else if (kind === 'COIN') { this.frames = Assets.cached('coin', () => Assets.frames(Assets.img(PICKUP_SPRITE.COIN), 10, 10, 0, 4, 2)); this.img = null; }
    else this.img = Assets.scaled(PICKUP_SPRITE[kind], 2);
  }
  update(w) {
    this.tick++;
    const p = w.player;
    const dx = p.x - this.x, dy = p.y - this.y, d = Math.hypot(dx, dy);
    const xp = this.kind === 'XP', vac = (xp || this.kind === 'CHEST') && w.xpVacuum;
    const reach = vac ? 1e9 : w.stats.magnet;
    if (d < reach && d > 0.5 && p.alive) { const sp = vac ? 9 : xp ? 4.6 : 3.2; this.x += dx / d * sp; this.y += dy / d * sp; }
    if (p.alive && this.overlaps(p)) { this.collect(w, p); this.alive = false; return; }
    if (--this.life <= 0) this.alive = false;
  }
  collect(w, p) {
    switch (this.kind) {
      case 'XP': p.gainXp(w, this.value); Audio_.play('move'); break;
      case 'CHEST':
        w.run.coins += 12; p.heal(w, 15, true);
        w.text(this.x, this.y - 36, 'Rương +12 vàng', GOLD); Audio_.play('powerup'); break;
      case 'COIN': w.run.score += 10; w.run.coins++; Audio_.play('coin'); w.text(this.x, this.y - 10, '+10', 'rgb(255,220,80)'); break;
      case 'HEART': p.heal(w, 30); break;
      case 'ONIGIRI': p.heal(w, 60); break;
      case 'GEM': p.tripleTicks = 600; Audio_.play('powerup'); w.text(this.x, this.y - 10, 'Cuồng nộ +30% sát thương!', 'rgb(255,240,120)'); break;
    }
  }
  render(g, offY) {
    if (this.life < 180 && Math.floor(this.life / 6) % 2 === 0) return;
    if (this.kind === 'CHEST') {
      const x = Math.round(this.x), y = Math.round(this.y + offY + 2 * Math.sin(this.tick / 8));
      g.fillStyle = '#241524'; g.fillRect(x-14,y-11,28,22);
      g.fillStyle = '#ffcb54'; g.fillRect(x-12,y-9,24,18);
      g.fillStyle = '#a44025'; g.fillRect(x-9,y-7,18,14);
      g.fillStyle = '#382038'; g.fillRect(x-12,y-3,24,3);
      g.fillStyle = '#fff398'; g.fillRect(x-3,y-4,6,7);
      return;
    }
    const bob = Math.round(Math.sin(this.tick * 0.12) * 3);
    g.fillStyle = 'rgba(0,0,0,0.27)';
    g.beginPath(); g.ellipse(this.x, offY + this.y + 9, 8, 3, 0, 0, Math.PI * 2); g.fill();
    const im = this.kind === 'COIN' ? this.frames[Math.floor(this.tick / 8) % this.frames.length] : this.img;
    g.drawImage(im, Math.round(this.x - im.width / 2), Math.round(offY + this.y - im.height / 2 + bob - 4));
  }
  depth() { return this.y - 500; }
}

// ---------- Mob ----------
function danger(g, x, y, radius, dx = 0, dy = 0) {
  g.save(); g.translate(x, y); g.beginPath();
  if (dx || dy) { g.rotate(Math.atan2(dy, dx)); g.rect(0, -radius, 224, radius * 2); }
  else g.arc(0, 0, radius, 0, 2 * Math.PI);
  g.fillStyle = '#ff352942'; g.fill();
  g.strokeStyle = '#ff935a'; g.lineWidth = 3; g.stroke(); g.restore();
}

class Mob extends Entity {
  constructor() {
    super();
    this.root = this.freeze = 0;
    this.hp = 0; this.maxHp = 0; this.contactDamage = 0; this.scoreValue = 0;
    this.flying = false; this.spawnTimer = 0; this.flash = 0; this.kx = 0; this.ky = 0;
  }
  isBoss() { return false; }
  displayName() { return ''; }
  targetable() { return this.alive && this.spawnTimer <= 0; }

  damage(w, dmg, dirX, dirY, provoke = true, crit = false) {
    if (!this.targetable()) return;
    w.run.totalDamage += Math.min(this.hp, dmg);
    if (crit || this.isBoss()) w.vfx('hit_spark', this.x, this.y, crit ? 0.9 : 0.5, 0.85);
    this.hp -= dmg; this.flash = 8;
    const len = Math.max(0.001, Math.hypot(dirX, dirY));
    const kb = this.isBoss() ? 0.6 : 3.2;
    this.kx = dirX / len * kb; this.ky = dirY / len * kb;
    w.text(this.x, this.y - this.hh - 6, crit ? dmg + '!' : String(dmg), crit ? 'rgb(255,220,60)' : '#fff');
    Audio_.play(this.isBoss() ? 'boss_hit' : 'enemy_hit');
    if (this.hp <= 0) this.die(w);
  }
  die(w) {
    this.alive = false;
    w.effect('EXPLOSION', this.x, this.y);
    w.dropLoot(this.x, this.y, this.isBoss());
    w.dropXp(this.x, this.y, this.isBoss() ? 40 : Math.max(1, Math.round(this.scoreValue / 8)));
    w.run.score += this.scoreValue; w.run.kills++;
    w.text(this.x, this.y - 24, '+' + this.scoreValue, 'rgb(255,230,120)');
    Audio_.play('explode');
    w.shake = this.isBoss() ? 30 : 6;
    if (!w.burstActive && w.stats.burst && w.rnd.nextDouble() * 100 < w.stats.burst) {
      w.burstActive = true;
      w.vfx('nova', this.x, this.y, 1.45, 0.85);
      for (const m of w.mobs) {
        const dx = m.x - this.x, dy = m.y - this.y;
        if (m.targetable() && Math.hypot(dx, dy) <= 90) m.damage(w, 20, dx, dy, false);
      }
      w.burstActive = false;
    }
    if (w.stats.vamp > 0 && w.player.alive && w.rnd.nextDouble() < w.stats.vamp) w.player.heal(w, 2, true);
  }
  blockedAt(w, nx, ny) { return this.flying ? w.level.wallBlocked(nx, ny, this.hw, this.hh) : w.level.blocked(nx, ny, this.hw, this.hh); }
  moveBy(w, dx, dy) {
    if (this.root || this.freeze) return false;
    let moved = false;
    if (dx !== 0 && !this.blockedAt(w, this.x + dx, this.y)) { this.x += dx; moved = true; }
    if (dy !== 0 && !this.blockedAt(w, this.x, this.y + dy)) { this.y += dy; moved = true; }
    return moved;
  }
  applyKnockback(w) {
    if (Math.abs(this.kx) > 0.05 || Math.abs(this.ky) > 0.05) {
      this.moveBy(w, this.kx, this.ky); this.kx *= 0.82; this.ky *= 0.82;
    }
  }
}

// ---------- Enemy ----------
const REST = 0, ACT = 1, WINDUP = 2, DIZZY = 3;
const C_WIND = 0, C_ACT = 1, C_REC = 2;
class Enemy extends Mob {
  constructor(type, x, y) {
    super();
    this.type = type; this.x = x; this.y = y; this.hw = this.hh = 10;
    this.hp = this.maxHp = type.hp; this.contactDamage = type.contactDamage; this.scoreValue = type.score;
    this.flying = type.ai === AI.FLYER;
    this.frames = Assets.monster(type.sprite);
    this.spawnTimer = 36;
    this.shootTimer = 70 + Math.floor(Math.random() * 80);
    this.stateTimer = 30 + Math.floor(Math.random() * 40);
    this.tick = 0; this.animTick = 0; this.facing = DOWN; this.moving = false;
    this.faceHold = 0; this.walkDist = 0; this.los = true;
    this.state = 0; this.dirX = 0; this.dirY = 0; this.wanderTimer = 0; this.bounce = 0; this.leap = false; this.hunt = false;
    this.summons = 0;
    this.skill = type.skill; this.skillCd = 100 + Math.floor(Math.random() * 140);
    this.retaliateCd = 0; this.castPhase = -1; this.castTimer = 0; this.castTotal = 1; this.aimX = 0; this.aimY = 0;
    this.mini = false; this.speedMul = 1; this.scale = 1; this.hpScale = 1; this.cdMul = 1;
    this.shield = 0; this.haste = 0; this.burst = 0; this.burstT = 0;
  }
  /** Tốc độ thực: quái dưới 35% máu nổi điên, chạy nhanh hơn. */
  promote(kind) {
    this.elite = kind;
    this.hp = this.maxHp = Math.round(this.maxHp * 2.2);
    this.scoreValue *= 3;
  }

  eliteTick(w, p) {
    if (this.elite === 1 && this.hp < this.maxHp / 2) this.haste = 3;
    if (this.elite === 2 && Math.hypot(p.x - this.x, p.y - this.y) < 80) p.slow = 20;
    if (this.elite === 3 && this.tick % 300 === 0) {
      for (const m of w.mobs) if (m instanceof Enemy && m.targetable() && Math.hypot(m.x - this.x, m.y - this.y) < 130)
        m.shield = Math.max(m.shield, 90);
      w.vfx('ring', this.x, this.y, 2, 0.7);
    }
    if (this.elite === 4 && this.tick % 300 === 299 && this.castPhase < 0) {
      const a = w.rnd.nextDouble() * Math.PI * 2;
      const x = p.x + 130 * Math.cos(a), y = p.y + 130 * Math.sin(a);
      if (!this.blockedAt(w, x, y) && w.flowDist(x, y) >= 0) {
        w.effect('SMOKE', this.x, this.y);
        this.x = x; this.y = y;
        w.effect('SMOKE', x, y);
      }
    }
    if (this.elite === 5 && this.tick % 120 === 119) this.hp = Math.min(this.maxHp, this.hp + Math.ceil(this.maxHp * 0.04));
  }

  get enraged() { return !this.mini && this.hp < this.maxHp * 0.35; }
  get spd() { return this.type.speed * this.speedMul * (this.enraged ? 1.3 : 1) * (this.haste > 0 ? 1.45 : 1); }
  /** Độ khó theo ải: nhẹ ở đầu, nặng dần về sau. Máu x0,7 (ải 1) tới x2,8 (ải 7), sát thương chạm +12% mỗi ải;
   *  ải 1-2 quái tung chiêu chậm và chưa có chiêu nổ / dịch chuyển; từ ải 5 quái tung chiêu dồn dập hơn. */
  applyStage(stage) {
    this.hpScale = 0.7 + 0.35 * stage; this.maxHp = this.hp = Math.max(8, Math.round(this.type.hp * this.hpScale));
    this.contactDamage = Math.round(this.type.contactDamage * (stage < 2 ? 0.85 + 0.15 * stage : 1 + 0.12 * stage));
    this.cdMul = stage < 2 ? 1.3 : stage >= 4 ? 0.8 : 1;
    if (stage < 2) {
      if (this.skill === 'DETONATE' || this.skill === 'BLINK') this.skill = 'NONE';
      this.skillCd = 300 + Math.floor(Math.random() * 160);
    }
  }
  /** Quái con tách ra từ slime: nhỏ, nhanh, yếu. */
  makeMini() {
    this.mini = true; this.maxHp = this.hp = Math.max(8, Math.round(this.type.hp * 0.35)); this.speedMul = 1.4;
    this.contactDamage = Math.round(this.type.contactDamage * 0.6); this.scoreValue = Math.max(2, Math.round(this.type.score / 3));
    this.scale = 0.7; this.hw = this.hh = 7; this.skill = 'NONE'; this.spawnTimer = 10; this.hunt = true;
  }

  hasWoundedAlly(w) {
    for (const m of w.mobs) if (m !== this && m.alive && !m.isBoss() && m.hp < m.maxHp * 0.75 && Math.hypot(m.x - this.x, m.y - this.y) < 170) return true;
    return false;
  }
  canUse(d, w) {
    const aimed = this.skill === 'FAN' || this.skill === 'FIRE_FAN' || this.skill === 'LUNGE' || this.skill === 'BARRAGE';
    if (aimed && !this.los) return false;   // chỉ tung chiêu nhắm khi nhìn thấy người chơi
    switch (this.skill) {
      case 'SLAM': return d < 95;
      case 'SPORES': return d < 280;
      case 'FAN': return d < 380;
      case 'FIRE_FAN': return d < 400;
      case 'LUNGE': return d > 70 && d < 260;
      case 'SUMMON': return d < 430;
      case 'DETONATE': return d < 80;
      case 'BLINK': return d > 130 && d < 480;
      case 'HEAL': return d < 600 && this.hasWoundedAlly(w);
      case 'SHIELD': return d < 340 && this.shield <= 0;
      case 'RALLY': return d < 520 && w.mobs.some(m => m !== this && m.alive && !m.isBoss() && m.haste <= 0 && Math.hypot(m.x - this.x, m.y - this.y) < 240);
      case 'BARRAGE': return d < 440;
    }
    return false;
  }
  beginCast(windup) {
    this.castPhase = C_WIND; this.castTimer = this.castTotal = windup;
    this.skillCd = Math.round((260 + Math.floor(Math.random() * 140)) * (this.enraged ? 0.6 : 1) * this.cdMul);   // nổi điên: tung chiêu dồn dập
    Audio_.play('alert');
  }
  slamRadius() { return (this.type === EnemyType.CYCLOPE || this.type === EnemyType.BEAST) ? 84 : 62; }

  /** Đổi hướng nhìn, giữ tối thiểu 8 tick giữa hai lần đổi. */
  setFacing(f) {
    if (f === this.facing) return;
    if (this.faceHold > 0) return;
    this.facing = f; this.faceHold = 8;
  }

  runCast(w, p, ux, uy) {
    this.setFacing(faceOfH(ux, uy, this.facing));
    this.castTimer--;
    if (this.castPhase === C_WIND) {
      if (this.castTimer > 6) { this.aimX = ux; this.aimY = uy; }  // khóa hướng ở 6 tick cuối để người chơi kịp né
      if (this.castTimer <= 0) this.perform(w, p);
    } else if (this.castPhase === C_ACT) {                          // lao tới (LUNGE)
      this.walkDist += this.spd * 4.8;
      if (!this.moveBy(w, this.aimX * this.spd * 4.8, this.aimY * this.spd * 4.8) || this.castTimer <= 0) {
        this.castPhase = C_REC; this.castTimer = 26;
      }
    } else if (this.castTimer <= 0) this.castPhase = -1;
  }

  perform(w, p) {
    this.castPhase = C_REC; this.castTimer = 24;
    switch (this.skill) {
      case 'SLAM': {
        w.shake = Math.max(w.shake, 7); Audio_.play('bounce');
        const r = this.slamRadius();
        for (let i = 0; i < 6; i++) { const a = i * Math.PI / 3; w.effect('SMOKE', this.x + Math.cos(a) * r * 0.7, this.y + Math.sin(a) * r * 0.7); }
        if (Math.hypot(p.x - this.x, p.y - this.y) < r + p.hw) p.hurt(w, Math.round(this.contactDamage * 1.3), this.x, this.y, "Kỹ năng quái");
        if (this.enraged) for (let i = 0; i < 6; i++) { const a = i * Math.PI / 3 + 0.5; w.projectiles.push(Projectile.enemyShot(ShotKind.WATER, this.x, this.y, Math.cos(a), Math.sin(a))); }
        break;
      }
      case 'SPORES':
        Audio_.play('magic');
        for (let i = 0; i < 12; i++) { const a = i * Math.PI / 6 + 0.3; w.projectiles.push(Projectile.enemyShot(ShotKind.WATER, this.x, this.y, Math.cos(a), Math.sin(a))); }
        break;
      case 'FAN': case 'FIRE_FAN': {
        Audio_.play('fireball');
        const k = this.type.shot || ShotKind.WATER, fire = this.skill === 'FIRE_FAN';
        const n = fire ? (this.enraged ? 7 : 5) : 3, spread = fire ? 0.5 : 0.32, base = Math.atan2(this.aimY, this.aimX);
        for (let i = 0; i < n; i++) { const a = base + (i - (n - 1) / 2) * spread; w.projectiles.push(Projectile.enemyShot(k, this.x, this.y, Math.cos(a), Math.sin(a))); }
        break;
      }
      case 'LUNGE':
        Audio_.play('dash'); this.castPhase = C_ACT; this.castTimer = 22;
        break;
      case 'DETONATE': {
        // kamikaze: tự nổ gây sát thương diện rộng
        w.shake = Math.max(w.shake, 9); Audio_.play('explode');
        w.effect('EXPLOSION', this.x, this.y); w.vfx('fireball_hit', this.x, this.y, 1.9, 0.9);
        if (Math.hypot(p.x - this.x, p.y - this.y) < 74 + p.hw) p.hurt(w, Math.round(this.contactDamage * 1.7), this.x, this.y, "Kỹ năng quái");
        this.die(w);
        break;
      }
      case 'BLINK': {
        // dịch chuyển tới sát người chơi
        for (let i = 0; i < 10; i++) {
          const a = w.rnd.nextDouble() * Math.PI * 2, r = 70 + w.rnd.nextDouble() * 50, nx = p.x + Math.cos(a) * r, ny = p.y + Math.sin(a) * r;
          if (this.blockedAt(w, nx, ny)) continue;
          w.effect('SMOKE', this.x, this.y); this.x = nx; this.y = ny; w.effect('SMOKE', nx, ny);
          Audio_.play('dash'); break;
        }
        this.castPhase = C_REC; this.castTimer = 10;
        break;
      }
      case 'HEAL': {
        Audio_.play('heal');
        w.vfx('ring', this.x, this.y + 6, 2.6, 0.7);
        for (const m of w.mobs) {
          if (m === this || !m.alive || m.isBoss() || Math.hypot(m.x - this.x, m.y - this.y) > 170) continue;
          const h = Math.min(m.maxHp - m.hp, Math.round(m.maxHp * 0.35));
          if (h > 0) { m.hp += h; w.text(m.x, m.y - 24, '+' + h, 'rgb(120,255,140)'); }
        }
        break;
      }
      case 'SHIELD':
        Audio_.play('powerup'); this.shield = 170;
        w.vfx('sanctuary', this.x, this.y + 6, 0.7, 0.8);
        break;
      case 'RALLY':
        Audio_.play('boss_roar'); w.shake = Math.max(w.shake, 5);
        w.vfx('ring', this.x, this.y + 6, 4.4, 0.6);
        for (const m of w.mobs) if (m.alive && !m.isBoss() && Math.hypot(m.x - this.x, m.y - this.y) < 240) { m.haste = 420; w.text(m.x, m.y - 24, '⚡', 'rgb(255,220,90)'); }
        break;
      case 'BARRAGE':
        // ba loạt đạn lửa liên tiếp (loạt đầu bắn ngay, hai loạt sau theo hướng mới)
        this.fireVolley(w); this.burst = this.enraged ? 3 : 2; this.burstT = 12;
        break;
      case 'SUMMON':
        Audio_.play('boss_roar');
        if (this.summons >= 2 || w.liveMobs() >= 90) break;
        this.summons++;
        for (let s = -2; s <= 2; s++) {
          if (!s) continue;
          const e = new Enemy(EnemyType.BAT, this.x + s * 22, this.y + 6);
          if (e.blockedAt(w, e.x, e.y)) continue;
          w.effect('SMOKE', e.x, e.y); w.mobs.push(e);
        }
        break;
    }
  }

  fireVolley(w) {
    Audio_.play('fireball');
    const p = w.player, base = Math.atan2(p.y - this.y, p.x - this.x);
    for (let i = -1; i <= 1; i++) { const a = base + i * 0.2; w.projectiles.push(Projectile.enemyShot(this.type.shot || ShotKind.FIRE, this.x, this.y, Math.cos(a), Math.sin(a))); }
  }

  /** Bị trúng đòn thì có thể phản công ngay bằng chiêu thức của mình. */
  damage(w, dmg, dirX, dirY, provoke = true, crit = false) {
    const could = this.targetable();
    if (this.shield > 0) { dmg = Math.max(1, Math.round(dmg * 0.35)); w.vfx('hit_spark', this.x, this.y, 0.7, 0.7); }
    super.damage(w, dmg, dirX, dirY, provoke, crit);
    if (!provoke || !could || !this.alive || this.castPhase >= 0 || this.skill === 'NONE' || this.skill === 'HEAL' || this.skill === 'SHIELD' || this.skill === 'RALLY' || this.retaliateCd > 0 || !w.player.alive) return;
    const d = Math.hypot(w.player.x - this.x, w.player.y - this.y);
    if ((this.skill === 'LUNGE' && d > 300) || (!['SLAM', 'SPORES', 'SUMMON', 'DETONATE', 'BLINK'].includes(this.skill) && !this.los)) return;
    if (d < 80 || w.rnd.nextDouble() < 0.3) {
      this.retaliateCd = 150; this.beginCast(16);
      w.text(this.x, this.y - this.hh - 20, '!', 'rgb(255,120,90)');
    }
  }

  die(w) {
    super.die(w);
    if (this.elite) {
      w.run.elites++; Medals.earn(1);
      w.pickups.push(new Pickup('CHEST', this.x, this.y));
    }
    // slime vỡ ra thành 2 con nhỏ, nhanh
    if (!this.mini && (this.type === EnemyType.SLIME || this.type === EnemyType.SLIME_B) && w.liveMobs() < 170) {
      for (let i = -1; i <= 1; i += 2) {
        const e = new Enemy(this.type, this.x + i * 10, this.y + 4);
        e.makeMini(); e.hpScale = this.hpScale; e.maxHp = e.hp = Math.round(e.maxHp * this.hpScale);
        w.effect('SMOKE', e.x, e.y); w.mobs.push(e);
      }
    }
  }

  update(w) {
    if (this.spawnTimer > 0) { this.spawnTimer--; return; }
    if (this.elite) this.eliteTick(w, w.player);
    const type = this.type, spd = this.spd;
    this.tick++;
    if (this.flash > 0) this.flash--;
    this.applyKnockback(w);

    const p = w.player;
    const dx = p.x - this.x, dy = p.y - this.y;
    const dist = Math.max(0.001, Math.hypot(dx, dy));
    const ux = dx / dist, uy = dy / dist;
    let vx = 0, vy = 0;
    this.moving = false; this.bounce = 0;
    if (this.faceHold > 0) this.faceHold--;

    // ---- tìm đường theo bản đồ ----
    const ground = !this.flying;
    if (!ground) this.los = true;
    else if (this.tick % 6 === 1) this.los = w.lineClear(this.x, this.y, p.x, p.y, 3);
    const nav = ground ? w.pathDir(this) : null;
    const mx = nav ? nav.x : ux, my = nav ? nav.y : uy;
    const fd = ground ? w.flowDist(this.x, this.y) : 0;

    if (this.skillCd > 0) this.skillCd--;
    if (this.retaliateCd > 0) this.retaliateCd--;
    if (this.shield > 0) this.shield--;
    if (this.haste > 0) this.haste--;
    if (this.burst > 0 && --this.burstT <= 0) { this.fireVolley(w); this.burst--; this.burstT = 12; }
    if (this.castPhase >= 0) {
      this.runCast(w, p, ux, uy);
      if (p.alive && this.overlaps(p)) p.hurt(w, this.contactDamage, this.x, this.y);
      return;
    }
    if (this.skill !== 'NONE' && this.skillCd <= 0 && p.alive && this.canUse(dist, w)) this.beginCast(this.skill === 'DETONATE' ? 40 : 34);

    switch (type.ai) {
      case AI.CHASER:
        if (p.alive && (this.hunt || dist < 260 || (fd >= 0 && fd <= 30))) { const k = this.hunt ? 0.85 : 0.6; vx = mx * spd * k; vy = my * spd * k; }   // tiến chậm, không lao vào
        else { this.wander(w); vx = this.dirX * spd * 0.5; vy = this.dirY * spd * 0.5; }
        break;
      case AI.FLYER: {
        const side = Math.sin(this.tick / 18 + type.hp) * 0.9;
        const f = dist > 170 ? 0.55 : 0.8;   // lượn chậm rồi mới bổ nhào
        vx = (ux + -uy * side) * spd * f; vy = (uy + ux * side) * spd * f;
        break;
      }
      case AI.HOPPER:
        // nhảy từng bước nhỏ tới gần, đủ gần thì ngồi xuống lấy đà rồi nhảy bổ một phát
        this.stateTimer--;
        if (this.state === REST) {
          if (this.stateTimer <= 0 && p.alive && this.los && dist < 240 && dist > 50) {
            this.state = WINDUP; this.stateTimer = 30; Audio_.play('alert');
          } else if (this.stateTimer <= 0) {
            this.state = ACT; this.leap = false; this.stateTimer = 26;
            const j = (w.rnd.nextDouble() - 0.5) * 0.9;
            this.dirX = mx * Math.cos(j) - my * Math.sin(j);
            this.dirY = mx * Math.sin(j) + my * Math.cos(j);
          }
        } else if (this.state === WINDUP) {
          if (this.stateTimer > 8) { this.dirX = ux; this.dirY = uy; }   // khóa hướng ở 8 tick cuối để kịp né
          this.bounce = -2;
          if (this.stateTimer <= 0) { this.state = ACT; this.leap = true; this.stateTimer = 30; }
        } else {
          const sp = this.leap ? 4.2 : 1.8;
          vx = this.dirX * spd * sp; vy = this.dirY * spd * sp;
          this.bounce = Math.sin((1 - this.stateTimer / (this.leap ? 30 : 26)) * Math.PI) * (this.leap ? 20 : 7);
          if (this.stateTimer <= 0) { this.state = REST; this.stateTimer = this.leap ? 75 : 45 + w.rnd.nextInt(30); }
        }
        break;
      case AI.SHOOTER: {
        const want = 270;
        if (!this.los) { vx = mx * spd; vy = my * spd; }   // đi vòng tới chỗ nhìn thấy người chơi
        else if (dist < want - 60) { vx = -ux * spd; vy = -uy * spd; }
        else if (dist > want + 70) { vx = ux * spd; vy = uy * spd; }
        else {
          const s = (type.hp % 2 === 0) ? 1 : -1;
          vx = -uy * s * spd * 0.7; vy = ux * s * spd * 0.7;
        }
        if (--this.shootTimer <= 0 && dist < 520 && p.alive && this.los) {
          this.shootTimer = 105 + w.rnd.nextInt(60);
          w.projectiles.push(Projectile.enemyShot(type.shot, this.x, this.y, ux, uy));
          Audio_.play('fireball');
        }
        break;
      }
      case AI.CHARGER:
        this.stateTimer--;
        if (this.state === REST) {
          if (p.alive && (this.hunt || dist < 330 || (fd >= 0 && fd <= 30))) { vx = mx * spd * 0.8; vy = my * spd * 0.8; }
          if (dist < 250 && this.stateTimer <= 0 && p.alive && this.los) { this.state = WINDUP; this.stateTimer = 38; Audio_.play('alert'); }
        } else if (this.state === WINDUP) {
          this.dirX = ux; this.dirY = uy;
          if (this.stateTimer <= 0) { this.state = ACT; this.stateTimer = 34; }
        } else if (this.state === ACT) {
          vx = this.dirX * spd * 4.6; vy = this.dirY * spd * 4.6;
          if (this.stateTimer <= 0) { this.state = DIZZY; this.stateTimer = 55; }
        } else if (this.stateTimer <= 0) { this.state = REST; this.stateTimer = 40; }
        break;
    }

    const x0 = this.x, y0 = this.y;
    if (vx !== 0 || vy !== 0) {
      const moved = this.moveBy(w, vx, vy);
      this.moving = moved;
      if (!moved) {
        this.wanderTimer = 0;
        if (this.state === ACT && (type.ai === AI.CHARGER || this.leap)) this.stateTimer = Math.min(this.stateTimer, 1);
      }
    }
    // hướng nhìn & bước chân theo quãng đường thực sự đi được
    const mdx = this.x - x0, mdy = this.y - y0, md = Math.hypot(mdx, mdy);
    if (md > 0.15) { this.walkDist += md; this.setFacing(faceOfH(mdx, mdy, this.facing)); }
    else this.setFacing(faceOfH(ux, uy, this.facing));
    if (p.alive && this.overlaps(p)) p.hurt(w, this.contactDamage, this.x, this.y);
  }

  wander(w) {
    if (--this.wanderTimer <= 0) {
      this.wanderTimer = 60 + w.rnd.nextInt(80);
      const a = w.rnd.nextDouble() * Math.PI * 2;
      this.dirX = Math.cos(a); this.dirY = Math.sin(a);
    }
  }

  render(g, offY) {
    if (this.spawnTimer > 0) return;
    const type = this.type;
    if (this.elite || this.hp < this.maxHp) {
      const x = this.x, y = offY + this.y;
      const color = ['#ff8179','#ff5252','#66cfff','#ffca4d','#d18aff','#54f499'][this.elite || 0];
      g.save();
      if (this.elite) {
        g.strokeStyle = color; g.lineWidth = 2;
        g.beginPath(); g.arc(x, y, 22, 0, Math.PI * 2); g.stroke();
        if (this.elite === 2) { g.fillStyle = '#49bfff33'; g.beginPath(); g.arc(x, y, 80, 0, Math.PI * 2); g.fill(); }
        Ui.centered(g, ['', 'Cuồng Nộ', 'Băng Giá', 'Hộ Vệ', 'Hư Không', 'Sinh Trưởng'][this.elite], x, y - 36, Ui.font(true, 13), color);
      }
      const width = this.elite ? 64 : 30;
      g.fillStyle = '#171225'; g.fillRect(x - width / 2 - 1, y - 31, width + 2, 6);
      g.fillStyle = color; g.fillRect(x - width / 2, y - 30, width * this.hp / this.maxHp, 4);
      g.restore();
    }
    const drawX = (this.x | 0) - 16;
    let drawY = offY + (this.y | 0) - 20 - (this.bounce | 0);
    if (!this.flying) {
      g.fillStyle = 'rgba(0,0,0,0.31)';
      g.beginPath(); g.ellipse(this.x, offY + this.y + 7, 11, 4, 0, 0, Math.PI * 2); g.fill();
    }
    if (this.castPhase === C_WIND) {   // báo hiệu chiêu: vòng đỏ lớn dần hoặc vệt hướng bắn
      const f = 1 - this.castTimer / this.castTotal, sk = this.skill;
      g.fillStyle = 'rgba(255,70,50,' + ((50 + 90 * f) / 255).toFixed(2) + ')';
      g.strokeStyle = 'rgba(255,90,60,0.8)';
      if (sk === 'SLAM' || sk === 'SPORES' || sk === 'SUMMON' || sk === 'DETONATE' || sk === 'BLINK' || sk === 'HEAL' || sk === 'SHIELD' || sk === 'RALLY') {
        const r = sk === 'SLAM' ? this.slamRadius() : sk === 'DETONATE' ? 74 : sk === 'HEAL' ? 170 : sk === 'RALLY' ? 240 : sk === 'BLINK' ? 30 : sk === 'SHIELD' ? 36 : 52;
        if (sk === 'SHIELD') { g.fillStyle = 'rgba(90,170,255,' + ((40 + 80 * f) / 255).toFixed(2) + ')'; g.strokeStyle = 'rgba(140,200,255,0.8)'; }
        else if (sk === 'RALLY') { g.fillStyle = 'rgba(255,200,60,' + ((25 + 60 * f) / 255).toFixed(2) + ')'; g.strokeStyle = 'rgba(255,220,100,0.8)'; }
        else if (sk === 'HEAL') { g.fillStyle = 'rgba(80,255,120,' + ((30 + 70 * f) / 255).toFixed(2) + ')'; g.strokeStyle = 'rgba(120,255,160,0.8)'; }
        else if (sk === 'BLINK') { g.fillStyle = 'rgba(190,90,255,' + ((50 + 90 * f) / 255).toFixed(2) + ')'; g.strokeStyle = 'rgba(210,130,255,0.8)'; }
        g.beginPath(); g.arc(this.x, offY + this.y + 6, Math.max(1, r * f), 0, Math.PI * 2); g.fill();
        g.lineWidth = 2; g.beginPath(); g.arc(this.x, offY + this.y + 6, r, 0, Math.PI * 2); g.stroke();
      } else {
        const len = sk === 'LUNGE' ? 110 : 150;
        g.strokeStyle = g.fillStyle; g.lineWidth = sk === 'LUNGE' ? 14 : 6;
        g.beginPath(); g.moveTo(this.x, offY + this.y); g.lineTo(this.x + this.aimX * len * f, offY + this.y + this.aimY * len * f); g.stroke();
      }
    }
    // bay: vỗ cánh theo thời gian; đi bộ: đổi khung theo từng bước chân (mỗi ~7px)
    const frame = this.flying ? Math.floor(this.tick / 7) % 4 : Math.floor(this.walkDist / 7) % 4;
    let img = this.frames[this.facing][frame];
    const blink = Math.floor(this.tick / 3) % 2 === 0;
    const telegraph = (this.castPhase === C_WIND && blink) || (type.ai === AI.CHARGER && this.state === WINDUP && blink) || (type.ai === AI.HOPPER && this.state === WINDUP && blink) || (type.ai === AI.SHOOTER && this.shootTimer < 14 && blink);
    if ((this.flash > 0 && Math.floor(this.flash / 2) % 2 === 0) || telegraph) img = Assets.whiten(img);
    else if (this.shield > 0) img = Assets.tint(img, 0.7, 0.95, 1.6);
    else if (this.haste > 0) img = Assets.tint(img, 1.4, 1.25, 0.7);
    else if (this.enraged) img = Assets.tint(img, 1.45, 0.7, 0.7);
    if (this.flying) drawY -= 10 + Math.trunc(Math.sin(this.tick / 8) * 3);
    if (this.scale !== 1) {
      const iw = img.width * this.scale, ih = img.height * this.scale;
      g.drawImage(img, Math.round(this.x - iw / 2), Math.round(drawY + img.height - ih), iw, ih);
    } else g.drawImage(img, drawX, drawY);
    if (this.hp < this.maxHp) {
      const bw = 28, bx = (this.x | 0) - bw / 2, by = drawY - 4;
      g.fillStyle = 'rgba(0,0,0,0.63)'; g.fillRect(bx - 1, by - 1, bw + 2, 5);
      g.fillStyle = 'rgb(220,60,60)'; g.fillRect(bx, by, Math.max(1, Math.floor(bw * this.hp / this.maxHp)), 3);
    }
  }
}

// ---------- GiantSlime ----------
class GiantSlime extends Mob {
  constructor(x, y) {
    super();
    this.x = x; this.y = y; this.hw = 42; this.hh = 26;
    this.hp = this.maxHp = 1500; this.contactDamage = 14; this.scoreValue = 300; this.acts = 0;
    this.JUMP = 52; this.AIR_FROM = 12; this.AIR_TO = 40; this.LAND_AT = 44;
    this.state = 0; this.timer = 70; this.t = 0; this.tx = 0; this.ty = 0; this.stepX = 0; this.stepY = 0;
    this.landed = false; this.s66 = false; this.s33 = false; this.lift = 0;
    this.idleF = Assets.cached('gsIdle', () => Assets.frames(Assets.img('actors/boss/GiantSlime/Idle.png'), 62, 52, 0, 5, S));
    this.jumpF = Assets.cached('gsJump', () => Assets.frames(Assets.img('actors/boss/GiantSlime/Jump.png'), 62, 52, 0, 13, S));
  }
  isBoss() { return true; }
  displayName() { return 'Slime Khổng Lồ'; }
  enraged() { return this.hp < this.maxHp / 2; }

  update(w) {
    this.t++;
    if (this.flash > 0) this.flash--;
    if (this.state !== 1) this.applyKnockback(w);
    const p = w.player;
    if (!this.s66 && this.hp <= this.maxHp * 0.66) { this.s66 = true; this.spawnMinions(w); }
    if (!this.s33 && this.hp <= this.maxHp * 0.33) { this.s33 = true; this.spawnMinions(w); }

    if (this.state === 2) {   // phun đạn: nhắm vào người chơi sau một nhịp báo hiệu
      this.lift = 0;
      if (this.t === 36 || (this.enraged() && this.t === 52)) {
        Audio_.play('fireball');
        const base = Math.atan2(p.y - this.y, p.x - this.x), n = this.enraged() ? 9 : 7;
        for (let i = 0; i < n; i++) { const a = base + (i - (n - 1) / 2) * 0.26; w.projectiles.push(Projectile.enemyShot(ShotKind.WATER, this.x, this.y, Math.cos(a), Math.sin(a))); }
      }
      if (this.t >= (this.enraged() ? 64 : 48)) { this.state = 0; this.timer = this.enraged() ? 25 : 45; }
    } else if (this.state === 0) {
      this.lift = 0;
      if (--this.timer <= 0 && ++this.acts % 3 === 0) { this.state = 2; this.t = 0; Audio_.play('alert'); }
      else if (this.timer <= 0) {
        this.state = 1; this.t = 0; this.landed = false;
        const dx = p.x - this.x, dy = p.y - this.y, d = Math.max(1, Math.hypot(dx, dy));
        const reach = Math.min(d, this.enraged() ? 300 : 240);
        this.tx = dx / d * reach; this.ty = dy / d * reach;
        if (this.blockedAt(w, this.x + this.tx, this.y + this.ty) || !w.lineClear(this.x, this.y, p.x, p.y, 0)) {
          let best = Infinity;
          this.tx = this.ty = 0;
          for (let i = -10; i <= 10; i++) for (let k = -10; k <= 10; k++) {
            const nx = p.x + 16 * i, ny = p.y + 16 * k;
            const distance = Math.hypot(nx - this.x, ny - this.y);
            if (distance > Math.max(480, d) || this.blockedAt(w, nx, ny) || w.flowDist(nx, ny) < 0) continue;
            const cost = Math.hypot(nx - p.x, ny - p.y) + (w.lineClear(nx, ny, p.x, p.y, 0) ? 0 : 200);
            if (cost < best) { best = cost; this.tx = nx - this.x; this.ty = ny - this.y; }
          }
        }
        this.stepX = this.tx / (this.AIR_TO - this.AIR_FROM); this.stepY = this.ty / (this.AIR_TO - this.AIR_FROM);
        Audio_.play('bounce');
      }
    } else {
      if (this.t >= this.AIR_FROM && this.t < this.AIR_TO) {
        this.x += this.stepX; this.y += this.stepY;
        this.lift = Math.sin((this.t - this.AIR_FROM) / (this.AIR_TO - this.AIR_FROM) * Math.PI) * 34;
      } else this.lift = 0;
      if (this.t >= this.LAND_AT && !this.landed) { this.landed = true; this.land(w, p); }
      if (this.t >= this.JUMP) { this.state = 0; this.timer = this.enraged() ? 25 : 50; }
    }
    if (p.alive && this.lift < 4 && this.overlaps(p)) p.hurt(w, this.contactDamage, this.x, this.y, "Slime Khổng Lồ");
  }

  land(w, p) {
    w.shake = 16; Audio_.play('explode');
    w.effect('SMOKE', this.x - 40, this.y + 10); w.effect('SMOKE', this.x + 40, this.y + 10);
    if (Math.hypot(p.x - this.x, p.y - this.y) < 105) p.hurt(w, 18, this.x, this.y, "Slime Khổng Lồ");
    if (this.enraged()) {
      for (let i = 0; i < 12; i++) {
        const a = i * Math.PI / 6 + 0.2;
        w.projectiles.push(Projectile.enemyShot(ShotKind.WATER, this.x, this.y, Math.cos(a), Math.sin(a)));
      }
    }
  }

  spawnMinions(w) {
    Audio_.play('boss_roar');
    w.text(this.x, this.y - 70, 'Slime con!', 'rgb(150,220,255)');
    const n = this.s33 ? 4 : 2;   // lần hai: gọi nhiều slime con hơn
    for (let s = 0; s < n; s++) {
      const a = s * Math.PI * 2 / n + 0.4, e = new Enemy(EnemyType.SLIME_B, this.x + Math.cos(a) * 80, this.y + Math.sin(a) * 50);
      e.hunt = true; e.hpScale = 2.4; e.maxHp = e.hp = Math.round(e.hp * e.hpScale);
      w.effect('SMOKE', e.x, e.y);
      w.mobs.push(e);
    }
  }

  render(g, offY) {
    if (this.state === 1 && !this.landed) {
      const left = Math.max(0, this.AIR_TO - Math.max(this.AIR_FROM, this.t + 1));
      danger(g, this.x + left * this.stepX, offY + this.y + left * this.stepY, 105);
    }
    let img = this.state === 0 || this.state === 2 ? this.idleF[Math.floor(this.t / 10) % this.idleF.length]
      : this.jumpF[Math.min(this.jumpF.length - 1, Math.floor(this.t / 4))];
    if ((this.flash > 0 && Math.floor(this.flash / 2) % 2 === 0) || (this.state === 2 && this.t < 36 && Math.floor(this.t / 3) % 2 === 0)) img = Assets.whiten(img);
    g.fillStyle = 'rgba(0,0,0,0.35)';
    const sw = 96 - this.lift * 0.8;
    g.beginPath(); g.ellipse(this.x, offY + this.y + 17, sw / 2, 9, 0, 0, Math.PI * 2); g.fill();
    g.drawImage(img, Math.round(this.x - img.width / 2), Math.round(offY + (this.y + this.hh - img.height + 8 - this.lift)));
  }
}

// ---------- RedSamurai ----------
class RedSamurai extends Mob {
  constructor(x, y) {
    super();
    this.x = x; this.y = y; this.hw = 34; this.hh = 28;
    this.hp = this.maxHp = 2600; this.contactDamage = 16; this.scoreValue = 600;
    this.combo = false; this.s66 = false; this.s33 = false;
    this.st = 'CHASE'; this.timer = 90; this.t = 0; this.facing = 1; this.dirX = 0; this.dirY = 0; this.hitDone = false; this.attacks = 0;
    const d = 'actors/boss/GiantRedSamurai/';
    this.walk = Assets.cached('rsWalk', () => Assets.frames(Assets.img(d + 'Walk.png'), 96, 48, 0, 6, S));
    this.atkR = Assets.cached('rsAR', () => Assets.frames(Assets.img(d + 'AttackRight.png'), 96, 96, 0, 4, S));
    this.atkL = Assets.cached('rsAL', () => Assets.frames(Assets.img(d + 'AttackLeft.png'), 96, 96, 0, 4, S));
    this.chgR = Assets.cached('rsCR', () => Assets.frames(Assets.img(d + 'ChargeRight.png'), 96, 96, 0, 3, S));
    this.chgL = Assets.cached('rsCL', () => Assets.frames(Assets.img(d + 'ChargeLeft.png'), 96, 96, 0, 3, S));
  }
  isBoss() { return true; }
  displayName() { return 'Tướng Quân Quỷ Đỏ'; }
  enraged() { return this.hp < this.maxHp / 2; }
  enter(s, ticks) { this.st = s; this.timer = ticks; this.t = 0; this.hitDone = false; }

  update(w) {
    this.t++;
    if (this.flash > 0) this.flash--;
    this.applyKnockback(w);
    const p = w.player;
    const dx = p.x - this.x, dy = p.y - this.y, dist = Math.max(0.001, Math.hypot(dx, dy));
    const ux = dx / dist, uy = dy / dist;
    const spd = this.enraged() ? 1.5 : 1.15;
    if (!this.s66 && this.hp <= this.maxHp * 0.66) { this.s66 = true; this.summon(w); }
    if (!this.s33 && this.hp <= this.maxHp * 0.33) { this.s33 = true; this.summon(w); }

    switch (this.st) {
      case 'CHASE':
        if (Math.abs(dx) > 8) this.facing = dx < 0 ? -1 : 1;
        { const nav = w.pathDir(this); this.moveBy(w, (nav ? nav.x : ux) * spd, (nav ? nav.y : uy) * spd); }
        if (--this.timer <= 0) this.pickAttack(dist, w);
        break;
      case 'SLASH_WIND':
        if (--this.timer <= 0) this.enter('SLASH', 20);
        break;
      case 'SLASH':
        if (!this.hitDone && this.t >= 6) {
          this.hitDone = true;
          Audio_.play('slash');
          w.effect('CUT', this.x + this.facing * 60, this.y);
          if (Math.hypot(p.x - (this.x + this.facing * 40), p.y - this.y) < 120) p.hurt(w, 22, this.x, this.y, "Tướng Quân Quỷ Đỏ");
        }
        if (--this.timer <= 0) {
          if (this.enraged() && !this.combo) { this.combo = true; this.enter('SLASH_WIND', 12); }   // chém liên hoàn
          else { this.combo = false; this.enter('CHASE', this.enraged() ? 50 : 80); }
        }
        break;
      case 'STOMP_WIND':
        if (--this.timer <= 0) this.enter('STOMP', 24);
        break;
      case 'STOMP':
        if (!this.hitDone && this.t >= 4) {
          this.hitDone = true; w.shake = 22; Audio_.play('explode');
          w.vfx('ring', this.x, this.y + 6, 4.2, 0.9); w.effect('SMOKE', this.x - 50, this.y + 10); w.effect('SMOKE', this.x + 50, this.y + 10);
          if (Math.hypot(p.x - this.x, p.y - this.y) < 135) p.hurt(w, 24, this.x, this.y, "Tướng Quân Quỷ Đỏ");
          const off = w.rnd.nextDouble();
          for (let i = 0; i < 10; i++) { const a = off + i * Math.PI / 5; w.projectiles.push(Projectile.bossShot(this.x, this.y, Math.cos(a), Math.sin(a), 14)); }
        }
        if (--this.timer <= 0) this.enter('CHASE', 60);
        break;
      case 'CHARGE_WIND':
        this.dirX = ux; this.dirY = uy;
        if (Math.abs(dx) > 8) this.facing = dx < 0 ? -1 : 1;
        if (--this.timer <= 0) { this.enter('CHARGE', 40); Audio_.play('dash'); }
        break;
      case 'CHARGE':
        if (!this.moveBy(w, this.dirX * 5.6, this.dirY * 5.6)) {
          w.shake = 14; Audio_.play('explode'); this.enter('DIZZY', 55); break;
        }
        if (!this.hitDone && this.overlaps(p)) { this.hitDone = true; p.hurt(w, 26, this.x, this.y, "Tướng Quân Quỷ Đỏ"); }
        if (--this.timer <= 0) this.enter('DIZZY', 45);
        break;
      case 'DIZZY':
        if (--this.timer <= 0) this.enter('CHASE', 60);
        break;
      case 'RING':
        if (--this.timer === 20) {
          Audio_.play('magic');
          const off = w.rnd.nextDouble();
          for (let i = 0; i < 12; i++) {
            const a = off + i * Math.PI / 6;
            w.projectiles.push(Projectile.bossShot(this.x, this.y, Math.cos(a), Math.sin(a), 14));
          }
        }
        if (this.enraged() && this.timer === 8) {   // vòng đạn thứ hai lệch nhịp
          Audio_.play('magic');
          for (let i = 0; i < 12; i++) { const a = i * Math.PI / 6 + Math.PI / 12; w.projectiles.push(Projectile.bossShot(this.x, this.y, Math.cos(a), Math.sin(a), 14)); }
        }
        if (this.timer <= 0) this.enter('CHASE', 70);
        break;
    }
    if (p.alive && this.st !== 'CHARGE' && this.overlaps(p)) p.hurt(w, this.contactDamage, this.x, this.y, "Tướng Quân Quỷ Đỏ");
  }

  /** Dịch chuyển ra sát người chơi rồi chém. */
  blinkStrike(w) {
    const p = w.player;
    for (let i = 0; i < 12; i++) {
      const a = w.rnd.nextDouble() * Math.PI * 2, nx = p.x + Math.cos(a) * 95, ny = p.y + Math.sin(a) * 95;
      if (this.blockedAt(w, nx, ny)) continue;
      w.effect('SMOKE', this.x, this.y); this.x = nx; this.y = ny; w.effect('SMOKE', nx, ny); Audio_.play('dash');
      break;
    }
    this.enter('SLASH_WIND', 24);
  }

  /** Gọi quân tiếp viện từ bóng tối. */
  summon(w) {
    Audio_.play('boss_roar');
    w.text(this.x, this.y - 70, 'Quân tiếp viện!', 'rgb(255,150,120)');
    const types = [EnemyType.SKULL, EnemyType.SPIRIT, EnemyType.SKULL_B, EnemyType.SPIRIT];
    for (let i = 0; i < 4; i++) {
      const a = i * Math.PI / 2 + 0.7, e = new Enemy(types[i], this.x + Math.cos(a) * 90, this.y + Math.sin(a) * 60);
      e.hunt = true; e.hpScale = 3; e.maxHp = e.hp = Math.round(e.hp * e.hpScale);
      w.effect('SMOKE', e.x, e.y); w.mobs.push(e);
    }
  }

  pickAttack(dist, w) {
    this.attacks++;
    Audio_.play('alert');
    if (this.enraged() && this.attacks % 3 === 0) this.enter('RING', 50);
    else if (this.attacks % 5 === 0) this.enter('STOMP_WIND', 40);
    else if (dist > 200 && this.attacks % 4 === 1) this.blinkStrike(w);
    else if (dist < 140) this.enter('SLASH_WIND', 28);
    else this.enter('CHARGE_WIND', 38);
  }

  render(g, offY) {
    if (this.st === 'SLASH_WIND') danger(g, this.x + this.facing * 40, offY + this.y, 120);
    if (this.st === 'STOMP_WIND') danger(g, this.x, offY + this.y, 135);
    if (this.st === 'CHARGE_WIND') danger(g, this.x, offY + this.y, this.hw + 7, this.dirX, this.dirY);
    let img, shakeX = 0;
    const R = this.facing > 0;
    switch (this.st) {
      case 'SLASH': case 'STOMP': img = (R ? this.atkR : this.atkL)[Math.min(3, Math.floor(this.t / 5))]; break;
      case 'CHARGE': img = (R ? this.chgR : this.chgL)[Math.floor(this.t / 6) % 3]; break;
      case 'CHARGE_WIND': case 'SLASH_WIND': case 'STOMP_WIND':
        img = this.walk[0]; shakeX = Math.floor(this.t / 2) % 2 === 0 ? 2 : -2; break;
      default: img = this.walk[Math.floor(this.t / 8) % this.walk.length];
    }
    const warn = (this.st === 'CHARGE_WIND' || this.st === 'SLASH_WIND' || this.st === 'STOMP_WIND' || this.st === 'RING') && Math.floor(this.t / 3) % 2 === 0;
    if ((this.flash > 0 && Math.floor(this.flash / 2) % 2 === 0) || warn) img = Assets.whiten(img);
    g.fillStyle = 'rgba(0,0,0,0.35)';
    g.beginPath(); g.ellipse(this.x, offY + this.y + 22, 50, 10, 0, 0, Math.PI * 2); g.fill();
    g.drawImage(img, Math.round(this.x - img.width / 2 + shakeX), Math.round(offY + this.y - img.height / 2 - 6));
  }
}

// ---------- Player ----------
const SIDE_ARMS = ['blade', 'sword', 'fan', 'bow'];

const JUTSU_FULL = 1200;
const JUTSU_NAMES = ['Vạn Mộc', 'Thủy Ngục', 'Ảnh Phân Thân', 'Hỏa Long', 'Bão Kiếm'];
const JUTSU_HELP = ['Trói địch và hồi 12% máu', 'Đóng băng địch trong 3 giây',
  'Ba phân thân liên kích', 'Quét lửa về phía địch gần nhất', 'Hút và chém địch quanh mình'];

class Jutsu {
  constructor() { this.ticks = 0; }
  angle(i) { return this.ticks * 0.045 + i * Math.PI * 2 / 3; }

  update(w, pressed) {
    const p = w.player, run = w.run, skin = run.skin;
    if (p.dead) return;
    let target = null, near = Infinity;
    for (const m of w.mobs) {
      const d = Math.hypot(m.x - p.x, m.y - p.y);
      if (m.targetable() && d < near) { target = m; near = d; }
    }
    if (!target) { this.ticks = 0; return; }
    if (run.energy < JUTSU_FULL) run.energy++;
    if (pressed && run.energy === JUTSU_FULL) {
      if (near > (skin === 3 ? 600 : skin === 2 ? 420 : 280)) {
        w.text(p.x, p.y - 44, 'Ngoài tầm', '#fff'); return;
      }
      run.energy = 0;
      this.ticks = skin === 2 ? 180 : skin === 4 ? 90 : 1;
      this.ax = near < 1 ? 1 : (target.x - p.x) / near;
      this.ay = (target.y - p.y) / Math.max(1, near);
      w.text(p.x, p.y - 44, JUTSU_NAMES[skin], '#61ffdc');
      Audio_.play('magic');
      w.vfx('ring', p.x, p.y, 3, 0.8);
      if (skin === 0) p.heal(w, Math.round(p.maxHp * 0.12));
      if (skin === 3) for (let i = 1; i <= 8; i++)
        w.vfx('fireball_hit', p.x + this.ax * i * 75, p.y + this.ay * i * 75, 2, 0.85);
    }
    if (!this.ticks) return;
    const power = 1 + run.stage;
    if (skin === 2) {
      if (this.ticks % 15 === 0 && near <= 420) {
        const a = this.angle((this.ticks / 15) % 3);
        const x = p.x + Math.cos(a) * 64, y = p.y + Math.sin(a) * 64;
        w.vfx('thrust', x, y, Math.hypot(target.x - x, target.y - y) / 60, 0.85, Math.atan2(target.y - y, target.x - x));
        target.damage(w, 8 + power, 0, 0, false);
      }
    } else {
      for (const m of w.mobs.slice()) {
        if (!m.targetable()) continue;
        const dx = m.x - p.x, dy = m.y - p.y, d = Math.hypot(dx, dy);
        if (skin === 3) {
          const along = dx * this.ax + dy * this.ay;
          if (along >= -32 && along <= 600 && Math.abs(dx * this.ay - dy * this.ax) <= 90)
            m.damage(w, 72 + 10 * power, this.ax, this.ay, false);
        } else if (d <= 280 && skin === 4) {
          if (!m.isBoss() && d > 78) m.moveBy(w, -dx * 4 / d, -dy * 4 / d);
          if (this.ticks % 15 === 0) m.damage(w, 9 + power, 0, 0, false);
        } else if (d <= 280) {
          if (!m.isBoss()) {
            if (skin === 0) m.root = 150;
            else m.freeze = 180;
          }
          w.vfx(skin === 0 ? 'sanctuary' : 'ice_hit', m.x, m.y, 1, 0.8);
          m.damage(w, (skin === 0 ? 16 : 32) + 4 * power, 0, 0, false);
        }
      }
      if (skin === 4 && this.ticks % 15 === 0) w.vfx('spin_slash', p.x, p.y, 5, 0.7);
    }
    this.ticks--;
  }
}

class Player extends Entity {
  constructor(skin, hp, x, y, run) {
    super();
    this.run = run || null;
    this.maxHp = run ? Build.stats(run).maxHp : MAX_HP;
    this.x = x; this.y = y; this.hp = Math.min(hp, this.maxHp); this.hw = this.hh = 7;
    this.jutsu = new Jutsu();
    this.voltHits = new Set();
    this.rage = 0;
    this.dead = false; this.deathTicks = 0; this.tripleTicks = 0; this.dashCd = 0; this.invuln = 0;
    this.walk = Assets.playerWalk(skin); this.idle = Assets.playerIdle(skin); this.deadImg = Assets.playerDead(skin);
    this.autoActive = false; this.autoX = 0; this.autoY = 0; this.autoStuck = 0;
    this.facing = DOWN; this.walkDist = 0; this.stepping = false; this.dashTicks = 0; this.dashX = 0; this.dashY = 0;
    this.shootCd = 0; this.hazardCd = 0; this.kx = 0; this.ky = 0;
    // trạng thái vũ khí tự động
    this.sideCd = new Int32Array(SIDE_ARMS.length);
    this.kunaiCd = 50; this.orbitA = 0; this.orbs = []; this.orbitHit = new Map();
    this.auraCd = 0; this.auraR = 0; this.thunderCd = 80; this.regenT = 0; this.tick = 0;
    this.boomCd = 40; this.bombCd = 50; this.slashCd = 30; this.slow = 0; this.thunderR = 0; this.thunderShow = 0;
  }

  /** Tự đi tới (x,y), bỏ qua điều khiển cho tới khi tới nơi. */
  walkTo(x, y) { this.autoX = x; this.autoY = y; this.autoActive = true; this.autoStuck = 0; }

  update(w) {
    if (this.dead) { this.deathTicks++; return; }
    this.tick++;
    const inp = Game.input, st = w.stats;
    this.maxHp = st.maxHp;
    if (this.slow > 0) this.slow--;
    const SPEED = 2.7 * st.speed * (this.slow > 0 ? 0.6 : 1), DASH_SPEED = 8.0, DASH_TICKS = 10, DASH_CD = Math.round(55 * st.dashCd);
    if (this.invuln > 0) this.invuln--;
    const run = w.run;
    if (run.guardCd > 0) run.guardCd--;
    if (run.shieldTicks > 0 && --run.shieldTicks === 0) run.shield = 0;
    this.checkGuard(w);
    this.volt = st.volt;
    this.rage = st.rage * (1 - this.hp / this.maxHp);
    st.cd /= 1 + this.rage / 100;
    if (this.dashCd > 0) this.dashCd--;
    if (this.shootCd > 0) this.shootCd--;
    if (this.tripleTicks > 0) this.tripleTicks--;

    if (this.autoActive) {      // cảnh vào ải: tự bước từ cổng vào trong, không nhận điều khiển
      const dx = this.autoX - this.x, dy = this.autoY - this.y, d = Math.hypot(dx, dy);
      if (d <= SPEED) { this.x = this.autoX; this.y = this.autoY; this.autoActive = false; this.stepping = false; this.walkDist = 0; }
      else {
        const x0 = this.x, y0 = this.y;
        this.step(w, dx / d * SPEED, dy / d * SPEED);
        const md = Math.hypot(this.x - x0, this.y - y0);
        this.stepping = true; this.walkDist += md; this.facing = faceOfH(dx, dy, this.facing);
        if (md < 0.1 && ++this.autoStuck > 30) this.autoActive = false;
      }
      return;
    }

    let ix = (inp.right() ? 1 : 0) - (inp.left() ? 1 : 0);
    let iy = (inp.downKey() ? 1 : 0) - (inp.up() ? 1 : 0);
    const len = Math.hypot(ix, iy);
    let moving = len > 0;
    if (moving) { ix /= len; iy /= len; }
    const mv = inp.moveVec();
    if (mv && mv.len > 0.18) { const l = Math.hypot(mv.x, mv.y); ix = mv.x / l; iy = mv.y / l; moving = true; }

    const dashKey = inp.wasPressed('Space') || inp.wasPressed('ShiftLeft') || inp.wasPressed('ShiftRight') || inp.dashTap;
    if (dashKey && this.dashCd <= 0 && this.dashTicks <= 0) {
      const d = moving ? [ix, iy] : FACE_DIRS[this.facing];
      this.dashX = d[0]; this.dashY = d[1];
      this.voltHits.clear();
      w.run.dashes++;
      this.dashTicks = DASH_TICKS; this.dashCd = DASH_CD;
      this.invuln = Math.max(this.invuln, DASH_TICKS + 4);
      Audio_.play('dash');
    }

    const x0 = this.x, y0 = this.y;
    if (this.dashTicks > 0) {
      this.dashTicks--;
      this.step(w, this.dashX * DASH_SPEED, this.dashY * DASH_SPEED);
      if (st.volt) {
        if (this.dashTicks % 2 === 0) w.vfx('hit_spark', this.x, this.y, 0.55, 0.8);
        for (const m of w.mobs) {
          if (!m.targetable() || this.voltHits.has(m)) continue;
          if (Math.hypot(m.x - this.x, m.y - this.y) > 16 + Math.max(m.hw, m.hh)) continue;
          this.voltHits.add(m);
          m.damage(w, st.volt, this.dashX, this.dashY, false);
        }
      }
      if (this.dashTicks % 3 === 0) w.effect('SMOKE', this.x, this.y + 6);
    } else this.step(w, ix * SPEED, iy * SPEED);
    const mdx = this.x - x0, mdy = this.y - y0, md = Math.hypot(mdx, mdy);   // quãng đi bằng chân (chưa tính bị đẩy lùi)
    if (Math.abs(this.kx) > 0.05 || Math.abs(this.ky) > 0.05) {
      this.step(w, this.kx, this.ky); this.kx *= 0.8; this.ky *= 0.8;
    }

    // ngắm & bắn: cần bắn cảm ứng (tự ngắm quái gần nhất nếu chạm không kéo) hoặc chuột
    let firing = false, aimX = 0, aimY = 0;
    if (inp.aim) {
      firing = true;
      aimX = inp.aim.x - inp.aim.ox; aimY = inp.aim.y - inp.aim.oy;
      if (Math.hypot(aimX, aimY) < 14) {
        const t = this.nearestTarget(w);
        if (t) { aimX = t.x - this.x; aimY = t.y - this.y; }
        else { aimX = FACE_DIRS[this.facing][0]; aimY = FACE_DIRS[this.facing][1]; }
      }
    } else if (inp.mouseDown) {
      firing = true; aimX = inp.mouseX + w.camX - this.x; aimY = inp.mouseY - HUD_H + w.camY - this.y;
    }

    // Hướng nhìn đi theo bước chân: đang đi thì quay theo hướng đi (lên/xuống/trái/phải),
    // chỉ quay theo hướng ngắm khi đứng yên.
    if (md > 0.3) { this.stepping = true; this.walkDist += md; this.facing = faceOfH(mdx, mdy, this.facing); }
    else {
      this.stepping = false; this.walkDist = 0;
      if (firing) this.facing = faceOf(aimX, aimY);
      else if (moving) this.facing = faceOfH(ix, iy, this.facing);
    }
    if (firing && this.shootCd <= 0 && this.dashTicks <= 0 && Build.lv(w.run, 'shuriken') > 0) this.throwShuriken(w, aimX, aimY, st);

    if (w.level.hazardAt(this.x, this.y + 4) && this.dashTicks <= 0) {
      if (--this.hazardCd <= 0) { this.hazardCd = 30; this.hurt(w, 6, this.x, this.y, "Dung nham"); }
    } else this.hazardCd = 0;

    if (st.regenEvery && ++this.regenT >= st.regenEvery) {
      this.regenT = 0;
      if (this.hp < this.maxHp) { this.hp++; w.run.healed++; }
    }
    this.updateWeapons(w, st);
    this.updateSideArms(w, st);
  }

  /** Kinh nghiệm: đủ thì lên cấp, mỗi cấp được chọn 1 nâng cấp. */
  gainXp(w, v) {
    const run = w.run;
    run.xpHundredths = (run.xpHundredths || 0) + Math.round(100 * v * w.stats.xp);
    run.xp += Math.floor(run.xpHundredths / 100);
    run.xpHundredths %= 100;
    while (run.xp >= Build.xpNeed(run.level)) {
      run.xp -= Build.xpNeed(run.level);
      run.level++; run.pending++;
      if (CORE_LEVELS.includes(run.level)) run.pendingCore++;
      w.text(this.x, this.y - 34, 'LÊN CẤP!', GOLD);
      Audio_.play('powerup');
    }
  }

  targets(w, range) {
    const out = [];
    for (const m of w.mobs) if (m.targetable() && Math.hypot(m.x - this.x, m.y - this.y) < range) out.push(m);
    return out;
  }

  updateSideArms(w, st) {
    let target;
    for (let i = 0; i < SIDE_ARMS.length; i++) {
      const k = SIDE_ARMS[i], lv = Build.lv(w.run, k);
      if (!lv || --this.sideCd[i] > 0) continue;
      if (!target || !target.targetable()) target = this.nearestTarget(w);
      if (!target) return;
      const t = WSTAT[k], range = t.rng[lv] * st.area;
      const dx = target.x - this.x, dy = target.y - this.y;
      if (Math.hypot(dx, dy) > range) { this.sideCd[i] = 6; continue; }
      this.sideCd[i] = Math.round(t.cd[lv] * st.cd);
      const damage = Math.round(t.dmg[lv] * st.dmg), angle = Math.atan2(dy, dx);
      const fire = (a, sprite, speed, pierce, power = damage) => {
        const p = new Projectile(true, this.x, this.y, Math.cos(a), Math.sin(a), speed, power,
          sprite, 1, false, 1 + Math.ceil(range / speed));
        p.pierce = pierce;
        w.projectiles.push(p);
      };
      if (k === 'blade') {
        w.vfx('spin_slash', this.x, this.y + 6, range / 40 * (lv === EVO_LEVEL ? 1.15 : 1), 0.95, 0, 40 / 21.5);   // vòng chém tròn: kéo dọc để vòng elip thành hình tròn, bán kính = tầm đánh
        for (const m of this.targets(w, range)) w.hit(m, damage, m.x - this.x, m.y - this.y, false);
      } else if (k === 'fan') {
        const half = Math.floor(t.cnt[lv] / 2);
        for (let j = -half; j <= half; j++) fire(angle + j * 0.24, 'Gust.png', 7, 1, j === 0 ? damage * 2 : damage);
      } else if (k === 'bow') {
        fire(angle, 'Arrow.png', 12, t.pierce[lv]);
      } else {
        w.vfx('thrust', this.x, this.y, range / 60, 0.95, angle);   // nhát đâm dài bằng tầm đánh
        fire(angle, 'Thrust.png', 14, Infinity);
      }
      Audio_.play(({blade: 'slash', sword: 'hit', fan: 'magic', bow: 'bounce'})[k]);
    }
  }

  updateWeapons(w, st) {
    const L = k => Math.min(EVO_LEVEL, Build.lv(w.run, k));
    // --- Kunai tự dẫn ---
    const kl = L('kunai');
    if (kl && --this.kunaiCd <= 0) {
      const T = WSTAT.kunai, cnt = T.cnt[kl], dm = Math.round(T.dmg[kl] * st.dmg);
      const ts = this.targets(w, 520).sort((a, b) => Math.hypot(a.x - this.x, a.y - this.y) - Math.hypot(b.x - this.x, b.y - this.y));
      if (ts.length) {
        this.kunaiCd = Math.round(T.cd[kl] * st.cd);
        for (let i = 0; i < cnt; i++) {
          const t = ts[i % ts.length];
          w.projectiles.push(Projectile.kunai(this.x, this.y, t, dm, kl >= EVO_LEVEL));
        }
        Audio_.play('fireball');
      } else this.kunaiCd = 10;
    }
    // --- Hỏa cầu hộ thể ---
    const ol = L('orbit');
    this.orbs.length = 0;
    if (ol) {
      const T = WSTAT.orbit, cnt = T.cnt[ol], dm = Math.round(T.dmg[ol] * st.dmg), R = T.r[ol] * st.area;
      this.orbitA += 0.075;
      for (let i = 0; i < cnt; i++) {
        const a = this.orbitA + i * Math.PI * 2 / cnt;
        this.orbs.push({ x: this.x + Math.cos(a) * R, y: this.y + Math.sin(a) * R, a });
      }
      for (const m of w.mobs) {
        if (!m.targetable()) continue;
        const until = this.orbitHit.get(m) || 0;
        if (until > this.tick) continue;
        for (const o of this.orbs) {
          if (Math.abs(m.x - o.x) < m.hw + 10 && Math.abs(m.y - o.y) < m.hh + 10) {
            w.hit(m, dm, m.x - this.x, m.y - this.y, false, true);
            w.vfx('fireball_hit', m.x, m.y, 0.8);
            this.orbitHit.set(m, this.tick + 14);
            break;
          }
        }
      }
      if (this.tick % 120 === 0) for (const m of this.orbitHit.keys()) if (!m.alive) this.orbitHit.delete(m);
    }
    // --- Hào quang ---
    const al = L('aura');
    this.auraR = al ? WSTAT.aura.r[al] * st.area : 0;
    if (al && --this.auraCd <= 0) {
      this.auraCd = Math.round(WSTAT.aura.cd[al] * st.cd);
      const dm = Math.round(WSTAT.aura.dmg[al] * st.dmg);
      let hit = 0;
      for (const m of w.mobs)
        if (m.targetable() && Math.hypot(m.x - this.x, m.y - this.y) < this.auraR + m.hw) { w.hit(m, dm, m.x - this.x, m.y - this.y, false, true); hit++; }
      if (al >= EVO_LEVEL && hit && this.hp < this.maxHp) { this.hp++; w.run.healed++; }   // Thái Dương: hút sinh lực
      const evo = al >= EVO_LEVEL;
      w.vfx(evo ? 'nova' : 'ring', this.x, this.y + 6, this.auraR * 2 / (evo ? 118 : 110), evo ? 0.9 : 0.8);
    }
    // --- Sấm sét: chỉ đánh quái trong vòng tròn quanh người chơi ---
    const tl = L('thunder');
    this.thunderR = tl ? WSTAT.thunder.rng[tl] * st.area : 0;
    if (this.thunderShow > 0) this.thunderShow--;
    if (tl && --this.thunderCd <= 0) {
      const T = WSTAT.thunder, cnt = T.cnt[tl], dm = Math.round(T.dmg[tl] * st.dmg);
      const ts = this.targets(w, this.thunderR);
      if (ts.length) {
        this.thunderCd = Math.round(T.cd[tl] * st.cd);
        shuffle(ts, w.rnd);
        for (const t of ts.slice(0, cnt)) { w.vfx('strike', t.x, t.y + 10, 1.25); w.hit(t, dm, 0, 1, false, true); }
        this.thunderShow = 24;
        w.shake = Math.max(w.shake, 4);
        Audio_.play('magic');
      } else this.thunderCd = 15;
    }
    // --- Phi đao quay lại ---
    const bl = L('boomerang');
    if (bl && --this.boomCd <= 0) {
      const T = WSTAT.boomerang, cnt = T.cnt[bl], dm = Math.round(T.dmg[bl] * st.dmg), rng = T.rng[bl] * st.area;
      const t = this.nearestTarget(w);
      if (t && Math.hypot(t.x - this.x, t.y - this.y) < rng + 60) {
        this.boomCd = Math.round(T.cd[bl] * st.cd);
        const base = Math.atan2(t.y - this.y, t.x - this.x);
        for (let i = 0; i < cnt; i++) {
          const a = cnt === 1 ? base : base + (i - (cnt - 1) / 2) * 0.55;
          w.fx.push(new Boomerang(this.x, this.y, Math.cos(a), Math.sin(a), dm, rng, bl >= EVO_LEVEL));
        }
        Audio_.play('throw');
      } else this.boomCd = 10;
    }
    // --- Mìn nổ ---
    const mb = L('bomb');
    if (mb && --this.bombCd <= 0) {
      const T = WSTAT.bomb, cnt = T.cnt[mb], dm = Math.round(T.dmg[mb] * st.dmg), R = T.r[mb] * st.area;
      const ts = this.targets(w, 260);
      if (ts.length) {
        this.bombCd = Math.round(T.cd[mb] * st.cd);
        for (let i = 0; i < cnt; i++) {
          const a = w.rnd.nextDouble() * Math.PI * 2, r = i === 0 ? 0 : 26 + w.rnd.nextDouble() * 34;
          w.fx.push(new Bomb(this.x + Math.cos(a) * r, this.y + 4 + Math.sin(a) * r, dm, R, 48 + i * 6));
        }
        Audio_.play('bounce');
      } else this.bombCd = 12;
    }
    // --- Kiếm khí ---
    const sl = L('slash');
    if (sl && --this.slashCd <= 0) {
      const T = WSTAT.slash, cnt = T.cnt[sl], dm = Math.round(T.dmg[sl] * st.dmg), R = T.r[sl] * st.area;
      const t = this.nearestTarget(w);
      if (t && Math.hypot(t.x - this.x, t.y - this.y) < R + 30) {
        this.slashCd = Math.round(T.cd[sl] * st.cd);
        const base = Math.atan2(t.y - this.y, t.x - this.x);
        for (let i = 0; i < cnt; i++) {
          const a = base + i * Math.PI * 2 / cnt;
          w.vfx('wave', this.x, this.y, R / 65 * (sl >= EVO_LEVEL ? 1.2 : 1), 0.95, a);
          for (const m of w.mobs) {
            if (!m.targetable()) continue;
            const dx = m.x - this.x, dy = m.y - this.y, d = Math.hypot(dx, dy);
            if (d > R + m.hw) continue;
            let da = Math.atan2(dy, dx) - a; da = Math.atan2(Math.sin(da), Math.cos(da));
            if ((cnt >= 3 || d < 24) ? i === 0 : Math.abs(da) <= Math.PI / 3) w.hit(m, dm, dx, dy, false, true);
          }
        }
        Audio_.play('slash');
      } else this.slashCd = 10;
    }
  }

  nearestTarget(w) {
    let best = null, bd = 1e9;
    for (const m of w.mobs) {
      if (!m.targetable()) continue;
      const d = Math.hypot(m.x - this.x, m.y - this.y);
      if (d < bd) { bd = d; best = m; }
    }
    return best;
  }

  step(w, dx, dy) {
    if (dx !== 0 && !w.level.blocked(this.x + dx, this.y, this.hw, this.hh)) this.x += dx;
    if (dy !== 0 && !w.level.blocked(this.x, this.y + dy, this.hw, this.hh)) this.y += dy;
  }

  throwShuriken(w, aimX, aimY, st) {
    const L = Math.min(EVO_LEVEL, Math.max(1, Build.lv(w.run, 'shuriken'))), T = WSTAT.shuriken;
    const dmg = Math.round(T.dmg[L] * st.dmg), n = T.cnt[L], pierce = T.pierce[L];
    this.shootCd = Math.max(5, Math.round(T.cd[L] * st.cd));
    const a = Math.atan2(aimY, aimX);
    const angles = [];
    for (let i = 0; i < n; i++) angles.push(a + (i - (n - 1) / 2) * 0.14);
    if (this.tripleTicks > 0) angles.push(a - 0.32, a + 0.32);
    for (const b of angles) {
      const pr = Projectile.shuriken(this.x, this.y, Math.cos(b), Math.sin(b), dmg);
      pr.pierce = pierce;
      w.projectiles.push(pr);
    }
    Audio_.play('throw');
  }

  checkGuard(w) {
    const r = w.run;
    if (!w.stats.guard || r.guardCd || this.hp <= 0 || this.hp >= this.maxHp * 0.35) return;
    r.shield = w.stats.guard;
    r.shieldTicks = 300;
    r.guardCd = 1800;
    w.vfx('ring', this.x, this.y, 1, 0.9);
    w.text(this.x, this.y - 34, 'Bất Khuất!', '#71faff');
  }

  hurt(w, dmg, fromX, fromY, cause = 'Quái áp sát') {
    if (this.dead || this.invuln > 0) return false;
    dmg = Math.max(1, dmg - w.stats.armor);
    const absorbed = Math.min(w.run.shield, dmg);
    w.run.shield -= absorbed;
    dmg -= absorbed;
    w.run.taken += Math.min(this.hp, dmg);
    this.hp -= dmg; this.invuln = 55;
    this.checkGuard(w);
    const d = Math.hypot(this.x - fromX, this.y - fromY);
    if (d > 0.5) { this.kx = (this.x - fromX) / d * 3.5; this.ky = (this.y - fromY) / d * 3.5; }
    w.shake = 10;
    w.text(this.x, this.y - 18, dmg ? '-' + dmg : 'Chặn!', dmg ? '#ff5a5a' : '#71faff');
    Audio_.play('player_hurt');
    const th = w.stats.thorns;
    if (th > 0) {
      for (const m of w.mobs) if (m.targetable() && Math.hypot(m.x - this.x, m.y - this.y) < 95) m.damage(w, th, m.x - this.x, m.y - this.y, false);
      w.vfx('ring', this.x, this.y + 6, 1.4, 0.6);
    }
    if (this.hp <= 0) {
      if (w.stats.revive > 0 && !w.run.reviveUsed) {   // lõi Thiên Thần Hộ Mệnh
        w.run.reviveUsed = true; this.hp = Math.max(1, Math.round(this.maxHp * w.stats.revive)); this.invuln = 150;
        w.text(this.x, this.y - 30, 'HỒI SINH!', 'rgb(255,240,160)'); w.vfx('nova', this.x, this.y + 6, 1.6, 0.9); w.shake = 16; Audio_.play('powerup');
        return true;
      }
      w.run.cause = cause; this.hp = 0; this.dead = true; w.effect('EXPLOSION', this.x, this.y);
    }
    return true;
  }

  heal(w, amount, quiet = false) {
    const before = this.hp;
    this.hp = Math.min(this.maxHp, this.hp + amount);
    w.run.healed += this.hp - before;
    if (this.hp === before) return;
    w.text(this.x, this.y - 18, '+' + (this.hp - before), 'rgb(120,255,140)');
    if (!quiet) Audio_.play('heal');
  }

  dashCooldownFraction() { return this.dashCd <= 0 ? 1 : 1 - this.dashCd / 55; }

  render(g, offY) {
    // vòng hào quang dưới chân (Thánh Địa lặp, to bằng tầm đánh)
    if (this.auraR > 0 && !this.dead) {
      g.save(); g.globalAlpha = 0.8;
      drawVfx(g, 'sanctuary', Math.floor(this.tick * 16.667 / VFX.sanctuary.ms) % VFX.sanctuary.n, this.x, offY + this.y + 8, this.auraR * 2.1 / 124, 0);
      g.restore();
    }
    const dx = (this.x | 0) - 16, dy = offY + (this.y | 0) - 22;
    g.fillStyle = 'rgba(0,0,0,0.31)';
    g.beginPath(); g.ellipse(this.x, offY + this.y + 6, 10, 4, 0, 0, Math.PI * 2); g.fill();
    if (this.dead) { g.drawImage(this.deadImg, dx, dy + 8); return; }
    if (this.rage > 0) {
      g.fillStyle = 'rgba(255,40,20,' + Math.min(0.55, this.rage / 75) + ')';
      g.beginPath(); g.arc(this.x, offY + this.y, 22 + Math.sin(this.tick / 5) * 2, 0, Math.PI * 2); g.fill();
    }
    if (this.dashTicks && this.volt) {
      g.save(); g.strokeStyle = '#75efff'; g.lineWidth = 3;
      g.translate(this.x, offY + this.y); g.rotate(Math.atan2(this.dashY, this.dashX));
      g.beginPath(); g.moveTo(0, 0); g.lineTo(-24, -5); g.lineTo(-19, 4); g.lineTo(-48, 0); g.stroke(); g.restore();
    }
    const blinkOff = this.invuln > 0 && this.dashTicks <= 0 && Math.floor(this.invuln / 4) % 2 === 0;
    if (!blinkOff) {
      // đứng yên: khung tĩnh; đang đi: đổi khung theo từng bước chân (mỗi ~8px đi được)
      let img = this.stepping ? this.walk[this.facing][Math.floor(this.walkDist / 8) % 4] : this.idle[this.facing];
      if (this.dashTicks > 0) img = Assets.tint(img, 0.8, 0.9, 1.4);
      else if (this.slow > 0) img = Assets.tint(img, 0.65, 0.85, 1.6);
      if (this.dashTicks) {
        g.save();
        for (let i = 3; i > 0; i--) {
          g.globalAlpha = 0.45 - i * 0.1;
          g.drawImage(img, dx - this.dashX * 12 * i, dy - this.dashY * 12 * i);
        }
        g.restore();
      }
      if (this.run?.skin === 2 && this.jutsu.ticks > 0) {
        g.save(); g.globalAlpha = 0.55;
        for (let i = 0; i < 3; i++) {
          const a = this.jutsu.angle(i);
          g.drawImage(img, dx + 64 * Math.cos(a), dy + 64 * Math.sin(a));
        }
        g.restore();
      }
      g.drawImage(img, dx, dy);
    }
    if (this.thunderShow > 0 && this.thunderR > 0) {   // vòng tầm đánh của Sấm Sét
      g.save(); g.globalAlpha = this.thunderShow / 24 * 0.6; g.strokeStyle = '#bfe8ff'; g.lineWidth = 2; g.setLineDash([8, 8]);
      g.beginPath(); g.arc(this.x, offY + this.y + 6, this.thunderR, 0, Math.PI * 2); g.stroke(); g.restore();
    }
    // hỏa cầu xoay quanh (đuôi lửa hướng theo chiều quay)
    for (const o of this.orbs) drawVfx(g, 'fireball', Math.floor(this.tick * 16.667 / VFX.fireball.ms) % VFX.fireball.n, o.x, offY + o.y, 0.8, o.a + Math.PI / 2);
  }
}
