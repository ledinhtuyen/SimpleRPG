package game.screen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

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
	private static final int PAGES = 7;
	private static final Color GOLD = Ui.GOLD, PINK = new Color(255, 200, 255), GREY = new Color(210, 210, 225),
			DIM = new Color(170, 170, 190), YEL = new Color(255, 230, 150);
	private final Run run; // null: mở từ menu (không có thông tin đang có)
	private int page;
	private final Rectangle prev = new Rectangle(96, 330, 56, 90), next = new Rectangle(1128, 330, 56, 90),
			close = new Rectangle(Config.W / 2 - 110, 604, 220, 44);
	private final List<String> weapons = new ArrayList<String>(Upgrades.EVOS.keySet());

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

	private Upgrades.Stats stats() {
		return run != null ? Upgrades.stats(run) : new Upgrades.Stats();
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
		String title = page == 0 ? "SỔ TAY · TIẾN HOÁ VŨ KHÍ"
				: page <= 5 ? "SỔ TAY · " + Upgrades.ALL.get(weapons.get(page - 1)).name.toUpperCase() : "SỔ TAY · NỘI TẠI";
		Ui.centered(g, title, Config.W / 2, Y + 50, f(true, 32), GOLD);
		if (page == 0)
			renderOverview(g);
		else if (page <= 5)
			renderWeapon(g, weapons.get(page - 1));
		else
			renderPassives(g);
		Ui.centered(g, "◀", prev.x + 28, prev.y + 58, f(true, 40), new Color(190, 235, 255));
		Ui.centered(g, "▶", next.x + 28, next.y + 58, f(true, 40), new Color(190, 235, 255));
		for (int i = 0; i < PAGES; i++) {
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

	private void renderOverview(Graphics2D g) {
		Ui.centered(g, "Vũ khí đạt CẤP 5 + có nội tại ghép (cấp nào cũng được) → khi lên cấp sẽ xuất hiện thẻ TIẾN HOÁ.",
				Config.W / 2, 168, f(false, 19), Color.WHITE);
		Ui.centered(g, "Thẻ tiến hoá luôn được ưu tiên hiện ra. Vũ khí cấp 4+ sẽ hay gợi ý nội tại ghép của nó.",
				Config.W / 2, 194, f(false, 17), new Color(200, 200, 215));
		int y = 214;
		for (String k : weapons) {
			Upgrades.Evo e = Upgrades.EVOS.get(k);
			int have = run != null ? Upgrades.lv(run, k) : 0, hp = run != null ? Upgrades.lv(run, e.passive) : 0;
			g.setColor(have == Upgrades.EVO_LEVEL ? new Color(255, 215, 90, 36) : new Color(255, 255, 255, 13));
			g.fillRect(130, y, 1020, 66);
			icon(g, k, 142, y + 8, 40);
			Ui.shadowText(g, Upgrades.ALL.get(k).name, 192, y + 28, f(true, 21), Color.WHITE);
			Ui.shadowText(g, "cấp 5", 192, y + 52, f(false, 15), have >= 5 ? new Color(120, 255, 140) : DIM);
			Ui.shadowText(g, "+", 400, y + 40, f(true, 30), GOLD);
			icon(g, e.passive, 436, y + 8, 40);
			Ui.shadowText(g, Upgrades.ALL.get(e.passive).name, 486, y + 28, f(true, 21), Color.WHITE);
			Ui.shadowText(g, hp > 0 ? "đang có cấp " + hp : "cấp bất kỳ", 486, y + 52, f(false, 15),
					hp > 0 ? new Color(120, 255, 140) : DIM);
			Ui.shadowText(g, "=", 680, y + 40, f(true, 30), GOLD);
			icon(g, k, 716, y + 8, 40);
			Ui.shadowText(g, "★ " + e.name, 766, y + 28, f(true, 21), PINK);
			Ui.shadowText(g, e.desc, 766, y + 52, f(false, 14), GREY);
			y += 74;
		}
	}

	private void renderWeapon(Graphics2D g, String k) {
		Upgrades.Stats st = stats();
		String[][] cols = Upgrades.WCOLS.get(k);
		Upgrades.Upg u = Upgrades.ALL.get(k);
		int have = run != null ? Upgrades.lv(run, k) : 0;
		icon(g, k, 130, 128, 40);
		Ui.shadowText(g, u.name, 182, 160, f(true, 24), Color.WHITE);
		Ui.shadowText(g, u.desc[0], 442, 160, f(false, 17), GREY);
		int x0 = 130, cw = 130, noteX = x0 + 90 + cols.length * cw, y = 206;
		Ui.shadowText(g, "Cấp", x0 + 10, y, f(true, 17), YEL);
		for (int i = 0; i < cols.length; i++)
			Ui.shadowText(g, cols[i][1], x0 + 90 + i * cw, y, f(true, 17), YEL);
		Ui.shadowText(g, "Thay đổi", noteX, y, f(true, 17), YEL);
		y += 16;
		Upgrades.Evo evo = Upgrades.EVOS.get(k);
		for (int l = 1; l <= Upgrades.EVO_LEVEL; l++) {
			boolean isEvo = l == Upgrades.EVO_LEVEL;
			g.setColor(isEvo ? new Color(255, 140, 255, 33) : l == have ? new Color(255, 215, 90, 46)
					: l % 2 == 1 ? new Color(255, 255, 255, 13) : new Color(255, 255, 255, 0));
			g.fillRect(x0, y, 1020, 42);
			int cy = y + 28;
			Color col = isEvo ? PINK : Color.WHITE;
			Ui.shadowText(g, (isEvo ? "★ Tiến hoá" : "Cấp " + l) + (l == have ? " ◀" : ""), x0 + 10, cy, f(true, isEvo ? 14 : 18), col);
			for (int i = 0; i < cols.length; i++)
				Ui.shadowText(g, Upgrades.cell(k, cols[i], l, st), x0 + 90 + i * cw, cy, f(false, 19), col);
			Ui.shadowText(g, isEvo ? evo.name + ": " + evo.desc : u.desc[l - 1], noteX, cy, f(false, 15), isEvo ? PINK : GREY);
			y += 46;
		}
		icon(g, evo.passive, 130, y + 12, 32);
		Ui.shadowText(g, "Tiến hoá: " + u.name + " cấp 5 + " + Upgrades.ALL.get(evo.passive).name + " ("
				+ Upgrades.pfmt(evo.passive, 1) + " ở cấp 1)  →  " + evo.name, 172, y + 34, f(true, 18), PINK);
		if (st.dmg != 1 || st.cd != 1)
			Ui.shadowText(g, "Sát thương / thời gian hồi trong bảng đã tính nội tại của bạn.", 130, y + 66, f(false, 14), DIM);
	}

	private void renderPassives(Graphics2D g) {
		Ui.shadowText(g, "Nội tại", 190, 164, f(true, 17), YEL);
		Ui.shadowText(g, "Mỗi cấp", 400, 164, f(true, 17), YEL);
		Ui.shadowText(g, "Tối đa (cấp 5)", 690, 164, f(true, 17), YEL);
		Ui.shadowText(g, "Ghép tiến hoá", 900, 164, f(true, 17), YEL);
		int y = 176;
		for (Upgrades.Upg u : Upgrades.ALL.values()) {
			if (u.kind != Upgrades.Kind.PASSIVE)
				continue;
			int have = run != null ? Upgrades.lv(run, u.key) : 0;
			g.setColor(have > 0 ? new Color(255, 215, 90, 41) : new Color(255, 255, 255, 13));
			g.fillRect(130, y, 1020, 50);
			icon(g, u.key, 140, y + 9, 32);
			Ui.shadowText(g, u.name, 190, y + 25, f(true, 19), Color.WHITE);
			if (have > 0)
				Ui.shadowText(g, "đang có cấp " + have, 190, y + 43, f(false, 13), GOLD);
			Ui.shadowText(g, u.desc[0], 400, y + 30, f(false, 15), GREY);
			Ui.shadowText(g, Upgrades.pfmt(u.key, 5), 690, y + 30, f(true, 16), new Color(120, 255, 140));
			String w = Upgrades.PARTNER.get(u.key);
			Ui.shadowText(g, w != null ? Upgrades.ALL.get(w).name + " → " + Upgrades.EVOS.get(w).name : "- (chỉ tăng chỉ số)",
					900, y + 30, f(false, 13), w != null ? PINK : new Color(150, 150, 170));
			y += 56;
		}
	}
}
