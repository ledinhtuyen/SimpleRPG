package game.maps;

import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.awt.Image;
import java.util.Random;

import javax.swing.ImageIcon;

import game.entities.Player;
import game.entities.monsters.Monster;
import game.entities.monsters.Monster1;
import game.gfx.Assets;
import game.gfx.ImageLoader;
import game.gfx.SpriteSheet;
import game.manager.EntityManager;
import game.screens.GameScreen;
import game.tiles.Tile;
import game.utils.Utils;

public class Map {
	private int width, height;
	public int startX, startY;
	public int endX, endY;

	public static Player player = new Player(0, 0);

	private int[][] tiles;

	// Entities
	public EntityManager entityManager;

	private static Image nextIcon, previousIcon;

	public Map(String path, int level) {
		loadMap(path);

		entityManager = new EntityManager();
		entityManager.addEntity(new Monster(100, 200));
		entityManager.addEntity(new Monster1(150, 100));
		spawnMonsters(2 + level * 2, level);
		if (Map.player.getX() == 0 && Map.player.getY() == 0) {
			player.setX(startX);
			player.setY(startY);
		}
		entityManager.addEntity(player);
	}

	public void render(Graphics g) {
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				getTile(x, y).render(g, x * 24, y * 24);
			}
		}

		if (nextIcon == null) {
			nextIcon = new ImageIcon("res/textures/next.gif").getImage();
			previousIcon = new ImageIcon("res/textures/previous.gif").getImage();
		}
		if (GameScreen.idMap != GameScreen.MAP_COUNT - 1) {
			g.drawImage(nextIcon, endX + 10, endY + 10, 48, 48, null);
		}
		if (GameScreen.idMap != 0) {
			g.drawImage(previousIcon, startX, startY, 48, 48, null);
		}

//        if(isClicked) {
//        	g.drawImage(Assets.player_bullet, mouseX - 10, mouseY - 12, 24, 24, null);
//        	g.drawRect(mouseX - 10, mouseY - 12, 24, 24);
//        	g.drawString(".", mouseX, mouseY);
//        	isClicked = true;
//        }

		// items
//		itemManager.render(g);
		// entities
		entityManager.render(g);
	}

	/** Thêm quái vào các ô trống, cách xa điểm vào/ra và cách nhau. Ngẫu nhiên nhưng cố định theo màn. */
	private void spawnMonsters(int count, int level) {
		Random rnd = new Random(level * 31L + 7);
		java.util.List<int[]> placed = new java.util.ArrayList<int[]>();
		placed.add(new int[] { 100, 200 });
		placed.add(new int[] { 150, 100 });
		int spawned = 0;
		for (int tries = 0; tries < 2000 && spawned < count; tries++) {
			int tx = 2 + rnd.nextInt(width - 6);
			int ty = 2 + rnd.nextInt(height - 6);
			int px = tx * Tile.TILEWIDTH, py = ty * Tile.TILEHEIGHT;
			if (!areaFree(tx, ty, 3, 3))
				continue;
			if (Utils.distance(px, py, startX, startY) < 250 || Utils.distance(px, py, endX, endY) < 250)
				continue;
			boolean tooClose = false;
			for (int[] p : placed) {
				if (Utils.distance(px, py, p[0], p[1]) < 120) {
					tooClose = true;
					break;
				}
			}
			if (tooClose)
				continue;
			placed.add(new int[] { px, py });
			entityManager.addEntity(new Monster1(px, py));
			spawned++;
		}
	}

	private boolean areaFree(int tx, int ty, int w, int h) {
		for (int y = ty; y < ty + h; y++) {
			for (int x = tx; x < tx + w; x++) {
				if (x >= width || y >= height || getTile(x, y).isSolid())
					return false;
			}
		}
		return true;
	}

	private void loadMap(String path) {
		String file = Utils.loadFileAsString(path);
		String[] tokens = file.split("\\s+");
		width = Utils.parseInt(tokens[0]);
		height = Utils.parseInt(tokens[1]);
		startX = Utils.parseInt(tokens[2]);
		startY = Utils.parseInt(tokens[3]);
		endX = Utils.parseInt(tokens[4]);
		endY = Utils.parseInt(tokens[5]);

		tiles = new int[width][height];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				tiles[x][y] = Utils.parseInt(tokens[(x + y * width) + 6]);
			}
		}
	}

	public Tile getTile(int x, int y) {
		return Tile.tiles[this.tiles[x][y]];
	}

	public EntityManager getEntityManager() {
		return entityManager;
	}
}
