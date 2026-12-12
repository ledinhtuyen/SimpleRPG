package game.screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import game.audio.Audio;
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
		if (tick > 30 && (in.confirmPressed() || in.wasPressed(KeyEvent.VK_R)))
			Game.get().setScreen(new StoryScreen(run.skin));
		else if (tick > 30 && in.pausePressed())
			Game.get().setScreen(new MenuScreen());
	}

	@Override
	public void render(Graphics2D g) {
		Ui.dimmedBackdrop(g, backdrop, win ? 150 : 185);
		int cx = Config.W / 2;
		if (win) {
			Ui.centered(g, "CHIẾN THẮNG!", cx, 150, Assets.ui(Font.BOLD, 76), Ui.GOLD);
			Ui.centered(g, "Tướng Quân Quỷ Đỏ đã bị phong ấn. Làng Lá lại bình yên.", cx, 205,
					Assets.ui(Font.PLAIN, 24), Color.WHITE);
		} else {
			Ui.centered(g, "THẤT BẠI", cx, 150, Assets.ui(Font.BOLD, 76), new Color(230, 80, 80));
			Ui.centered(g, "Ninja đã ngã xuống tại ải " + (run.stage + 1) + ": " + Stages.get(run.stage).name, cx, 205,
					Assets.ui(Font.PLAIN, 24), Color.WHITE);
		}
		Ui.panel(g, cx - 280, 250, 560, 270);
		Ui.centered(g, "ĐIỂM", cx, 305, Assets.ui(Font.BOLD, 22), new Color(200, 200, 215));
		Ui.centered(g, String.valueOf(run.score), cx, 365, Assets.pixel(64), Ui.GOLD);
		if (newBest && (tick / 20) % 2 == 0)
			Ui.centered(g, "KỶ LỤC MỚI!", cx, 400, Assets.ui(Font.BOLD, 22), new Color(255, 120, 120));
		Ui.centered(g, "Quái đã hạ: " + run.kills + "     Vàng: " + run.coins + "     Cấp: " + run.level, cx, 450, Assets.ui(Font.PLAIN, 22),
				Color.WHITE);
		Ui.centered(g, String.format("Thời gian: %d:%02d     Điểm cao nhất: %d", seconds / 60, seconds % 60,
				Game.get().bestScore), cx, 490, Assets.ui(Font.PLAIN, 20), new Color(200, 200, 215));
		if ((tick / 30) % 2 == 0 || tick < 30)
			Ui.centered(g, "Enter / R - Chơi lại        Esc - Về menu", cx, 590, Assets.ui(Font.BOLD, 24), Color.WHITE);
	}
}
