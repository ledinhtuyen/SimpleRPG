package game.screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.core.Config;
import game.core.Game;
import game.core.Input;
import game.gfx.Assets;

/** Đoạn dẫn truyện mở đầu, chữ hiện dần. Enter để bỏ qua / tiếp tục. */
public class StoryScreen extends Screen {
	private static final String[] TEXT = { "Làng Lá chìm trong bóng tối.",
			"Đền Quỷ đã thả yêu quái tràn ra khắp vùng đất:", "rừng sâu, đầm nước, hang tối, sa mạc và cả núi lửa.", "",
			"Chỉ còn một ninja trẻ dám băng qua mười ải", "để phong ấn Tướng Quân Quỷ Đỏ.", "",
			"Hành trình bắt đầu!" };
	private final int skin;
	private final BufferedImage face;
	private int chars;
	private int tick;
	private final int total;

	public StoryScreen(int skin) {
		this.skin = skin;
		this.face = Assets.scale(Assets.img("actors/player/" + Assets.SKINS[skin] + "/Faceset.png"), 4);
		int n = 0;
		for (String s : TEXT)
			n += s.length();
		total = n;
	}

	@Override
	public void onEnter() {
		Audio.playMusic("menu");
	}

	@Override
	public void update() {
		tick++;
		chars = Math.min(total, tick / 2);
		Input in = Game.get().input;
		if (in.confirmPressed() || in.mouseClicked) {
			if (chars < total) {
				tick = total * 2;
			} else {
				Audio.play("accept");
				game.core.Run run = new game.core.Run(skin);
				run.endless = Game.get().endless;
				Game.get().setScreen(new PlayScreen(run));
			}
		}
	}

	@Override
	public void render(Graphics2D g) {
		g.setColor(new Color(10, 8, 20));
		g.fillRect(0, 0, Config.W, Config.H);
		Ui.panel(g, 140, 120, 1000, 480);
		g.drawImage(face, 190, 190, null);
		Ui.centered(g, "NINJA", 190 + face.getWidth() / 2, 190 + face.getHeight() + 40, Assets.pixel(28), Ui.GOLD);
		int left = chars, y = 190;
		for (String s : TEXT) {
			int n = Math.min(left, s.length());
			left -= n;
			Ui.shadowText(g, s.substring(0, n), 420, y, Assets.ui(Font.BOLD, 26), Color.WHITE);
			y += 44;
		}
		if (chars >= total && (tick / 30) % 2 == 0)
			Ui.centered(g, "Nhấn Enter để bắt đầu", Config.W / 2, 560, Assets.ui(Font.PLAIN, 20), Ui.GOLD);
	}
}
