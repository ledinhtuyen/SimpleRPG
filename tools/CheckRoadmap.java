package game.screen;
import game.core.Run;
import game.entity.*;
import game.gfx.Assets;
import java.awt.image.BufferedImage;

public class CheckRoadmap {
	public static void main(String[] args) {
		Assets.init();
		for (int skin = 0; skin < 5; skin++) {
			Run run = new Run(skin);
			World world = new World(null, run);
			Player hero = world.player = new Player(skin, 50, 50, 50, run);
			Enemy target = new Enemy(EnemyType.SLIME, 800, 50);
			target.hp = target.maxHp = 1000;
			target.spawnTimer = 0;
			world.mobs.add(target);
			run.energy = Jutsu.FULL;
			hero.jutsu.update(world, true);
			assert run.energy == Jutsu.FULL;
			target.x = 110;
			hero.jutsu.update(world, true);
			assert run.energy == 0 && target.hp < 1000;
			if (skin == 0) assert hero.hp > 50 && target.root == 150;
			if (skin == 1) assert target.freeze == 180;
			if (skin == 2) assert hero.jutsu.cloning();
			for (int i = 0; i < 180; i++) hero.jutsu.update(world, false);
			assert !hero.jutsu.cloning() && run.energy == 180;
			assert target.hp == new int[]{980, 964, 892, 918, 940}[skin];
		}
		World arena = new World(new game.world.Level(), new Run(2));
		arena.player = new Player(2, 100, 100, 100, arena.run);
		arena.stats.crit = 0;
		Enemy one = new Enemy(EnemyType.SLIME, 180, 100);
		Enemy two = new Enemy(EnemyType.SLIME, 110, 200);
		one.spawnTimer = two.spawnTimer = 0;
		one.hp = two.hp = 100;
		arena.mobs.add(one);
		arena.mobs.add(two);
		Projectile dart = Projectile.kunai(100, 100, one, 10, true);
		one.y = 160;
		for (int i = 0; i < 40 && dart.alive; i++) dart.update(arena);
		assert one.hp == 90 && two.hp == 90 && !dart.alive;
		Run r = new Run(3);
		r.level = 8;
		r.build.put("armor", 1);
		World w = new World(null, r);
		Player p = w.player = new Player(3, 55, 60, 60, r);
		assert w.stats.magnet == 130;
		for (int i = 1; i <= 5; i++) {
			Enemy m = new Enemy(EnemyType.SLIME, p.x, p.y);
			m.promote(i);
			m.spawnTimer = 0;
			w.mobs.add(m);
			w.hit(m, 10000, 0, 1, false, i % 2 == 0);
		}
		assert r.elites == 5 && r.sideDamage > 0 && r.mainDamage + r.sideDamage == r.totalDamage;
		Shop shop = new Shop(w);
		r.coins = 160;
		shop.buy(0);
		shop.buy(0);
		assert p.hp == 92 && r.coins == 145;
		for (int i = 1; i < 5; i++) shop.buy(i);
		assert r.coins == 0 && r.rerolls == 4 && r.pending == 1 && r.build.get("armor") == 2;
		shop.render(new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB).createGraphics());
		for (String key : new String[]{"armor", "heart", "might", "speed", "orbit", r.weapon})
			r.build.put(key, 3);
		r.coins = 100;
		r.energy = 0;
		shop = new Shop(w);
		shop.buy(1);
		shop.buy(4);
		shop.buy(2);
		assert r.coins == 75 && r.energy == Jutsu.FULL / 2;
		System.out.println("OK: thống kê, tinh anh và cửa hàng");
	}
}
