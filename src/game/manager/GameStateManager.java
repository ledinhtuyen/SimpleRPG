package game.manager;

import game.Game;
import game.screens.GameOverScreen;
import game.screens.GameScreen;
import game.screens.GameWinScreen;
import game.screens.Screen;

public class GameStateManager {
	public static void update() {
		Screen s = Screen.getScreen();
		if (s == null)
			return;
		if (s.equals(Game.gI.gameScreen)) {
			if (!GameScreen.paused)
				GameScreen.currentMap.entityManager.update();
		} else if ((s instanceof GameOverScreen || s instanceof GameWinScreen)
				&& Game.gI.getKeyManager().restart) {
			Game.gI.restart();
		}
	}
}
