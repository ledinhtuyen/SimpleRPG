package game.gfx;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Hiệu ứng từ gói PVFX Foundry (nerijs, CC0): dải khung ngang trong res/fx/vfx/, thông số trong VfxData. */
public final class Vfx {
	private static final Map<String, BufferedImage[]> cache = new HashMap<String, BufferedImage[]>();

	private Vfx() {
	}

	private static int[] info(String name) {
		return VfxData.INFO.get(name);
	}

	private static BufferedImage[] frames(String name) {
		BufferedImage[] f = cache.get(name);
		if (f == null) {
			int[] i = info(name);
			f = Assets.frames(Assets.img("fx/vfx/" + name + ".png"), i[0], i[1], 0, i[2], 1);
			cache.put(name, f);
		}
		return f;
	}

	/** Số khung. */
	public static int count(String name) {
		return info(name)[2];
	}

	/** Thời gian mỗi khung (ms). */
	public static int frameMs(String name) {
		return info(name)[3];
	}

	/** Số tick (60/giây) để phát hết hiệu ứng một lần. */
	public static int totalTicks(String name) {
		int[] i = info(name);
		return (int) Math.ceil(i[2] * i[3] * 60 / 1000.0);
	}

	/** Khung ứng với tick t (lặp lại nếu vượt quá). */
	public static int frameAt(String name, int tick) {
		int[] i = info(name);
		return (int) (tick * 1000.0 / 60 / i[3]) % i[2];
	}

	/** Vẽ khung `frame`, neo tại (x, y), phóng to `scale`, xoay `angle` radian. */
	public static void draw(Graphics2D g, String name, int frame, double x, double y, double scale, double angle) {
		draw(g, name, frame, x, y, scale, angle, 1);
	}

	/** Như trên, nhưng kéo giãn thêm theo chiều dọc `scaleY` lần. */
	public static void draw(Graphics2D g, String name, int frame, double x, double y, double scale, double angle, double scaleY) {
		int[] i = info(name);
		BufferedImage im = frames(name)[Math.min(i[2] - 1, frame)];
		AffineTransform old = g.getTransform();
		g.translate(x, y);
		if (angle != 0)
			g.rotate(angle);
		g.drawImage(im, (int) Math.round(-i[4] * scale), (int) Math.round(-i[5] * scale * scaleY), (int) Math.round(i[0] * scale),
				(int) Math.round(i[1] * scale * scaleY), null);
		g.setTransform(old);
	}
}
