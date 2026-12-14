package game.screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.entity.Jutsu;
import game.core.Config;
import game.core.Game;
import game.core.Input;
import game.core.Medals;
import game.gfx.Assets;
import game.world.LevelGenerator;
import game.world.Stages;

public class MenuScreen extends Screen {
	private static final String[] ITEMS = { "Bắt đầu", "Sổ tay nâng cấp", "Cách chơi", "Thoát" };
	private BufferedImage backdrop;
	private final BufferedImage[] hero = new BufferedImage[Assets.SKINS.length];
	private int sel = 0;
	private boolean howTo = false;
	private Codex codex;

	@Override
	public void onEnter() {
		backdrop = LevelGenerator.generate(Stages.get(0).theme, 424242L, false).image;
		for (int i = 0; i < hero.length; i++) {
			hero[i] = Assets.frames(Assets.img("actors/player/" + Assets.SKINS[i] + "/Walk.png"), 16, 16, 0, 1, 6)[0];
		}
		Audio.playMusic("menu");
	}

	private int itemY(int i) {
		return 432 + i * 58;
	}

	@Override
	public void update() {
		Input in = Game.get().input;
		if (codex != null) {
			if (codex.update(in))
				codex = null;
			return;
		}
		if (howTo) {
			if (in.confirmPressed() || in.pausePressed() || in.mouseClicked) {
				howTo = false;
				Audio.play("cancel");
			}
			return;
		}
		if (Medals.has(Medals.VICTORY) && (in.wasPressed(KeyEvent.VK_V) ||
				(in.mouseClicked && new java.awt.Rectangle(912, 438, 272, 54).contains(in.mouseX, in.mouseY)))) {
			Game.get().endless = true;
			Game.get().setScreen(new WeaponScreen(Game.get().skin));
			return;
		}
		if (in.wasPressed(KeyEvent.VK_UP) || in.wasPressed(KeyEvent.VK_W)) {
			sel = (sel + ITEMS.length - 1) % ITEMS.length;
			Audio.play("move");
		}
		if (in.wasPressed(KeyEvent.VK_DOWN) || in.wasPressed(KeyEvent.VK_S)) {
			sel = (sel + 1) % ITEMS.length;
			Audio.play("move");
		}
		Game game = Game.get();
		int n = Assets.SKINS.length;
		if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) {
			game.skin = (game.skin + n - 1) % n;
			Audio.play("move");
		}
		if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) {
			game.skin = (game.skin + 1) % n;
			Audio.play("move");
		}
		// Chuột: rê để chọn, bấm để xác nhận
		boolean clicked = false;
		for (int i = 0; i < ITEMS.length; i++) {
			if (Math.abs(in.mouseX - 640) < 170 && Math.abs(in.mouseY - (itemY(i) - 14)) < 26) {
				if (sel != i)
					Audio.play("move");
				sel = i;
				clicked = in.mouseClicked;
			}
		}
		if (in.confirmPressed() || clicked)
			choose(sel);
	}

	private void choose(int i) {
		Audio.play("accept");
		Game game = Game.get();
		if (i == 0) {
			game.endless = false;
			game.setScreen(new StoryScreen(game.skin));
		}
		else if (i == 1)
			codex = new Codex(null);
		else if (i == 2)
			howTo = true;
		else
			game.quit();
	}

	@Override
	public void render(Graphics2D g) {
		Ui.dimmedBackdrop(g, backdrop, 150);
		int cx = Config.W / 2;
		Ui.centered(g, "NINJA ADVENTURE", cx, 150, Assets.pixel(84), Ui.GOLD);
		Ui.centered(g, "Truy Quét Yêu Quái", cx, 205, Assets.ui(Font.BOLD, 34), Color.WHITE);

		g.drawImage(hero[Game.get().skin], cx - 48, 230, null);
		String[] traits = {"+10% kinh nghiệm","−15% hồi lướt","+8% chí mạng","+10% sát thương","+10% tốc độ chạy"};
		Ui.centered(g, traits[Game.get().skin], cx, 383, Assets.ui(Font.BOLD, 18), new Color(0x8df2ce));
		Ui.centered(g, "<  " + Assets.SKIN_NAMES[Game.get().skin] + "  >", cx, 355, Assets.ui(Font.BOLD, 22),
				new Color(190, 235, 255));

		for (int i = 0; i < ITEMS.length; i++) {
			boolean on = i == sel;
			Ui.centered(g, (on ? "▶ " : "") + ITEMS[i], cx, itemY(i), Assets.ui(Font.BOLD, on ? 34 : 30),
					on ? Ui.GOLD : new Color(220, 220, 230));
		}
		int skin = Game.get().skin;
		Ui.panel(g, 74, 227, 316, 288);
		Ui.centered(g, "NHẪN THUẬT", 232, 271, Assets.ui(Font.BOLD, 23), Ui.GOLD);
		Ui.centered(g, Jutsu.NAMES[skin], 232, 333, Assets.ui(Font.BOLD, 25), new Color(0x8df2ce));
		Ui.centered(g, Jutsu.HELP[skin], 232, 368, Assets.ui(Font.PLAIN, 16), Color.WHITE);
		Ui.centered(g, "Tích năng lượng khi giao chiến", 232, 436, Assets.ui(Font.PLAIN, 16), Color.LIGHT_GRAY);
		Ui.centered(g, "Nhấn Q khi đầy", 232, 471, Assets.ui(Font.BOLD, 18), Ui.GOLD);
		Ui.panel(g, 890, 227, 316, 288);
		Ui.centered(g, "THÀNH TỰU", 1048, 271, Assets.ui(Font.BOLD, 23), Ui.GOLD);
		String[] labels = {"Hạ quái tinh anh", "Tiến hoá vũ khí", "Vượt 7 ải"};
		for (int i = 0; i < labels.length; i++) {
			boolean done = Medals.has(1 << i);
			Ui.shadowText(g, (done ? "★  " : "○  ") + labels[i], 930, 318 + 40 * i, Assets.ui(Font.BOLD, 19),
					done ? new Color(0x89f4ce) : Color.LIGHT_GRAY);
		}
		if (Medals.has(Medals.VICTORY)) Ui.panel(g, 912, 438, 272, 54);
		Ui.centered(g, Medals.has(Medals.VICTORY) ? "Vô tận (V)" : "Vượt 7 ải để mở Vô tận", 1048, 471,
				Assets.ui(Font.BOLD, 17), Ui.GOLD);
		Ui.centered(g, "Điểm cao nhất: " + Game.get().bestScore, cx, 640, Assets.ui(Font.BOLD, 20),
				new Color(255, 230, 150));
		Ui.centered(g, "W/S chọn · A/D đổi ninja · Enter xác nhận · M tắt/bật tiếng", cx, 690, Assets.ui(Font.PLAIN, 16),
				new Color(200, 200, 215));
		if (howTo)
			renderHowTo(g);
		if (codex != null)
			codex.render(g);
	}

	private void renderHowTo(Graphics2D g) {
		int x = 240, y = 90, w = 800, h = 540;
		Ui.panel(g, x, y, w, h);
		Ui.centered(g, "CÁCH CHƠI", Config.W / 2, y + 56, Assets.ui(Font.BOLD, 34), Ui.GOLD);
		String[] lines = { "W A S D / Phím mũi tên  -  Di chuyển      Space / Shift  -  Lướt né",
				"P hoặc Esc  -  Tạm dừng      M  -  Tắt/bật âm thanh", "Q  -  Thi triển nhẫn thuật khi đầy năng lượng",
				"Chọn 1 vũ khí chính đầu trận và 1 vũ khí phụ (chọn một lần ở cấp 3).",
				"Mỗi cấp được chọn 1 trong 3 KỸ NĂNG: nâng vũ khí chính, phụ hoặc chỉ số.",
				"Tới cấp 4 / 9 / 15 / 22 chọn LÕI (Bạc / Vàng / Kim cương).",
				"Tiến hoá cần nội tại ghép và vũ khí chính cấp 5 hoặc phụ cấp 2.",
				"Hạ đủ quái và trùm để mở cổng. Theo mũi tên vàng để đi tiếp.",
				"Hạ tinh anh để nhặt rương. Mua đồ giữa các ải bằng vàng." };
		int ly = y + 110;
		for (String s : lines) {
			Ui.centered(g, s, Config.W / 2, ly, Assets.ui(Font.PLAIN, 21), Color.WHITE);
			ly += 40;
		}
		Ui.centered(g, "Nhấn Enter để quay lại", Config.W / 2, y + h - 24, Assets.ui(Font.PLAIN, 18),
				new Color(200, 200, 215));
	}
}
