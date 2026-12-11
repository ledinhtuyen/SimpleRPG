package game.entity;

/** Loại đạn quái bắn ra (ảnh nằm trong res/fx). */
public enum ShotKind {
	FIRE("Fireball.png", 12, 3.4),
	WATER("EnergyBall.png", 10, 3.2);

	public final String sprite;
	public final int damage;
	public final double speed;

	ShotKind(String sprite, int damage, double speed) {
		this.sprite = sprite;
		this.damage = damage;
		this.speed = speed;
	}
}
