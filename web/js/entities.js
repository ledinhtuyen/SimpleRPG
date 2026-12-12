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
  constructor(fromPlayer, x, y, dirX, dirY, speed, damage, sprite, count, spin, life) {
    super();
    this.fromPlayer = fromPlayer;
    this.x = x; this.y = y;
    this.hw = this.hh = fromPlayer ? 8 : 9;
    const len = Math.max(0.0001, Math.hypot(dirX, dirY));
    this.vx = dirX / len * speed; this.vy = dirY / len * speed;
    this.damage = damage; this.spin = spin; this.life = life;
    this.angle = Math.atan2(this.vy, this.vx);
    this.tick = 0;
    const f = Assets.cached('proj' + sprite, () => Assets.frames(Assets.img('fx/' + sprite), 16, 16, 0, count, S));
    this.anim = new Anim(f, 6, true);
  }
  static shuriken(x, y, dx, dy, damage) { return new Projectile(true, x, y, dx, dy, 9.0, damage, 'Shuriken.png', 2, true, 70); }
  static enemyShot(k, x, y, dx, dy) { return new Projectile(false, x, y, dx, dy, k.speed, k.damage, k.sprite, 4, false, 240); }
  static bossShot(x, y, dx, dy, damage) { return new Projectile(false, x, y, dx, dy, 3.4, damage, 'EnergyBall.png', 4, false, 260); }

  update(w) {
    this.tick++; this.anim.update();
    this.x += this.vx; this.y += this.vy;
    if (--this.life <= 0 || w.level.solidAt(this.x, this.y)) {
      if (w.level.solidAt(this.x, this.y) && this.fromPlayer) Audio_.play('hit');
      this.alive = false;
      return;
    }
    if (this.fromPlayer) {
      for (const m of w.mobs) {
        if (m.targetable() && this.overlaps(m)) { m.damage(w, this.damage, this.vx, this.vy); this.alive = false; return; }
      }
    } else {
      const p = w.player;
      if (p.alive && this.overlaps(p)) { if (p.hurt(w, this.damage, this.x - this.vx, this.y - this.vy)) this.alive = false; }
    }
  }
  render(g, offY) {
    const f = this.anim.frame();
    g.save();
    g.translate(this.x, offY + this.y);
    g.rotate(this.spin ? this.tick * 0.5 : this.angle);
    g.drawImage(f, -f.width / 2, -f.height / 2);
    g.restore();
  }
}

// ---------- Pickup ----------
const PICKUP_SPRITE = { COIN: 'items/Coin2.png', HEART: 'items/LifePot.png', ONIGIRI: 'items/Onigiri.png', GEM: 'items/GemYellow.png' };
class Pickup extends Entity {
  constructor(kind, x, y) {
    super();
    this.kind = kind; this.x = x; this.y = y; this.hw = this.hh = 9;
    this.life = 60 * 12; this.tick = 0;
    if (kind === 'COIN') { this.frames = Assets.cached('coin', () => Assets.frames(Assets.img(PICKUP_SPRITE.COIN), 10, 10, 0, 4, 2)); this.img = null; }
    else this.img = Assets.scaled(PICKUP_SPRITE[kind], 2);
  }
  update(w) {
    this.tick++;
    const p = w.player;
    const dx = p.x - this.x, dy = p.y - this.y, d = Math.hypot(dx, dy);
    if (d < 80 && p.alive) { this.x += dx / d * 3.2; this.y += dy / d * 3.2; }
    if (p.alive && this.overlaps(p)) { this.collect(w, p); this.alive = false; return; }
    if (--this.life <= 0) this.alive = false;
  }
  collect(w, p) {
    switch (this.kind) {
      case 'COIN': w.run.score += 10; w.run.coins++; Audio_.play('coin'); w.text(this.x, this.y - 10, '+10', 'rgb(255,220,80)'); break;
      case 'HEART': p.heal(w, 30); break;
      case 'ONIGIRI': p.heal(w, 60); break;
      case 'GEM': p.tripleTicks = 600; Audio_.play('powerup'); w.text(this.x, this.y - 10, 'Phi tiêu x3!', 'rgb(255,240,120)'); break;
    }
  }
  render(g, offY) {
    if (this.life < 180 && Math.floor(this.life / 6) % 2 === 0) return;
    const bob = Math.round(Math.sin(this.tick * 0.12) * 3);
    g.fillStyle = 'rgba(0,0,0,0.27)';
    g.beginPath(); g.ellipse(this.x, offY + this.y + 9, 8, 3, 0, 0, Math.PI * 2); g.fill();
    const im = this.kind === 'COIN' ? this.frames[Math.floor(this.tick / 8) % this.frames.length] : this.img;
    g.drawImage(im, Math.round(this.x - im.width / 2), Math.round(offY + this.y - im.height / 2 + bob - 4));
  }
  depth() { return this.y - 500; }
}

// ---------- Mob ----------
class Mob extends Entity {
  constructor() {
    super();
    this.hp = 0; this.maxHp = 0; this.contactDamage = 0; this.scoreValue = 0;
    this.flying = false; this.spawnTimer = 0; this.flash = 0; this.kx = 0; this.ky = 0;
  }
  isBoss() { return false; }
  displayName() { return ''; }
  targetable() { return this.alive && this.spawnTimer <= 0; }

  damage(w, dmg, dirX, dirY) {
    if (!this.targetable()) return;
    this.hp -= dmg; this.flash = 8;
    const len = Math.max(0.001, Math.hypot(dirX, dirY));
    const kb = this.isBoss() ? 0.6 : 3.2;
    this.kx = dirX / len * kb; this.ky = dirY / len * kb;
    w.text(this.x, this.y - this.hh - 6, String(dmg), '#fff');
    Audio_.play(this.isBoss() ? 'boss_hit' : 'enemy_hit');
    if (this.hp <= 0) this.die(w);
  }
  die(w) {
    this.alive = false;
    w.effect('EXPLOSION', this.x, this.y);
    w.dropLoot(this.x, this.y, this.isBoss());
    w.run.score += this.scoreValue; w.run.kills++;
    w.text(this.x, this.y - 24, '+' + this.scoreValue, 'rgb(255,230,120)');
    Audio_.play('explode');
    w.shake = this.isBoss() ? 30 : 6;
  }
  blockedAt(w, nx, ny) { return this.flying ? w.level.wallBlocked(nx, ny, this.hw, this.hh) : w.level.blocked(nx, ny, this.hw, this.hh); }
  moveBy(w, dx, dy) {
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
    this.state = 0; this.dirX = 0; this.dirY = 0; this.wanderTimer = 0; this.bounce = 0;
    this.skill = type.skill; this.skillCd = 100 + Math.floor(Math.random() * 140);
    this.retaliateCd = 0; this.castPhase = -1; this.castTimer = 0; this.castTotal = 1; this.aimX = 0; this.aimY = 0;
  }

  canUse(d) {
    switch (this.skill) {
      case 'SLAM': return d < 95;
      case 'SPORES': return d < 280;
      case 'FAN': return d < 380;
      case 'FIRE_FAN': return d < 400;
      case 'LUNGE': return d > 70 && d < 260;
      case 'SUMMON': return d < 430;
    }
    return false;
  }
  beginCast(windup) {
    this.castPhase = C_WIND; this.castTimer = this.castTotal = windup;
    this.skillCd = 260 + Math.floor(Math.random() * 140);
    Audio_.play('alert');
  }
  slamRadius() { return (this.type === EnemyType.CYCLOPE || this.type === EnemyType.BEAST) ? 84 : 62; }

  runCast(w, p, ux, uy) {
    this.facing = faceOf(ux, uy);
    this.castTimer--;
    if (this.castPhase === C_WIND) {
      if (this.castTimer > 6) { this.aimX = ux; this.aimY = uy; }  // khóa hướng ở 6 tick cuối để người chơi kịp né
      if (this.castTimer <= 0) this.perform(w, p);
    } else if (this.castPhase === C_ACT) {                          // lao tới (LUNGE)
      this.animTick++;
      if (!this.moveBy(w, this.aimX * this.type.speed * 4.8, this.aimY * this.type.speed * 4.8) || this.castTimer <= 0) {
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
        if (Math.hypot(p.x - this.x, p.y - this.y) < r + p.hw) p.hurt(w, Math.round(this.contactDamage * 1.3), this.x, this.y);
        break;
      }
      case 'SPORES':
        Audio_.play('magic');
        for (let i = 0; i < 8; i++) { const a = i * Math.PI / 4 + 0.3; w.projectiles.push(Projectile.enemyShot(ShotKind.WATER, this.x, this.y, Math.cos(a), Math.sin(a))); }
        break;
      case 'FAN': case 'FIRE_FAN': {
        Audio_.play('fireball');
        const k = this.type.shot || ShotKind.WATER, fire = this.skill === 'FIRE_FAN';
        const n = fire ? 5 : 3, spread = fire ? 0.5 : 0.32, base = Math.atan2(this.aimY, this.aimX);
        for (let i = 0; i < n; i++) { const a = base + (i - (n - 1) / 2) * spread; w.projectiles.push(Projectile.enemyShot(k, this.x, this.y, Math.cos(a), Math.sin(a))); }
        break;
      }
      case 'LUNGE':
        Audio_.play('dash'); this.castPhase = C_ACT; this.castTimer = 22;
        break;
      case 'SUMMON':
        Audio_.play('boss_roar');
        if (w.liveMobs() < 14) for (let s = -1; s <= 1; s += 2) {
          const e = new Enemy(EnemyType.BAT, this.x + s * 26, this.y + 6);
          w.effect('SMOKE', e.x, e.y); w.mobs.push(e);
        }
        break;
    }
  }

  /** Bị trúng đòn thì có thể phản công ngay bằng chiêu thức của mình. */
  damage(w, dmg, dirX, dirY) {
    const could = this.targetable();
    super.damage(w, dmg, dirX, dirY);
    if (!could || !this.alive || this.castPhase >= 0 || this.skill === 'NONE' || this.retaliateCd > 0 || !w.player.alive) return;
    const d = Math.hypot(w.player.x - this.x, w.player.y - this.y);
    if (this.skill === 'LUNGE' && d > 300) return;
    if (d < 80 || w.rnd.nextDouble() < 0.3) {
      this.retaliateCd = 150; this.beginCast(16);
      w.text(this.x, this.y - this.hh - 20, '!', 'rgb(255,120,90)');
    }
  }

  update(w) {
    if (this.spawnTimer > 0) { this.spawnTimer--; return; }
    const type = this.type;
    this.tick++;
    if (this.flash > 0) this.flash--;
    this.applyKnockback(w);

    const p = w.player;
    const dx = p.x - this.x, dy = p.y - this.y;
    const dist = Math.max(0.001, Math.hypot(dx, dy));
    const ux = dx / dist, uy = dy / dist;
    let vx = 0, vy = 0;
    this.moving = false; this.bounce = 0;

    if (this.skillCd > 0) this.skillCd--;
    if (this.retaliateCd > 0) this.retaliateCd--;
    if (this.castPhase >= 0) {
      this.runCast(w, p, ux, uy);
      if (p.alive && this.overlaps(p)) p.hurt(w, this.contactDamage, this.x, this.y);
      return;
    }
    if (this.skill !== 'NONE' && this.skillCd <= 0 && p.alive && this.canUse(dist)) this.beginCast(34);

    switch (type.ai) {
      case AI.CHASER:
        if (dist < 320 && p.alive) { vx = ux * type.speed; vy = uy * type.speed; }
        else { this.wander(w); vx = this.dirX * type.speed * 0.5; vy = this.dirY * type.speed * 0.5; }
        break;
      case AI.FLYER: {
        const side = Math.sin(this.tick / 18 + type.hp) * 0.9;
        vx = (ux + -uy * side) * type.speed; vy = (uy + ux * side) * type.speed;
        break;
      }
      case AI.HOPPER:
        this.stateTimer--;
        if (this.state === REST) {
          if (this.stateTimer <= 0) {
            this.state = ACT; this.stateTimer = 26;
            const j = (w.rnd.nextDouble() - 0.5) * 0.9;
            this.dirX = ux * Math.cos(j) - uy * Math.sin(j);
            this.dirY = ux * Math.sin(j) + uy * Math.cos(j);
          }
        } else {
          vx = this.dirX * type.speed * 2.6; vy = this.dirY * type.speed * 2.6;
          this.bounce = Math.sin((1 - this.stateTimer / 26) * Math.PI) * 9;
          if (this.stateTimer <= 0) { this.state = REST; this.stateTimer = 40 + w.rnd.nextInt(30); }
        }
        break;
      case AI.SHOOTER: {
        const want = 210;
        if (dist < want - 50) { vx = -ux * type.speed; vy = -uy * type.speed; }
        else if (dist > want + 70) { vx = ux * type.speed; vy = uy * type.speed; }
        else {
          const s = (type.hp % 2 === 0) ? 1 : -1;
          vx = -uy * s * type.speed * 0.7; vy = ux * s * type.speed * 0.7;
        }
        if (--this.shootTimer <= 0 && dist < 460 && p.alive) {
          this.shootTimer = 105 + w.rnd.nextInt(60);
          w.projectiles.push(Projectile.enemyShot(type.shot, this.x, this.y, ux, uy));
          Audio_.play('fireball');
        }
        break;
      }
      case AI.CHARGER:
        this.stateTimer--;
        if (this.state === REST) {
          if (dist < 330 && p.alive) { vx = ux * type.speed * 0.6; vy = uy * type.speed * 0.6; }
          if (dist < 250 && this.stateTimer <= 0 && p.alive) { this.state = WINDUP; this.stateTimer = 38; Audio_.play('alert'); }
        } else if (this.state === WINDUP) {
          this.dirX = ux; this.dirY = uy;
          if (this.stateTimer <= 0) { this.state = ACT; this.stateTimer = 34; }
        } else if (this.state === ACT) {
          vx = this.dirX * type.speed * 4.6; vy = this.dirY * type.speed * 4.6;
          if (this.stateTimer <= 0) { this.state = DIZZY; this.stateTimer = 55; }
        } else if (this.stateTimer <= 0) { this.state = REST; this.stateTimer = 40; }
        break;
    }

    if (vx !== 0 || vy !== 0) {
      const moved = this.moveBy(w, vx, vy);
      this.moving = moved;
      if (!moved) {
        this.wanderTimer = 0;
        if (this.state === ACT && type.ai === AI.CHARGER) this.stateTimer = Math.min(this.stateTimer, 1);
      }
    }
    if (this.moving) this.animTick++;
    if (Math.abs(vx) > 0.01 || Math.abs(vy) > 0.01) this.facing = faceOf(vx, vy);
    else this.facing = faceOf(ux, uy);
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
      if (sk === 'SLAM' || sk === 'SPORES' || sk === 'SUMMON') {
        const r = sk === 'SLAM' ? this.slamRadius() : 52;
        g.beginPath(); g.arc(this.x, offY + this.y + 6, Math.max(1, r * f), 0, Math.PI * 2); g.fill();
        g.lineWidth = 2; g.beginPath(); g.arc(this.x, offY + this.y + 6, r, 0, Math.PI * 2); g.stroke();
      } else {
        const len = sk === 'LUNGE' ? 110 : 150;
        g.strokeStyle = g.fillStyle; g.lineWidth = sk === 'LUNGE' ? 14 : 6;
        g.beginPath(); g.moveTo(this.x, offY + this.y); g.lineTo(this.x + this.aimX * len * f, offY + this.y + this.aimY * len * f); g.stroke();
      }
    }
    let img = this.frames[this.facing][Math.floor(this.animTick / 8) % 4];
    const blink = Math.floor(this.tick / 3) % 2 === 0;
    const telegraph = (this.castPhase === C_WIND && blink) || (type.ai === AI.CHARGER && this.state === WINDUP && blink) || (type.ai === AI.SHOOTER && this.shootTimer < 14 && blink);
    if ((this.flash > 0 && Math.floor(this.flash / 2) % 2 === 0) || telegraph) img = Assets.whiten(img);
    if (this.flying) drawY -= 10 + Math.trunc(Math.sin(this.tick / 8) * 3);
    g.drawImage(img, drawX, drawY);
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
    this.hp = this.maxHp = 420; this.contactDamage = 12; this.scoreValue = 300;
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
    this.applyKnockback(w);
    const p = w.player;
    if (!this.s66 && this.hp <= this.maxHp * 0.66) { this.s66 = true; this.spawnMinions(w); }
    if (!this.s33 && this.hp <= this.maxHp * 0.33) { this.s33 = true; this.spawnMinions(w); }

    if (this.state === 0) {
      this.lift = 0;
      if (--this.timer <= 0) {
        this.state = 1; this.t = 0; this.landed = false;
        const dx = p.x - this.x, dy = p.y - this.y, d = Math.max(1, Math.hypot(dx, dy));
        const reach = Math.min(d, this.enraged() ? 300 : 240);
        this.tx = dx / d * reach; this.ty = dy / d * reach;
        this.stepX = this.tx / (this.AIR_TO - this.AIR_FROM); this.stepY = this.ty / (this.AIR_TO - this.AIR_FROM);
        Audio_.play('bounce');
      }
    } else {
      if (this.t >= this.AIR_FROM && this.t < this.AIR_TO) {
        this.moveBy(w, this.stepX, this.stepY);
        this.lift = Math.sin((this.t - this.AIR_FROM) / (this.AIR_TO - this.AIR_FROM) * Math.PI) * 34;
      } else this.lift = 0;
      if (this.t >= this.LAND_AT && !this.landed) { this.landed = true; this.land(w, p); }
      if (this.t >= this.JUMP) { this.state = 0; this.timer = this.enraged() ? 25 : 50; }
    }
    if (p.alive && this.lift < 4 && this.overlaps(p)) p.hurt(w, this.contactDamage, this.x, this.y);
  }

  land(w, p) {
    w.shake = 16; Audio_.play('explode');
    w.effect('SMOKE', this.x - 40, this.y + 10); w.effect('SMOKE', this.x + 40, this.y + 10);
    if (Math.hypot(p.x - this.x, p.y - this.y) < 105) p.hurt(w, 18, this.x, this.y);
    if (this.enraged()) {
      for (let i = 0; i < 8; i++) {
        const a = i * Math.PI / 4 + 0.2;
        w.projectiles.push(Projectile.enemyShot(ShotKind.WATER, this.x, this.y, Math.cos(a), Math.sin(a)));
      }
    }
  }

  spawnMinions(w) {
    Audio_.play('boss_roar');
    w.text(this.x, this.y - 70, 'Slime con!', 'rgb(150,220,255)');
    for (let s = -1; s <= 1; s += 2) {
      const e = new Enemy(EnemyType.SLIME_B, this.x + s * 70, this.y + 20);
      w.effect('SMOKE', e.x, e.y);
      w.mobs.push(e);
    }
  }

  render(g, offY) {
    let img = this.state === 0 ? this.idleF[Math.floor(this.t / 10) % this.idleF.length]
      : this.jumpF[Math.min(this.jumpF.length - 1, Math.floor(this.t / 4))];
    if (this.flash > 0 && Math.floor(this.flash / 2) % 2 === 0) img = Assets.whiten(img);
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
    this.hp = this.maxHp = 650; this.contactDamage = 14; this.scoreValue = 600;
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

    switch (this.st) {
      case 'CHASE':
        if (Math.abs(dx) > 8) this.facing = dx < 0 ? -1 : 1;
        this.moveBy(w, ux * spd, uy * spd);
        if (--this.timer <= 0) this.pickAttack(dist);
        break;
      case 'SLASH_WIND':
        if (--this.timer <= 0) this.enter('SLASH', 20);
        break;
      case 'SLASH':
        if (!this.hitDone && this.t >= 6) {
          this.hitDone = true;
          Audio_.play('slash');
          w.effect('CUT', this.x + this.facing * 60, this.y);
          if (Math.hypot(p.x - (this.x + this.facing * 40), p.y - this.y) < 120) p.hurt(w, 22, this.x, this.y);
        }
        if (--this.timer <= 0) this.enter('CHASE', this.enraged() ? 50 : 80);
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
        if (!this.hitDone && this.overlaps(p)) { this.hitDone = true; p.hurt(w, 26, this.x, this.y); }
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
        if (this.timer <= 0) this.enter('CHASE', 70);
        break;
    }
    if (p.alive && this.st !== 'CHARGE' && this.overlaps(p)) p.hurt(w, this.contactDamage, this.x, this.y);
  }

  pickAttack(dist) {
    this.attacks++;
    Audio_.play('alert');
    if (this.enraged() && this.attacks % 3 === 0) this.enter('RING', 50);
    else if (dist < 140) this.enter('SLASH_WIND', 28);
    else this.enter('CHARGE_WIND', 38);
  }

  render(g, offY) {
    let img, shakeX = 0;
    const R = this.facing > 0;
    switch (this.st) {
      case 'SLASH': img = (R ? this.atkR : this.atkL)[Math.min(3, Math.floor(this.t / 5))]; break;
      case 'CHARGE': img = (R ? this.chgR : this.chgL)[Math.floor(this.t / 6) % 3]; break;
      case 'CHARGE_WIND': case 'SLASH_WIND':
        img = this.walk[0]; shakeX = Math.floor(this.t / 2) % 2 === 0 ? 2 : -2; break;
      default: img = this.walk[Math.floor(this.t / 8) % this.walk.length];
    }
    const warn = (this.st === 'CHARGE_WIND' || this.st === 'SLASH_WIND' || this.st === 'RING') && Math.floor(this.t / 3) % 2 === 0;
    if ((this.flash > 0 && Math.floor(this.flash / 2) % 2 === 0) || warn) img = Assets.whiten(img);
    g.fillStyle = 'rgba(0,0,0,0.35)';
    g.beginPath(); g.ellipse(this.x, offY + this.y + 22, 50, 10, 0, 0, Math.PI * 2); g.fill();
    g.drawImage(img, Math.round(this.x - img.width / 2 + shakeX), Math.round(offY + this.y - img.height / 2 - 6));
  }
}

// ---------- Player ----------
class Player extends Entity {
  constructor(skin, hp, x, y) {
    super();
    this.x = x; this.y = y; this.hp = hp; this.hw = this.hh = 7;
    this.dead = false; this.deathTicks = 0; this.tripleTicks = 0; this.dashCd = 0; this.invuln = 0;
    this.walk = Assets.playerWalk(skin); this.idle = Assets.playerIdle(skin); this.deadImg = Assets.playerDead(skin);
    this.facing = DOWN; this.animTick = 0; this.dashTicks = 0; this.dashX = 0; this.dashY = 0;
    this.shootCd = 0; this.hazardCd = 0; this.kx = 0; this.ky = 0;
  }

  update(w) {
    if (this.dead) { this.deathTicks++; return; }
    const inp = Game.input;
    const SPEED = 2.7, DASH_SPEED = 8.0, DASH_TICKS = 10, DASH_CD = 55, SHOOT_CD = 14;
    if (this.invuln > 0) this.invuln--;
    if (this.dashCd > 0) this.dashCd--;
    if (this.shootCd > 0) this.shootCd--;
    if (this.tripleTicks > 0) this.tripleTicks--;

    let ix = (inp.right() ? 1 : 0) - (inp.left() ? 1 : 0);
    let iy = (inp.downKey() ? 1 : 0) - (inp.up() ? 1 : 0);
    let len = Math.hypot(ix, iy);
    let moving = len > 0;
    if (moving) { ix /= len; iy /= len; }
    const mv = inp.moveVec();
    if (mv && mv.len > 0.18) {
      const l = Math.hypot(mv.x, mv.y);
      ix = mv.x / l; iy = mv.y / l; moving = true;
    }

    const dashKey = inp.wasPressed('Space') || inp.wasPressed('ShiftLeft') || inp.wasPressed('ShiftRight') || inp.dashTap;
    if (dashKey && this.dashCd <= 0 && this.dashTicks <= 0) {
      const d = moving ? [ix, iy] : FACE_DIRS[this.facing];
      this.dashX = d[0]; this.dashY = d[1];
      this.dashTicks = DASH_TICKS; this.dashCd = DASH_CD;
      this.invuln = Math.max(this.invuln, DASH_TICKS + 4);
      Audio_.play('dash');
    }

    if (this.dashTicks > 0) {
      this.dashTicks--;
      this.step(w, this.dashX * DASH_SPEED, this.dashY * DASH_SPEED);
      if (this.dashTicks % 3 === 0) w.effect('SMOKE', this.x, this.y + 6);
    } else this.step(w, ix * SPEED, iy * SPEED);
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
      firing = true; aimX = inp.mouseX - this.x; aimY = inp.mouseY - HUD_H - this.y;
    }
    if (firing) {
      this.facing = faceOf(aimX, aimY);
      if (this.shootCd <= 0 && this.dashTicks <= 0) this.throwShuriken(w, aimX, aimY, SHOOT_CD);
    } else if (moving) this.facing = faceOf(ix, iy);

    if (moving || this.dashTicks > 0) this.animTick++; else this.animTick = 0;

    if (w.level.hazardAt(this.x, this.y + 4) && this.dashTicks <= 0) {
      if (--this.hazardCd <= 0) { this.hazardCd = 30; this.hurt(w, 6, this.x, this.y); }
    } else this.hazardCd = 0;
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

  throwShuriken(w, aimX, aimY, cd) {
    this.shootCd = cd;
    const a = Math.atan2(aimY, aimX), dmg = 14;
    w.projectiles.push(Projectile.shuriken(this.x, this.y, Math.cos(a), Math.sin(a), dmg));
    if (this.tripleTicks > 0) {
      w.projectiles.push(Projectile.shuriken(this.x, this.y, Math.cos(a - 0.25), Math.sin(a - 0.25), dmg));
      w.projectiles.push(Projectile.shuriken(this.x, this.y, Math.cos(a + 0.25), Math.sin(a + 0.25), dmg));
    }
    Audio_.play('throw');
  }

  hurt(w, dmg, fromX, fromY) {
    if (this.dead || this.invuln > 0) return false;
    this.hp -= dmg; this.invuln = 55;
    const d = Math.hypot(this.x - fromX, this.y - fromY);
    if (d > 0.5) { this.kx = (this.x - fromX) / d * 3.5; this.ky = (this.y - fromY) / d * 3.5; }
    w.shake = 10;
    w.text(this.x, this.y - 18, '-' + dmg, 'rgb(255,90,90)');
    Audio_.play('player_hurt');
    if (this.hp <= 0) { this.hp = 0; this.dead = true; w.effect('EXPLOSION', this.x, this.y); }
    return true;
  }

  heal(w, amount) {
    const before = this.hp;
    this.hp = Math.min(MAX_HP, this.hp + amount);
    w.text(this.x, this.y - 18, '+' + (this.hp - before), 'rgb(120,255,140)');
    Audio_.play('heal');
  }

  dashCooldownFraction() { return this.dashCd <= 0 ? 1 : 1 - this.dashCd / 55; }

  render(g, offY) {
    const dx = (this.x | 0) - 16, dy = offY + (this.y | 0) - 22;
    g.fillStyle = 'rgba(0,0,0,0.31)';
    g.beginPath(); g.ellipse(this.x, offY + this.y + 6, 10, 4, 0, 0, Math.PI * 2); g.fill();
    if (this.dead) { g.drawImage(this.deadImg, dx, dy + 8); return; }
    if (this.invuln > 0 && this.dashTicks <= 0 && Math.floor(this.invuln / 4) % 2 === 0) return;
    let img = this.animTick > 0 ? this.walk[this.facing][Math.floor(this.animTick / 7) % 4] : this.idle[this.facing];
    if (this.dashTicks > 0) img = Assets.tint(img, 0.8, 0.9, 1.4);
    g.drawImage(img, dx, dy);
  }
}
