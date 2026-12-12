package game.entity;

/** Loại đạn quái bắn ra (ảnh nằm trong res/fx). */
public enum ShotKind {
	FIRE("Fireball.png", 12, 3.4, 0),
	WATER("EnergyBall.png", 10, 3.2, 110);

	public final String sprite;
	public final int damage;
	public final double speed;
	/** >0: trúng người chơi thì làm chậm chừng đó tick. */
	public final int slow;

	ShotKind(String sprite, int damage, double speed, int slow) {
		this.slow = slow;
		this.sprite = sprite;
		this.damage = damage;
		this.speed = speed;
	}
}
