package game.world;

import java.awt.image.BufferedImage;

import game.entity.EnemyType;

/** Định nghĩa 10 ải: chủ đề tile, nhạc, quái từng đợt, trùm. */
public class Stages {
	public enum Boss {
		NONE, GIANT_SLIME, RED_SAMURAI
	}

	public static class StageDef {
		public final String name, story, music;
		public final Theme theme;
		public final EnemyType[] roster;
		/** Số quái mỗi đợt; ở ải có trùm, đợt cuối có trùm cộng thêm số quái ghi ở đây. */
		public final int[] waves;
		public final Boss boss;

		StageDef(String name, String story, String music, Theme theme, EnemyType[] roster, int[] waves, Boss boss) {
			this.name = name;
			this.story = story;
			this.music = music;
			this.theme = theme;
			this.roster = roster;
			this.waves = waves;
			this.boss = boss;
		}
	}

	public static final int COUNT = 10;
	private static StageDef[] defs;

	public static StageDef get(int i) {
		if (defs == null)
			build();
		return defs[i];
	}

	private static BufferedImage t(String sheet, int c, int r) {
		return game.gfx.Assets.tile(sheet, c, r);
	}

	private static BufferedImage on(BufferedImage ground, String sheet, int c, int r) {
		return game.gfx.Assets.over(ground, t(sheet, c, r));
	}

	private static BufferedImage two(BufferedImage ground, String sheet, int c, int r) {
		BufferedImage base = game.gfx.Assets.scale(ground, 2);
		return game.gfx.Assets.over(base, game.gfx.Assets.tile2(sheet, c, r));
	}

	private static Theme caveTheme(float tr, float tg, float tb, boolean lava) {
		Theme th = new Theme();
		BufferedImage[] bases = { game.gfx.Assets.tint(t("Volcano", 0, 3), tr, tg, tb),
				game.gfx.Assets.tint(t("Volcano", 1, 3), tr, tg, tb), game.gfx.Assets.tint(t("Volcano", 0, 4), tr, tg, tb) };
		th.ground = bases;
		th.variantChance = 0.3;
		th.deco = new BufferedImage[] { on(bases[0], "Temple", 12, 11), on(bases[0], "Temple", 13, 11),
				on(bases[0], "Temple", 14, 11) };
		th.rim = t("Hole", 1, 0);
		th.fill = t("Hole", 1, 1);
		th.obstacles = new BufferedImage[] { th.fill };
		th.wall = th.fill;
		th.obstacleDensity = 0.36;
		th.decoDensity = 0.09;
		if (lava) {
			th.hazard = t("Volcano", 1, 9);
			th.hazardDensity = 0.05;
		}
		th.dark = true;
		return th;
	}

	private static void build() {
		defs = new StageDef[COUNT];

		// ---- Ải 1: Rừng Lá ----
		Theme forest = new Theme();
		BufferedImage grass = t("Floor", 0, 12);
		forest.ground = new BufferedImage[] { grass, t("Floor", 1, 12), t("Floor", 2, 12), t("Floor", 3, 12) };
		forest.deco = new BufferedImage[] { on(grass, "Nature", 2, 11), on(grass, "Nature", 0, 11),
				on(grass, "Nature", 1, 11), on(grass, "Nature", 6, 11) };
		forest.obstacles = new BufferedImage[] { on(grass, "Nature", 12, 13), on(grass, "Nature", 13, 13) };
		forest.big = new BufferedImage[] { two(grass, "Nature", 0, 0), two(grass, "Nature", 2, 0),
				two(grass, "Nature", 6, 0) };
		forest.wall = on(grass, "Nature", 1, 1);
		forest.decoDensity = 0.05;
		defs[0] = new StageDef("Rừng Lá", "Khu rừng ngoài làng đã bị yêu quái chiếm đóng.", "stage1", forest,
				new EnemyType[] { EnemyType.SLIME, EnemyType.BAT, EnemyType.MUSHROOM, EnemyType.KAPPA }, new int[] { 12, 16 },
				Boss.NONE);

		// ---- Ải 2: Đầm Nước ----
		Theme lake = new Theme();
		BufferedImage dark = t("Floor", 11, 12);
		lake.ground = new BufferedImage[] { dark, t("Floor", 12, 12), t("Floor", 13, 12), t("Floor", 14, 12) };
		lake.deco = new BufferedImage[] { on(dark, "Nature", 2, 11), on(dark, "Nature", 7, 11) };
		lake.obstacles = new BufferedImage[] { t("Water", 11, 0), t("Water", 11, 1) };
		lake.wall = on(dark, "Nature", 1, 1);
		lake.obstacleDensity = 0.34;
		lake.decoDensity = 0.04;
		defs[1] = new StageDef("Đầm Nước", "Bọn thủy quái phá đê, nước tràn lên khắp nơi.", "stage2", lake,
				new EnemyType[] { EnemyType.KAPPA, EnemyType.OCTOPUS, EnemyType.SLIME_B, EnemyType.MUSHROOM_B },
				new int[] { 14, 18 }, Boss.NONE);

		// ---- Hang động: nền đá xanh sẫm, khối đá đen viền nâu (TilesetHole), chỉ nhìn thấy quanh nhân vật ----
		Theme cave1 = caveTheme(0.62f, 0.7f, 0.95f, false);
		defs[2] = new StageDef("Hang Dơi", "Lối tắt xuyên núi tối đen như mực... chỉ thấy đường quanh mình.", "cave",
				cave1, new EnemyType[] { EnemyType.BAT, EnemyType.MOLE, EnemyType.SNAKE, EnemyType.SLIME_B, EnemyType.OCTOPUS },
				new int[] { 14, 18 }, Boss.NONE);
		Theme cave2 = caveTheme(0.85f, 0.62f, 0.7f, true);
		defs[5] = new StageDef("Hang Dung Nham", "Sâu dưới lòng đất, dung nham rực đỏ le lói trong bóng tối.", "crypt",
				cave2, new EnemyType[] { EnemyType.SKULL, EnemyType.SPIRIT, EnemyType.BAT, EnemyType.RACOON,
						EnemyType.FLAM },
				new int[] { 16, 20 }, Boss.NONE);

		// ---- Ải 4: Sa Mạc Cát (trùm Slime Khổng Lồ) ----
		Theme desert = new Theme();
		BufferedImage sand = t("Floor", 1, 1);
		desert.ground = new BufferedImage[] { sand };
		desert.deco = new BufferedImage[] { on(sand, "Nature", 15, 18), on(sand, "Nature", 16, 18),
				on(sand, "Nature", 17, 18) };
		desert.obstacles = new BufferedImage[] { on(sand, "Nature", 15, 9), on(sand, "Nature", 17, 13),
				on(sand, "Nature", 18, 13) };
		desert.big = new BufferedImage[] { two(sand, "Nature", 15, 10), two(sand, "Nature", 15, 12) };
		desert.wall = t("Temple", 7, 6);
		desert.obstacleDensity = 0.36;
		desert.decoDensity = 0.10;
		defs[3] = new StageDef("Sa Mạc Cát", "Một con slime khổng lồ đang nuốt chửng cả đoàn lữ hành.", "stage3",
				desert, new EnemyType[] { EnemyType.SNAKE, EnemyType.RACOON, EnemyType.MOLE, EnemyType.BAT, EnemyType.OCTOPUS },
				new int[] { 14, 10 }, Boss.GIANT_SLIME);

		// ---- Ải 5: Núi Lửa ----
		Theme volcano = new Theme();
		BufferedImage stone = t("Volcano", 0, 3);
		volcano.ground = new BufferedImage[] { stone, t("Volcano", 1, 3), t("Volcano", 0, 4) };
		volcano.deco = new BufferedImage[] {};
		volcano.obstacles = new BufferedImage[] { on(stone, "Nature", 18, 9), on(stone, "Nature", 17, 17),
				on(stone, "Nature", 18, 17) };
		volcano.big = new BufferedImage[] { two(stone, "Nature", 15, 14), two(stone, "Nature", 15, 16) };
		volcano.wall = t("Volcano", 5, 1);
		volcano.hazard = t("Volcano", 1, 9);
		volcano.hazardDensity = 0.07;
		defs[4] = new StageDef("Núi Lửa", "Dung nham sôi sục, lũ hỏa quái canh giữ lối vào Đền Quỷ.", "stage4",
				volcano, new EnemyType[] { EnemyType.FLAM, EnemyType.SPIRIT, EnemyType.SKULL, EnemyType.LANTERN },
				new int[] { 16, 20 }, Boss.NONE);

		// ---- Ải 10: Đền Quỷ (trùm Tướng Quân Đỏ) ----
		Theme temple = new Theme();
		BufferedImage floor = t("Temple", 8, 0);
		temple.ground = new BufferedImage[] { floor, t("Temple", 8, 2) };
		temple.variantChance = 0.04;
		temple.deco = new BufferedImage[] { on(floor, "Temple", 13, 11), on(floor, "Temple", 14, 11) };
		temple.obstacles = new BufferedImage[] { on(floor, "Temple", 17, 12), on(floor, "Temple", 1, 0),
				on(floor, "Temple", 1, 1) };
		temple.big = new BufferedImage[] { two(floor, "Temple", 17, 13) };
		temple.wall = t("Temple", 7, 6);
		temple.obstacleDensity = 0.36;

		Theme ice = new Theme();
		ice.ground = new BufferedImage[] { game.gfx.Assets.tint(stone, 0.8f, 1.35f, 1.8f) };
		ice.obstacles = lake.obstacles;
		ice.wall = temple.wall;
		ice.deco = new BufferedImage[] { on(ice.ground[0], "Temple", 13, 11) };
		ice.obstacleDensity = 0.35;
		defs[6] = new StageDef("Hồ Băng", "Lách qua các hồ băng để tiếp cận thủy quái.", "stage2", ice,
				new EnemyType[] { EnemyType.SLIME_B, EnemyType.KAPPA, EnemyType.OCTOPUS, EnemyType.SPIRIT }, new int[] { 12, 16 }, Boss.NONE);

		Theme night = new Theme();
		night.ground = new BufferedImage[] { dark };
		night.obstacles = forest.obstacles;
		night.wall = forest.wall;
		night.deco = lake.deco;
		night.big = forest.big;
		night.obstacleDensity = 0.32;
		night.dark = true;
		night.fireflies = true;
		defs[7] = new StageDef("Rừng Đom Đóm", "Trong rừng tối, hãy giữ khoảng cách với đàn dơi.", "cave", night,
				new EnemyType[] { EnemyType.BAT, EnemyType.MUSHROOM_B, EnemyType.LANTERN, EnemyType.RACOON }, new int[] { 9, 10, 11 }, Boss.NONE);

		Theme fort = new Theme();
		fort.ground = new BufferedImage[] { sand };
		fort.obstacles = temple.obstacles;
		fort.wall = temple.wall;
		fort.deco = desert.deco;
		fort.big = desert.big;
		fort.obstacleDensity = 0.28;
		fort.ramparts = true;
		defs[8] = new StageDef("Thành Đá", "Phá ba lớp phòng thủ trước cửa Đền Quỷ.", "stage3", fort,
				new EnemyType[] { EnemyType.BEAST, EnemyType.SKULL_B, EnemyType.CYCLOPE, EnemyType.DRAGON }, new int[] { 9, 10, 12 }, Boss.NONE);

		defs[9] = new StageDef("Đền Quỷ", "Tướng Quân Quỷ Đỏ đang chờ ở gian cuối cùng.", "stage5", temple,
				new EnemyType[] { EnemyType.SKULL_B, EnemyType.CYCLOPE, EnemyType.BEAST, EnemyType.DRAGON },
				new int[] { 16, 12 }, Boss.RED_SAMURAI);
	}

	public static boolean hasArena(int i) {
		return get(i).boss != Boss.NONE;
	}
}
