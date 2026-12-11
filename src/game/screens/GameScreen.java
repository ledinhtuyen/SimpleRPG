package game.screens;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;

import game.maps.Map;

public class GameScreen extends Screen {
	public static final int MAP_COUNT = 3;
	public static Map[] map = new Map[MAP_COUNT];
	public static Map currentMap;
	public static int idMap = 0;

	public static int score = 0;
	public static boolean paused = false;

	private static String hint = null;
	private static long hintUntil = 0;

	public GameScreen() {

		map[0] = new Map("res/maps/map1.txt", 0);
		map[1] = new Map("res/maps/map2.txt", 1);
		map[2] = new Map("res/maps/map3.txt", 2);

		currentMap = map[idMap];
	}

	@Override
	public void render(Graphics g) {
		currentMap.render(g);
		renderHud(g);
	}

	private void renderHud(Graphics g) {
		g.setColor(new Color(0, 0, 0, 150));
		g.fillRoundRect(8, 8, 330, 28, 10, 10);
		g.setColor(Color.WHITE);
		g.setFont(new Font("Dialog", Font.BOLD, 14));
		g.drawString("Màn " + (idMap + 1) + "/" + MAP_COUNT + "   Quái còn: "
				+ currentMap.entityManager.countMonsters() + "   Điểm: " + score, 18, 28);

		if (hint != null && System.currentTimeMillis() < hintUntil) {
			centerText(g, hint, 690, 18, Color.YELLOW);
		}
		if (paused) {
			g.setColor(new Color(0, 0, 0, 150));
			g.fillRect(0, 0, 1200, 720);
			centerText(g, "TẠM DỪNG", 350, 48, Color.WHITE);
			centerText(g, "Nhấn P hoặc ESC để tiếp tục", 395, 18, Color.LIGHT_GRAY);
		}
	}

	static void centerText(Graphics g, String text, int y, int size, Color c) {
		g.setFont(new Font("Dialog", Font.BOLD, size));
		int w = g.getFontMetrics().stringWidth(text);
		g.setColor(Color.BLACK);
		g.drawString(text, (1200 - w) / 2 + 2, y + 2);
		g.setColor(c);
		g.drawString(text, (1200 - w) / 2, y);
	}

	public static void showHint(String text) {
		hint = text;
		hintUntil = System.currentTimeMillis() + 2000;
	}

	public void setMap(Map m) {
		currentMap = m;
	}

	public static Map getMap() {
		return currentMap;
	}

}
