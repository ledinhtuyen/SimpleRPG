package game.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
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

	/** Vòm đá cổng của TilesetTemple (3x3 ô) phóng 4 lần: lối đi tối rộng 96px = đúng 3 ô cổng. */
	private static BufferedImage arch() {
		if (arch == null)
			arch = Assets.scale(Assets.crop(Assets.img("tiles/Temple.png"), 128, 96, 48, 48), 4);
		return arch;
	}

	/**
	 * Cổng: vòm đá dựng ngay ngoài viền bản đồ (xoay theo tường), lối đi tối bên trong,
	 * và một tấm lưới sắt kéo lên/hạ xuống để đóng/mở.
	 */
	private void renderGate(Graphics2D g, Gate gate, int offY, double t) {
		double[] ax = { T, (cols - 1) * T, gate.cx(), gate.cx() };
		double[] ay = { gate.cy(), gate.cy(), T, (rows - 1) * T };
		double[] rot = { -Math.PI / 2, Math.PI / 2, 0, Math.PI };
		double p = gate.openness, e = p * p * (3 - 2 * p);
		AffineTransform old = g.getTransform();
		Shape oldClip = g.getClip();
		g.translate(ax[gate.side], offY + ay[gate.side]);
		g.rotate(rot[gate.side]);
		// toạ độ cục bộ: gốc ở giữa mép TRONG của hàng tường viền, trục -y hướng ra ngoài bản đồ
		g.drawImage(arch(), -96, -168, null);
		g.clipRect(-48, -136, 96, 136);
		if (p > 0) {
			int a = (int) (255 * (0.10 * Math.min(1, p * 2) + 0.05 * Math.sin(t * 5)));
			g.setColor(new Color(90, 255, 140, Math.max(0, Math.min(255, a))));
			g.fillRect(-48, -136, 96, 136);
		}
		if (p < 1) {
			int dy = (int) Math.round(-e * 136);
			g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
					java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			g.drawImage(leaves()[0], -48, -136 + dy, 64, 136, null);
			g.drawImage(leaves()[1], -16, -136 + dy, 64, 136, null);
		}
		g.setTransform(old); // trả transform TRƯỚC, rồi mới trả clip (clip được hiểu theo hệ toạ độ hiện tại)
		g.setClip(oldClip);
	}
}
