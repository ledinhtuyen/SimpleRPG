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

	public boolean overlaps(Entity o) {
		return Math.abs(x - o.x) < hw + o.hw && Math.abs(y - o.y) < hh + o.hh;
	}
}
