package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import game.core.Config;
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
	/** Chỉ số nội tại hiện tại (tính lại mỗi khung hình). */
	public Upgrades.Stats stats;
	/** Ải đã dọn xong: hút toàn bộ ngọc kinh nghiệm về người chơi. */
	public boolean xpVacuum;

	// bản đồ hướng đi (flow field) tới người chơi
	private static final int COLS = Config.COLS, ROWS = Config.ROWS, T = Config.TILE;
	private static final int[][] DIR8 = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }, { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } };
	private final short[] flow = new short[COLS * ROWS];
	private final int[] queue = new int[COLS * ROWS];
	private int flowKey = -1, flowTimer;

	private final List<Entity> drawList = new ArrayList<Entity>();
	private static final Comparator<Entity> BY_DEPTH = new Comparator<Entity>() {
		public int compare(Entity a, Entity b) {
			return Double.compare(a.depth(), b.depth());
		}
	};

	public World(Level level, Run run) {
		this.level = level;
		this.run = run;
		this.stats = Upgrades.stats(run);
	}

	/** Rơi ngọc kinh nghiệm (trùm rơi cả chùm). */
	public void dropXp(double x, double y, int v) {
		if (v >= 40) {
			for (int i = 0; i < 6; i++)
				pickups.add(new Pickup(Pickup.Kind.XP, x + rnd.nextInt(90) - 45, y + rnd.nextInt(70) - 35, 4));
			pickups.add(new Pickup(Pickup.Kind.XP, x, y, 20));
			return;
		}
		pickups.add(new Pickup(Pickup.Kind.XP, x + rnd.nextInt(9) - 4, y + rnd.nextInt(9) - 4, v));
	}

	// ---------- tìm đường theo bản đồ ----------
	/** BFS 8 hướng từ ô của người chơi; flow[ô] = số bước tới người chơi (-1: không tới được). */
	private void updateFlow() {
		int pc = (int) Math.floor(player.x / T), pr = (int) Math.floor(player.y / T), key = pc * 1000 + pr;
		if (key == flowKey && --flowTimer > 0)
			return;
		flowKey = key;
		flowTimer = 30; // tính lại khi người chơi sang ô khác, hoặc mỗi 0,5 giây (cổng mở/đóng)
		java.util.Arrays.fill(flow, (short) -1);
		if (pc < 0 || pr < 0 || pc >= COLS || pr >= ROWS)
			return;
		int h = 0, t = 0;
		flow[pc * ROWS + pr] = 0;
		queue[t++] = pc * ROWS + pr;
		while (h < t) {
			int i = queue[h++], c = i / ROWS, r = i % ROWS, d = flow[i] + 1;
			for (int[] dir : DIR8) {
				int dc = dir[0], dr = dir[1], nc = c + dc, nr = r + dr;
				if (level.isSolidCell(nc, nr))
					continue;
				if (dc != 0 && dr != 0 && (level.isSolidCell(c + dc, r) || level.isSolidCell(c, r + dr)))
					continue; // không cắt góc
				int j = nc * ROWS + nr;
				if (flow[j] >= 0)
					continue;
				flow[j] = (short) d;
				queue[t++] = j;
			}
		}
	}

	private int flowAt(int c, int r) {
		return (c < 0 || r < 0 || c >= COLS || r >= ROWS) ? -1 : flow[c * ROWS + r];
	}

	/** Số ô phải đi để tới người chơi (-1: không tới được). */
	public int flowDist(double x, double y) {
		return flowAt((int) Math.floor(x / T), (int) Math.floor(y / T));
	}

	/** Đường thẳng (x0,y0)->(x1,y1) không vướng vật cản (hộp nửa cạnh pad; pad=0: chỉ xét điểm). */
	public boolean lineClear(double x0, double y0, double x1, double y1, double pad) {
		int n = (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0) / 8);
		for (int i = 1; i < n; i++) {
			double x = x0 + (x1 - x0) * i / n, y = y0 + (y1 - y0) * i / n;
			if (pad > 0 ? level.blocked(x, y, pad, pad) : level.solidAt(x, y))
				return false;
		}
		return true;
	}

	/** Hướng đi (vector đơn vị) để quái m tới người chơi theo bản đồ, hoặc null nếu không có đường. */
	public double[] pathDir(Mob m) {
		Player p = player;
		if (lineClear(m.x, m.y, p.x, p.y, m.hw)) {
			double dx = p.x - m.x, dy = p.y - m.y, d = Math.max(1e-6, Math.hypot(dx, dy));
			return new double[] { dx / d, dy / d };
		}
		int c = (int) Math.floor(m.x / T), r = (int) Math.floor(m.y / T);
		int here = flowAt(c, r), bv = here < 0 ? Integer.MAX_VALUE : here, bc = 0, br = 0;
		boolean found = false;
		for (int[] dir : DIR8) {
			int dc = dir[0], dr = dir[1], v = flowAt(c + dc, r + dr);
			if (v < 0 || v >= bv)
				continue;
			if (dc != 0 && dr != 0 && (level.isSolidCell(c + dc, r) || level.isSolidCell(c, r + dr)))
				continue;
			bv = v;
			bc = c + dc;
			br = r + dr;
			found = true;
		}
		if (!found)
			return null;
		double dx = (bc + 0.5) * T - m.x, dy = (br + 0.5) * T - m.y, d = Math.max(1e-6, Math.hypot(dx, dy));
		return new double[] { dx / d, dy / d };
	}

	public void text(double x, double y, String s, Color c) {
		fx.add(new FloatText(x, y, s, c));
	}

	public void effect(Effect.Kind k, double x, double y) {
		fx.add(new Effect(k, x, y));
	}

	/** Hiệu ứng PVFX chạy một lần tại (x, y). */
	public void vfx(String name, double x, double y, double scale, float alpha) {
		fx.add(new VfxEffect(name, x, y, scale, alpha));
	}

	public void vfx(String name, double x, double y, double scale) {
		vfx(name, x, y, scale, 1f);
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
		stats = Upgrades.stats(run);
		player.update(this);
		updateFlow();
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

	/** Góc trên-trái của khung nhìn trong tọa độ thế giới (camera bám nhân vật). */
	public double camX, camY;
	private static BufferedImage fog;

	/** Lớp sương đen với một vòng sáng ở giữa (dựng một lần) - chỉ dùng trong hang. */
	private static BufferedImage fog(int vw, int vh) {
		if (fog == null) {
			fog = new BufferedImage(vw, vh, BufferedImage.TYPE_INT_ARGB);
			Graphics2D fg = fog.createGraphics();
			fg.setPaint(new RadialGradientPaint(new Point2D.Float(vw / 2f, vh / 2f), Config.FOG_R,
					new float[] { 0f, 0.42f, 0.72f, 1f },
					new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 0), new Color(4, 2, 14, 184),
							new Color(0, 0, 0, 255) }));
			fg.fillRect(0, 0, vw, vh);
			fg.dispose();
		}
		return fog;
	}

	/** Camera luôn ở giữa nhân vật; trong hang động chỉ thấy vòng sáng quanh người, ngoài rìa bản đồ là màu đen. */
	public void render(Graphics2D g, int offY) {
		int vw = Config.W, vh = Config.H - offY;
		camX = Math.round(player.x) - vw / 2.0;
		camY = Math.round(player.y) - vh / 2.0;
		int sx = 0, sy = 0;
		if (shake > 0) {
			sx = rnd.nextInt(5) - 2;
			sy = rnd.nextInt(5) - 2;
		}
		java.awt.Shape oldClip = g.getClip();
		java.awt.geom.AffineTransform oldTx = g.getTransform();
		g.clipRect(0, offY, vw, vh);
		g.setColor(Color.BLACK);
		g.fillRect(0, offY, vw, vh);
		g.translate((int) -camX + sx, (int) -camY + offY + sy);
		level.render(g, 0);
		drawList.clear();
		drawList.add(player);
		drawList.addAll(mobs);
		drawList.addAll(projectiles);
		drawList.addAll(pickups);
		drawList.addAll(fx);
		Collections.sort(drawList, BY_DEPTH);
		for (Entity e : drawList)
			e.render(g, 0);
		g.setTransform(oldTx);
		if (level.dark)
			g.drawImage(fog(vw, vh), 0, offY, null);
		g.setClip(oldClip);
	}
}
