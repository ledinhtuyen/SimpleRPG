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
	boolean burstActive;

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
	/** Bật khi dọn xong ải: hiện mũi tên nháy chỉ đường tới cổng ra. */
	public boolean guide;
	private short[] exitFlow;
	private double[][] guidePts = new double[0][];
	private int guideTimer;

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

	/** BFS 8 hướng từ ô trong cổng ra (dựng một lần) - dùng cho mũi tên chỉ đường. */
	private void buildExitFlow() {
		int[] ei = level.exit.innerCell();
		short[] f = new short[COLS * ROWS];
		java.util.Arrays.fill(f, (short) -1);
		int[] q = new int[COLS * ROWS];
		int h = 0, t = 0;
		f[ei[0] * ROWS + ei[1]] = 0;
		q[t++] = ei[0] * ROWS + ei[1];
		while (h < t) {
			int i = q[h++], c = i / ROWS, r = i % ROWS, d = f[i] + 1;
			for (int[] dir : DIR8) {
				int dc = dir[0], dr = dir[1], nc = c + dc, nr = r + dr;
				if (level.isSolidCell(nc, nr))
					continue;
				if (dc != 0 && dr != 0 && (level.isSolidCell(c + dc, r) || level.isSolidCell(c, r + dr)))
					continue;
				int j = nc * ROWS + nr;
				if (f[j] >= 0)
					continue;
				f[j] = (short) d;
				q[t++] = j;
			}
		}
		exitFlow = f;
	}

	/** Đường đi từ người chơi tới cổng ra, lấy mẫu mỗi ~60px: chỉ gồm đoạn PHÍA TRƯỚC người chơi. */
	private void updateGuide() {
		if (exitFlow == null)
			buildExitFlow();
		if (--guideTimer > 0)
			return;
		guideTimer = 6;
		short[] f = exitFlow;
		int c = (int) Math.floor(player.x / T), r = (int) Math.floor(player.y / T);
		List<double[]> pts = new ArrayList<double[]>();
		pts.add(new double[] { player.x, player.y });
		for (int n = 0; n < 400; n++) {
			if (c < 0 || r < 0 || c >= COLS || r >= ROWS)
				break;
			int here = f[c * ROWS + r];
			if (here <= 0)
				break;
			int bc = -1, br = -1, bv = here;
			for (int[] dir : DIR8) {
				int dc = dir[0], dr = dir[1], nc = c + dc, nr = r + dr;
				if (nc < 0 || nr < 0 || nc >= COLS || nr >= ROWS)
					continue;
				int v = f[nc * ROWS + nr];
				if (v < 0 || v >= bv)
					continue;
				if (dc != 0 && dr != 0 && (level.isSolidCell(c + dc, r) || level.isSolidCell(c, r + dr)))
					continue;
				bv = v;
				bc = nc;
				br = nr;
			}
			if (bc < 0)
				break;
			c = bc;
			r = br;
			pts.add(new double[] { (c + 0.5) * T, (r + 0.5) * T });
		}
		pts.add(new double[] { level.exit.cx(), level.exit.cy() });
		List<double[]> out = new ArrayList<double[]>();
		double acc = 70; // bỏ ~70px đầu để mũi tên không đè lên nhân vật
		for (int i = 1; i < pts.size(); i++) {
			double ax = pts.get(i - 1)[0], ay = pts.get(i - 1)[1], bx = pts.get(i)[0], by = pts.get(i)[1];
			double seg = Math.hypot(bx - ax, by - ay);
			if (seg < 0.01)
				continue;
			while (acc <= seg) {
				out.add(new double[] { ax + (bx - ax) * acc / seg, ay + (by - ay) * acc / seg, 0 });
				acc += 60;
			}
			acc -= seg;
		}
		for (int i = 0; i < out.size(); i++) {
			double[] a = out.get(i);
			double tx = i == out.size() - 1 ? level.exit.cx() : out.get(i + 1)[0];
			double ty = i == out.size() - 1 ? level.exit.cy() : out.get(i + 1)[1];
			a[2] = Math.atan2(ty - a[1], tx - a[0]);
		}
		guidePts = out.toArray(new double[0][]);
	}

	private void renderGuide(Graphics2D g) {
		double t = System.currentTimeMillis() / 1000.0, blink = 0.55 + 0.45 * Math.sin(t * 7);
		java.awt.geom.AffineTransform old = g.getTransform();
		java.awt.Composite oc = g.getComposite();
		java.awt.Stroke os = g.getStroke();
		int[] xs = { 16, -10, -3, -10 }, ys = { 0, -14, 0, 14 };
		for (int i = 0; i < guidePts.length; i++) {
			double[] a = guidePts[i];
			double wave = 0.5 + 0.5 * Math.sin(t * 6 - i * 0.7);
			float al = (float) Math.min(1, 0.4 + 0.6 * wave * blink + 0.1);
			g.setTransform(old);
			g.translate(a[0], a[1]);
			g.rotate(a[2]);
			g.setComposite(java.awt.AlphaComposite.SrcOver.derive(al));
			g.setColor(new Color(255, 240, 74));
			g.fillPolygon(xs, ys, 4);
			g.setColor(new Color(26, 15, 0));
			g.setStroke(new java.awt.BasicStroke(3.5f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
			g.drawPolygon(xs, ys, 4);
		}
		g.setTransform(old);
		g.setComposite(oc);
		g.setStroke(os);
	}

	/** Đòn của người chơi: có thể chí mạng (x1,8). */
	public void hit(Mob m, int dmg, double dx, double dy, boolean provoke) {
		hit(m, dmg, dx, dy, provoke, false);
	}

	public void hit(Mob m, int dmg, double dx, double dy, boolean provoke, boolean side) {
		int before = m.hp;
		boolean crit = false;
		if (stats.crit > 0 && rnd.nextDouble() < stats.crit) {
			dmg = (int) Math.round(dmg * 1.8);
			crit = true;
		}
		m.damage(this, dmg, dx, dy, provoke, crit);
		int actual = Math.max(0, before - Math.max(0, m.hp));
		if (side) run.sideDamage += actual;
		else run.mainDamage += actual;
		if (actual == 0) return;
		if (run.skin == 1 && !m.isBoss() && rnd.nextDouble() < .2) m.chill = 90;
		if (run.skin == 2 && crit) player.dashCd = Math.max(0, player.dashCd - 8);
		if (run.skin == 3) m.burn = 90;
		if (side) return;
		if (run.branch.equals("fanA") && !m.isBoss() && rnd.nextDouble() < .3) {
			m.freeze = Math.max(60, m.freeze);
			vfx("ice_hit", m.x, m.y, 0.8);
		}
		if (run.branch.equals("shurikenB")) {
			int count = 0;
			for (int i = 0; i < mobs.size() && count < 2; i++) {
				Mob next = mobs.get(i);
				if (next == m || !next.targetable() || Math.hypot(m.x - next.x, m.y - next.y) > 140) continue;
				vfx("strike", next.x, next.y, .5);
				next.damage(this, 10, 0, 0, false);
				count++;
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

	public void vfx(String name, double x, double y, double scale, float alpha, double angle) {
		fx.add(new VfxEffect(name, x, y, scale, alpha, angle));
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
		if (player != null && player.tripleTicks > 0)
			stats.dmg *= 1.3; // Cuồng nộ (ngọc vàng)
		player.update(this);
		updateFlow();
		if (guide)
			updateGuide();
		for (int i = 0; i < mobs.size(); i++) {
			Mob m = mobs.get(i);
			if (m.chill > 0) m.chill--;
			if (m.burn > 0 && --m.burn % 30 == 0 && m.targetable()) {
				vfx("fireball_hit", m.x, m.y, .45);
				m.damage(this, 4, 0, 0, false);
			}
			if (!m.alive) continue;
			if (m.freeze > 0) m.freeze--;
			else m.update(this);
			if (m.root > 0) m.root--;
			if (m.alive && (m.freeze + m.root) > 0 && (m.freeze + m.root) % 40 == 0)
				vfx(m.freeze > 0 ? "ice_hit" : "sanctuary", m.x, m.y, 0.65, 0.55f);
		}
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
		if (level.fireflies) {
			double t = run.times[run.stage] / 60.0;
			Color glow = new Color(224, 255, 98, 56), light = new Color(0xfaff98);
			for (int i = 0; i < 180; i++) {
				int x = 52 + i * 193 % ((COLS - 4) * T) + (int) (16 * Math.cos(t + i));
				int y = 52 + i * 109 % ((ROWS - 4) * T) + (int) (12 * Math.sin(t * 1.4 + i));
				g.setColor(glow);
				g.fillRect(x - 3, y - 3, 10, 10);
				g.setColor(light);
				g.fillRect(x, y, 4, 4);
			}
		}
		if (guide)
			renderGuide(g);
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
