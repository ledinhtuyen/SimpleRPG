package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;

import game.gfx.Assets;

/** Chữ nổi lên rồi mờ dần (sát thương, +điểm, thông báo). */
public class FloatText extends Entity {
	private final String text;
	private final Color color;
	private int life = 45;

	public FloatText(double x, double y, String text, Color color) {
		this.x = x;
		this.y = y;
		this.text = text;
		this.color = color;
	}

	@Override
	public void update(World w) {
		y -= 0.7;
		if (--life <= 0)
			alive = false;
	}

	@Override
	public void render(Graphics2D g, int offY) {
		g.setFont(Assets.pixel(18));
		int w = g.getFontMetrics().stringWidth(text);
		int a = Math.min(255, life * 12);
		g.setColor(new Color(0, 0, 0, a));
		g.drawString(text, (int) x - w / 2 + 1, offY + (int) y + 1);
		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), a));
		g.drawString(text, (int) x - w / 2, offY + (int) y);
	}

	@Override
	public double depth() {
		return y + 2000;
	}
}
