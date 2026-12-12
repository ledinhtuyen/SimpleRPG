package game.world;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.image.BufferedImage;

import game.core.Config;
import game.gfx.Assets;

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
	/** 0 = cổng đóng kín, 1 = mở hẳn (hoạt ảnh). */
	public double openness = 0;
	public BufferedImage gateClosed;

	public boolean isSolidCell(int c, int r) {
		if (c < 0 || r < 0 || c >= cols || r >= rows)
			return true;
		int t = type[c][r];
		if (t == OBSTACLE || t == WALL)
			return true;
		// Cổng ra đóng chặn đường
		return c == exitC && r >= exitR0 && r <= exitR1 && gateBlocking();
	}

	public boolean solidAt(double px, double py) {
		return isSolidCell((int) Math.floor(px / T), (int) Math.floor(py / T));
	}

	/** Ô tường viền hoặc ngoài bản đồ (chặn cả quái bay). */
	public boolean wallAt(double px, double py) {
		int c = (int) Math.floor(px / T), r = (int) Math.floor(py / T);
		if (c < 0 || r < 0 || c >= cols || r >= rows)
			return true;
		return type[c][r] == WALL || (c == exitC && r >= exitR0 && r <= exitR1 && gateBlocking());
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

	/** Chạy hoạt ảnh mở/đóng cổng mỗi tick. */
	public void update() {
		double target = exitOpen ? 1 : 0;
		if (openness < target)
			openness = Math.min(target, openness + 1 / 40.0);
		else if (openness > target)
			openness = Math.max(target, openness - 1 / 30.0);
	}

	/** Cổng chặn đường khi chưa mở đủ rộng. */
	public boolean gateBlocking() {
		return openness < 0.6;
	}

	private static BufferedImage[] leaves;

	/** Hai cánh cổng sắt (TilesetTemple): [cánh trên, cánh dưới], mỗi cánh 32x64. */
	private static BufferedImage[] leaves() {
		if (leaves == null) {
			BufferedImage sheet = Assets.img("tiles/GateBars.png");
			leaves = new BufferedImage[] { Assets.scale(Assets.crop(sheet, 5, 1, 16, 32), Assets.S),
					Assets.scale(Assets.crop(sheet, 32, 1, 16, 32), Assets.S) };
		}
		return leaves;
	}

	public void render(Graphics2D g, int offY) {
		g.drawImage(image, 0, offY, null);
		double t = System.currentTimeMillis() / 1000.0;
		int gx = exitC * T, gy = offY + exitR0 * T, gh = (exitR1 - exitR0 + 1) * T;
		Color VOID = new Color(17, 34, 34);

		// Cổng VÀO: cửa vòm tối ở tường trái + bệ sáng dưới chân nhân vật
		int ey = offY + (startR - 1) * T;
		g.setColor(VOID);
		g.fillRect(0, ey, T, 3 * T);
		g.setColor(new Color(140, 215, 255, 230));
		g.setStroke(new BasicStroke(2));
		g.drawRect(1, ey + 1, T - 2, 3 * T - 2);
		int sx = startC * T + T / 2, sy = offY + startR * T + T / 2;
		g.setColor(new Color(110, 200, 255, (int) (115 + 60 * Math.sin(t * 3))));
		g.setStroke(new BasicStroke(3));
		g.drawOval(sx - 26, sy - 4, 52, 24);
		label(g, "VÀO", 2, ey + 3 * T / 2 + 5, 13, new Color(220, 245, 255));

		// Cổng RA: ô tối + hai cánh cổng sắt trượt lên/xuống
		double p = openness, e = p * p * (3 - 2 * p);
		int slide = (int) Math.round(e * (gh / 2.0));
		g.setColor(VOID);
		g.fillRect(gx, gy, T, gh);
		if (p > 0) {
			int a = (int) (255 * (0.10 * Math.min(1, p * 2) + 0.06 * Math.sin(t * 5)));
			g.setColor(new Color(90, 255, 140, Math.max(0, Math.min(255, a))));
			g.fillRect(gx, gy, T, gh);
		}
		if (p < 1) {
			Shape old = g.getClip();
			g.clipRect(gx, gy, T, gh);
			g.drawImage(leaves()[0], gx, gy - slide, null);
			g.drawImage(leaves()[1], gx, gy + gh / 2 + slide, null);
			g.setClip(old);
		}
		g.setColor(exitOpen ? new Color(140, 255, 170) : new Color(255, 110, 110));
		g.setStroke(new BasicStroke(2));
		g.drawRect(gx + 1, gy + 1, T - 2, gh - 2);
		if (!exitOpen) {
			tag(g, "CỔNG RA (khóa)", gy - 22, new Color(255, 170, 170));
		} else {
			tag(g, "CỔNG RA - đi vào đây!", gy - 22, new Color(170, 255, 190));
			if (p > 0.8) {
				int cy = gy + gh / 2;
				for (int i = 0; i < 4; i++) {
					int x = (int) (gx - 28 - i * 30 + ((t * 40) % 30));
					g.setColor(new Color(120, 255, 160, Math.max(0, 230 - i * 50)));
					g.fillPolygon(new int[] { x, x + 14, x }, new int[] { cy - 10, cy, cy + 10 }, 3);
				}
			}
		}
		g.setStroke(new BasicStroke(1));
	}

	private static void label(Graphics2D g, String s, int x, int y, int size, Color c) {
		g.setFont(new Font("Dialog", Font.BOLD, size));
		g.setColor(new Color(0, 0, 0, 190));
		g.drawString(s, x + 1, y + 1);
		g.setColor(c);
		g.drawString(s, x, y);
	}

	private static void tag(Graphics2D g, String s, int y, Color c) {
		g.setFont(new Font("Dialog", Font.BOLD, 15));
		int w = g.getFontMetrics().stringWidth(s) + 16;
		int x = Config.W - w - 40;
		g.setColor(new Color(10, 8, 20, 217));
		g.fillRoundRect(x, y, w, 24, 8, 8);
		g.setColor(c);
		g.drawRoundRect(x, y, w, 24, 8, 8);
		g.drawString(s, x + 8, y + 17);
	}
}
