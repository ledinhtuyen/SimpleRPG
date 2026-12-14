package game.entity;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;

import game.gfx.Vfx;

/** Hiệu ứng PVFX chạy một lần (sét, nổ, vòng sóng...). */
public class VfxEffect extends Entity {
	private final String name;
	private final double scale;
	private final float alpha, angle0;
	private double sy = 1;
	private int t;

	public VfxEffect(String name, double x, double y, double scale, float alpha) {
		this(name, x, y, scale, alpha, 0);
	}

	public VfxEffect(String name, double x, double y, double scale, float alpha, double angle) {
		this.angle0 = (float) angle;
		this.name = name;
		this.x = x;
		this.y = y;
		this.scale = scale;
		this.alpha = alpha;
	}

	/** Kéo giãn theo chiều dọc (vd. biến vòng elip thành vòng tròn). */
	public VfxEffect stretchY(double k) {
		sy = k;
		return this;
	}

	@Override
	public void update(World w) {
		if (++t >= Vfx.totalTicks(name))
			alive = false;
	}

	@Override
	public void render(Graphics2D g, int offY) {
		Composite oc = g.getComposite();
		if (alpha < 1f)
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
		Vfx.draw(g, name, Math.min(Vfx.count(name) - 1, (int) (t * 1000.0 / 60 / Vfx.frameMs(name))), x, offY + y, scale, angle0, sy);
		g.setComposite(oc);
	}

	@Override
	public double depth() {
		return y + 1000;
	}
}
