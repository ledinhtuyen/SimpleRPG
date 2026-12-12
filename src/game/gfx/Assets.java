package game.gfx;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

/**
 * Nạp và cắt toàn bộ đồ họa từ thư mục res/ (gói "Ninja Adventure" của pixel-boy, CC0).
 * Mọi ảnh trả về đã được phóng 2x (nearest) trừ khi ghi chú khác.
 */
public final class Assets {
	public static final int S = 2; // hệ số phóng pixel-art
	public static final int DOWN = 0, UP = 1, LEFT = 2, RIGHT = 3;

	public static final String[] SKINS = { "NinjaGreen", "NinjaBlue", "NinjaDark", "NinjaFire", "NinjaLeaf" };
	public static final String[] SKIN_NAMES = { "Lá Xanh", "Lam Thủy", "Hắc Ảnh", "Hỏa Long", "Thanh Phong" };

	private static final Map<String, BufferedImage> raw = new HashMap<String, BufferedImage>();
	private static final Map<BufferedImage, BufferedImage> white = new HashMap<BufferedImage, BufferedImage>();
	private static final Map<String, BufferedImage[][]> monsters = new HashMap<String, BufferedImage[][]>();
	private static Font pixelFont;

	private Assets() {
	}

	public static void init() {
		if (!new File("res").isDirectory()) {
			throw new IllegalStateException("Không thấy thư mục res/. Hãy chạy game từ thư mục gốc của dự án.");
		}
		try {
			pixelFont = Font.createFont(Font.TRUETYPE_FONT, new File("res/ui/NormalFont.ttf"));
		} catch (Exception e) {
			pixelFont = new Font(Font.MONOSPACED, Font.BOLD, 12);
		}
	}

	// ---------- nạp ảnh ----------

	/** Ảnh gốc (chưa phóng) theo đường dẫn tương đối so với res/. */
	public static BufferedImage img(String path) {
		BufferedImage im = raw.get(path);
		if (im == null) {
			try {
				im = ImageIO.read(new File("res/" + path));
			} catch (IOException e) {
				throw new IllegalStateException("Không đọc được res/" + path, e);
			}
			raw.put(path, im);
		}
		return im;
	}

	public static BufferedImage scale(BufferedImage src, int s) {
		BufferedImage out = new BufferedImage(src.getWidth() * s, src.getHeight() * s, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < out.getHeight(); y++)
			for (int x = 0; x < out.getWidth(); x++)
				out.setRGB(x, y, src.getRGB(x / s, y / s));
		return out;
	}

	public static BufferedImage crop(BufferedImage sheet, int x, int y, int w, int h) {
		return sheet.getSubimage(x, y, w, h);
	}

	/** Cắt `count` khung w*h liên tiếp trên hàng `row` (đơn vị pixel của hàng: y = row*h), rồi phóng s lần. */
	public static BufferedImage[] frames(BufferedImage sheet, int w, int h, int row, int count, int s) {
		BufferedImage[] out = new BufferedImage[count];
		for (int i = 0; i < count; i++)
			out[i] = scale(crop(sheet, i * w, row * h, w, h), s);
		return out;
	}

	public static BufferedImage[] strip(String path, int w, int h, int count) {
		return frames(img(path), w, h, 0, count, S);
	}

	public static BufferedImage flipH(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++)
			for (int x = 0; x < src.getWidth(); x++)
				out.setRGB(src.getWidth() - 1 - x, y, src.getRGB(x, y));
		return out;
	}

	public static BufferedImage[] flipAll(BufferedImage[] in) {
		BufferedImage[] out = new BufferedImage[in.length];
		for (int i = 0; i < in.length; i++)
			out[i] = flipH(in[i]);
		return out;
	}

	/** Bản trắng toàn thân của ảnh (dùng cho hiệu ứng nháy khi trúng đòn). */
	public static BufferedImage whiten(BufferedImage src) {
		BufferedImage w = white.get(src);
		if (w == null) {
			w = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < src.getHeight(); y++)
				for (int x = 0; x < src.getWidth(); x++) {
					int p = src.getRGB(x, y);
					w.setRGB(x, y, (p & 0xFF000000) | 0xFFFFFF);
				}
			white.put(src, w);
		}
		return w;
	}

	public static BufferedImage tint(BufferedImage src, float r, float g, float b) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++)
			for (int x = 0; x < src.getWidth(); x++) {
				int p = src.getRGB(x, y);
				int a = p >>> 24;
				int rr = Math.min(255, (int) (((p >> 16) & 255) * r));
				int gg = Math.min(255, (int) (((p >> 8) & 255) * g));
				int bb = Math.min(255, (int) ((p & 255) * b));
				out.setRGB(x, y, (a << 24) | (rr << 16) | (gg << 8) | bb);
			}
		return out;
	}

	// ---------- tile ----------

	/** Ô tile 16x16 tại (cột, hàng) của tileset `sheet` (Floor, Nature, Water...), phóng thành 32x32. */
	public static BufferedImage tile(String sheet, int col, int row) {
		return scale(crop(img("tiles/" + sheet + ".png"), col * 16, row * 16, 16, 16), S);
	}

	/** Khối 2x2 ô tile (32x32 px gốc) bắt đầu tại (cột, hàng), phóng thành 64x64. */
	public static BufferedImage tile2(String sheet, int col, int row) {
		return scale(crop(img("tiles/" + sheet + ".png"), col * 16, row * 16, 32, 32), S);
	}

	public static BufferedImage over(BufferedImage base, BufferedImage top) {
		BufferedImage out = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.drawImage(base, 0, 0, null);
		g.drawImage(top, 0, 0, null);
		g.dispose();
		return out;
	}

	// ---------- nhân vật ----------

	/** [hướng][4 khung] bước đi của ninja. */
	/** Sheet 4x4: mỗi CỘT là một hướng (xuống, lên, trái, phải), mỗi HÀNG là một khung bước. */
	private static BufferedImage[] column(BufferedImage sheet, int d) {
		BufferedImage[] o = new BufferedImage[4];
		for (int r = 0; r < 4; r++)
			o[r] = scale(crop(sheet, d * 16, r * 16, 16, 16), S);
		return o;
	}

	public static BufferedImage[][] playerWalk(int skin) {
		BufferedImage sheet = img("actors/player/" + SKINS[skin] + "/Walk.png");
		BufferedImage[][] out = new BufferedImage[4][];
		for (int d = 0; d < 4; d++)
			out[d] = column(sheet, d);
		return out;
	}

	/** [hướng] tư thế đứng yên. */
	public static BufferedImage[] playerIdle(int skin) {
		BufferedImage[][] w = playerWalk(skin);
		return new BufferedImage[] { w[DOWN][0], w[UP][0], w[LEFT][0], w[RIGHT][0] };
	}

	public static BufferedImage playerDead(int skin) {
		return scale(img("actors/player/" + SKINS[skin] + "/Dead.png"), S);
	}

	public static BufferedImage face(int skin) {
		return scale(img("actors/player/" + SKINS[skin] + "/Faceset.png"), S);
	}

	/** [hướng][4 khung] của quái trong res/actors/monster/<name>.png (sheet 64x64). */
	public static BufferedImage[][] monster(String name) {
		BufferedImage[][] m = monsters.get(name);
		if (m == null) {
			BufferedImage sheet = img("actors/monster/" + name + ".png");
			m = new BufferedImage[4][];
			for (int d = 0; d < 4; d++)
				m[d] = column(sheet, d);
			monsters.put(name, m);
		}
		return m;
	}

	// ---------- font ----------

	/** Font pixel của gói (chỉ có chữ không dấu và số). */
	public static Font pixel(float size) {
		return pixelFont.deriveFont(size);
	}

	/** Font hệ thống cho chữ tiếng Việt có dấu. */
	public static Font ui(int style, float size) {
		return new Font("Dialog", style, Math.round(size)).deriveFont(size);
	}
}
