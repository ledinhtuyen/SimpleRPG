package game.core;

/** Trạng thái xuyên suốt một lượt chơi (qua nhiều ải). */
public class Run {
	public int stage = 0;
	public int score = 0;
	public int coins = 0;
	public int kills = 0;
	public int skin = 0;
	/** Máu mang sang ải sau. */
	public int hp = MAX_HP;
	public long startedAt = System.currentTimeMillis();

	public static final int MAX_HP = 100;

	public Run(int skin) {
		this.skin = skin;
	}
}
