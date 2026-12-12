package game.entity;

import java.awt.Graphics2D;

/** Đối tượng trong thế giới. (x, y) là tâm hộp va chạm, hw/hh là nửa kích thước. */
public abstract class Entity {
	public double x, y;
	public double hw = 8, hh = 8;
	public boolean alive = true;

	public abstract void update(World w);

	public abstract void render(Graphics2D g, int offY);

	/** Khóa sắp xếp độ sâu khi vẽ. */
	public double depth() {
		return y + hh;
	}

	/**
	 * Hướng nhìn có "trễ": chỉ đổi trục ngang <-> dọc khi trục kia trội hẳn (x1.35), tránh việc sprite đổi hướng
	 * liên tục trông như xoay vòng.
	 */
	public static int faceOfH(double dx, double dy, int prev) {
		double ax = Math.abs(dx), ay = Math.abs(dy);
		if (ax < 0.01 && ay < 0.01)
			return prev;
		boolean wasH = prev == game.gfx.Assets.LEFT || prev == game.gfx.Assets.RIGHT;
		boolean horiz = wasH ? !(ay > ax * 1.35) : ax > ay * 1.35;
		if (horiz)
			return dx < 0 ? game.gfx.Assets.LEFT : game.gfx.Assets.RIGHT;
		return dy < 0 ? game.gfx.Assets.UP : game.gfx.Assets.DOWN;
	}

	public boolean overlaps(Entity o) {
		return Math.abs(x - o.x) < hw + o.hw && Math.abs(y - o.y) < hh + o.hh;
	}
}
