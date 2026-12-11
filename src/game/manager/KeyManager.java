package game.manager;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

import game.Game;
import game.screens.GameScreen;
import game.screens.Screen;

public class KeyManager implements KeyListener {

	public boolean up, down, left, right;
	/** Phím chơi lại (Enter / R) ở màn hình thua hoặc thắng. */
	public boolean restart;
	private boolean pauseHeld;

	@Override
	public void keyTyped(KeyEvent e) {

	}

	@Override
	public void keyPressed(KeyEvent e) {
		switch (e.getKeyCode()) {
		case KeyEvent.VK_W:
		case KeyEvent.VK_UP:
			up = true;
			break;
		case KeyEvent.VK_A:
		case KeyEvent.VK_LEFT:
			left = true;
			break;
		case KeyEvent.VK_D:
		case KeyEvent.VK_RIGHT:
			right = true;
			break;
		case KeyEvent.VK_S:
		case KeyEvent.VK_DOWN:
			down = true;
			break;
		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_R:
			restart = true;
			break;
		case KeyEvent.VK_P:
		case KeyEvent.VK_ESCAPE:
			// Chặn lặp phím khi giữ để không bật/tắt liên tục
			if (!pauseHeld && Game.gI != null && Screen.getScreen() == Game.gI.gameScreen) {
				GameScreen.paused = !GameScreen.paused;
			}
			pauseHeld = true;
			break;
		default:
			break;
		}
	}

	@Override
	public void keyReleased(KeyEvent e) {
		switch (e.getKeyCode()) {
		case KeyEvent.VK_W:
		case KeyEvent.VK_UP:
			up = false;
			break;
		case KeyEvent.VK_A:
		case KeyEvent.VK_LEFT:
			left = false;
			break;
		case KeyEvent.VK_D:
		case KeyEvent.VK_RIGHT:
			right = false;
			break;
		case KeyEvent.VK_S:
		case KeyEvent.VK_DOWN:
			down = false;
			break;
		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_R:
			restart = false;
			break;
		case KeyEvent.VK_P:
		case KeyEvent.VK_ESCAPE:
			pauseHeld = false;
			break;
		default:
			break;
		}
	}

	public void reset() {
		up = down = left = right = restart = false;
	}
}
