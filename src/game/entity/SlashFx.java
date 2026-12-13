package game.entity;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;

/** Vệt chém hình quạt (chỉ để hiển thị; sát thương tính ở Player). */
public class SlashFx extends Entity {
	private final double ang, r;
	private final boolean big;
	private int t;

	public SlashFx(double x, double y, double ang, double r, boolean big) {
		this.x = x;
		this.y = y;
		this.ang = ang;
		this.r = r;
		this.big = big;
	}

	@Override
	public void update(World w) {
		if (++t > 12)
			alive = false;
	}

	@Override
	public void render(Graphics2D g, int offY) {
		double f = t / 12.0, a = 1 - f;
		AffineTransform old = g.getTransform();
		Stroke os = g.getStroke();
		g.translate(x, offY + y);
		g.rotate(ang);
		int al = (int) (255 * a);
		double rr = r * (0.55 + 0.45 * f);
		g.setStroke(new BasicStroke((float) (12 * a + 2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(big ? new Color(255, 176, 255, al) : new Color(223, 246, 255, al));
		g.drawArc((int) -rr, (int) -rr, (int) (rr * 2), (int) (rr * 2), -60, 120);
		rr = r * (0.6 + 0.4 * f);
		g.setStroke(new BasicStroke((float) (4 * a + 1), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(new Color(255, 255, 255, al));
		g.drawArc((int) -rr, (int) -rr, (int) (rr * 2), (int) (rr * 2), -52, 104);
		g.setStroke(os);
		g.setTransform(old);
	}

	@Override
	public double depth() {
		return y + 1000;
	}
}
