import game.core.Run;
import game.entity.*;
import game.gfx.Assets;

/** Chạy với java -ea -cp bin CheckCores sau khi biên dịch cùng src/. */
public class CheckCores {
	public static void main(String[] args) {
		Assets.init();
		for (String weapon : "blade sword fan bow kunai shuriken".split(" ")) {
			for (int tier = 0; tier < 3; tier++) {
				Run run = new Run(0, weapon);
				for (String key : "volt burst rage guard revive".split(" "))
					run.cores.put(key, tier);
				World world = new World(null, run);
				Player player = world.player = new Player(0, 40, 100, 100, run);
				player.hurt(world, 10, 0, 0);
				assert run.shield == new int[] {20, 35, 50}[tier] && player.hp == 30;
				player.invuln = 0;
				player.hurt(world, 15, 0, 0);
				assert player.hp == 30;
				player.invuln = 0;
				player.hurt(world, 1000, 0, 0);
				assert run.reviveUsed && player.hp > 0;
				assert world.stats.volt == new int[] {15, 25, 40}[tier];
				assert world.stats.rage == new int[] {20, 35, 50}[tier];
				assert world.stats.burst == new int[] {15, 25, 40}[tier];
				checkBurst(world);
			}
		}
		System.out.println("OK: 6 vũ khí × 3 phẩm cấp");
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
