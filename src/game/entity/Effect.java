package game.entity;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.gfx.Anim;
import game.gfx.Assets;

/** Hiệu ứng hình ảnh chạy một lần (nổ, khói, vết chém). */
public class Effect extends Entity {
	private static BufferedImage[] explosion, smoke, cut, thunder;
	private final Anim anim;

	public enum Kind {
		EXPLOSION, SMOKE, CUT, THUNDER
	}

	public Effect(Kind k, double x, double y) {
		this.x = x;
		this.y = y;
		BufferedImage[] f;
		int speed;
		switch (k) {
		case EXPLOSION:
			if (explosion == null)
				explosion = Assets.frames(Assets.img("fx/Explosion.png"), 40, 40, 0, 9, Assets.S);
			f = explosion;
			speed = 3;
			break;
		case THUNDER:
			if (thunder == null)
				thunder = Assets.frames(Assets.img("fx/Thunder.png"), 20, 28, 0, 8, Assets.S * 2);
			f = thunder;
			speed = 3;
			break;
		case CUT:
			if (cut == null)
				cut = Assets.frames(Assets.img("fx/Cut.png"), 32, 32, 0, 4, Assets.S);
			f = cut;
			speed = 3;
			break;
		default:
			if (smoke == null)
				smoke = Assets.frames(Assets.img("fx/Smoke.png"), 32, 32, 0, 6, Assets.S);
			f = smoke;
			speed = 5;
		}
		anim = new Anim(f, speed, false);
	}

	@Override
	public void update(World w) {
		anim.update();
		if (anim.finished())
			alive = false;
	}

	@Override
	public void render(Graphics2D g, int offY) {
		BufferedImage f = anim.frame();
		g.drawImage(f, (int) x - f.getWidth() / 2, offY + (int) y - f.getHeight() / 2, null);
	}

	@Override
	public double depth() {
		return y + 1000; // luôn vẽ trên cùng
	}
}
