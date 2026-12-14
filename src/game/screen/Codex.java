package game.screen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.core.Config;
import game.core.Input;
import game.core.Run;
import game.entity.Upgrades;
import game.gfx.Assets;

/**
 * Sổ tay nâng cấp: công thức tiến hoá, chỉ số từng cấp của vũ khí và nội tại. Là lớp phủ dùng trong menu / lúc
 * tạm dừng / lúc chọn nâng cấp.
 */
public class Codex {
	private static final Color GOLD = Ui.GOLD, PINK = new Color(255, 200, 255), GREY = new Color(210, 210, 225),
			DIM = new Color(170, 170, 190), YEL = new Color(255, 230, 150);
	private final Run run; // null: mở từ menu (không có thông tin đang có)
	private int page;
	private final Rectangle prev = new Rectangle(96, 330, 56, 90), next = new Rectangle(1128, 330, 56, 90),
			close = new Rectangle(Config.W / 2 - 110, 604, 220, 44);
	private static final int PAGES = 5;
	private static final String[] TITLES = {"NINJA", "VŨ KHÍ PHỤ · SAU ẢI 1", "TIẾN HÓA · SAU ẢI 4", "NỘI TẠI · TỐI ĐA 4", "LÕI · SAU ẢI 2, 5, 6"};
	private static final Upgrades.Kind[] KINDS = {Upgrades.Kind.WEAPON, Upgrades.Kind.EFFECT, Upgrades.Kind.EVO, Upgrades.Kind.PASSIVE, Upgrades.Kind.CORE};

	public Codex(Run run) {
		this.run = run;
	}

	private static boolean clicked(Input in, Rectangle r) {
		return in.mouseClicked && r.contains(in.mouseX, in.mouseY);
	}

	/** Trả về true khi người chơi đóng sổ tay. */
	public boolean update(Input in) {
		if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A) || clicked(in, prev)) {
			page = (page + PAGES - 1) % PAGES;
			Audio.play("move");
		}
		if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D) || clicked(in, next)) {
			page = (page + 1) % PAGES;
			Audio.play("move");
		}
		if (in.confirmPressed() || in.pausePressed() || in.wasPressed(KeyEvent.VK_H) || clicked(in, close)) {
			Audio.play("cancel");
			return true;
		}
		return false;
	}

	private static Font f(boolean bold, int px) {
		return Assets.ui(bold ? Font.BOLD : Font.PLAIN, px);
	}

	private void icon(Graphics2D g, String k, int x, int y, int size) {
		BufferedImage im = Upgrades.icon(k, size);
		g.drawImage(im, x + (size - im.getWidth()) / 2, y + (size - im.getHeight()) / 2, null);
	}

	public void render(Graphics2D g) {
		final int X = 90, Y = 60, PW = 1100, PH = 600;
		g.setColor(new Color(0, 0, 0, 200));
		g.fillRect(0, 0, Config.W, Config.H);
		Ui.panel(g, X, Y, PW, PH);
		Ui.centered(g, "SỔ TAY · " + TITLES[page], Config.W / 2, Y + 50, f(true, 30), GOLD);
		int i = 0, h = page == 2 ? 43 : page < 2 ? 82 : 54;
		for (Upgrades.Upg u : Upgrades.ALL.values()) {
			if (u.kind != KINDS[page]) continue;
			int y = 148 + i * h;
			boolean owned = run != null && (run.build.containsKey(u.key) || run.cores.contains(u.key) || run.branch.equals(u.key));
			g.setColor(owned ? new Color(50, 120, 108, 130) : new Color(255, 255, 255, 16));
			g.fillRect(166, y, 948, h - 4);
			icon(g, u.key, 180, y + h / 2 - 18, 32);
			String name = u.name;
			if (page == 0) name = Assets.SKIN_NAMES[i] + " · " + name;
			if (page == 2) name = Upgrades.ALL.get(Upgrades.MAIN[i / 2]).name + " · " + name;
			if (owned && page == 3) name += "  " + run.build.get(u.key) + "/3";
			Ui.shadowText(g, name, 226, y + h / 2 + 4, f(true, 16), owned ? GOLD : Color.WHITE);
			String detail = page == 0 ? Upgrades.TRAITS[i] : u.desc[0];
			Ui.shadowText(g, detail, 490, y + h / 2 + (page < 2 ? -7 : 4), f(false, 16), GREY);
			if (page < 2) Ui.shadowText(g, page == 0 ? u.desc[0] : "Cấp 3 · " + u.desc[2], 490, y + h / 2 + 17, f(false, 16), PINK);
			i++;
		}
		Ui.centered(g, "◀", prev.x + 28, prev.y + 58, f(true, 40), new Color(190, 235, 255));
		Ui.centered(g, "▶", next.x + 28, next.y + 58, f(true, 40), new Color(190, 235, 255));
		for (i = 0; i < PAGES; i++) {
			g.setColor(i == page ? GOLD : new Color(255, 255, 255, 80));
			g.fillRect(Config.W / 2 - PAGES * 11 + i * 22, Y + 66, 14, 6);
		}
		g.setColor(new Color(18, 16, 28, 225));
		g.fillRoundRect(close.x, close.y, close.width, close.height, 12, 12);
		g.setColor(Ui.EDGE);
		g.setStroke(new BasicStroke(2));
		g.drawRoundRect(close.x, close.y, close.width, close.height, 12, 12);
		g.setStroke(new BasicStroke(1));
		Ui.centered(g, "Đóng", Config.W / 2, close.y + 31, f(true, 24), Color.WHITE);
		Ui.centered(g, "◀ ▶ hoặc A / D chuyển trang · H / Esc / Enter đóng", Config.W / 2, Y + PH + 18, f(false, 15),
				new Color(200, 200, 215));
	}

}
