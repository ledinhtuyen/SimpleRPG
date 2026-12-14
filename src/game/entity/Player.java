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
	public final Jutsu jutsu = new Jutsu();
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
	private final java.util.Set<Mob> voltHits = new java.util.HashSet<Mob>();
	private double rage;
	private boolean volt;
	private double dashX, dashY;
	private int shootCd;
	private int hazardCd;
	private double kx, ky;

	// trạng thái vũ khí tự động
	private int kunaiCd = 50, thunderCd = 80, tick, boomCd = 40, bombCd = 50, thunderShow;
	/** Số tick còn bị làm chậm (đạn nước của quái). */
	public int slow;
	private double thunderR;
	private double orbitA;
	private final List<double[]> orbs = new ArrayList<double[]>();
	private final Map<Mob, Integer> orbitHit = new HashMap<Mob, Integer>();
	private int hasteTicks, echoTicks;
	private double echoX, echoY;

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
		if (w.run.guardCd > 0) w.run.guardCd--;
		if (w.run.shieldTicks > 0 && --w.run.shieldTicks == 0) w.run.shield = 0;
		checkGuard(w);
		volt = st.volt > 0;
		rage = st.rage * (1 - (double) hp / maxHp);
		st.cd /= 1 + rage / 100;
		Input in = Game.get().input;
		if (invuln > 0)
			invuln--;
		if (slow > 0)
			slow--;
		if (dashCd > 0)
			dashCd--;
		if (shootCd > 0)
			shootCd--;
		if (tripleTicks > 0)
			tripleTicks--;

		// Cảnh vào ải: tự bước từ cổng vào trong, không nhận điều khiển
		if (autoActive) {
			double dx = autoX - x, dy = autoY - y, d = Math.hypot(dx, dy), sp = SPEED * st.speed * (slow > 0 ? 0.6 : 1);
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
			voltHits.clear();
			w.run.dashes++;
			if (w.run.skin == 4) hasteTicks = 120;
			if (w.run.cores.contains("echo")) {
				echoX = x;
				echoY = y;
				echoTicks = 60;
			}
			dashTicks = DASH_TICKS;
			dashCd = (int) Math.round(DASH_COOLDOWN * st.dashCd);
			invuln = Math.max(invuln, DASH_TICKS + 4);
			Audio.play("dash");
		}

		double x0 = x, y0 = y;
		if (dashTicks > 0) {
			dashTicks--;
			step(w, dashX * DASH_SPEED, dashY * DASH_SPEED);
			if (volt) {
				if (dashTicks % 2 == 0) w.vfx("hit_spark", x, y, 0.55, 0.8f);
				for (int index = 0; index < w.mobs.size(); index++) {
					Mob m = w.mobs.get(index);
					if (!m.targetable() || voltHits.contains(m)) continue;
					if (Math.hypot(m.x - x, m.y - y) > 16 + Math.max(m.hw, m.hh)) continue;
					voltHits.add(m);
					m.damage(w, st.volt, dashX, dashY, false);
				}
			}
			if (dashTicks % 3 == 0)
				w.effect(Effect.Kind.SMOKE, x, y + 6);
		} else {
			double sp = SPEED * st.speed * (slow > 0 ? 0.6 : 1);
			step(w, ix * sp, iy * sp);
		}
		double mdx = x - x0, mdy = y - y0, md = Math.hypot(mdx, mdy); // quãng đi bằng chân (chưa tính bị đẩy lùi)
		if (Math.abs(kx) > 0.05 || Math.abs(ky) > 0.05) {
			step(w, kx, ky);
			kx *= 0.8;
			ky *= 0.8;
		}

		if (hasteTicks > 0) {
			hasteTicks--;
			st.cd /= 1.4;
		}
		if (echoTicks > 0 && --echoTicks % 20 == 0) {
			for (Mob m : new ArrayList<Mob>(w.mobs))
				if (m.targetable() && Math.hypot(m.x - echoX, m.y - echoY) <= 100)
					m.damage(w, 10, 0, 0, false);
			w.vfx("spin_slash", echoX, echoY, 2.5, 0.6f);
		}
		boolean firing = in.mouseDown;
		double aimX = in.mouseX + w.camX - x, aimY = in.mouseY - Config.HUD_H + w.camY - y;

		if (!firing && w.run.skin == 4) {
			Mob t = nearestTarget(w);
			if (t != null) {
				firing = true;
				aimX = t.x - x;
				aimY = t.y - y;
			}
		}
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
		if (firing && shootCd <= 0 && dashTicks <= 0 && Upgrades.lv(w.run, "shuriken") > 0)
			throwShuriken(w, aimX, aimY, st);

		// Dung nham
		if (w.level.hazardAt(x, y + 4) && dashTicks <= 0) {
			if (--hazardCd <= 0) {
				hazardCd = 30;
				hurt(w, 6, x, y, "Dung nham");
			}
		} else {
			hazardCd = 0;
		}

		updateWeapons(w, st);
		updateSideArms(w, st);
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

	private static final String[] AUTO_ARMS = { "blade", "fan", "bow" };
	private final int[] sideCd = new int[AUTO_ARMS.length];

	private void updateSideArms(World w, Upgrades.Stats st) {
		Mob target = null;
		for (int i = 0; i < AUTO_ARMS.length; i++) {
			String k = AUTO_ARMS[i];
			int lv = Upgrades.lv(w.run, k);
			if (lv == 0 || --sideCd[i] > 0)
				continue;
			if (target == null || !target.targetable())
				target = nearestTarget(w);
			if (target == null)
				return;
			double range = Upgrades.ws(k, "rng", lv) * st.area;
			if (Math.hypot(target.x - x, target.y - y) > range) {
				sideCd[i] = 6;
				continue;
			}
			sideCd[i] = (int) Math.round(Upgrades.ws(k, "cd", lv) * st.cd);
			int damage = (int) Math.round(Upgrades.ws(k, "dmg", lv) * st.dmg);
			double angle = Math.atan2(target.y - y, target.x - x);
			String branch = w.run.branch;
			if ("blade".equals(k)) {
				w.fx.add(new VfxEffect("spin_slash", x, y + 6, range / 40 * (lv == Upgrades.EVO_LEVEL ? 1.15 : 1), 0.95f, 0).stretchY(40 / 21.5)); // vòng chém tròn: bán kính = tầm đánh
				int before = w.run.mainDamage;
				for (Mob m : targets(w, range))
					w.hit(m, damage, (int) (m.x - x), (int) (m.y - y), false);
				if (branch.equals("bladeA")) heal(w, Math.min(5, Math.round((w.run.mainDamage - before) * 0.02f)), true);
				if (branch.equals("bladeB")) pulse(w, target, false);
			} else if ("fan".equals(k)) {
				if (branch.equals("fanB")) pulse(w, target, true);
				int count = Upgrades.ws(k, "cnt", lv);
				for (int j = -count / 2; j <= count / 2; j++)
					w.projectiles.add(Projectile.ranged(x, y, angle + j * 0.24, j == 0 ? damage * 2 : damage, range, "Gust.png", 7, 1));
			} else if ("bow".equals(k)) {
				int spread = branch.equals("bowB") ? 1 : 0;
				int pierce = spread > 0 ? 2 : branch.equals("bowA") ? Integer.MAX_VALUE : Upgrades.ws(k, "pierce", lv);
				if (branch.equals("bowA")) damage = (int) Math.round(damage * 1.35);
				for (int j = -spread; j <= spread; j++)
					w.projectiles.add(Projectile.ranged(x, y, angle + j * .24, damage, range, "Arrow.png", 12, pierce));
			}
			Audio.play("blade".equals(k) ? "slash" : "fan".equals(k) ? "magic" : "bounce");
		}
	}

	private void pulse(World w, Mob target, boolean wind) {
		double cx = target.x, cy = target.y;
		w.vfx(wind ? "spin_slash" : "fireball_hit", cx, cy, wind ? 3.6 : 2.5, 0.8f);
		for (Mob m : new ArrayList<Mob>(w.mobs)) {
			double dx = cx - m.x, dy = cy - m.y;
			if (!m.targetable() || Math.hypot(dx, dy) > (wind ? 150 : 100)) continue;
			if (wind && !m.isBoss()) for (int i = 0; i < 6; i++) m.moveBy(w, dx * .06, dy * .06);
			m.damage(w, wind ? 14 : 24, 0, 0, false);
		}
	}

	private void updateWeapons(World w, Upgrades.Stats st) {
		Run run = w.run;
		// --- Kunai tự dẫn ---
		int kl = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "kunai"));
		if (kl > 0 && --kunaiCd <= 0) {
			int cnt = Upgrades.ws("kunai", "cnt", kl);
			int dm = (int) Math.round(Upgrades.ws("kunai", "dmg", kl) * st.dmg);
			List<Mob> ts = targets(w, 520 * st.area);
			if (!ts.isEmpty()) {
				Collections.sort(ts, new Comparator<Mob>() {
					public int compare(Mob a, Mob b) {
						return Double.compare(Math.hypot(a.x - x, a.y - y), Math.hypot(b.x - x, b.y - y));
					}
				});
				kunaiCd = (int) Math.round(Upgrades.ws("kunai", "cd", kl) * st.cd);
				for (int i = 0; i < cnt; i++) {
					Mob t = ts.get(run.branch.equals("kunaiB") ? 0 : i % ts.size());
					w.projectiles.add(Projectile.kunai(x, y, t, run.branch.equals("kunaiB") ? (int) Math.round(dm * 1.35) : dm, run.branch.equals("kunaiA")));
				}
				Audio.play("fireball");
			} else
				kunaiCd = 10;
		}
		// --- Hỏa cầu hộ thể ---
		int ol = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "orbit"));
		orbs.clear();
		if (ol > 0) {
			int cnt = Upgrades.ws("orbit", "cnt", ol);
			int dm = (int) Math.round(Upgrades.ws("orbit", "dmg", ol) * st.dmg);
			double r = Upgrades.ws("orbit", "r", ol) * st.area;
			orbitA += ol == 3 ? 0.11 : 0.075;
			for (int i = 0; i < cnt; i++) {
				double a = orbitA + i * Math.PI * 2 / cnt;
				orbs.add(new double[] { x + Math.cos(a) * r, y + Math.sin(a) * r, a });
			}
			for (int index = 0; index < w.mobs.size(); index++) {
				Mob m = w.mobs.get(index);
				if (!m.targetable())
					continue;
				Integer until = orbitHit.get(m);
				if (until != null && until > tick)
					continue;
				for (double[] o : orbs) {
					if (Math.abs(m.x - o[0]) < m.hw + 10 && Math.abs(m.y - o[1]) < m.hh + 10) {
						w.hit(m, dm, m.x - x, m.y - y, false, true);
						w.vfx("fireball_hit", m.x, m.y, 0.8);
						orbitHit.put(m, tick + 14);
						break;
					}
				}
			}
			if (tick % 120 == 0)
				for (Iterator<Mob> it = orbitHit.keySet().iterator(); it.hasNext();)
					if (!it.next().alive)
						it.remove();
		}
		// --- Sấm sét: chỉ đánh quái trong vòng tròn quanh người chơi ---
		int tl = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "thunder"));
		thunderR = tl > 0 ? Upgrades.ws("thunder", "rng", tl) * st.area : 0;
		if (thunderShow > 0)
			thunderShow--;
		if (tl > 0 && --thunderCd <= 0) {
			int cnt = Upgrades.ws("thunder", "cnt", tl);
			int dm = (int) Math.round(Upgrades.ws("thunder", "dmg", tl) * st.dmg);
			List<Mob> ts = targets(w, thunderR);
			if (!ts.isEmpty()) {
				thunderCd = (int) Math.round(Upgrades.ws("thunder", "cd", tl) * st.cd);
				Collections.shuffle(ts, w.rnd);
				for (int i = 0; i < Math.min(cnt, ts.size()); i++) {
					Mob t = ts.get(i);
					w.vfx("strike", t.x, t.y + 10, 1.25);
					w.hit(t, dm, 0, 1, false, true);
				}
				thunderShow = 24;
				w.shake = Math.max(w.shake, 4);
				Audio.play("magic");
			} else
				thunderCd = 15;
		}
		// --- Phi đao quay lại ---
		int bl = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "boomerang"));
		if (bl > 0 && --boomCd <= 0) {
			int cnt = Upgrades.ws("boomerang", "cnt", bl), dm = (int) Math.round(Upgrades.ws("boomerang", "dmg", bl) * st.dmg);
			double rng = Upgrades.ws("boomerang", "rng", bl) * st.area;
			Mob t = nearestTarget(w);
			if (t != null && Math.hypot(t.x - x, t.y - y) < rng + 60) {
				boomCd = (int) Math.round(Upgrades.ws("boomerang", "cd", bl) * st.cd);
				double base = Math.atan2(t.y - y, t.x - x);
				for (int i = 0; i < cnt; i++) {
					double a = cnt == 1 ? base : base + (i - (cnt - 1) / 2.0) * 0.55;
					w.fx.add(new Boomerang(x, y, Math.cos(a), Math.sin(a), dm, rng, bl == 3));
				}
				Audio.play("throw");
			} else
				boomCd = 10;
		}
		// --- Mìn nổ ---
		int mb = Math.min(Upgrades.EVO_LEVEL, Upgrades.lv(run, "bomb"));
		if (mb > 0 && --bombCd <= 0) {
			int cnt = Upgrades.ws("bomb", "cnt", mb), dm = (int) Math.round(Upgrades.ws("bomb", "dmg", mb) * st.dmg);
			double R = Upgrades.ws("bomb", "r", mb) * st.area;
			if (!targets(w, 260).isEmpty()) {
				bombCd = (int) Math.round(Upgrades.ws("bomb", "cd", mb) * st.cd);
				for (int i = 0; i < cnt; i++) {
					double a = w.rnd.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 26 + w.rnd.nextDouble() * 34;
					w.fx.add(new Bomb(x + Math.cos(a) * r, y + 4 + Math.sin(a) * r, dm, R, 48 + i * 6));
				}
				Audio.play("bounce");
			} else
				bombCd = 12;
		}
	}

	private Mob nearestTarget(World w) {
		Mob best = null;
		double bd = 1e9;
		for (Mob m : w.mobs) {
			if (!m.targetable())
				continue;
			double d = Math.hypot(m.x - x, m.y - y);
			if (d < bd) {
				bd = d;
				best = m;
			}
		}
		return best;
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
		int n = w.run.branch.equals("shurikenA") ? 5 : Upgrades.ws("shuriken", "cnt", l), pierce = Upgrades.ws("shuriken", "pierce", l);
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

	private void checkGuard(World w) {
		Run r = w.run;
		if (w.stats.guard == 0 || r.guardCd > 0 || hp <= 0) return;
		r.shield = w.stats.guard;
		r.shieldTicks = 300;
		r.guardCd = 1200;
		w.vfx("ring", x, y, 1, 0.9f);
		w.text(x, y - 34, "Bất Khuất!", Color.CYAN);
	}

	/** Nhận sát thương. Trả về true nếu thật sự bị trúng (không đang bất tử). */
	public boolean hurt(World w, int dmg, double fromX, double fromY) {
		return hurt(w, dmg, fromX, fromY, "Quái áp sát");
	}

	public boolean hurt(World w, int dmg, double fromX, double fromY, String cause) {
		if (dead || invuln > 0)
			return false;
		dmg = Math.max(1, dmg - w.stats.armor);
		int absorbed = Math.min(w.run.shield, dmg);
		w.run.shield -= absorbed;
		dmg -= absorbed;
		w.run.taken += Math.min(hp, dmg);
		hp -= dmg;
		checkGuard(w);
		invuln = INVULN_TICKS;
		double d = Math.hypot(x - fromX, y - fromY);
		if (d > 0.5) {
			kx = (x - fromX) / d * 3.5;
			ky = (y - fromY) / d * 3.5;
		}
		w.shake = 10;
		w.text(x, y - 18, dmg > 0 ? "-" + dmg : "Chặn!", dmg > 0 ? new Color(255, 90, 90) : Color.CYAN);
		Audio.play("player_hurt");
		int th = w.stats.thorns;
		if (th > 0) {
			for (int index = 0; index < w.mobs.size(); index++) {
				Mob m = w.mobs.get(index);
				if (m.targetable() && Math.hypot(m.x - x, m.y - y) < 95)
					m.damage(w, th, m.x - x, m.y - y, false);
			}
			w.vfx("ring", x, y + 6, 1.4, 0.6f);
		}
		if (hp <= 0) {
			if (w.stats.revive > 0 && !w.run.reviveUsed) { // lõi Thiên Thần Hộ Mệnh
				w.run.reviveUsed = true;
				hp = Math.max(1, (int) Math.round(maxHp * w.stats.revive));
				invuln = 150;
				w.text(x, y - 30, "HỒI SINH!", new Color(255, 240, 160));
				w.vfx("nova", x, y + 6, 1.6, 0.9f);
				w.shake = 16;
				Audio.play("powerup");
				return true;
			}
			hp = 0;
			w.run.cause = cause;
			dead = true;
			w.effect(Effect.Kind.EXPLOSION, x, y);
		}
		return true;
	}

	public void heal(World w, int amount) {
		heal(w, amount, false);
	}

	public void heal(World w, int amount, boolean quiet) {
		int before = hp;
		hp = Math.min(maxHp, hp + amount);
		w.run.healed += hp - before;
		if (hp == before)
			return;
		w.text(x, y - 18, "+" + (hp - before), new Color(120, 255, 140));
		if (!quiet)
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
		int dx = (int) x - 16, dy = offY + (int) y - 22;
		g.setColor(new Color(0, 0, 0, 80));
		g.fillOval((int) x - 10, offY + (int) y + 2, 20, 8);
		if (dead) {
			g.drawImage(dead_img, dx, dy + 8, null);
			return;
		}
		if (echoTicks > 0) {
			Composite old = g.getComposite();
			g.setComposite(AlphaComposite.SrcOver.derive(0.55f));
			g.drawImage(idle[facing], (int) echoX - 16, offY + (int) echoY - 22, null);
			g.setComposite(old);
		}
		if (rage > 0) {
			int radius = 22 + (int) (Math.sin(tick / 5.0) * 2);
			g.setColor(new Color(255, 40, 20, (int) Math.min(140, rage * 3.4)));
			g.fillOval((int) x - radius, offY + (int) y - radius, radius * 2, radius * 2);
		}
		if (dashTicks > 0 && volt) {
			Graphics2D bolt = (Graphics2D) g.create();
			bolt.translate(x, offY + y);
			bolt.rotate(Math.atan2(dashY, dashX));
			bolt.setStroke(new java.awt.BasicStroke(3));
			bolt.setColor(Color.CYAN);
			bolt.drawPolyline(new int[] {0, -24, -19, -48}, new int[] {0, -5, 4, 0}, 4);
			bolt.dispose();
		}
		boolean blinkOff = invuln > 0 && dashTicks <= 0 && (invuln / 4) % 2 == 0; // nhấp nháy khi vừa bị đánh
		if (!blinkOff) {
			// đứng yên: khung tĩnh; đang đi: đổi khung theo từng bước chân (mỗi ~8px đi được)
			BufferedImage img = stepping ? walk[facing][((int) (walkDist / 8)) % 4] : idle[facing];
			if (dashTicks > 0)
				img = Assets.tint(img, 0.8f, 0.9f, 1.4f);
			else if (slow > 0)
				img = Assets.tint(img, 0.65f, 0.85f, 1.6f);
			if (dashTicks > 0) {
				Composite old = g.getComposite();
				for (int i = 3; i > 0; i--) {
					g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f - i * 0.1f));
					g.drawImage(img, (int) (dx - dashX * 12 * i), (int) (dy - dashY * 12 * i), null);
				}
				g.setComposite(old);
			}
			if (jutsu.cloning()) {
				Composite old = g.getComposite();
				g.setComposite(AlphaComposite.SrcOver.derive(0.55f));
				for (int i = 0; i < 3; i++)
					g.drawImage(img, dx + (int) (64 * Math.cos(jutsu.angle(i))), dy + (int) (64 * Math.sin(jutsu.angle(i))), null);
				g.setComposite(old);
			}
			g.drawImage(img, dx, dy, null);
		}
		if (thunderShow > 0 && thunderR > 0) { // vòng tầm đánh của Sấm Sét
			Composite oc2 = g.getComposite();
			java.awt.Stroke os = g.getStroke();
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (thunderShow / 24.0 * 0.6)));
			g.setColor(new Color(191, 232, 255));
			g.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 10f,
					new float[] { 8f, 8f }, 0f));
			int tr = (int) thunderR;
			g.drawOval((int) x - tr, offY + (int) y + 6 - tr, tr * 2, tr * 2);
			g.setStroke(os);
			g.setComposite(oc2);
		}
		// hỏa cầu xoay quanh
		for (double[] o : orbs)
			Vfx.draw(g, "fireball", Vfx.frameAt("fireball", tick), o[0], offY + o[1], 0.8, o[2] + Math.PI / 2);
	}
}
