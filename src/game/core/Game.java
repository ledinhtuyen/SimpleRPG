package game.core;

import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferStrategy;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import game.audio.Audio;
import game.gfx.Assets;
import game.screen.MenuScreen;
import game.screen.Screen;

/** Cửa sổ, vòng lặp game 60 UPS và quản lý màn hình. */
public class Game implements Runnable {
	public static final int W = Config.W, H = Config.H;

	private static Game instance;

	public final Input input = new Input();
	private final Canvas canvas = new Canvas();
	private final JFrame frame;
	private volatile Screen screen;
	private volatile boolean running = true;

	/** Kỹ năng/ninja đang chọn ở menu (chỉ số trong Assets.SKINS). */
	public boolean endless;
	public int skin = 0;
	public int bestScore = 0;

	public static Game get() {
		return instance;
	}

	public Game(String title) {
		instance = this;
		Assets.init();
		Audio.init();
		bestScore = HighScore.load();

		frame = new JFrame(title);
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.setResizable(false);
		canvas.setPreferredSize(new Dimension(W, H));
		canvas.setFocusable(true);
		canvas.addKeyListener(input.keys);
		canvas.addMouseListener(input.mouse);
		canvas.addMouseMotionListener(input.mouse);
		frame.add(canvas);
		frame.pack();
		frame.setLocationRelativeTo(null);
		frame.setVisible(true);
		canvas.requestFocus();

		setScreen(new MenuScreen());
	}

	public void start() {
		new Thread(this, "game-loop").start();
	}

	public void setScreen(Screen s) {
		input.clear();
		s.onEnter(); // dựng xong rồi mới đổi màn hình để vòng lặp không vẽ màn hình dở dang
		screen = s;
	}

	public Screen getScreen() {
		return screen;
	}

	public void quit() {
		running = false;
		Audio.stopMusic();
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				frame.dispose();
				System.exit(0);
			}
		});
	}

	private void update() {
		input.poll();
		if (input.wasPressed(KeyEvent.VK_M))
			Audio.toggleMute();
		screen.update();
	}

	private void render() {
		BufferStrategy bs = canvas.getBufferStrategy();
		if (bs == null) {
			canvas.createBufferStrategy(3);
			return;
		}
		do {
			Graphics2D g = (Graphics2D) bs.getDrawGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setColor(Color.BLACK);
			g.fillRect(0, 0, W, H);
			screen.render(g);
			g.dispose();
			bs.show();
		} while (bs.contentsLost());
	}

	@Override
	public void run() {
		final double step = 1_000_000_000.0 / 60.0;
		double acc = 0;
		long last = System.nanoTime();
		try {
			loop(step, acc, last);
		} catch (Throwable t) {
			t.printStackTrace();
			System.exit(1);
		}
	}

	private void loop(double step, double acc, long last) {
		while (running) {
			long now = System.nanoTime();
			acc += (now - last) / step;
			last = now;
			int guard = 0;
			while (acc >= 1 && guard++ < 5) {
				update();
				acc -= 1;
			}
			if (guard >= 5)
				acc = 0;
			render();
			try {
				Thread.sleep(2);
			} catch (InterruptedException e) {
				return;
			}
		}
	}
}
