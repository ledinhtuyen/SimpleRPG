package game.screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.core.Config;
import game.core.Game;
import game.core.Input;
import game.core.Run;
import game.entity.Upgrades;
import game.gfx.Assets;

public class WeaponScreen extends Screen {
	private final int skin;
	private int sel, tick;
	private final String[] weapons = Upgrades.STARTERS.keySet().toArray(new String[0]);
	private final Rectangle[] cards = new Rectangle[weapons.length];
	private final Rectangle back = new Rectangle(40, Config.H - 70, 160, 44);

	public WeaponScreen(int skin) {
		this.skin = skin;
		for (int i = 0; i < cards.length; i++)
			cards[i] = new Rectangle(82 + (i % 3) * 380, 122 + (i / 3) * 250, 356, 228);
	}

	@Override
	public void onEnter() {
		Audio.playMusic("menu");
	}

	@Override
	public void update() {
		tick++;
		Input in = Game.get().input;
		int n = cards.length;
		if (tick > 10 && (in.pausePressed() || (in.mouseClicked && back.contains(in.mouseX, in.mouseY)))) {
			Audio.play("cancel");
			Game.get().setScreen(new MenuScreen());
			return;
		}
		if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) {
			sel = (sel + n - 1) % n;
			Audio.play("move");
		}
		if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) {
			sel = (sel + 1) % n;
			Audio.play("move");
		}
		if (in.wasPressed(KeyEvent.VK_UP) || in.wasPressed(KeyEvent.VK_W)) {
			sel = (sel + n - 3) % n;
			Audio.play("move");
		}
		if (in.wasPressed(KeyEvent.VK_DOWN) || in.wasPressed(KeyEvent.VK_S)) {
			sel = (sel + 3) % n;
			Audio.play("move");
		}
		int pick = -1;
		for (int i = 0; i < n; i++) {
			if (cards[i].contains(in.mouseX, in.mouseY)) {
				sel = i;
				if (in.mouseClicked)
					pick = i;
			}
			if (in.wasPressed(KeyEvent.VK_1 + i) || in.wasPressed(KeyEvent.VK_NUMPAD1 + i))
				pick = i;
		}
		if (pick < 0 && tick > 10 && in.confirmPressed())
			pick = sel;
		if (pick >= 0 && tick > 5) {
			Audio.play("accept");
			Run run = new Run(skin, weapons[pick]);
			run.endless = Game.get().endless;
			Game.get().setScreen(new PlayScreen(run));
		}
	}

	@Override
	public void render(Graphics2D g) {
		g.setColor(new Color(10, 8, 20));
		g.fillRect(0, 0, Config.W, Config.H);
		Ui.centered(g, "CHỌN VŨ KHÍ CHÍNH", Config.W / 2, 78, Assets.ui(Font.BOLD, 44), Ui.GOLD);
		for (int i = 0; i < cards.length; i++) {
			Rectangle c = cards[i];
			String k = weapons[i];
			Upgrades.Upg u = Upgrades.ALL.get(k);
			int cx = c.x + c.width / 2;
			Ui.panel(g, c.x, c.y, c.width, c.height);
			if (i == sel) {
				g.setColor(Ui.GOLD);
				g.setStroke(new java.awt.BasicStroke(4));
				g.drawRect(c.x - 3, c.y - 3, c.width + 6, c.height + 6);
				g.setStroke(new java.awt.BasicStroke(1));
			}
			BufferedImage ic = Upgrades.icon(k, 56);
			g.drawImage(ic, cx - ic.getWidth() / 2, c.y + 16, null);
			Ui.centered(g, u.name, cx, c.y + 98, Assets.ui(Font.BOLD, 22), Color.WHITE);
			Ui.centered(g, Upgrades.role(k) + (u.aim ? "" : "  ·  Tự động"), cx, c.y + 120, Assets.ui(Font.BOLD, 14),
					u.aim ? new Color(255, 200, 120) : new Color(120, 255, 160));
			Ui.centered(g, u.desc[0], cx, c.y + 150, Assets.ui(Font.PLAIN, 16), new Color(222, 222, 238));
			Ui.centered(g, Upgrades.ALL.get(Upgrades.EVOS.get(k).passive).name + " → " + Upgrades.EVOS.get(k).name,
					cx, c.y + 199, Assets.ui(Font.BOLD, 15), new Color(255, 190, 255));
			Ui.centered(g, Upgrades.STARTERS.get(k).summary(), cx, c.y + 176, Assets.ui(Font.BOLD, 18), new Color(150, 230, 255));
			Ui.centered(g, String.valueOf(i + 1), cx, c.y + c.height - 10, Assets.pixel(14), new Color(150, 150, 170));
		}
		g.setColor(new Color(18, 16, 28, 225));
		g.fillRoundRect(back.x, back.y, back.width, back.height, 12, 12);
		g.setColor(Ui.EDGE);
		g.drawRoundRect(back.x, back.y, back.width, back.height, 12, 12);
		Ui.centered(g, "Quay lại", back.x + back.width / 2, back.y + 30, Assets.ui(Font.BOLD, 22), Color.WHITE);
		Ui.centered(g, "Phím 1-6, mũi tên + Enter, hoặc bấm chuột để chọn", Config.W / 2, Config.H - 40, Assets.ui(Font.PLAIN, 18), Ui.GOLD);
	}
}
