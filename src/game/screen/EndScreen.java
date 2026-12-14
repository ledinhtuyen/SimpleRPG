package game.screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.entity.Upgrades;
import game.core.Config;
import game.core.Game;
import game.core.HighScore;
import game.core.Input;
import game.core.Run;
import game.gfx.Assets;
import game.world.LevelGenerator;
import game.world.Stages;

/** Màn kết thúc: thắng (qua hết 7 ải) hoặc thua. */
public class EndScreen extends Screen {
	private final Run run;
	private final boolean win;
	private BufferedImage backdrop;
	private boolean newBest;
	private int tick;
	private final int seconds;

	public EndScreen(Run run, boolean win) {
		this.run = run;
		this.win = win;
		this.seconds = (int) ((System.currentTimeMillis() - run.startedAt) / 1000);
	}

	@Override
	public void onEnter() {
		backdrop = LevelGenerator.generate(Stages.get(win ? Stages.COUNT - 1 : Math.min(run.stage, Stages.COUNT - 1)).theme, 99L, false).image;
		if (win) game.core.Medals.earn(game.core.Medals.VICTORY);
		Game g = Game.get();
		if (run.score > g.bestScore) {
			g.bestScore = run.score;
			HighScore.save(run.score);
			newBest = true;
		}
		Audio.playMusic(win ? "victory" : "gameover");
	}

	@Override
	public void update() {
		tick++;
		Input in = Game.get().input;
		if (tick > 30 && win && (in.wasPressed(KeyEvent.VK_V) ||
				(in.mouseClicked && new java.awt.Rectangle(480, 631, 320, 54).contains(in.mouseX, in.mouseY)))) {
			run.nextLoop();
			Game.get().endless = true;
			Game.get().setScreen(new PlayScreen(run));
			return;
		}
		if (tick > 30 && (in.confirmPressed() || in.wasPressed(KeyEvent.VK_R)))
			Game.get().setScreen(new StoryScreen(run.skin));
		else if (tick > 30 && in.pausePressed())
			Game.get().setScreen(new MenuScreen());
	}

	@Override
	public void render(Graphics2D g) {
		Ui.dimmedBackdrop(g, backdrop, win ? 150 : 185);
		int cx = Config.W / 2;
		Color mint = new Color(131, 237, 202), soft = new Color(194, 203, 224);
		Ui.centered(g, win ? "CHIẾN THẮNG" : "THẤT BẠI", cx, 75, Assets.ui(Font.BOLD, 52), win ? Ui.GOLD : new Color(255, 134, 123));
		Ui.centered(g, (win ? "Phong ấn thành công" : "Ải " + (run.stage + 1) + " · " + run.cause)
				+ "   /   " + run.score + " điểm   /   " + (newBest ? "Kỷ lục mới!" : "Kỷ lục " + Game.get().bestScore),
				cx, 111, Assets.ui(Font.BOLD, 20), Color.WHITE);
		Ui.panel(g, 100, 137, 520, 330);
		Ui.panel(g, 640, 137, 540, 330);
		Ui.shadowText(g, "SÁT THƯƠNG   " + run.totalDamage, 134, 183, Assets.ui(Font.BOLD, 24), Ui.GOLD);
		String side = "Vũ khí phụ";
		for (String k : run.build.keySet())
			if (Upgrades.ALL.get(k).kind == Upgrades.Kind.EFFECT) side = Upgrades.ALL.get(k).name;
		int[] values = {run.mainDamage, run.sideDamage, run.totalDamage - run.mainDamage - run.sideDamage};
		String[] labels = {Upgrades.ALL.get(run.weapon).name, side, "Hiệu ứng khác"};
		Color[] colors = {mint, new Color(147, 188, 255), Ui.GOLD};
		for (int i = 0; i < 3; i++) {
			int y = 222 + 45 * i;
			Ui.shadowText(g, labels[i], 134, y, Assets.ui(Font.BOLD, 18), soft);
			Ui.rightAligned(g, String.valueOf(values[i]), 584, y, Assets.ui(Font.BOLD, 18), Color.WHITE);
			Ui.bar(g, 134, y + 8, 450, 7, (double) values[i] / Math.max(1, run.totalDamage), colors[i], new Color(51,56,77));
		}
		Ui.shadowText(g, "Chịu " + run.taken + "   ·   Hồi " + run.healed + "   ·   Lướt " + run.dashes, 134, 378, Assets.ui(Font.BOLD, 18), soft);
		Ui.shadowText(g, "Hạ " + run.kills + "   ·   Tinh anh " + run.elites + "   ·   Vàng " + run.coins, 134, 421, Assets.ui(Font.BOLD, 18), mint);
		Ui.shadowText(g, Assets.SKIN_NAMES[run.skin] + "   /   CẤP " + run.level, 670, 183, Assets.ui(Font.BOLD, 24), Ui.GOLD);
		int index = 0;
		for (String k : run.build.keySet()) {
			int lv = run.build.get(k);
			boolean evo = lv == Upgrades.EVO_LEVEL;
			Ui.shadowText(g, evo ? "★ " + Upgrades.EVOS.get(k).name : Upgrades.ALL.get(k).name + " · " + lv,
					670 + index % 2 * 246, 224 + index / 2 * 36, Assets.ui(Font.BOLD, 16), evo ? Color.PINK : Color.WHITE);
			index++;
		}
		java.util.Set<String> b = run.build.keySet();
		java.util.List<String> combos = new java.util.ArrayList<>();
		if (b.contains("crit") && b.contains("might")) combos.add("+5% chí mạng");
		if (b.contains("heart") && b.contains("armor")) combos.add("+1 giáp");
		if (b.contains("speed") && b.contains("agility")) combos.add("−10% hồi lướt");
		Ui.shadowText(g, "Cộng hưởng   " + (combos.isEmpty() ? "—" : String.join(" · ", combos)), 670, 373, Assets.ui(Font.BOLD, 16), mint);
		index = 0;
		for (String k : run.cores.keySet()) {
			Ui.shadowText(g, Upgrades.CORES.get(k).name, 670 + index % 2 * 246, 410 + index / 2 * 24, Assets.ui(Font.BOLD, 16), soft);
			index++;
		}
		java.util.List<String> times = new java.util.ArrayList<>();
		for (int i = 0; i < run.times.length; i++) {
			int s = run.times[i] / 60;
			if (run.times[i] > 0) times.add(String.format("Ải %d  %d:%02d", i + 1, s / 60, s % 60));
		}
		Ui.centered(g, String.join("    ·    ", times), cx, 510, Assets.ui(Font.BOLD, 17), Color.WHITE);
		if (win) {
			Ui.panel(g, 480, 631, 320, 54);
			Ui.centered(g, "Tiếp tục vô tận (V)", cx, 666, Assets.ui(Font.BOLD, 21), Ui.GOLD);
		}
		if (run.endless)
			Ui.centered(g, "Vô tận · Vòng " + (run.loops + 1) + " · Thời gian cộng dồn", cx, 540, Assets.ui(Font.BOLD, 16), Ui.GOLD);
		if ((tick / 30) % 2 == 0 || tick < 30)
			Ui.centered(g, "Enter / R - Chơi lại        Esc - Về menu", cx, 590, Assets.ui(Font.BOLD, 24), Color.WHITE);
	}
}
