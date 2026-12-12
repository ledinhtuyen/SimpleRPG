package game.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.image.BufferedImage;

import game.core.Config;
import game.gfx.Assets;

/** Lưới 80x44 ô 32px: dữ liệu va chạm + ảnh nền đã dựng sẵn. */
public class Level {
	public static final int GROUND = 0, OBSTACLE = 1, WALL = 2, HAZARD = 3;
	public static final int T = Config.TILE;

	public final int cols = Config.COLS, rows = Config.ROWS;
	public final int[][] type = new int[Config.COLS][Config.ROWS];
	public BufferedImage image;

	public Gate entry = new Gate(Gate.LEFT, 20), exit = new Gate(Gate.RIGHT, 20);
	/** Lúc vào ải cả hai cổng đang mở; nhân vật đi vào rồi chúng đóng sập lại. */
	public boolean introOpen = true;
	/** Cổng ra mở khi dọn xong ải. */
	public boolean exitOpen = false;
	/** Hang động: tầm nhìn bị giới hạn trong vòng sáng quanh nhân vật. */
	public boolean dark;
	/** Tâm đấu trường (nơi trùm xuất hiện). */
	public final int arenaC = Config.COLS / 2, arenaR = Config.ROWS / 2;
	public BufferedImage gateClosed;

	/** Nhân vật đã bước vào ô cổng ra. */
	public boolean exitReached(double px, double py) {
		return exit.contains((int) Math.floor(px / T), (int) Math.floor(py / T));
	}

	private boolean gateSolid(int c, int r) {
		return (entry.contains(c, r) && entry.blocking()) || (exit.contains(c, r) && exit.blocking());
	}

	public boolean isSolidCell(int c, int r) {
		if (c < 0 || r < 0 || c >= cols || r >= rows)
			return true;
		int t = type[c][r];
		if (t == OBSTACLE || t == WALL)
			return true;
		return gateSolid(c, r);
	}

	public boolean solidAt(double px, double py) {
		return isSolidCell((int) Math.floor(px / T), (int) Math.floor(py / T));
	}

	/** Ô tường viền hoặc ngoài bản đồ (chặn cả quái bay). */
	public boolean wallAt(double px, double py) {
		int c = (int) Math.floor(px / T), r = (int) Math.floor(py / T);
		if (c < 0 || r < 0 || c >= cols || r >= rows)
			return true;
		return type[c][r] == WALL || gateSolid(c, r);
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
		return entry.cx();
	}

	public double startY() {
		return entry.cy();
	}

	/** Chạy hoạt ảnh mở/đóng cổng mỗi tick. */
	public void update() {
		entry.open = introOpen;
		exit.open = introOpen || exitOpen;
		entry.update();
		exit.update();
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
		renderGate(g, entry, offY, t);
		renderGate(g, exit, offY, t);
	}

	private static BufferedImage arch;
	private static BufferedImage[] grates;

	/** Ô vòm nhỏ (lối đi tối) của TilesetTemple: một ô 32x32, lối đi tối nằm ở (2,4) kích thước 28x22. */
	private static BufferedImage arch() {
		if (arch == null)
			arch = Assets.tile("Temple", 9, 9);
		return arch;
	}

	/** Hai tấm lưới sắt nhỏ (cắt từ GateBars) vừa khít lối đi 28x22. */
	private static BufferedImage[] grates() {
		if (grates == null) {
			BufferedImage sheet = Assets.img("tiles/GateBars.png");
			grates = new BufferedImage[] { Assets.scale(Assets.crop(sheet, 6, 5, 14, 11), Assets.S),
					Assets.scale(Assets.crop(sheet, 33, 5, 14, 11), Assets.S) };
		}
		return grates;
	}

	/** Cổng nhỏ: mỗi ô là một vòm đá nhỏ, bên trong có lưới sắt kéo lên (mở) / hạ xuống (đóng). */
	private void renderGate(Graphics2D g, Gate gate, int offY, double t) {
		double p = gate.openness, e = p * p * (3 - 2 * p);
		Shape oldClip = g.getClip();
		int i = 0;
		for (int c = gate.c0; c <= gate.c1; c++)
			for (int r = gate.r0; r <= gate.r1; r++, i++) {
				int x = c * T, y = offY + r * T;
				g.drawImage(arch(), x, y, null);
				g.clipRect(x + 2, y + 4, 28, 22);
				if (p > 0) {
					int a = (int) (255 * (0.14 * Math.min(1, p * 2) + 0.06 * Math.sin(t * 5)));
					g.setColor(new Color(90, 255, 140, Math.max(0, Math.min(255, a))));
					g.fillRect(x + 2, y + 4, 28, 22);
				}
				if (p < 1)
					g.drawImage(grates()[i % 2], x + 2, (int) Math.round(y + 4 - e * 22), null);
				g.setClip(oldClip);
			}
	}
}
