package game.entity;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.Random;

/** Tia sét giáng từ trên trời xuống vị trí (x, y): đường gấp khúc sáng lóe lên rồi tắt. */
public class Bolt extends Entity {
	private int life = 18;
	private final double[][] pts;

	public Bolt(double x, double y, Random rnd) {
		this.x = x;
		this.y = y;
		int n = 14;
		pts = new double[n + 1][2];
		double px = x + (rnd.nextDouble() - 0.5) * 60, py = y - 420;
		pts[0][0] = px;
		pts[0][1] = py;
		for (int i = 1; i <= n; i++) {
			double t = (double) i / n;
			px = i == n ? x : x + (px - x) * (1 - t * 0.5) + (rnd.nextDouble() - 0.5) * 46 * (1 - t * 0.6);
			pts[i][0] = px;
			pts[i][1] = py + (y - py) * t;
		}
	}

	@Override
	public void update(World w) {
		if (--life <= 0)
			alive = false;
	}

	@Override
	public void render(Graphics2D g, int offY) {
		float a = Math.min(1f, life / 10f);
		Composite oc = g.getComposite();
		Stroke os = g.getStroke();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * 0.5f));
		g.setColor(new Color(255, 240, 150));
		int rx = 40 - life, ry = (int) (16 - life / 3.0);
		g.fillOval((int) x - rx, offY + (int) y + 4 - ry, rx * 2, ry * 2);
		if (life % 4 != 3) {
			float[] widths = { 16, 7, 3 };
			Color[] cols = { new Color(255, 220, 90), new Color(255, 245, 170), Color.WHITE };
			float[] als = { 0.25f, 0.6f, 1f };
			for (int p = 0; p < 3; p++) {
				g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * als[p]));
				g.setColor(cols[p]);
				g.setStroke(new BasicStroke(widths[p], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				for (int i = 1; i < pts.length; i++)
					g.drawLine((int) pts[i - 1][0], offY + (int) pts[i - 1][1], (int) pts[i][0], offY + (int) pts[i][1]);
			}
		}
		g.setStroke(os);
		g.setComposite(oc);
	}

	@Override
	public double depth() {
		return y + 1500;
	}
}
