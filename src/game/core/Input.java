package game.core;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.Set;

/** Bàn phím + chuột. Các cờ "pressed" chỉ đúng trong một lần update. */
public class Input {
	private final Set<Integer> down = new HashSet<Integer>();
	private final Set<Integer> pressed = new HashSet<Integer>();
	private final Set<Integer> pendingPressed = new HashSet<Integer>();

	public volatile int mouseX, mouseY;
	public volatile boolean mouseDown;
	private volatile boolean mouseClickPending;
	public boolean mouseClicked;

	public final KeyAdapter keys = new KeyAdapter() {
		@Override
		public synchronized void keyPressed(KeyEvent e) {
			if (down.add(e.getKeyCode()))
				pendingPressed.add(e.getKeyCode());
		}

		@Override
		public synchronized void keyReleased(KeyEvent e) {
			down.remove(e.getKeyCode());
		}
	};

	public final MouseAdapter mouse = new MouseAdapter() {
		@Override
		public void mousePressed(MouseEvent e) {
			mouseX = e.getX();
			mouseY = e.getY();
			if (e.getButton() == MouseEvent.BUTTON1) {
				mouseDown = true;
				mouseClickPending = true;
			}
		}

		@Override
		public void mouseReleased(MouseEvent e) {
			if (e.getButton() == MouseEvent.BUTTON1)
				mouseDown = false;
		}

		@Override
		public void mouseMoved(MouseEvent e) {
			mouseX = e.getX();
			mouseY = e.getY();
		}

		@Override
		public void mouseDragged(MouseEvent e) {
			mouseX = e.getX();
			mouseY = e.getY();
		}
	};

	/** Gọi đầu mỗi lần update để chốt các sự kiện vừa xảy ra. */
	public synchronized void poll() {
		pressed.clear();
		pressed.addAll(pendingPressed);
		pendingPressed.clear();
		mouseClicked = mouseClickPending;
		mouseClickPending = false;
	}

	public synchronized boolean isDown(int key) {
		return down.contains(key);
	}

	public boolean wasPressed(int key) {
		return pressed.contains(key);
	}

	public boolean left() {
		return isDown(KeyEvent.VK_A) || isDown(KeyEvent.VK_LEFT);
	}

	public boolean right() {
		return isDown(KeyEvent.VK_D) || isDown(KeyEvent.VK_RIGHT);
	}

	public boolean up() {
		return isDown(KeyEvent.VK_W) || isDown(KeyEvent.VK_UP);
	}

	public boolean downKey() {
		return isDown(KeyEvent.VK_S) || isDown(KeyEvent.VK_DOWN);
	}

	public boolean confirmPressed() {
		return wasPressed(KeyEvent.VK_ENTER) || wasPressed(KeyEvent.VK_SPACE);
	}

	public boolean pausePressed() {
		return wasPressed(KeyEvent.VK_P) || wasPressed(KeyEvent.VK_ESCAPE);
	}

	public synchronized void clear() {
		down.clear();
		pressed.clear();
		pendingPressed.clear();
		mouseDown = false;
	}
}
