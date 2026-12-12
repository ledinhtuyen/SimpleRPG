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
	private static final Color GOLD = Ui.GOLD, PINK = new Color(255, 200, 255), GREY = new Color(210, 210, 225),
			DIM = new Color(170, 170, 190), YEL = new Color(255, 230, 150);
	private final Run run; // null: mở từ menu (không có thông tin đang có)
	private int page;
	private final Rectangle prev = new Rectangle(96, 330, 56, 90), next = new Rectangle(1128, 330, 56, 90),
			close = new Rectangle(Config.W / 2 - 110, 604, 220, 44);
	private final List<String> weapons = new ArrayList<String>(java.util.Arrays.asList(Upgrades.WEAPONS));
	private final int nW = weapons.size(), PAGES = nW + 3;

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
				: page <= nW ? "SỔ TAY · " + Upgrades.ALL.get(weapons.get(page - 1)).name.toUpperCase()
						: page == nW + 1 ? "SỔ TAY · NỘI TẠI" : "SỔ TAY · LÕI";
		Ui.centered(g, title, Config.W / 2, Y + 50, f(true, 32), GOLD);
		if (page == 0)
			renderOverview(g);
		else if (page <= nW)
			renderWeapon(g, weapons.get(page - 1));
		else if (page == nW + 1)
			renderPassives(g);
		else
			renderCores(g);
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
		Ui.centered(g, "Vũ khí bạn chọn đạt CẤP 5 + có nội tại ghép (cấp nào cũng được) → khi lên cấp sẽ có thẻ TIẾN HOÁ.",
				Config.W / 2, 160, f(false, 17), Color.WHITE);
		int y = 178;
		for (String k : weapons) {
			Upgrades.Evo e = Upgrades.EVOS.get(k);
			int have = run != null ? Upgrades.lv(run, k) : 0, hp = run != null ? Upgrades.lv(run, e.passive) : 0;
			g.setColor(have == Upgrades.EVO_LEVEL ? new Color(255, 215, 90, 36)
					: run != null && k.equals(run.weapon) ? new Color(120, 200, 255, 30) : new Color(255, 255, 255, 13));
			g.fillRect(130, y, 1020, 46);
			icon(g, k, 140, y + 6, 32);
			Ui.shadowText(g, Upgrades.ALL.get(k).name, 182, y + 21, f(true, 18), Color.WHITE);
			Ui.shadowText(g, "cấp 5", 182, y + 39, f(false, 13), have >= 5 ? new Color(120, 255, 140) : DIM);
			Ui.shadowText(g, "+", 380, y + 31, f(true, 26), GOLD);
			icon(g, e.passive, 410, y + 6, 32);
			Ui.shadowText(g, Upgrades.ALL.get(e.passive).name, 452, y + 21, f(true, 18), Color.WHITE);
			Ui.shadowText(g, hp > 0 ? "đang có cấp " + hp : "cấp bất kỳ", 452, y + 39, f(false, 13),
					hp > 0 ? new Color(120, 255, 140) : DIM);
			Ui.shadowText(g, "=", 640, y + 31, f(true, 26), GOLD);
			Ui.shadowText(g, "★ " + e.name, 672, y + 21, f(true, 18), PINK);
			Ui.shadowText(g, e.desc, 672, y + 39, f(false, 13), GREY);
			y += 50;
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
		Ui.shadowText(g, "Tối đa", 690, 164, f(true, 17), YEL);
		Ui.shadowText(g, "Ghép tiến hoá", 900, 164, f(true, 17), YEL);
		int y = 172;
		for (Upgrades.Upg u : Upgrades.ALL.values()) {
			if (u.kind != Upgrades.Kind.PASSIVE)
				continue;
			int have = run != null ? Upgrades.lv(run, u.key) : 0;
			g.setColor(have > 0 ? new Color(255, 215, 90, 41) : new Color(255, 255, 255, 13));
			g.fillRect(130, y, 1020, 38);
			icon(g, u.key, 138, y + 3, 30);
			Ui.shadowText(g, u.name, 180, y + 24, f(true, 17), Color.WHITE);
			if (have > 0)
				Ui.shadowText(g, "cấp " + have, 330, y + 24, f(false, 12), GOLD);
			Ui.shadowText(g, u.desc[0], 400, y + 24, f(false, 14), GREY);
			Ui.shadowText(g, Upgrades.pfmt(u.key, u.max), 690, y + 24, f(true, 15), new Color(120, 255, 140));
			String w = Upgrades.PARTNER.get(u.key);
			Ui.shadowText(g, w != null ? Upgrades.ALL.get(w).name + " → " + Upgrades.EVOS.get(w).name : "- (chỉ tăng chỉ số)",
					900, y + 24, f(false, 12), w != null ? PINK : new Color(150, 150, 170));
			y += 41;
		}
	}

	private void renderCores(Graphics2D g) {
		StringBuilder lv = new StringBuilder();
		for (int i = 0; i < Upgrades.CORE_LEVELS.length; i++)
			lv.append(i > 0 ? " / " : "").append(Upgrades.CORE_LEVELS[i]);
		Ui.centered(g, "Tới cấp " + lv + " bạn được chọn 1 trong 3 LÕI. Hiệu ứng kéo dài tới hết game.", Config.W / 2, 160, f(false, 17),
				Color.WHITE);
		String[] hd = { "Lõi", "Hiệu ứng", "Bạc", "Vàng", "Kim cương" };
		int[] hx = { 190, 400, 760, 880, 1000 };
		for (int i = 0; i < hd.length; i++)
			Ui.shadowText(g, hd[i], hx[i], 192, f(true, 15), YEL);
		int y = 200;
		for (Upgrades.Core c : Upgrades.CORES.values()) {
			boolean have = run != null && run.cores.containsKey(c.key);
			g.setColor(have ? new Color(255, 215, 90, 41) : new Color(255, 255, 255, 13));
			g.fillRect(130, y, 1020, 26);
			BufferedImage ic = Upgrades.coreIcon(c.key, 24);
			g.drawImage(ic, 138 + (24 - ic.getWidth()) / 2, y + 1, null);
			Ui.shadowText(g, c.name, 190, y + 19, f(true, 15), Color.WHITE);
			Ui.shadowText(g, c.desc("…"), 400, y + 19, f(false, 12), GREY);
			for (int t = 0; t < 3; t++)
				Ui.shadowText(g, c.val(t), hx[t + 2], y + 19, f(true, 15), Upgrades.TIER_MAIN[t]);
			y += 28;
		}
		Ui.centered(g, "Số lõi được chọn: " + (run != null ? run.corePicked : 0) + " / " + Upgrades.CORE_LEVELS.length
				+ "  ·  Lần chọn sau càng dễ ra Vàng / Kim cương.", Config.W / 2, y + 20, f(false, 14), new Color(200, 200, 215));
	}
}
