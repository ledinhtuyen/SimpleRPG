package game.world;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.core.Config;

/** Lưới 40x20 ô 32px: dữ liệu va chạm + ảnh nền đã dựng sẵn. */
public class Level {
	public static final int GROUND = 0, OBSTACLE = 1, WALL = 2, HAZARD = 3;
	public static final int T = Config.TILE;

	public final int cols = Config.COLS, rows = Config.ROWS;
	public final int[][] type = new int[Config.COLS][Config.ROWS];
	public BufferedImage image;

	public final int startC = 3, startR = 10;
	/** Cổng ra: cột cuối, các hàng exitR0..exitR1. */
	public final int exitC = Config.COLS - 1, exitR0 = 8, exitR1 = 11;
	public boolean exitOpen = false;
	public BufferedImage gateClosed;

	public boolean isSolidCell(int c, int r) {
		if (c < 0 || r < 0 || c >= cols || r >= rows)
			return true;
		int t = type[c][r];
		if (t == OBSTACLE || t == WALL)
			return true;
		// Cổng ra đóng chặn đường
		return c == exitC && r >= exitR0 && r <= exitR1 && !exitOpen;
	}

	public boolean solidAt(double px, double py) {
		return isSolidCell((int) Math.floor(px / T), (int) Math.floor(py / T));
	}

	/** Ô tường viền hoặc ngoài bản đồ (chặn cả quái bay). */
	public boolean wallAt(double px, double py) {
		int c = (int) Math.floor(px / T), r = (int) Math.floor(py / T);
		if (c < 0 || r < 0 || c >= cols || r >= rows)
			return true;
		return type[c][r] == WALL || (c == exitC && r >= exitR0 && r <= exitR1 && !exitOpen);
	}

	public boolean wallBlocked(double cx, double cy, double hw, double hh) {
		return wallAt(cx - hw, cy - hh) || wallAt(cx + hw, cy - hh) || wallAt(cx - hw, cy + hh)
				|| wallAt(cx + hw, cy + hh);
	}

	/** Hộp (tâm cx,cy; nửa kích thước hw,hh) có đè lên ô đặc nào không. */
	public boolean blocked(double cx, double cy, double hw, double hh) {
		return solidAt(cx - hw, cy - hh) || solidAt(cx + hw, cy - hh) || solidAt(cx - hw, cy + hh)
				|| solidAt(cx + hw, cy + hh);
	}

	public boolean hazardAt(double px, double py) {
		int c = (int) Math.floor(px / T), r = (int) Math.floor(py / T);
		return c >= 0 && r >= 0 && c < cols && r < rows && type[c][r] == HAZARD;
	}

	public double startX() {
		return startC * T + T / 2.0;
	}

	public double startY() {
		return startR * T + T / 2.0;
	}

	public void render(Graphics2D g, int offY) {
		g.drawImage(image, 0, offY, null);
		if (!exitOpen && gateClosed != null) {
			for (int r = exitR0; r <= exitR1; r++)
				g.drawImage(gateClosed, exitC * T, offY + r * T, null);
		}
	}
}
