package game.screen;
import game.core.Run;
import game.entity.*;
import game.gfx.Assets;
import java.awt.image.BufferedImage;

public class CheckRoadmap {
	public static void main(String[] args) {
		Assets.init();
		Run r = new Run(0, "blade");
		r.level = 8;
		r.build.put("armor", 1);
		World w = new World(null, r);
		Player p = w.player = new Player(0, 55, 60, 60, r);
		assert w.stats.xp == 1.1;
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
		System.out.println("OK: thống kê, tinh anh và cửa hàng");
	}
}
