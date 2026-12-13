package game.entity;

/** Bảng chỉ số các loại quái thường (sprite lấy từ res/actors/monster/<sprite>.png). */
public enum EnemyType {
	//          sprite         hp  speed dmg ai                  điểm  đạn
	SLIME("Slime", 30, 0.9, 8, Ai.CHASER, 10, null),
	SLIME_B("Slime2", 36, 1.0, 9, Ai.CHASER, 12, null),
	BAT("BlueBat", 18, 1.9, 6, Ai.FLYER, 12, null),
	MUSHROOM("Mushroom", 40, 1.0, 8, Ai.HOPPER, 15, null),
	MUSHROOM_B("Mushroom2", 48, 1.1, 9, Ai.HOPPER, 18, null),
	KAPPA("KappaGreen", 36, 0.9, 8, Ai.SHOOTER, 20, ShotKind.WATER),
	OCTOPUS("Octopus", 46, 0.8, 8, Ai.SHOOTER, 22, ShotKind.WATER),
	SNAKE("Snake", 36, 1.6, 10, Ai.CHASER, 15, null),
	RACOON("Racoon", 52, 1.2, 10, Ai.CHARGER, 22, null),
	MOLE("Mole", 44, 1.1, 10, Ai.HOPPER, 18, null),
	FLAM("Flam", 40, 0.9, 8, Ai.SHOOTER, 25, ShotKind.FIRE),
	SPIRIT("Spirit", 30, 1.6, 9, Ai.FLYER, 25, null),
	SKULL("Skull", 56, 1.1, 11, Ai.CHASER, 25, null),
	LANTERN("LanternRed", 46, 0.7, 8, Ai.SHOOTER, 25, ShotKind.FIRE),
	SKULL_B("SkullBlue", 72, 1.3, 12, Ai.CHASER, 35, null),
	CYCLOPE("Cyclope", 84, 1.0, 14, Ai.CHARGER, 40, null),
	BEAST("Beast", 92, 1.1, 14, Ai.CHARGER, 45, null),
	DRAGON("Dragon", 72, 0.9, 10, Ai.SHOOTER, 45, ShotKind.FIRE);

	/** Chiêu thức riêng: quái báo hiệu rồi tung chiêu, và dùng lại để phản đòn khi bị trúng. */
	public enum Skill {
		NONE, SLAM, SPORES, FAN, FIRE_FAN, LUNGE, SUMMON, DETONATE, BLINK, HEAL, SHIELD, RALLY, BARRAGE
	}

	public Skill skill() {
		switch (this) {
		case SLIME:
		case SLIME_B:
		case SNAKE:
		case SKULL_B:
			return Skill.SLAM;
		case MOLE:
		case RACOON:
			return Skill.SHIELD; // dựng khiên giảm 65% sát thương
		case CYCLOPE:
		case BEAST:
			return Skill.RALLY; // gầm thét: đồng bọn xung quanh chạy nhanh hơn
		case MUSHROOM:
			return Skill.SPORES;
		case MUSHROOM_B:
			return Skill.HEAL;
		case SKULL:
			return Skill.DETONATE;
		case SPIRIT:
			return Skill.BLINK;
		case KAPPA:
		case OCTOPUS:
			return Skill.FAN;
		case FLAM:
			return Skill.FIRE_FAN;
		case DRAGON:
			return Skill.BARRAGE; // ba loạt đạn lửa liên tiếp
		case BAT:
			return Skill.LUNGE;
		case LANTERN:
			return Skill.SUMMON;
		default:
			return Skill.NONE;
		}
	}

	public enum Ai {
		CHASER, FLYER, HOPPER, SHOOTER, CHARGER
	}

	public final String sprite;
	public final int hp;
	public final double speed;
	public final int contactDamage;
	public final Ai ai;
	public final int score;
	public final ShotKind shot;

	EnemyType(String sprite, int hp, double speed, int contactDamage, Ai ai, int score, ShotKind shot) {
		this.sprite = sprite;
		this.hp = hp;
		this.speed = speed;
		this.contactDamage = contactDamage;
		this.ai = ai;
		this.score = score;
		this.shot = shot;
	}
}
