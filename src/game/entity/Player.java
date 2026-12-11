package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.core.Config;
import game.core.Game;
import game.core.Input;
import game.core.Run;
import game.gfx.Assets;

/** Ninja do người chơi điều khiển: WASD di chuyển, chuột ném phi tiêu, Space/Shift lướt né. */
public class Player extends Entity {
	public static final int MAX_HP = Run.MAX_HP;
	private static final double SPEED = 2.7, DASH_SPEED = 8.0;
	private static final int DASH_TICKS = 10, DASH_COOLDOWN = 55, SHOOT_COOLDOWN = 14;
	private static final int INVULN_TICKS = 55;

	public int hp;
	public boolean dead;
	public int deathTicks;
	public int tripleTicks;
	public int dashCd;
	public int invuln;

	private final BufferedImage[][] walk;
	private final BufferedImage[] idle;
	private final BufferedImage dead_img;
	private int facing = Assets.DOWN;
	private int animTick;
	private int dashTicks;
	private double dashX, dashY;
	private int shootCd;
	private int hazardCd;
	private double kx, ky;

	public Player(int skin, int hp, double x, double y) {
		this.x = x;
		this.y = y;
		this.hp = hp;
		hw = hh = 7;
		walk = Assets.playerWalk(skin);
		idle = Assets.playerIdle(skin);
		dead_img = Assets.playerDead(skin);
	}

	@Override
	public void update(World w) {
		if (dead) {
			deathTicks++;
			return;
		}
		Input in = Game.get().input;
		if (invuln > 0)
			invuln--;
		if (dashCd > 0)
			dashCd--;
		if (shootCd > 0)
			shootCd--;
		if (tripleTicks > 0)
			tripleTicks--;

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

		if (dashTicks > 0) {
			dashTicks--;
			step(w, dashX * DASH_SPEED, dashY * DASH_SPEED);
			if (dashTicks % 3 == 0)
				w.effect(Effect.Kind.SMOKE, x, y + 6);
		} else {
			step(w, ix * SPEED, iy * SPEED);
		}
		if (Math.abs(kx) > 0.05 || Math.abs(ky) > 0.05) {
			step(w, kx, ky);
			kx *= 0.8;
			ky *= 0.8;
		}

		// Ném phi tiêu về phía con trỏ
		double aimX = in.mouseX - x, aimY = in.mouseY - Config.HUD_H - y;
		if (in.mouseDown) {
			facing = faceOf(aimX, aimY);
			if (shootCd <= 0 && dashTicks <= 0)
				throwShuriken(w, aimX, aimY);
		} else if (moving) {
			facing = faceOf(ix, iy);
		}

		if (moving || dashTicks > 0)
			animTick++;
		else
			animTick = 0;

		// Dung nham
		if (w.level.hazardAt(x, y + 4) && dashTicks <= 0) {
			if (--hazardCd <= 0) {
				hazardCd = 30;
				hurt(w, 6, x, y);
			}
		} else {
			hazardCd = 0;
		}
	}

	private void step(World w, double dx, double dy) {
		if (dx != 0 && !w.level.blocked(x + dx, y, hw, hh))
			x += dx;
		if (dy != 0 && !w.level.blocked(x, y + dy, hw, hh))
			y += dy;
	}

	private void throwShuriken(World w, double aimX, double aimY) {
		shootCd = SHOOT_COOLDOWN;
		double a = Math.atan2(aimY, aimX);
		int dmg = 14;
		w.projectiles.add(Projectile.shuriken(x, y, Math.cos(a), Math.sin(a), dmg));
		if (tripleTicks > 0) {
			w.projectiles.add(Projectile.shuriken(x, y, Math.cos(a - 0.25), Math.sin(a - 0.25), dmg));
			w.projectiles.add(Projectile.shuriken(x, y, Math.cos(a + 0.25), Math.sin(a + 0.25), dmg));
		}
		Audio.play("throw");
	}

	/** Nhận sát thương. Trả về true nếu thật sự bị trúng (không đang bất tử). */
	public boolean hurt(World w, int dmg, double fromX, double fromY) {
		if (dead || invuln > 0)
			return false;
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
		hp = Math.min(MAX_HP, hp + amount);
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
		int dx = (int) x - 16, dy = offY + (int) y - 22;
		g.setColor(new Color(0, 0, 0, 80));
		g.fillOval((int) x - 10, offY + (int) y + 2, 20, 8);
		if (dead) {
			g.drawImage(dead_img, dx, dy + 8, null);
			return;
		}
		if (invuln > 0 && dashTicks <= 0 && (invuln / 4) % 2 == 0)
			return; // nhấp nháy khi vừa bị đánh
		BufferedImage img = animTick > 0 ? walk[facing][(animTick / 7) % 4] : idle[facing];
		if (dashTicks > 0)
			img = Assets.tint(img, 0.8f, 0.9f, 1.4f);
		g.drawImage(img, dx, dy, null);
	}
}
