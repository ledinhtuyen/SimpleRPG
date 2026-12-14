package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;

import game.audio.Audio;

/** Sinh vật có máu, bị phi tiêu trúng, gây sát thương khi chạm: quái thường và trùm. */
public abstract class Mob extends Entity {
	public int root, freeze, chill, burn;
	public int hp, maxHp;

	protected void danger(Graphics2D g, double cx, double cy, int radius, double dx, double dy) {
		Graphics2D layer = (Graphics2D) g.create();
		layer.translate(cx, cy);
		boolean line = dx != 0 || dy != 0;
		layer.rotate(Math.atan2(dy, dx));
		java.awt.Shape zone = line ? new java.awt.Rectangle(0, -radius, 224, radius * 2)
				: new java.awt.geom.Ellipse2D.Double(-radius, -radius, radius * 2, radius * 2);
		layer.setColor(new Color(255, 53, 41, 66));
		layer.fill(zone);
		layer.setStroke(new java.awt.BasicStroke(3));
		layer.setColor(new Color(0xff935a));
		layer.draw(zone);
		layer.dispose();
	}
	public int contactDamage;
	public int scoreValue;
	public boolean flying;
	public int spawnTimer; // >0: đang hiện hình, chưa tính là tồn tại
	protected int flash;
	protected double kx, ky; // vận tốc bị đẩy lùi

	public boolean isBoss() {
		return false;
	}

	public String displayName() {
		return "";
	}

	public boolean targetable() {
		return alive && spawnTimer <= 0;
	}

	public void damage(World w, int dmg, double dirX, double dirY) {
		damage(w, dmg, dirX, dirY, true);
	}

	/** provoke=false: đòn từ vũ khí tự động (hào quang, hỏa cầu) không khiến quái phản đòn. */
	public void damage(World w, int dmg, double dirX, double dirY, boolean provoke) {
		damage(w, dmg, dirX, dirY, provoke, false);
	}

	/** crit=true: đòn chí mạng (hiện số vàng). */
	public void damage(World w, int dmg, double dirX, double dirY, boolean provoke, boolean crit) {
		if (!targetable())
			return;
		w.run.totalDamage += Math.min(hp, dmg);
		hp -= dmg;
		if (crit || isBoss()) w.vfx("hit_spark", x, y, crit ? 0.9 : 0.5, 0.85f);
		flash = 8;
		double len = Math.max(0.001, Math.hypot(dirX, dirY));
		double kb = isBoss() ? 0.6 : 3.2;
		kx = dirX / len * kb;
		ky = dirY / len * kb;
		w.text(x, y - hh - 6, crit ? dmg + "!" : String.valueOf(dmg), crit ? new Color(255, 220, 60) : Color.WHITE);
		Audio.play(isBoss() ? "boss_hit" : "enemy_hit");
		if (hp <= 0)
			die(w);
	}

	protected void die(World w) {
		alive = false;
		w.effect(Effect.Kind.EXPLOSION, x, y);
		w.dropLoot(x, y, isBoss());
		w.dropXp(x, y, isBoss() ? 40 : Math.max(1, (int) Math.round(scoreValue / 8.0)));
		w.run.score += scoreValue;
		w.run.kills++;
		if (w.run.skin == 0 && w.run.kills % 10 == 0 && !w.player.dead)
			w.player.heal(w, (int) Math.round(w.player.maxHp * .02), true);
		w.text(x, y - 24, "+" + scoreValue, new Color(255, 230, 120));
		Audio.play("explode");
		w.shake = isBoss() ? 30 : 6;
		if (!w.burstActive && w.stats.burst > 0 && w.rnd.nextDouble() * 100 < w.stats.burst) {
			w.burstActive = true;
			w.vfx("nova", x, y, 1.45, 0.85f);
			for (int index = 0; index < w.mobs.size(); index++) {
				Mob m = w.mobs.get(index);
				double dx = m.x - x, dy = m.y - y;
				if (m.targetable() && Math.hypot(dx, dy) <= 90)
					m.damage(w, 20, dx, dy, false);
			}
			w.burstActive = false;
		}
	}

	/** Di chuyển có va chạm theo từng trục; trả về true nếu nhích được. */
	protected boolean moveBy(World w, double dx, double dy) {
		if (root > 0 || freeze > 0) return false;
		if (chill > 0) { dx *= .6; dy *= .6; }
		boolean moved = false;
		if (dx != 0 && !hit(w, x + dx, y)) {
			x += dx;
			moved = true;
		}
		if (dy != 0 && !hit(w, x, y + dy)) {
			y += dy;
			moved = true;
		}
		return moved;
	}

	protected boolean blockedAt(World w, double nx, double ny) {
		return hit(w, nx, ny);
	}

	private boolean hit(World w, double nx, double ny) {
		return flying ? w.level.wallBlocked(nx, ny, hw, hh) : w.level.blocked(nx, ny, hw, hh);
	}

	void nudge(World w, double dx, double dy) {
		moveBy(w, dx, dy);
	}

	protected void applyKnockback(World w) {
		if (Math.abs(kx) > 0.05 || Math.abs(ky) > 0.05) {
			moveBy(w, kx, ky);
			kx *= 0.82;
			ky *= 0.82;
		}
	}
}
