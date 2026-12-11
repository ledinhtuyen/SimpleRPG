package game.screen;

import java.awt.Graphics2D;

public abstract class Screen {
	public void onEnter() {
	}

	public abstract void update();

	public abstract void render(Graphics2D g);
}
