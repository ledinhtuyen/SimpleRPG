package game.gfx;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

import game.tiles.Tile;

public class Assets {
	private static final int width = 16, height = 16;
	private static final int widthChar = 64, heightChar = 64;
	public static Image background;
	public static BufferedImage wall, grass, land, water, fire, flower, land_2, land_3, bi_ngo, cat, gach, gach_2, grass_2, xuong_rong, player_bullet, monster_bullet;
	public static BufferedImage[] btn_start, player_down, player_up, player_left, player_right, player_stand;
	
    public static BufferedImage[] zombie_down, zombie_up, zombie_left, zombie_right;
    public static BufferedImage[] zombie1_down, zombie1_up, zombie1_left, zombie1_right;
    public static BufferedImage[] zombie2_down, zombie2_up, zombie2_left, zombie2_right;
    public static BufferedImage[] zombie3_down, zombie3_up, zombie3_left, zombie3_right;

	/** Cắt 2 khung hình 32x32 liền nhau bắt đầu từ (x, y) của sprite sheet quái. */
	private static BufferedImage[] monsterFrames(SpriteSheet sheet, int x, int y) {
		return new BufferedImage[] { sheet.crop(x, y, 32, 32), sheet.crop(x + 32, y, 32, 32) };
	}

	public static void init() {
		try {
			SpriteSheet mapIcon = new SpriteSheet(ImageLoader.loadImage("res/maps/mapchip.png"));
			SpriteSheet charSpriteSheet = new SpriteSheet(ImageLoader.loadImage("res/textures/player.png"));
		    SpriteSheet Monster = new SpriteSheet(ImageLoader.loadImage("res/textures/Monster.png"));

			background = new ImageIcon("res/textures/background.gif").getImage();
			btn_start = new BufferedImage[2];
			btn_start[0] = ImageIO.read(new File("res/textures/btn_start.png"));
			btn_start[1] = ImageIO.read(new File("res/textures/btn_start_hover.png"));
			
        	player_bullet = ImageLoader.loadImage("res/textures/player_bullet.png");
        	monster_bullet = ImageLoader.loadImage("res/textures/monster_bullet.png");
        	
			// Tile map: atlas 16x16 từ Ninja Adventure (pixel-boy, CC0), ô thứ i = tile id i
			SpriteSheet tiles = new SpriteSheet(ImageLoader.loadImage("res/maps/ninjachip.png"));
			wall = tiles.crop(width * 0, 0, width, height);
			fire = tiles.crop(width * 1, 0, width, height);
			water = tiles.crop(width * 2, 0, width, height);
			grass = tiles.crop(width * 3, 0, width, height);
			land = tiles.crop(width * 4, 0, width, height);
			cat = tiles.crop(width * 5, 0, width, height);
			land_2 = tiles.crop(width * 6, 0, width, height);
			flower = tiles.crop(width * 7, 0, width, height);
			bi_ngo = tiles.crop(width * 9, 0, width, height);
			gach = tiles.crop(width * 10, 0, width, height);
			gach_2 = tiles.crop(width * 11, 0, width, height);
			grass_2 = tiles.crop(width * 12, 0, width, height);
			xuong_rong = tiles.crop(width * 13, 0, width, height);
			land_3 = mapIcon.crop(width * 13, height * 15, width, height);

			player_down = new BufferedImage[4];
			player_up = new BufferedImage[4];
			player_left = new BufferedImage[4];
			player_right = new BufferedImage[4];
			player_stand = new BufferedImage[4];

			player_down[0] = charSpriteSheet.crop(0 * widthChar, 0 * heightChar, widthChar, heightChar);
			player_down[1] = charSpriteSheet.crop(1 * widthChar, 0 * heightChar, widthChar, heightChar);
			player_down[2] = charSpriteSheet.crop(2 * widthChar, 0 * heightChar, widthChar, heightChar);
			player_down[3] = charSpriteSheet.crop(3 * widthChar, 0 * heightChar, widthChar, heightChar);
			
			player_left[0] = charSpriteSheet.crop(0 * widthChar, 1 * heightChar, widthChar, heightChar);
			player_left[1] = charSpriteSheet.crop(1 * widthChar, 1 * heightChar, widthChar, heightChar);
			player_left[2] = charSpriteSheet.crop(2 * widthChar, 1 * heightChar, widthChar, heightChar);
			player_left[3] = charSpriteSheet.crop(3 * widthChar, 1 * heightChar, widthChar, heightChar);

			player_right[0] = charSpriteSheet.crop(0 * widthChar, 2 * heightChar, widthChar, heightChar);
			player_right[1] = charSpriteSheet.crop(1 * widthChar, 2 * heightChar, widthChar, heightChar);
			player_right[2] = charSpriteSheet.crop(2 * widthChar, 2 * heightChar, widthChar, heightChar);
			player_right[3] = charSpriteSheet.crop(3 * widthChar, 2 * heightChar, widthChar, heightChar);

			player_up[0] = charSpriteSheet.crop(0 * widthChar, 3 * heightChar, widthChar, heightChar);
			player_up[1] = charSpriteSheet.crop(1 * widthChar, 3 * heightChar, widthChar, heightChar);
			player_up[2] = charSpriteSheet.crop(2 * widthChar, 3 * heightChar, widthChar, heightChar);
			player_up[3] = charSpriteSheet.crop(3 * widthChar, 3 * heightChar, widthChar, heightChar);

			player_stand[0] = charSpriteSheet.crop(0 * widthChar, 0 * heightChar, widthChar, heightChar);
			player_stand[1] = charSpriteSheet.crop(0 * widthChar, 1 * heightChar, widthChar, heightChar);
			player_stand[2] = charSpriteSheet.crop(0 * widthChar, 2 * heightChar, widthChar, heightChar);
			player_stand[3] = charSpriteSheet.crop(0 * widthChar, 3 * heightChar, widthChar, heightChar);
			
	        zombie_down = new BufferedImage[2];
	        zombie_down[0] 	= Monster.crop(width*12, height*8, width*2, height*2);
			zombie_down[1] 	= Monster.crop(width*14, height*8, width*2, height*2);
			
			zombie1_down = new BufferedImage[2];
			zombie1_up = new BufferedImage[2];
			zombie1_left = new BufferedImage[2];
			zombie1_right = new BufferedImage[2];

			zombie1_down[0] 	= Monster.crop(width * 0, height * 8, width*2, height*2);
			zombie1_down[1] 	= Monster.crop(width * 2, height * 8, width*2, height*2);
	        zombie1_up[0]   	= Monster.crop(width * 0, height * 14, width*2, height*2);
			zombie1_up[1]    = Monster.crop(width * 2, height * 14, width * 2, height * 2);
			zombie1_right[0] = Monster.crop(width * 0, height * 12, width * 2, height * 2);
			zombie1_right[1] = Monster.crop(width * 2, height * 12, width * 2, height * 2);
			zombie1_left[0] 	= Monster.crop(width * 0, height * 10, width * 2, height * 2);
			zombie1_left[1] 	= Monster.crop(width * 2, height * 10, width * 2, height * 2);

			// Monster2: bộ xương (ô nhân vật ở x=96, y=128); hàng: xuống, trái, phải, lên
			zombie2_down = monsterFrames(Monster, 96, 128);
			zombie2_left = monsterFrames(Monster, 96, 160);
			zombie2_right = monsterFrames(Monster, 96, 192);
			zombie2_up = monsterFrames(Monster, 96, 224);

			// Monster3: trùm minotaur tím (ô nhân vật ở x=288, y=0)
			zombie3_down = monsterFrames(Monster, 288, 0);
			zombie3_left = monsterFrames(Monster, 288, 32);
			zombie3_right = monsterFrames(Monster, 288, 64);
			zombie3_up = monsterFrames(Monster, 288, 96);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}