package game.screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.core.Config;
import game.gfx.Assets;

/** Các hàm vẽ giao diện dùng chung. */
final class Ui {
	static final Color GOLD = new Color(255, 214, 90);
	static final Color PANEL = new Color(18, 16, 28, 215);
	static final Color EDGE = new Color(230, 190, 90);

	private Ui() {
	}

	static void shadowText(Graphics2D g, String s, int x, int y, Font f, Color c) {
		g.setFont(f);
		g.setColor(new Color(0, 0, 0, 190));
		g.drawString(s, x + 2, y + 2);
		g.setColor(c);
		g.drawString(s, x, y);
	}

	static void centered(Graphics2D g, String s, int cx, int y, Font f, Color c) {
		g.setFont(f);
		int w = g.getFontMetrics().stringWidth(s);
		shadowText(g, s, cx - w / 2, y, f, c);
	}

	static void rightAligned(Graphics2D g, String s, int rx, int y, Font f, Color c) {
		g.setFont(f);
		int w = g.getFontMetrics().stringWidth(s);
		shadowText(g, s, rx - w, y, f, c);
	}

	static void panel(Graphics2D g, int x, int y, int w, int h) {
		g.setColor(PANEL);
		g.fillRoundRect(x, y, w, h, 14, 14);
		g.setColor(EDGE);
		g.drawRoundRect(x, y, w, h, 14, 14);
		g.setColor(new Color(230, 190, 90, 80));
		g.drawRoundRect(x + 3, y + 3, w - 6, h - 6, 10, 10);
	}

	static void bar(Graphics2D g, int x, int y, int w, int h, double frac, Color fill, Color back) {
		frac = Math.max(0, Math.min(1, frac));
		g.setColor(new Color(0, 0, 0, 200));
		g.fillRect(x - 2, y - 2, w + 4, h + 4);
		g.setColor(back);
		g.fillRect(x, y, w, h);
		g.setColor(fill);
		g.fillRect(x, y, (int) Math.round(w * frac), h);
		g.setColor(new Color(255, 255, 255, 60));
		g.fillRect(x, y, (int) Math.round(w * frac), Math.max(1, h / 3));
	}

	/** Nền: ảnh bản đồ tối đi để làm phông cho menu/kết thúc. */
	static void dimmedBackdrop(Graphics2D g, BufferedImage level, int alpha) {
		g.drawImage(level, 0, (Config.H - level.getHeight()) / 2, null);
		g.setColor(new Color(8, 6, 16, alpha));
		g.fillRect(0, 0, Config.W, Config.H);
	}
}
