package game.entity;

import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;

import game.gfx.Vfx;

/** Phi đao bay ra rồi quay về người chơi, chém quái cả hai chiều. */
public class Boomerang extends Entity {
	private final double dx, dy, damage, range;
	private double speed, dist;
	private boolean out = true;
	private int tick, life = 400;
	private final Map<Mob, Integer> hitAt = new HashMap<Mob, Integer>();

	public Boomerang(double x, double y, double dirX, double dirY, int damage, double range, boolean evo) {
		this.x = x;
		this.y = y;
		hw = hh = 11;
		double l = Math.hypot(dirX, dirY);
		if (l == 0)
			l = 1;
		dx = dirX / l;
		dy = dirY / l;
		this.damage = damage;
		this.range = range;
		speed = evo ? 6.4 : 5.4;
	}

	@Override
	public void update(World w) {
		tick++;
		Player p = w.player;
		if (out) {
			x += dx * speed;
			y += dy * speed;
			dist += speed;
			if (dist >= range || w.level.solidAt(x, y))
				out = false;
		} else {
			double ax = p.x - x, ay = p.y - y, d = Math.hypot(ax, ay);
			if (d == 0)
				d = 1;
			speed = Math.min(9, speed + 0.12);
			x += ax / d * speed;
			y += ay / d * speed;
			if (d < 14) {
				alive = false;
				return;
			}
		}
		if (--life <= 0) {
			alive = false;
			return;
		}
		for (int index = 0; index < w.mobs.size(); index++) {
			Mob m = w.mobs.get(index);
			if (!m.targetable() || !overlaps(m))
				continue;
			Integer until = hitAt.get(m);
			if (until != null && until > tick)
				continue;
			hitAt.put(m, tick + 22);
			w.hit(m, (int) damage, dx, dy, true, true);
			w.vfx("shuriken_hit", m.x, m.y, 0.9);
		}
	}

	@Override
	public void render(Graphics2D g, int offY) {
		Vfx.draw(g, "shuriken", Vfx.frameAt("shuriken", tick), x, offY + y, 1.7, tick * 0.5);
	}

	@Override
	public double depth() {
		return y + 200;
	}
}
