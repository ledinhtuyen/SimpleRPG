package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.gfx.Assets;

/** Trùm cuối: chém vòng cung, lao thẳng, và bắn vòng đạn khi còn dưới nửa máu. */
public class RedSamurai extends Mob {
	private enum St {
		CHASE, SLASH_WIND, SLASH, CHARGE_WIND, CHARGE, DIZZY, RING, STOMP_WIND, STOMP
	}

	private static BufferedImage[] walk, atkR, atkL, chgR, chgL;

	private St st = St.CHASE;
	private int timer = 90;
	private int t;
	private int facing = 1; // 1 = phải, -1 = trái
	private double dirX, dirY;
	private boolean hitDone;
	private int attacks;
	private boolean combo, s66, s33;

	public RedSamurai(double x, double y) {
		this.x = x;
		this.y = y;
		hw = 34;
		hh = 28;
		hp = maxHp = 2600;
		contactDamage = 16;
		scoreValue = 600;
		if (walk == null) {
			String d = "actors/boss/GiantRedSamurai/";
			walk = Assets.frames(Assets.img(d + "Walk.png"), 96, 48, 0, 6, Assets.S);
			atkR = Assets.frames(Assets.img(d + "AttackRight.png"), 96, 96, 0, 4, Assets.S);
			atkL = Assets.frames(Assets.img(d + "AttackLeft.png"), 96, 96, 0, 4, Assets.S);
			chgR = Assets.frames(Assets.img(d + "ChargeRight.png"), 96, 96, 0, 3, Assets.S);
			chgL = Assets.frames(Assets.img(d + "ChargeLeft.png"), 96, 96, 0, 3, Assets.S);
		}
	}

	@Override
	public boolean isBoss() {
		return true;
	}

	@Override
	public String displayName() {
		return "Tướng Quân Quỷ Đỏ";
	}

	private boolean enraged() {
		return hp < maxHp / 2;
	}

	@Override
	public void update(World w) {
		t++;
		if (flash > 0)
			flash--;
		applyKnockback(w);
		Player p = w.player;
		double dx = p.x - x, dy = p.y - y, dist = Math.max(0.001, Math.hypot(dx, dy));
		double ux = dx / dist, uy = dy / dist;
		double spd = enraged() ? 1.5 : 1.15;
		if (!s66 && hp <= maxHp * 0.66) {
			s66 = true;
			summon(w);
		}
		if (!s33 && hp <= maxHp * 0.33) {
			s33 = true;
			summon(w);
		}

		switch (st) {
		case CHASE:
			if (Math.abs(dx) > 8)
				facing = dx < 0 ? -1 : 1;
			{
				double[] nav = w.pathDir(this);
				moveBy(w, (nav != null ? nav[0] : ux) * spd, (nav != null ? nav[1] : uy) * spd);
			}
			if (--timer <= 0)
				pickAttack(w, dist);
			break;
		case SLASH_WIND:
			if (--timer <= 0)
				enter(St.SLASH, 20);
			break;
		case SLASH:
			if (!hitDone && t >= 6) {
				hitDone = true;
				Audio.play("slash");
				w.effect(Effect.Kind.CUT, x + facing * 60, y);
				if (Math.hypot(p.x - (x + facing * 40), p.y - y) < 120)
					p.hurt(w, 22, x, y, "Tướng Quân Quỷ Đỏ");
			}
			if (--timer <= 0) {
				if (enraged() && !combo) { // chém liên hoàn
					combo = true;
					enter(St.SLASH_WIND, 12);
				} else {
					combo = false;
					enter(St.CHASE, enraged() ? 50 : 80);
				}
			}
			break;
		case STOMP_WIND:
			if (--timer <= 0)
				enter(St.STOMP, 24);
			break;
		case STOMP:
			if (!hitDone && t >= 4) {
				hitDone = true;
				w.shake = 22;
				Audio.play("explode");
				w.vfx("ring", x, y + 6, 4.2, 0.9f);
				w.effect(Effect.Kind.SMOKE, x - 50, y + 10);
				w.effect(Effect.Kind.SMOKE, x + 50, y + 10);
				if (Math.hypot(p.x - x, p.y - y) < 135)
					p.hurt(w, 24, x, y, "Tướng Quân Quỷ Đỏ");
				double off = w.rnd.nextDouble();
				for (int i = 0; i < 10; i++) {
					double a = off + i * Math.PI / 5;
					w.projectiles.add(Projectile.bossShot(x, y, Math.cos(a), Math.sin(a), 14));
				}
			}
			if (--timer <= 0)
				enter(St.CHASE, 60);
			break;
		case CHARGE_WIND:
			dirX = ux;
			dirY = uy;
			if (Math.abs(dx) > 8)
				facing = dx < 0 ? -1 : 1;
			if (--timer <= 0) {
				enter(St.CHARGE, 40);
				Audio.play("dash");
			}
			break;
		case CHARGE:
			if (!moveBy(w, dirX * 5.6, dirY * 5.6)) {
				w.shake = 14;
				Audio.play("explode");
				enter(St.DIZZY, 55);
				break;
			}
			if (!hitDone && overlaps(p)) {
				hitDone = true;
				p.hurt(w, 26, x, y, "Tướng Quân Quỷ Đỏ");
			}
			if (--timer <= 0)
				enter(St.DIZZY, 45);
			break;
		case DIZZY:
			if (--timer <= 0)
				enter(St.CHASE, 60);
			break;
		case RING:
			if (--timer == 20) {
				Audio.play("magic");
				double off = w.rnd.nextDouble();
				for (int i = 0; i < 12; i++) {
					double a = off + i * Math.PI / 6;
					w.projectiles.add(Projectile.bossShot(x, y, Math.cos(a), Math.sin(a), 14));
				}
			}
			if (enraged() && timer == 8) { // vòng đạn thứ hai lệch nhịp
				Audio.play("magic");
				for (int i = 0; i < 12; i++) {
					double a = i * Math.PI / 6 + Math.PI / 12;
					w.projectiles.add(Projectile.bossShot(x, y, Math.cos(a), Math.sin(a), 14));
				}
			}
			if (timer <= 0)
				enter(St.CHASE, 70);
			break;
		}

		if (p.alive && st != St.CHARGE && overlaps(p))
			p.hurt(w, contactDamage, x, y, "Tướng Quân Quỷ Đỏ");
	}

	private void enter(St s, int ticks) {
		st = s;
		timer = ticks;
		t = 0;
		hitDone = false;
	}

	/** Dịch chuyển ra sát người chơi rồi chém. */
	private void blinkStrike(World w) {
		Player p = w.player;
		for (int i = 0; i < 12; i++) {
			double a = w.rnd.nextDouble() * Math.PI * 2, nx = p.x + Math.cos(a) * 95, ny = p.y + Math.sin(a) * 95;
			if (blockedAt(w, nx, ny))
				continue;
			w.effect(Effect.Kind.SMOKE, x, y);
			x = nx;
			y = ny;
			w.effect(Effect.Kind.SMOKE, nx, ny);
			Audio.play("dash");
			break;
		}
		enter(St.SLASH_WIND, 24);
	}

	/** Gọi quân tiếp viện từ bóng tối. */
	private void summon(World w) {
		Audio.play("boss_roar");
		w.text(x, y - 70, "Quân tiếp viện!", new Color(255, 150, 120));
		EnemyType[] types = { EnemyType.SKULL, EnemyType.SPIRIT, EnemyType.SKULL_B, EnemyType.SPIRIT };
		for (int i = 0; i < 4; i++) {
			double a = i * Math.PI / 2 + 0.7;
			Enemy e = new Enemy(types[i], x + Math.cos(a) * 90, y + Math.sin(a) * 60);
			e.hunt = true;
			e.hpScale = 3;
			e.maxHp = e.hp = (int) Math.round(e.hp * e.hpScale);
			w.effect(Effect.Kind.SMOKE, e.x, e.y);
			w.mobs.add(e);
		}
	}

	private void pickAttack(World w, double dist) {
		attacks++;
		Audio.play("alert");
		if (enraged() && attacks % 3 == 0)
			enter(St.RING, 50);
		else if (attacks % 5 == 0)
			enter(St.STOMP_WIND, 40);
		else if (dist > 200 && attacks % 4 == 1)
			blinkStrike(w);
		else if (dist < 140)
			enter(St.SLASH_WIND, 28);
		else
			enter(St.CHARGE_WIND, 38);
	}

	@Override
	public void render(Graphics2D g, int offY) {
		if (st == St.SLASH_WIND) danger(g, x + facing * 40, offY + y, 120, 0, 0);
		if (st == St.STOMP_WIND) danger(g, x, offY + y, 135, 0, 0);
		if (st == St.CHARGE_WIND) danger(g, x, offY + y, (int) hw + 7, dirX, dirY);
		BufferedImage img;
		int shakeX = 0;
		switch (st) {
		case SLASH:
			img = (facing > 0 ? atkR : atkL)[Math.min(3, t / 5)];
			break;
		case STOMP:
			img = (facing > 0 ? atkR : atkL)[Math.min(3, t / 5)];
			break;
		case CHARGE:
			img = (facing > 0 ? chgR : chgL)[(t / 6) % 3];
			break;
		case CHARGE_WIND:
		case SLASH_WIND:
		case STOMP_WIND:
			img = walk[0];
			shakeX = (t / 2) % 2 == 0 ? 2 : -2;
			break;
		default:
			img = walk[(t / 8) % walk.length];
		}
		boolean warn = (st == St.CHARGE_WIND || st == St.SLASH_WIND || st == St.STOMP_WIND || st == St.RING) && (t / 3) % 2 == 0;
		if (flash > 0 && (flash / 2) % 2 == 0 || warn)
			img = Assets.whiten(img);
		g.setColor(new Color(0, 0, 0, 90));
		g.fillOval((int) x - 50, offY + (int) y + 12, 100, 20);
		g.drawImage(img, (int) x - img.getWidth() / 2 + shakeX, offY + (int) y - img.getHeight() / 2 - 6, null);
	}
}
