import game.core.Run;
import game.entity.*;
import game.gfx.Assets;

/** Chạy với java -ea -cp bin CheckCores sau khi biên dịch cùng src/. */
public class CheckCores {
	public static void main(String[] args) {
		Assets.init();
		for (int skin = 0; skin < 5; skin++) {
			Run run = new Run(skin);
			for (String key : "volt burst rage guard revive focus thorns".split(" ")) run.cores.add(key);
			World world = new World(null, run);
			Player player = world.player = new Player(skin, 40, 100, 100, run);
			player.hurt(world, 10, 0, 0);
			assert run.shield == 30 && player.hp == 30;
			player.invuln = 0;
			player.hurt(world, 15, 0, 0);
			assert player.hp == 30;
			player.invuln = 0;
			player.hurt(world, 1000, 0, 0);
			assert run.reviveUsed && player.hp > 0;
			assert world.stats.volt == 25 && world.stats.rage == 35 && world.stats.burst == 25;
			checkBurst(world);
			run.energy = 0;
			for (int i = 0; i < 800; i++) player.jutsu.update(world, false);
			assert run.energy == Jutsu.FULL;
		}
		System.out.println("OK: 5 ninja và lõi cố định");
	}

	private static void checkBurst(World world) {
		// Một vụ nổ hạ slime thứ hai. Slime con được thêm ngay trong lúc xử lý.
		world.stats.burst = 100;
		for (int x : new int[] {0, 60}) {
			Enemy slime = new Enemy(EnemyType.SLIME, x, 0);
			slime.spawnTimer = 0;
			slime.hp = 1;
			world.mobs.add(slime);
		}
		GiantSlime boss = new GiantSlime(120, 0);
		boss.spawnTimer = 0;
		world.mobs.add(boss);
		new Bomb(0, 0, 10, 10, 1).update(world);
		assert world.mobs.size() == 7 && !world.mobs.get(1).alive;
		assert boss.hp == boss.maxHp : "Nổ dây chuyền";
	}
}
