package game.world;

import game.core.Config;

/** Một cổng sắt rộng 4 ô trên viền bản đồ, có hoạt ảnh mở/đóng. */
public class Gate {
	/** Cổng nằm trên một trong 4 bức tường. */
	public static final int LEFT = 0, RIGHT = 1, TOP = 2, BOTTOM = 3;
	/** Hướng đi VÀO trong bản đồ từ cổng ở mỗi tường. */
	public static final int[][] DIR = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
	public static final int[] OPP = { RIGHT, LEFT, BOTTOM, TOP };
	private static final int T = Config.TILE;

	public final int side;
	/** Ô đầu tiên của cổng dọc theo tường. */
	public final int a;
	public final int c0, c1, r0, r1;
	public boolean open = true;
	public double openness = 1;

	public Gate(int side, int a) {
		this.side = side;
		this.a = a;
		if (side == LEFT) {
			c0 = c1 = 0;
			r0 = a;
			r1 = a + 3;
		} else if (side == RIGHT) {
			c0 = c1 = Config.COLS - 1;
			r0 = a;
			r1 = a + 3;
		} else if (side == TOP) {
			r0 = r1 = 0;
			c0 = a;
			c1 = a + 3;
		} else {
			r0 = r1 = Config.ROWS - 1;
			c0 = a;
			c1 = a + 3;
		}
	}

	public boolean contains(int c, int r) {
		return c >= c0 && c <= c1 && r >= r0 && r <= r1;
	}

	public double cx() {
		return (c0 + c1 + 1) * T / 2.0;
	}

	public double cy() {
		return (r0 + r1 + 1) * T / 2.0;
	}

	/** Cổng ở tường trái/phải. */
	public boolean vertical() {
		return side < 2;
	}

	/** Ô trống đầu tiên ngay phía trong cổng. */
	public int[] innerCell() {
		int[] d = DIR[side];
		return vertical() ? new int[] { c0 + d[0], a + 1 } : new int[] { a + 1, r0 + d[1] };
	}

	/** Điểm cách tâm cổng k ô về phía trong bản đồ. */
	public double[] inner(double k) {
		int[] d = DIR[side];
		return new double[] { cx() + d[0] * k * T, cy() + d[1] * k * T };
	}

	public boolean blocking() {
		return openness < 0.6;
	}

	public void update() {
		double target = open ? 1 : 0;
		if (openness < target)
			openness = Math.min(target, openness + 1 / 40.0);
		else if (openness > target)
			openness = Math.max(target, openness - 1 / 30.0);
	}
}
