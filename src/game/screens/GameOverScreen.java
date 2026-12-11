package game.screens;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import game.gfx.ImageLoader;

public class GameOverScreen extends Screen {
	private static BufferedImage image;

	@Override
	public void render(Graphics g) {
		if (image == null)
			image = ImageLoader.loadImage("res/textures/gameover.jpg");
		g.drawImage(image, 0, 0, 1200, 720, null);
		GameScreen.centerText(g, "Điểm: " + GameScreen.score, 620, 28, Color.WHITE);
		GameScreen.centerText(g, "Nhấn ENTER hoặc R để chơi lại", 670, 22, Color.WHITE);
	}

}
