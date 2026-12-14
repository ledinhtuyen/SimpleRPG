package game.core;

import game.entity.Upgrades;

/** Trạng thái xuyên suốt một lượt chơi (qua nhiều ải). */
public class Run {
	public int energy = game.entity.Jutsu.FULL / 2;
	public int stage = 0;
	public int score = 0;
	public int coins = 0;
	public int kills = 0;
	public int skin = 0;
	/** Máu mang sang ải sau. */
	public int hp;
	public final String weapon;
	public long startedAt = System.currentTimeMillis();
	/** Cấp của vũ khí / nội tại đã chọn (kiểu Vampire Survivors). */
	public final java.util.LinkedHashMap<String, Integer> build = new java.util.LinkedHashMap<String, Integer>();
	/** Lõi đã chọn: khoá -> phẩm cấp (0 bạc, 1 vàng, 2 kim cương). */
	public final java.util.LinkedHashMap<String, Integer> cores = new java.util.LinkedHashMap<String, Integer>();
	public int xp = 0;
	public int xpHundredths = 0;
	public int level = 1;
	/** Số lần lên cấp chưa chọn kỹ năng; số lần chọn lõi đang chờ; số lõi đã chọn. */
	public int pending = 0, pendingCore = 0, corePicked = 0;
	public boolean endless;

	public void nextLoop() {
		endless = true;
		loops++;
		stage = 0;
		exitSide = -1;
	}

	public int mainDamage, sideDamage, totalDamage, taken, healed, dashes, elites, loops;
	public String cause = "";
	public final int[] times = new int[7];
	public int shield, shieldTicks, guardCd;
	public int rerolls = 3;
	public boolean reviveUsed = false;
	/** Cổng ra của ải vừa tạo (-1: chưa có): ải sau đặt cổng vào ở tường đối diện. */
	public int exitSide = -1, exitA = 0;
	public final long seed = (long) (Math.random() * 1e6);

	public static final int MAX_HP = 100;

	public Run(int skin) {
		this(skin, "shuriken");
	}

	public Run(int skin, String weapon) {
		this.skin = skin;
		this.weapon = weapon;
		build.put(weapon, 1);
		hp = Upgrades.stats(this).maxHp;
	}
}
