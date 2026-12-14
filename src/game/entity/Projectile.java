package game.entity;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import game.audio.Audio;
import game.gfx.Anim;
import game.gfx.Assets;

/** Phi tiêu của người chơi hoặc đạn của quái. */
public class Projectile extends Entity {
	public final boolean fromPlayer;
	public final int damage;
	private double vx, vy;
	private Mob target;
	private int life;
	private final Anim anim;
	private final boolean spin;
	private int tick;
	private double angle;
	/** Số quái còn xuyên qua được. */
	public int pierce;
	/** Đạn quái làm chậm người chơi chừng này tick khi trúng. */
	public int slow;
	// vẽ bằng hiệu ứng PVFX (nếu có) và hiệu ứng khi trúng quái
	private String vfx, hitFx;
	private double vscale = 1, hitScale = 1;
	private HashSet<Mob> hitSet;
	private static final Map<String, BufferedImage[]> cache = new HashMap<String, BufferedImage[]>();

	private Projectile(boolean fromPlayer, double x, double y, double dirX, double dirY, double speed, int damage,
			String sprite, int frameW, int frameH, int count, boolean spin, int life) {
		this.fromPlayer = fromPlayer;
		this.x = x;
		this.y = y;
		this.hw = this.hh = fromPlayer ? 8 : 9;
		double len = Math.max(0.0001, Math.hypot(dirX, dirY));
		vx = dirX / len * speed;
		vy = dirY / len * speed;
		this.damage = damage;
		this.spin = spin;
		this.life = life;
		this.angle = Math.atan2(vy, vx);
		BufferedImage[] f = cache.get(sprite);
		if (f == null) {
			f = Assets.frames(Assets.img("fx/" + sprite), frameW, frameH, 0, count, Assets.S);
			cache.put(sprite, f);
		}
		anim = new Anim(f, 6, true);
	}

	public static Projectile shuriken(double x, double y, double dx, double dy, int damage) {
		Projectile p = new Projectile(true, x, y, dx, dy, 9.0, damage, "Shuriken.png", 16, 16, 2, true, 70);
		p.vfx = "shuriken";
		p.vscale = 1.15;
		p.hitFx = "shuriken_hit";
		p.hitScale = 1.1;
		return p;
	}

	public static Projectile kunai(double x, double y, Mob target, int damage, boolean evo) {
		Projectile p = new Projectile(true, x, y, target.x - x, target.y - y, evo ? 9.5 : 8.5, damage, "Kunai.png", 14, 5, 1, false, 80);
		p.target = target;
		if (evo) {
			p.pierce = 1;
			p.vfx = "ice_shard";
			p.vscale = 0.8;
			p.hitFx = "ice_hit";
			p.hitScale = 0.9;
		} else {
			p.hitFx = "hit_spark";
			p.hitScale = 0.6;
		}
		return p;
	}

	public static Projectile ranged(double x, double y, double angle, int damage, double range, String sprite,
			int speed, int pierce) {
		Projectile p = new Projectile(true, x, y, Math.cos(angle), Math.sin(angle), speed, damage, sprite,
				16, 16, 1, false, 1 + (int) Math.ceil(range / speed));
		p.pierce = pierce;
		return p;
	}

	public static Projectile enemyShot(ShotKind k, double x, double y, double dx, double dy) {
		Projectile p = new Projectile(false, x, y, dx, dy, k.speed, k.damage, k.sprite, 16, 16, 4, false, 240);
		p.slow = k.slow;
		return p;
	}

	public static Projectile bossShot(double x, double y, double dx, double dy, int damage) {
		return new Projectile(false, x, y, dx, dy, 3.4, damage, "EnergyBall.png", 16, 16, 4, false, 260);
	}

	@Override
	public void update(World w) {
		tick++;
		anim.update();
		if (target != null && target.targetable()) {
			double speed = Math.hypot(vx, vy);
			angle = Math.atan2(target.y - y, target.x - x);
			vx = Math.cos(angle) * speed;
			vy = Math.sin(angle) * speed;
		}
		x += vx;
		y += vy;
		if (--life <= 0 || w.level.solidAt(x, y)) {
			if (w.level.solidAt(x, y) && fromPlayer)
				Audio.play("hit");
			alive = false;
			return;
		}
		if (fromPlayer) {
			for (int index = 0; index < w.mobs.size(); index++) {
				Mob m = w.mobs.get(index);
				if (m.targetable() && overlaps(m) && !(hitSet != null && hitSet.contains(m))) {
					w.hit(m, damage, vx, vy, true);
					if (hitFx != null)
						w.vfx(hitFx, x, y, hitScale);
					if (pierce > 0) {
						pierce--;
						if (hitSet == null)
							hitSet = new HashSet<Mob>();
						hitSet.add(m);
						if (target != null) {
							target = null;
							double near = 160;
							for (Mob next : w.mobs) {
								double d = Math.hypot(next.x - x, next.y - y);
								if (next.targetable() && !hitSet.contains(next) && d <= near) {
									target = next;
									near = d;
								}
							}
							if (target == null) alive = false;
							return;
						}
					} else {
						alive = false;
						return;
					}
				}
			}
		} else {
			Player p = w.player;
			if (p.alive && overlaps(p)) {
				double scale = w.run.loops > 0 || w.run.stage > 1 ? 1 : w.run.stage == 0 ? 0.7 : 0.85;
				if (p.hurt(w, (int) Math.round(damage * scale), x - vx, y - vy, "Đạn của quái")) {
					alive = false;
					if (slow > 0)
						p.slow = Math.max(p.slow, slow);
				}
			}
		}
	}

	@Override
	public void render(Graphics2D g, int offY) {
		if (vfx != null) {
			game.gfx.Vfx.draw(g, vfx, game.gfx.Vfx.frameAt(vfx, tick), x, offY + y, vscale, angle);
			return;
		}
		BufferedImage f = anim.frame();
		AffineTransform old = g.getTransform();
		g.translate(x, offY + y);
		g.rotate(spin ? tick * 0.5 : angle);
		g.drawImage(f, -f.getWidth() / 2, -f.getHeight() / 2, null);
		g.setTransform(old);
	}
}
