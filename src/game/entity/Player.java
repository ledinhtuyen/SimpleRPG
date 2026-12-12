package game.entity;

import game.gfx.Vfx;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import game.audio.Audio;
import game.core.Config;
import game.core.Game;
import game.core.Input;
import game.core.Run;
import game.gfx.Assets;

/**
 * Ninja do người chơi điều khiển: WASD di chuyển, chuột ném phi tiêu, Space/Shift lướt né. Ngoài ra mang các vũ
 * khí tự động có được khi lên cấp (kunai, hỏa cầu, hào quang, sấm sét).
 */
public class Player extends Entity {
	public static final int MAX_HP = Run.MAX_HP;
	private static final double SPEED = 2.7, DASH_SPEED = 8.0;
	private static final int DASH_TICKS = 10, DASH_COOLDOWN = 55;
	private static final int INVULN_TICKS = 55;

	public int hp, maxHp;
	public boolean dead;
	public int deathTicks;
	public int tripleTicks;
	public int dashCd;
	public int invuln;

	private final BufferedImage[][] walk;
	private final BufferedImage[] idle;
	private final BufferedImage dead_img;
	private int facing = Assets.DOWN;
	private double walkDist;
	private boolean stepping;
	private int dashTicks;
	private double dashX, dashY;
	private int shootCd;
	private int hazardCd;
	private double kx, ky;

	// trạng thái vũ khí tự động
	private int kunaiCd = 50, auraCd, thunderCd = 80, regenT, tick;
	private double orbitA;
	private final List<double[]> orbs = new ArrayList<double[]>();
	private final Map<Mob, Integer> orbitHit = new HashMap<Mob, Integer>();
	private int auraR;

	public Player(int skin, int hp, double x, double y, Run run) {
		this.x = x;
		this.y = y;
		this.maxHp = run != null ? Upgrades.stats(run).maxHp : MAX_HP;
		this.hp = Math.min(hp, maxHp);
		hw = hh = 7;
		walk = Assets.playerWalk(skin);
		idle = Assets.playerIdle(skin);
		dead_img = Assets.playerDead(skin);
	}

	/** Đang tự đi vào ải (bỏ qua điều khiển). */
	public boolean autoActive;
	private double autoX, autoY;
	private int autoStuck;

	/** Tự đi tới (x,y), bỏ qua điều khiển cho tới khi tới nơi. */
	public void walkTo(double tx, double ty) {
		autoX = tx;
		autoY = ty;
		autoActive = true;
		autoStuck = 0;
	}

	@Override
	public void update(World w) {
		if (dead) {
			deathTicks++;
			return;
		}
		tick++;
		Upgrades.Stats st = w.stats;
		maxHp = st.maxHp;
		Input in = Game.get().input;
		if (invuln > 0)
			invuln--;
		if (dashCd > 0)
			dashCd--;
		if (shootCd > 0)
			shootCd--;
		if (tripleTicks > 0)
			tripleTicks--;

		// Cảnh vào ải: tự bước từ cổng vào trong, không nhận điều khiển
		if (autoActive) {
			double dx = autoX - x, dy = autoY - y, d = Math.hypot(dx, dy), sp = SPEED * st.speed;
			if (d <= sp) {
				x = autoX;
				y = autoY;
				autoActive = false;
				stepping = false;
				walkDist = 0;
			} else {
				double x0a = x, y0a = y;
				step(w, dx / d * sp, dy / d * sp);
				double md = Math.hypot(x - x0a, y - y0a);
				stepping = true;
				walkDist += md;
				facing = faceOfH(dx, dy, facing);
				if (md < 0.1 && ++autoStuck > 30)
					autoActive = false;
			}
			return;
		}

		// Hướng di chuyển từ phím
		double ix = (in.right() ? 1 : 0) - (in.left() ? 1 : 0);
		double iy = (in.downKey() ? 1 : 0) - (in.up() ? 1 : 0);
		double len = Math.hypot(ix, iy);
		boolean moving = len > 0;
		if (moving) {
			ix /= len;
			iy /= len;
		}

		// Lướt né
		boolean dashKey = in.wasPressed(KeyEvent.VK_SPACE) || in.wasPressed(KeyEvent.VK_SHIFT);
		if (dashKey && dashCd <= 0 && dashTicks <= 0) {
			double[] d = moving ? new double[] { ix, iy } : dirVector(facing);
			dashX = d[0];
			dashY = d[1];
			dashTicks = DASH_TICKS;
			dashCd = DASH_COOLDOWN;
			invuln = Math.max(invuln, DASH_TICKS + 4);
			Audio.play("dash");
		}

		double x0 = x, y0 = y;
		if (dashTicks > 0) {
			dashTicks--;
			step(w, dashX * DASH_SPEED, dashY * DASH_SPEED);
			if (dashTicks % 3 == 0)
				w.effect(Effect.Kind.SMOKE, x, y + 6);
		} else {
			double sp = SPEED * st.speed;
			step(w, ix * sp, iy * sp);
		}
		double mdx = x - x0, mdy = y - y0, md = Math.hypot(mdx, mdy); // quãng đi bằng chân (chưa tính bị đẩy lùi)
		if (Math.abs(kx) > 0.05 || Math.abs(ky) > 0.05) {
			step(w, kx, ky);
			kx *= 0.8;
			ky *= 0.8;
		}

		// Ném phi tiêu về phía con trỏ
		boolean firing = in.mouseDown;
		double aimX = in.mouseX + w.camX - x, aimY = in.mouseY - Config.HUD_H + w.camY - y;

		// Hướng nhìn đi theo bước chân: đang đi thì quay theo hướng đi (lên/xuống/trái/phải),
		// chỉ quay theo hướng ngắm khi đứng yên.
		if (md > 0.3) {
			stepping = true;
			walkDist += md;
			facing = faceOfH(mdx, mdy, facing);
		} else {
			stepping = false;
			walkDist = 0;
			if (firing)
				facing = faceOf(aimX, aimY);
			else if (moving)
				facing = faceOfH(ix, iy, facing);
		}
		if (firing && shootCd <= 0 && dashTicks <= 0)
			throwShuriken(w, aimX, aimY, st);

		// Dung nham
		if (w.level.hazardAt(x, y + 4) && dashTicks <= 0) {
			if (--hazardCd <= 0) {
				hazardCd = 30;
				hurt(w, 6, x, y);
			}
		} else {
			hazardCd = 0;
		}

		if (st.regenEvery > 0 && ++regenT >= st.regenEvery) {
			regenT = 0;
			if (hp < maxHp)
				hp++;
		}
		updateWeapons(w, st);
	}

	/** Kinh nghiệm: đủ thì lên cấp, mỗi cấp được chọn 1 nâng cấp. */
	public void gainXp(World w, int v) {
		Run run = w.run;
		run.xp += v;
		while (run.xp >= Upgrades.xpNeed(run.level)) {
			run.xp -= Upgrades.xpNeed(run.level);
			run.level++;
			run.pending++;
			w.text(x, y - 34, "LÊN CẤP!", new Color(255, 215, 80));
			Audio.play("powerup");
		}
	}

	private List<Mob> targets(World w, double range) {
		List<Mob> out = new ArrayList<Mob>();
		for (Mob m : w.mobs)
			if (m.targetable() && Math.hypot(m.x - x, m.y - y) < range)
				out.add(m);
		return out;
	}

	private void updateWeapons(World w, Upgrades.Stats st) {
		Run run = w.run;
		// --- Kunai tự dẫn ---
		int kl = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "kunai"));
		if (kl > 0 && --kunaiCd <= 0) {
			int cnt = Upgrades.ws("kunai", "cnt", kl);
			int dm = (int) Math.round(Upgrades.ws("kunai", "dmg", kl) * st.dmg);
			List<Mob> ts = targets(w, 520);
			if (!ts.isEmpty()) {
				Collections.sort(ts, new Comparator<Mob>() {
					public int compare(Mob a, Mob b) {
						return Double.compare(Math.hypot(a.x - x, a.y - y), Math.hypot(b.x - x, b.y - y));
					}
				});
				kunaiCd = (int) Math.round(Upgrades.ws("kunai", "cd", kl) * st.cd);
				for (int i = 0; i < cnt; i++) {
					Mob t = ts.get(i % ts.size());
					w.projectiles.add(Projectile.kunai(x, y, t.x - x, t.y - y, dm, kl >= Upgrades.EVO_LEVEL));
				}
				Audio.play("throw");
			} else
				kunaiCd = 10;
		}
		// --- Hỏa cầu hộ thể ---
		int ol = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "orbit"));
		orbs.clear();
		if (ol > 0) {
			int cnt = Upgrades.ws("orbit", "cnt", ol);
			int dm = (int) Math.round(Upgrades.ws("orbit", "dmg", ol) * st.dmg);
			int r = Upgrades.ws("orbit", "r", ol);
			orbitA += 0.075;
			for (int i = 0; i < cnt; i++) {
				double a = orbitA + i * Math.PI * 2 / cnt;
				orbs.add(new double[] { x + Math.cos(a) * r, y + Math.sin(a) * r, a });
			}
			for (Mob m : w.mobs) {
				if (!m.targetable())
					continue;
				Integer until = orbitHit.get(m);
				if (until != null && until > tick)
					continue;
				for (double[] o : orbs) {
					if (Math.abs(m.x - o[0]) < m.hw + 10 && Math.abs(m.y - o[1]) < m.hh + 10) {
						m.damage(w, dm, m.x - x, m.y - y, false);
						w.vfx("fireball_hit", m.x, m.y, 0.8);
						orbitHit.put(m, tick + 30);
						break;
					}
				}
			}
			if (tick % 120 == 0)
				for (Iterator<Mob> it = orbitHit.keySet().iterator(); it.hasNext();)
					if (!it.next().alive)
						it.remove();
		}
		// --- Hào quang ---
		int al = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "aura"));
		auraR = al > 0 ? Upgrades.ws("aura", "r", al) : 0;
		if (al > 0 && --auraCd <= 0) {
			auraCd = (int) Math.round(Upgrades.ws("aura", "cd", al) * st.cd);
			int dm = (int) Math.round(Upgrades.ws("aura", "dmg", al) * st.dmg), hit = 0;
			for (int i = 0; i < w.mobs.size(); i++) {
				Mob m = w.mobs.get(i);
				if (m.targetable() && Math.hypot(m.x - x, m.y - y) < auraR + m.hw) {
					m.damage(w, dm, m.x - x, m.y - y, false);
					hit++;
				}
			}
			if (al >= Upgrades.EVO_LEVEL && hit > 0 && hp < maxHp)
				hp++; // Thái Dương: hút sinh lực
			boolean evo = al >= Upgrades.EVO_LEVEL;
			w.vfx(evo ? "nova" : "ring", x, y + 6, auraR * 2 / (evo ? 118.0 : 110.0), evo ? 0.9f : 0.8f);
		}
		// --- Sấm sét ---
		int tl = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "thunder"));
		if (tl > 0 && --thunderCd <= 0) {
			int cnt = Upgrades.ws("thunder", "cnt", tl);
			int dm = (int) Math.round(Upgrades.ws("thunder", "dmg", tl) * st.dmg);
			List<Mob> ts = targets(w, 420);
			if (!ts.isEmpty()) {
				thunderCd = (int) Math.round(Upgrades.ws("thunder", "cd", tl) * st.cd);
				Collections.shuffle(ts, w.rnd);
				for (int i = 0; i < Math.min(cnt, ts.size()); i++) {
					Mob t = ts.get(i);
					w.vfx("strike", t.x, t.y + 10, 1.25);
					t.damage(w, dm, 0, 1, false);
				}
				w.shake = Math.max(w.shake, 5);
				Audio.play("magic");
			} else
				thunderCd = 15;
		}
	}

	private void step(World w, double dx, double dy) {
		if (dx != 0 && !w.level.blocked(x + dx, y, hw, hh))
			x += dx;
		if (dy != 0 && !w.level.blocked(x, y + dy, hw, hh))
			y += dy;
	}

	private void throwShuriken(World w, double aimX, double aimY, Upgrades.Stats st) {
		int l = Math.min(Upgrades.EVO_LEVEL, Math.max(1, Upgrades.lv(w.run, "shuriken")));
		int dmg = (int) Math.round(Upgrades.ws("shuriken", "dmg", l) * st.dmg);
		int n = Upgrades.ws("shuriken", "cnt", l), pierce = Upgrades.ws("shuriken", "pierce", l);
		shootCd = Math.max(5, (int) Math.round(Upgrades.ws("shuriken", "cd", l) * st.cd));
		double a = Math.atan2(aimY, aimX);
		List<Double> angles = new ArrayList<Double>();
		for (int i = 0; i < n; i++)
			angles.add(a + (i - (n - 1) / 2.0) * 0.14);
		if (tripleTicks > 0) {
			angles.add(a - 0.32);
			angles.add(a + 0.32);
		}
		for (double b : angles) {
			Projectile pr = Projectile.shuriken(x, y, Math.cos(b), Math.sin(b), dmg);
			pr.pierce = pierce;
			w.projectiles.add(pr);
		}
		Audio.play("throw");
	}

	/** Nhận sát thương. Trả về true nếu thật sự bị trúng (không đang bất tử). */
	public boolean hurt(World w, int dmg, double fromX, double fromY) {
		if (dead || invuln > 0)
			return false;
		dmg = Math.max(1, dmg - w.stats.armor);
		hp -= dmg;
		invuln = INVULN_TICKS;
		double d = Math.hypot(x - fromX, y - fromY);
		if (d > 0.5) {
			kx = (x - fromX) / d * 3.5;
			ky = (y - fromY) / d * 3.5;
		}
		w.shake = 10;
		w.text(x, y - 18, "-" + dmg, new Color(255, 90, 90));
		Audio.play("player_hurt");
		if (hp <= 0) {
			hp = 0;
			dead = true;
			w.effect(Effect.Kind.EXPLOSION, x, y);
		}
		return true;
	}

	public void heal(World w, int amount) {
		int before = hp;
		hp = Math.min(maxHp, hp + amount);
		w.text(x, y - 18, "+" + (hp - before), new Color(120, 255, 140));
		Audio.play("heal");
	}

	public double dashCooldownFraction() {
		return dashCd <= 0 ? 1.0 : 1.0 - dashCd / (double) DASH_COOLDOWN;
	}

	private static int faceOf(double dx, double dy) {
		if (Math.abs(dx) > Math.abs(dy))
			return dx < 0 ? Assets.LEFT : Assets.RIGHT;
		return dy < 0 ? Assets.UP : Assets.DOWN;
	}

	private static double[] dirVector(int f) {
		switch (f) {
		case Assets.LEFT:
			return new double[] { -1, 0 };
		case Assets.RIGHT:
			return new double[] { 1, 0 };
		case Assets.UP:
			return new double[] { 0, -1 };
		default:
			return new double[] { 0, 1 };
		}
	}

	@Override
	public void render(Graphics2D g, int offY) {
		// vòng hào quang dưới chân
		if (auraR > 0 && !dead) {
			Composite oc = g.getComposite();
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
			Vfx.draw(g, "sanctuary", Vfx.frameAt("sanctuary", tick), x, offY + y + 8, auraR * 2.1 / 124.0, 0);
			g.setComposite(oc);
		}
		int dx = (int) x - 16, dy = offY + (int) y - 22;
		g.setColor(new Color(0, 0, 0, 80));
		g.fillOval((int) x - 10, offY + (int) y + 2, 20, 8);
		if (dead) {
			g.drawImage(dead_img, dx, dy + 8, null);
			return;
		}
		boolean blinkOff = invuln > 0 && dashTicks <= 0 && (invuln / 4) % 2 == 0; // nhấp nháy khi vừa bị đánh
		if (!blinkOff) {
			// đứng yên: khung tĩnh; đang đi: đổi khung theo từng bước chân (mỗi ~8px đi được)
			BufferedImage img = stepping ? walk[facing][((int) (walkDist / 8)) % 4] : idle[facing];
			if (dashTicks > 0)
				img = Assets.tint(img, 0.8f, 0.9f, 1.4f);
			g.drawImage(img, dx, dy, null);
		}
		// hỏa cầu xoay quanh
		for (double[] o : orbs)
			Vfx.draw(g, "fireball", Vfx.frameAt("fireball", tick), o[0], offY + o[1], 0.8, o[2] + Math.PI / 2);
	}
}
