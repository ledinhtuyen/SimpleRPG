package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import game.core.Run;
import game.world.Level;

/** Toàn bộ thế giới của một ải: bản đồ + mọi thực thể. */
public class World {
	public final Level level;
	public final Run run;
	public final Random rnd = new Random();
	public Player player;

	public final List<Mob> mobs = new ArrayList<Mob>();
	public final List<Projectile> projectiles = new ArrayList<Projectile>();
	public final List<Pickup> pickups = new ArrayList<Pickup>();
	/** Hiệu ứng + chữ nổi. */
	public final List<Entity> fx = new ArrayList<Entity>();
	public int shake;

	private final List<Entity> drawList = new ArrayList<Entity>();
	private static final Comparator<Entity> BY_DEPTH = new Comparator<Entity>() {
		public int compare(Entity a, Entity b) {
			return Double.compare(a.depth(), b.depth());
		}
	};

	public World(Level level, Run run) {
		this.level = level;
		this.run = run;
	}

	public void text(double x, double y, String s, Color c) {
		fx.add(new FloatText(x, y, s, c));
	}

	public void effect(Effect.Kind k, double x, double y) {
		fx.add(new Effect(k, x, y));
	}

	public void dropLoot(double x, double y, boolean boss) {
		if (boss) {
			for (int i = 0; i < 8; i++)
				pickups.add(new Pickup(Pickup.Kind.COIN, x + rnd.nextInt(80) - 40, y + rnd.nextInt(60) - 30));
			pickups.add(new Pickup(Pickup.Kind.ONIGIRI, x - 24, y + 24));
			pickups.add(new Pickup(Pickup.Kind.HEART, x + 24, y + 24));
			return;
		}
		double r = rnd.nextDouble();
		if (r < 0.50)
			pickups.add(new Pickup(Pickup.Kind.COIN, x, y));
		else if (r < 0.60)
			pickups.add(new Pickup(Pickup.Kind.HEART, x, y));
		else if (r < 0.64)
			pickups.add(new Pickup(Pickup.Kind.ONIGIRI, x, y));
		else if (r < 0.69)
			pickups.add(new Pickup(Pickup.Kind.GEM, x, y));
	}

	public int liveMobs() {
		int n = 0;
		for (Mob m : mobs)
			if (m.alive)
				n++;
		return n;
	}

	public Mob boss() {
		for (Mob m : mobs)
			if (m.alive && m.isBoss())
				return m;
		return null;
	}

	public void update() {
		if (shake > 0)
			shake--;
		level.update();
		player.update(this);
		for (int i = 0; i < mobs.size(); i++)
			mobs.get(i).update(this);
		for (int i = 0; i < projectiles.size(); i++)
			projectiles.get(i).update(this);
		for (int i = 0; i < pickups.size(); i++)
			pickups.get(i).update(this);
		for (int i = 0; i < fx.size(); i++)
			fx.get(i).update(this);
		separate();
		prune(mobs);
		prune(projectiles);
		prune(pickups);
		prune(fx);
	}

	private static void prune(List<? extends Entity> l) {
		for (Iterator<? extends Entity> it = l.iterator(); it.hasNext();)
			if (!it.next().alive)
				it.remove();
	}

	/** Đẩy các con quái đang chồng lên nhau ra xa một chút. */
	private void separate() {
		for (int i = 0; i < mobs.size(); i++) {
			Mob a = mobs.get(i);
			if (!a.targetable() || a.isBoss())
				continue;
			for (int j = i + 1; j < mobs.size(); j++) {
				Mob b = mobs.get(j);
				if (!b.targetable() || b.isBoss())
					continue;
				double dx = b.x - a.x, dy = b.y - a.y, d = Math.hypot(dx, dy);
				double min = 18;
				if (d < min && d > 0.001) {
					double push = (min - d) * 0.15;
					a.nudge(this, -dx / d * push, -dy / d * push);
					b.nudge(this, dx / d * push, dy / d * push);
				}
			}
		}
	}

	public void render(Graphics2D g, int offY) {
		int sx = 0, sy = 0;
		if (shake > 0) {
			sx = rnd.nextInt(5) - 2;
			sy = rnd.nextInt(5) - 2;
			g.translate(sx, sy);
		}
		level.render(g, offY);
		drawList.clear();
		drawList.add(player);
		drawList.addAll(mobs);
		drawList.addAll(projectiles);
		drawList.addAll(pickups);
		drawList.addAll(fx);
		Collections.sort(drawList, BY_DEPTH);
		for (Entity e : drawList)
			e.render(g, offY);
		if (shake > 0)
			g.translate(-sx, -sy);
	}
}
