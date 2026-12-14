package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;

import game.audio.Audio;

/** Mìn: nổ sau vài giây, gây sát thương diện rộng. */
public class Bomb extends Entity {
	private final int damage;
	private final double radius;
	private int fuse;
	private final int fuse0;
	private int tick;

	public Bomb(double x, double y, int damage, double radius, int fuse) {
		this.x = x;
		this.y = y;
		this.damage = damage;
		this.radius = radius;
		this.fuse = fuse0 = fuse;
	}

	@Override
	public void update(World w) {
		tick++;
		if (--fuse > 0)
			return;
		alive = false;
		for (int index = 0; index < w.mobs.size(); index++) {
			Mob m = w.mobs.get(index);
			if (m.targetable() && Math.hypot(m.x - x, m.y - y) < radius + m.hw)
				w.hit(m, damage, m.x - x, m.y - y, false, true);
		}
		w.effect(Effect.Kind.EXPLOSION, x, y);
		w.vfx("fireball_hit", x, y, radius / 36.0, 0.9f);
		w.shake = Math.max(w.shake, 6);
		Audio.play("explode");
	}

	@Override
	public void render(Graphics2D g, int offY) {
		double f = 1 - fuse / (double) fuse0;
		boolean blink = (tick / (fuse < 18 ? 3 : 6)) % 2 == 0;
		int cx = (int) x, cy = offY + (int) y, r = (int) radius, rf = (int) (radius * f);
		g.setColor(new Color(255, 90, 40, (int) (255 * (0.10 + 0.18 * f))));
		g.fillOval(cx - rf, cy - rf, rf * 2, rf * 2);
		g.setColor(new Color(255, 120, 60, 180));
		g.drawOval(cx - r, cy - r, r * 2, r * 2);
		g.setColor(new Color(34, 34, 34));
		g.fillOval(cx - 7, cy - 7, 14, 14);
		g.setColor(blink ? new Color(255, 64, 48) : new Color(255, 208, 64));
		g.fillOval(cx - 1, cy - 10, 6, 6);
		Stroke old = g.getStroke();
		g.setColor(Color.BLACK);
		g.drawOval(cx - 7, cy - 7, 14, 14);
		g.setStroke(old);
	}

	@Override
	public double depth() {
		return y - 100;
	}
}
