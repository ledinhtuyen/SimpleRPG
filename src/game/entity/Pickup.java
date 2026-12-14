package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.gfx.Assets;

/** Vật phẩm rơi từ quái: vàng, thuốc hồi máu, cơm nắm, ngọc phi tiêu ba. */
public class Pickup extends Entity {
	public enum Kind {
		CHEST(null), COIN("items/Coin2.png"), HEART("items/LifePot.png"), ONIGIRI("items/Onigiri.png"),
		GEM("items/GemYellow.png"), XP("items/GemGreen.png");

		final String sprite;

		Kind(String s) {
			sprite = s;
		}
	}

	private final Kind kind;
	private final BufferedImage img;
	private static BufferedImage[] coinFrames;
	private int life = 60 * 12;
	private int tick;
	/** Lượng kinh nghiệm (chỉ với XP). */
	public final int value;

	public Pickup(Kind k, double x, double y) {
		this(k, x, y, 0);
	}

	public Pickup(Kind k, double x, double y, int value) {
		this.value = value;
		kind = k;
		this.x = x;
		this.y = y;
		hw = hh = 9;
		if (k == Kind.CHEST) { img = null; life = Integer.MAX_VALUE; }
		else if (k == Kind.COIN) {
			if (coinFrames == null)
				coinFrames = Assets.frames(Assets.img(k.sprite), 10, 10, 0, 4, 2);
			img = null;
		} else if (k == Kind.XP) {
			img = Assets.img(value >= 20 ? "items/GemRed.png" : value >= 4 ? "items/GemPurple.png" : "items/GemGreen.png");
			life = 60 * 45;
			hw = hh = 7;
		} else {
			img = Assets.scale(Assets.img(k.sprite), 2);
		}
	}

	@Override
	public void update(World w) {
		tick++;
		Player p = w.player;
		double dx = p.x - x, dy = p.y - y, d = Math.hypot(dx, dy);
		boolean xp = kind == Kind.XP, vac = (xp || kind == Kind.CHEST) && w.xpVacuum;
		double reach = vac ? 1e9 : w.stats.magnet;
		if (d < reach && d > 0.5 && p.alive) { // hút về phía người chơi
			double sp = vac ? 9 : xp ? 4.6 : 3.2;
			x += dx / d * sp;
			y += dy / d * sp;
		}
		if (p.alive && overlaps(p)) {
			collect(w, p);
			alive = false;
			return;
		}
		if (--life <= 0)
			alive = false;
	}

	private void collect(World w, Player p) {
		switch (kind) {
		case XP:
			p.gainXp(w, value);
			Audio.play("move");
			break;
		case CHEST:
			w.run.coins += 12;
			p.heal(w, 15, true);
			w.text(x, y - 36, "Rương +12 vàng", Color.YELLOW);
			Audio.play("powerup");
			break;
		case COIN:
			w.run.score += 10;
			w.run.coins++;
			Audio.play("coin");
			w.text(x, y - 10, "+10", new Color(255, 220, 80));
			break;
		case HEART:
			p.heal(w, 30);
			break;
		case ONIGIRI:
			p.heal(w, 60);
			break;
		case GEM:
			p.tripleTicks = 60 * 10;
			Audio.play("powerup");
			w.text(x, y - 10, "Phi tiêu x3!", new Color(255, 240, 120));
			break;
		}
	}

	@Override
	public void render(Graphics2D g, int offY) {
		if (kind == Kind.CHEST) {
			int cx = (int) x, cy = (int) (y + offY + 2 * Math.sin(tick / 8.0));
			g.setColor(new Color(0x241524)); g.fillRect(cx-14, cy-11, 28, 22);
			g.setColor(new Color(0xffcb54)); g.fillRect(cx-12, cy-9, 24, 18);
			g.setColor(new Color(0xa44025)); g.fillRect(cx-9, cy-7, 18, 14);
			g.setColor(new Color(0x382038)); g.fillRect(cx-12, cy-3, 24, 3);
			g.setColor(new Color(0xfff398)); g.fillRect(cx-3, cy-4, 6, 7);
			return;
		}
		if (life < 180 && (life / 6) % 2 == 0)
			return; // nhấp nháy sắp biến mất
		int bob = (int) Math.round(Math.sin(tick * 0.12) * 3);
		g.setColor(new Color(0, 0, 0, 70));
		g.fillOval((int) x - 8, offY + (int) y + 6, 16, 6);
		BufferedImage im = kind == Kind.COIN ? coinFrames[(tick / 8) % coinFrames.length] : img;
		g.drawImage(im, (int) x - im.getWidth() / 2, offY + (int) y - im.getHeight() / 2 + bob - 4, null);
	}

	@Override
	public double depth() {
		return y - 500;
	}
}
