package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.gfx.Assets;

/** Trùm ải 3: nhảy dập xuống tạo sóng xung kích, chia đàn slime con khi mất máu. */
public class GiantSlime extends Mob {
	private static final int JUMP_TICKS = 52, AIR_FROM = 12, AIR_TO = 40, LAND_AT = 44;

	private static BufferedImage[] idleF, jumpF;

	private int state; // 0 = nghỉ, 1 = nhảy, 2 = phun đạn
	private int acts;
	private int timer = 70;
	private int t;
	private double tx, ty; // vị trí dự định hạ cánh
	private double stepX, stepY;
	private boolean landed;
	private boolean spawned66, spawned33;
	private double lift;

	public GiantSlime(double x, double y) {
		this.x = x;
		this.y = y;
		hw = 42;
		hh = 26;
		hp = maxHp = 1500;
		contactDamage = 14;
		scoreValue = 300;
		if (idleF == null) {
			idleF = Assets.frames(Assets.img("actors/boss/GiantSlime/Idle.png"), 62, 52, 0, 5, Assets.S);
			jumpF = Assets.frames(Assets.img("actors/boss/GiantSlime/Jump.png"), 62, 52, 0, 13, Assets.S);
		}
	}

	@Override
	public boolean isBoss() {
		return true;
	}

	@Override
	public String displayName() {
		return "Slime Khổng Lồ";
	}

	private boolean enraged() {
		return hp < maxHp / 2;
	}

	@Override
	public void update(World w) {
		t++;
		if (flash > 0)
			flash--;
		if (state != 1) applyKnockback(w);
		Player p = w.player;

		if (!spawned66 && hp <= maxHp * 0.66) {
			spawned66 = true;
			spawnMinions(w);
		}
		if (!spawned33 && hp <= maxHp * 0.33) {
			spawned33 = true;
			spawnMinions(w);
		}

		if (state == 2) { // phun đạn: nhắm vào người chơi sau một nhịp báo hiệu
			lift = 0;
			if (t == 36 || (enraged() && t == 52)) {
				Audio.play("fireball");
				double base = Math.atan2(p.y - y, p.x - x);
				int n = enraged() ? 9 : 7;
				for (int i = 0; i < n; i++) {
					double a = base + (i - (n - 1) / 2.0) * 0.26;
					w.projectiles.add(Projectile.enemyShot(ShotKind.WATER, x, y, Math.cos(a), Math.sin(a)));
				}
			}
			if (t >= (enraged() ? 64 : 48)) {
				state = 0;
				timer = enraged() ? 25 : 45;
			}
		} else if (state == 0) {
			lift = 0;
			if (--timer <= 0 && ++acts % 3 == 0) {
				state = 2;
				t = 0;
				Audio.play("alert");
			} else if (timer <= 0) {
				state = 1;
				t = 0;
				landed = false;
				double dx = p.x - x, dy = p.y - y, d = Math.max(1, Math.hypot(dx, dy));
				double reach = Math.min(d, enraged() ? 300 : 240);
				tx = dx / d * reach;
				ty = dy / d * reach;
				// Chỉ đáp xuống vùng đủ chỗ. Khi bị ngăn bởi tường, ưu tiên phía người chơi.
				if (blockedAt(w, x + tx, y + ty) || !w.lineClear(x, y, p.x, p.y, 0)) {
					double best = Double.POSITIVE_INFINITY;
					tx = ty = 0;
					for (int i = -10; i <= 10; i++) for (int k = -10; k <= 10; k++) {
						double nx = p.x + 16 * i, ny = p.y + 16 * k;
						double distance = Math.hypot(nx - x, ny - y);
						if (distance > Math.max(480, d) || blockedAt(w, nx, ny) || w.flowDist(nx, ny) < 0) continue;
						double cost = Math.hypot(nx - p.x, ny - p.y) + (w.lineClear(nx, ny, p.x, p.y, 0) ? 0 : 200);
						if (cost < best) { best = cost; tx = nx - x; ty = ny - y; }
					}
				}
				stepX = tx / (AIR_TO - AIR_FROM);
				stepY = ty / (AIR_TO - AIR_FROM);
				Audio.play("bounce");
			}
		} else {
			if (t >= AIR_FROM && t < AIR_TO) {
				x += stepX;
				y += stepY;
				lift = Math.sin((t - AIR_FROM) / (double) (AIR_TO - AIR_FROM) * Math.PI) * 34;
			} else {
				lift = 0;
			}
			if (t >= LAND_AT && !landed) {
				landed = true;
				land(w, p);
			}
			if (t >= JUMP_TICKS) {
				state = 0;
				timer = enraged() ? 25 : 50;
			}
		}

		if (p.alive && lift < 4 && overlaps(p))
			p.hurt(w, contactDamage, x, y, "Slime Khổng Lồ");
	}

	private void land(World w, Player p) {
		w.shake = 16;
		Audio.play("explode");
		w.effect(Effect.Kind.SMOKE, x - 40, y + 10);
		w.effect(Effect.Kind.SMOKE, x + 40, y + 10);
		double d = Math.hypot(p.x - x, p.y - y);
		if (d < 105)
			p.hurt(w, 18, x, y, "Slime Khổng Lồ");
		if (enraged()) {
			for (int i = 0; i < 12; i++) {
				double a = i * Math.PI / 6 + 0.2;
				w.projectiles.add(Projectile.enemyShot(ShotKind.WATER, x, y, Math.cos(a), Math.sin(a)));
			}
		}
	}

	private void spawnMinions(World w) {
		Audio.play("boss_roar");
		w.text(x, y - 70, "Slime con!", new Color(150, 220, 255));
		int n = spawned33 ? 4 : 2; // lần hai: gọi nhiều slime con hơn
		for (int s = 0; s < n; s++) {
			double a = s * Math.PI * 2 / n + 0.4;
			Enemy e = new Enemy(EnemyType.SLIME_B, x + Math.cos(a) * 80, y + Math.sin(a) * 50);
			e.hunt = true;
			e.hpScale = 2.4;
			e.maxHp = e.hp = (int) Math.round(e.hp * e.hpScale);
			w.effect(Effect.Kind.SMOKE, e.x, e.y);
			w.mobs.add(e);
		}
	}

	@Override
	public void render(Graphics2D g, int offY) {
		if (state == 1 && !landed) {
			int left = Math.max(0, AIR_TO - Math.max(AIR_FROM, t + 1));
			danger(g, x + left * stepX, offY + y + left * stepY, 105, 0, 0);
		}
		BufferedImage img;
		if (state == 0 || state == 2)
			img = idleF[(t / 10) % idleF.length];
		else
			img = jumpF[Math.min(jumpF.length - 1, t / 4)];
		if ((flash > 0 && (flash / 2) % 2 == 0) || (state == 2 && t < 36 && (t / 3) % 2 == 0))
			img = Assets.whiten(img);
		g.setColor(new Color(0, 0, 0, 90));
		int sw = (int) (96 - lift * 0.8);
		g.fillOval((int) x - sw / 2, offY + (int) y + 8, sw, 18);
		g.drawImage(img, (int) x - img.getWidth() / 2, offY + (int) (y + hh - img.getHeight() + 8 - lift), null);
	}
}
