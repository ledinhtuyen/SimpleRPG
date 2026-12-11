package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.gfx.Assets;

/** Vật phẩm rơi từ quái: vàng, thuốc hồi máu, cơm nắm, ngọc phi tiêu ba. */
public class Pickup extends Entity {
	public enum Kind {
		COIN("items/Coin2.png"), HEART("items/LifePot.png"), ONIGIRI("items/Onigiri.png"),
		GEM("items/GemYellow.png");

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

	public Pickup(Kind k, double x, double y) {
		kind = k;
		this.x = x;
		this.y = y;
		hw = hh = 9;
		if (k == Kind.COIN) {
			if (coinFrames == null)
				coinFrames = Assets.frames(Assets.img(k.sprite), 10, 10, 0, 4, 2);
			img = null;
		} else {
			img = Assets.scale(Assets.img(k.sprite), 2);
		}
	}

	@Override
	public void update(World w) {
		tick++;
		Player p = w.player;
		double dx = p.x - x, dy = p.y - y, d = Math.hypot(dx, dy);
		if (d < 80 && p.alive) { // hút về phía người chơi
			x += dx / d * 3.2;
			y += dy / d * 3.2;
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
