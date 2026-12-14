package game.entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import game.audio.Audio;
import game.gfx.Assets;

/** Quái thường: hành vi phụ thuộc EnemyType.ai. */
public class Enemy extends Mob {
	public final EnemyType type;
	private final BufferedImage[][] frames;

	private int tick;
	private int facing = Assets.DOWN;
	private boolean moving;
	/** Giữ hướng nhìn tối thiểu vài tick để sprite không đổi hướng liên tục. */
	private int faceHold;
	/** Quãng đường đã đi: khung hình bước chân đổi theo quãng đi thực tế. */
	private double walkDist;
	/** Có nhìn thấy người chơi (không bị tường chắn) hay không. */
	private boolean los = true;

	// trạng thái dùng chung cho các kiểu AI
	private int state, stateTimer;
	private double dirX, dirY;
	private int shootTimer;
	private int wanderTimer;
	private double bounce;
	private boolean leap;
	/** Quái trong bầy: luôn lần theo đường tới người chơi dù ở rất xa (ngoài vùng sáng). */
	public boolean hunt;

	private static final int REST = 0, ACT = 1, WINDUP = 2, DIZZY = 3;

	// ---- chiêu thức & phản đòn ----
	private static final int C_WIND = 0, C_ACT = 1, C_REC = 2;
	private EnemyType.Skill skill;
	private int skillCd, retaliateCd, castPhase = -1, castTimer, castTotal;
	private double aimX, aimY;
	/** Quái con tách từ slime / hệ số máu theo ải / hệ số tốc độ / tỉ lệ vẽ. */
	private boolean mini;
	public double hpScale = 1;
	private int elite, summons;
	private static final String[] TITLES = {"", "Cuồng Nộ", "Băng Giá", "Hộ Vệ", "Hư Không", "Sinh Trưởng"};
	private static final int[] COLORS = {0xff8179, 0xff5252, 0x66cfff, 0xffca4d, 0xd18aff, 0x54f499};

	public void promote(int kind) {
		elite = kind;
		hp = maxHp = (int) Math.round(maxHp * 2.2);
		scoreValue *= 3;
	}

	private void eliteTick(World w, Player p) {
		if (elite == 1 && hp < maxHp / 2.0) haste = 3;
		if (elite == 2 && Math.hypot(p.x - x, p.y - y) < 80) p.slow = 20;
		if (elite == 3 && tick % 300 == 0) {
			for (Mob m : w.mobs)
				if (m instanceof Enemy && m.targetable() && Math.hypot(m.x - x, m.y - y) < 130)
					((Enemy) m).shield = Math.max(((Enemy) m).shield, 90);
			w.vfx("ring", x, y, 2, 0.7f);
		}
		if (elite == 4 && tick % 300 == 299 && castPhase < 0) {
			double angle = w.rnd.nextDouble() * Math.PI * 2;
			double nx = p.x + 130 * Math.cos(angle), ny = p.y + 130 * Math.sin(angle);
			if (!blockedAt(w, nx, ny) && w.flowDist(nx, ny) >= 0) {
				w.effect(Effect.Kind.SMOKE, x, y);
				x = nx; y = ny;
				w.effect(Effect.Kind.SMOKE, x, y);
			}
		}
		if (elite == 5 && tick % 120 == 119) hp = Math.min(maxHp, hp + (int) Math.ceil(maxHp * 0.04));
	}

	private double speedMul = 1, scale = 1;
	private int shield, haste, burst, burstT;
	private double cdMul = 1;

	/** Quái dưới 35% máu nổi điên, chạy nhanh hơn. */
	private boolean enraged() {
		return !mini && hp < maxHp * 0.35;
	}

	private double spd() {
		return type.speed * speedMul * (enraged() ? 1.3 : 1) * (haste > 0 ? 1.45 : 1);
	}

	/**
	 * Độ khó theo ải: nhẹ ở đầu, nặng dần về sau. Máu x0,7 (ải 1) tới x2,86 (ải 10), sát thương chạm +8% mỗi ải; ải 1-2 quái tung
	 * chiêu chậm và chưa có chiêu nổ / dịch chuyển; từ ải 5 quái tung chiêu dồn dập hơn.
	 */
	public void applyStage(int stage) {
		hpScale = 0.7 + 0.24 * stage;
		maxHp = hp = Math.max(8, (int) Math.round(type.hp * hpScale));
		contactDamage = (int) Math.round(type.contactDamage * (stage < 2 ? 0.85 + 0.15 * stage : 1 + 0.08 * stage));
		cdMul = stage < 2 ? 1.3 : stage >= 4 ? 0.8 : 1;
		if (stage < 2) {
			if (skill == EnemyType.Skill.DETONATE || skill == EnemyType.Skill.BLINK)
				skill = EnemyType.Skill.NONE;
			skillCd = 300 + (int) (Math.random() * 160);
		}
	}

	/** Quái con tách ra từ slime: nhỏ, nhanh, yếu. */
	public void makeMini() {
		mini = true;
		maxHp = hp = Math.max(8, (int) Math.round(type.hp * 0.35));
		speedMul = 1.4;
		contactDamage = (int) Math.round(type.contactDamage * 0.6);
		scoreValue = Math.max(2, (int) Math.round(type.score / 3.0));
		scale = 0.7;
		hw = hh = 7;
		skill = EnemyType.Skill.NONE;
		spawnTimer = 10;
		hunt = true;
	}

	public Enemy(EnemyType t, double x, double y) {
		type = t;
		this.x = x;
		this.y = y;
		hw = hh = 10;
		hp = maxHp = t.hp;
		contactDamage = t.contactDamage;
		scoreValue = t.score;
		flying = t.ai == EnemyType.Ai.FLYER;
		frames = Assets.monster(t.sprite);
		spawnTimer = 36;
		shootTimer = 70 + (int) (Math.random() * 80);
		stateTimer = 30 + (int) (Math.random() * 40);
		skill = t.skill();
		skillCd = 100 + (int) (Math.random() * 140);
	}

	@Override
	public void update(World w) {
		if (spawnTimer > 0) {
			spawnTimer--;
			return;
		}
		if (elite > 0) eliteTick(w, w.player);
		tick++;
		double spd = spd();
		if (flash > 0)
			flash--;
		applyKnockback(w);

		Player p = w.player;
		double dx = p.x - x, dy = p.y - y;
		double dist = Math.max(0.001, Math.hypot(dx, dy));
		double ux = dx / dist, uy = dy / dist;
		double vx = 0, vy = 0;
		moving = false;
		bounce = 0;
		if (faceHold > 0)
			faceHold--;

		// ---- tìm đường theo bản đồ ----
		boolean ground = !flying;
		if (!ground)
			los = true;
		else if (tick % 6 == 1)
			los = w.lineClear(x, y, p.x, p.y, 3);
		double[] nav = ground ? w.pathDir(this) : null;
		double mx = nav != null ? nav[0] : ux, my = nav != null ? nav[1] : uy;
		int fd = ground ? w.flowDist(x, y) : 0;

		if (skillCd > 0)
			skillCd--;
		if (shield > 0)
			shield--;
		if (haste > 0)
			haste--;
		if (burst > 0 && --burstT <= 0) {
			fireVolley(w);
			burst--;
			burstT = 12;
		}
		if (retaliateCd > 0)
			retaliateCd--;
		if (castPhase >= 0) {
			runCast(w, p, ux, uy);
			if (p.alive && overlaps(p))
				p.hurt(w, contactDamage, x, y);
			return;
		}
		if (skill != EnemyType.Skill.NONE && skillCd <= 0 && p.alive && canUse(dist, w))
			beginCast(skill == EnemyType.Skill.DETONATE ? 40 : 34);

		switch (type.ai) {
		case CHASER:
			// lính bộ binh: chậm rãi tiến lại gần, không lao vào
			if (p.alive && (hunt || dist < 260 || (fd >= 0 && fd <= 30))) {
				double k = hunt ? 0.85 : 0.6;
				vx = mx * spd * k;
				vy = my * spd * k;
			} else {
				wander(w);
				vx = dirX * spd * 0.5;
				vy = dirY * spd * 0.5;
			}
			break;

		case FLYER: {
			// Bay lượn hình sin quanh hướng tới người chơi, bay được qua vật cản
			double side = Math.sin(tick / 18.0 + type.hp) * 0.9;
			double f = dist > 170 ? 0.55 : 0.8; // lượn chậm rồi mới bổ nhào (LUNGE)
			vx = (ux + -uy * side) * spd * f;
			vy = (uy + ux * side) * spd * f;
			break;
		}

		case HOPPER:
			// nhảy từng bước nhỏ tới gần, đủ gần thì ngồi xuống lấy đà rồi nhảy bổ một phát
			stateTimer--;
			if (state == REST) {
				if (stateTimer <= 0 && p.alive && los && dist < 240 && dist > 50) {
					state = WINDUP;
					stateTimer = 30;
					Audio.play("alert");
				} else if (stateTimer <= 0) {
					state = ACT;
					leap = false;
					stateTimer = 26;
					double j = (w.rnd.nextDouble() - 0.5) * 0.9;
					dirX = mx * Math.cos(j) - my * Math.sin(j);
					dirY = mx * Math.sin(j) + my * Math.cos(j);
				}
			} else if (state == WINDUP) {
				// khóa hướng ở 8 tick cuối để người chơi kịp né
				if (stateTimer > 8) {
					dirX = ux;
					dirY = uy;
				}
				bounce = -2;
				if (stateTimer <= 0) {
					state = ACT;
					leap = true;
					stateTimer = 30;
				}
			} else {
				double sp = leap ? 4.2 : 1.8;
				vx = dirX * spd * sp;
				vy = dirY * spd * sp;
				bounce = Math.sin((1 - stateTimer / (leap ? 30.0 : 26.0)) * Math.PI) * (leap ? 20 : 7);
				if (stateTimer <= 0) {
					state = REST;
					stateTimer = leap ? 75 : 45 + w.rnd.nextInt(30);
				}
			}
			break;

		case SHOOTER: {
			double want = 270;
			if (!los) { // đi vòng tới chỗ nhìn thấy người chơi
				vx = mx * spd;
				vy = my * spd;
			} else if (dist < want - 60) { // lùi lại giữ khoảng cách
				vx = -ux * spd;
				vy = -uy * spd;
			} else if (dist > want + 70) {
				vx = ux * spd;
				vy = uy * spd;
			} else { // đi vòng quanh
				double s = (type.hp % 2 == 0) ? 1 : -1;
				vx = -uy * s * spd * 0.7;
				vy = ux * s * spd * 0.7;
			}
			if (--shootTimer <= 0 && dist < 520 && p.alive && los) {
				shootTimer = 105 + w.rnd.nextInt(60);
				w.projectiles.add(Projectile.enemyShot(type.shot, x, y, ux, uy));
				Audio.play("fireball");
			}
			break;
		}

		case CHARGER:
			stateTimer--;
			if (state == REST) {
				if (p.alive && (hunt || dist < 330 || (fd >= 0 && fd <= 30))) {
					vx = mx * spd * 0.8;
					vy = my * spd * 0.8;
				}
				if (dist < 250 && stateTimer <= 0 && p.alive && los) {
					state = WINDUP;
					stateTimer = 38;
					Audio.play("alert");
				}
			} else if (state == WINDUP) {
				dirX = ux;
				dirY = uy;
				if (stateTimer <= 0) {
					state = ACT;
					stateTimer = 34;
				}
			} else if (state == ACT) {
				vx = dirX * spd * 4.6;
				vy = dirY * spd * 4.6;
				if (stateTimer <= 0) {
					state = DIZZY;
					stateTimer = 55;
				}
			} else if (stateTimer <= 0) {
				state = REST;
				stateTimer = 40;
			}
			break;
		}

		double x0 = x, y0 = y;
		if (vx != 0 || vy != 0) {
			boolean moved = moveBy(w, vx, vy);
			moving = moved;
			if (!moved) {
				wanderTimer = 0; // vướng thì đổi hướng
				if (state == ACT && (type.ai == EnemyType.Ai.CHARGER || leap))
					stateTimer = Math.min(stateTimer, 1);
			}
		}
		// hướng nhìn & bước chân theo quãng đường thực sự đi được
		double mdx = x - x0, mdy = y - y0, md = Math.hypot(mdx, mdy);
		if (md > 0.15) {
			walkDist += md;
			setFacing(faceOfH(mdx, mdy, facing));
		} else
			setFacing(faceOfH(ux, uy, facing));

		if (p.alive && overlaps(p))
			p.hurt(w, contactDamage, x, y);
	}

	/** Đổi hướng nhìn, giữ tối thiểu 8 tick giữa hai lần đổi. */
	private void setFacing(int f) {
		if (f == facing || faceHold > 0)
			return;
		facing = f;
		faceHold = 8;
	}

	private boolean hasWoundedAlly(World w) {
		for (Mob m : w.mobs)
			if (m != this && m.alive && !m.isBoss() && m.hp < m.maxHp * 0.75 && Math.hypot(m.x - x, m.y - y) < 170)
				return true;
		return false;
	}

	private boolean canUse(double d, World w) {
		boolean aimed = skill == EnemyType.Skill.FAN || skill == EnemyType.Skill.FIRE_FAN || skill == EnemyType.Skill.LUNGE
				|| skill == EnemyType.Skill.BARRAGE;
		if (aimed && !los)
			return false; // chỉ tung chiêu nhắm khi nhìn thấy người chơi
		switch (skill) {
		case SLAM:
			return d < 95;
		case SPORES:
			return d < 280;
		case FAN:
			return d < 380;
		case FIRE_FAN:
			return d < 400;
		case LUNGE:
			return d > 70 && d < 260;
		case SUMMON:
			return d < 430;
		case DETONATE:
			return d < 80;
		case BLINK:
			return d > 130 && d < 480;
		case HEAL:
			return d < 600 && hasWoundedAlly(w);
		case SHIELD:
			return d < 340 && shield <= 0;
		case RALLY:
			if (d >= 520)
				return false;
			for (Mob m : w.mobs)
				if (m != this && m.alive && !m.isBoss() && m instanceof Enemy && ((Enemy) m).haste <= 0 && Math.hypot(m.x - x, m.y - y) < 240)
					return true;
			return false;
		case BARRAGE:
			return d < 440;
		default:
			return false;
		}
	}

	private void beginCast(int windup) {
		castPhase = C_WIND;
		castTimer = castTotal = windup;
		skillCd = (int) Math.round((260 + (int) (Math.random() * 140)) * (enraged() ? 0.6 : 1) * cdMul); // nổi điên: tung chiêu dồn dập
		Audio.play("alert");
	}

	private double slamRadius() {
		return (type == EnemyType.CYCLOPE || type == EnemyType.BEAST) ? 84 : 62;
	}

	private void runCast(World w, Player p, double ux, double uy) {
		setFacing(faceOfH(ux, uy, facing));
		castTimer--;
		if (castPhase == C_WIND) {
			if (castTimer > 6) { // khóa hướng ở 6 tick cuối để người chơi kịp né
				aimX = ux;
				aimY = uy;
			}
			if (castTimer <= 0)
				perform(w, p);
		} else if (castPhase == C_ACT) { // lao tới (LUNGE)
			walkDist += spd() * 4.8;
			if (!moveBy(w, aimX * spd() * 4.8, aimY * spd() * 4.8) || castTimer <= 0) {
				castPhase = C_REC;
				castTimer = 26;
			}
		} else if (castTimer <= 0) {
			castPhase = -1;
		}
	}

	private void perform(World w, Player p) {
		castPhase = C_REC;
		castTimer = 24;
		switch (skill) {
		case SLAM: {
			w.shake = Math.max(w.shake, 7);
			Audio.play("bounce");
			double r = slamRadius();
			for (int i = 0; i < 6; i++) {
				double a = i * Math.PI / 3;
				w.effect(Effect.Kind.SMOKE, x + Math.cos(a) * r * 0.7, y + Math.sin(a) * r * 0.7);
			}
			if (Math.hypot(p.x - x, p.y - y) < r + p.hw)
				p.hurt(w, (int) Math.round(contactDamage * 1.3), x, y, "Kỹ năng quái");
			if (enraged())
				for (int i = 0; i < 6; i++) {
					double a = i * Math.PI / 3 + 0.5;
					w.projectiles.add(Projectile.enemyShot(ShotKind.WATER, x, y, Math.cos(a), Math.sin(a)));
				}
			break;
		}
		case SPORES:
			Audio.play("magic");
			for (int i = 0; i < 12; i++) {
				double a = i * Math.PI / 6 + 0.3;
				w.projectiles.add(Projectile.enemyShot(ShotKind.WATER, x, y, Math.cos(a), Math.sin(a)));
			}
			break;
		case FAN:
		case FIRE_FAN: {
			Audio.play("fireball");
			ShotKind k = type.shot != null ? type.shot : ShotKind.WATER;
			int n = skill == EnemyType.Skill.FIRE_FAN ? (enraged() ? 7 : 5) : 3;
			double base = Math.atan2(aimY, aimX), spread = skill == EnemyType.Skill.FIRE_FAN ? 0.5 : 0.32;
			for (int i = 0; i < n; i++) {
				double a = base + (i - (n - 1) / 2.0) * spread;
				w.projectiles.add(Projectile.enemyShot(k, x, y, Math.cos(a), Math.sin(a)));
			}
			break;
		}
		case LUNGE:
			Audio.play("dash");
			castPhase = C_ACT;
			castTimer = 22;
			break;
		case DETONATE: { // kamikaze: tự nổ gây sát thương diện rộng
			w.shake = Math.max(w.shake, 9);
			Audio.play("explode");
			w.effect(Effect.Kind.EXPLOSION, x, y);
			w.vfx("fireball_hit", x, y, 1.9, 0.9f);
			if (Math.hypot(p.x - x, p.y - y) < 74 + p.hw)
				p.hurt(w, (int) Math.round(contactDamage * 1.7), x, y, "Kỹ năng quái");
			die(w);
			break;
		}
		case BLINK: { // dịch chuyển tới sát người chơi
			for (int i = 0; i < 10; i++) {
				double a = w.rnd.nextDouble() * Math.PI * 2, r = 70 + w.rnd.nextDouble() * 50;
				double nx = p.x + Math.cos(a) * r, ny = p.y + Math.sin(a) * r;
				if (flying ? w.level.wallBlocked(nx, ny, hw, hh) : w.level.blocked(nx, ny, hw, hh))
					continue;
				w.effect(Effect.Kind.SMOKE, x, y);
				x = nx;
				y = ny;
				w.effect(Effect.Kind.SMOKE, nx, ny);
				Audio.play("dash");
				break;
			}
			castPhase = C_REC;
			castTimer = 10;
			break;
		}
		case HEAL: {
			Audio.play("heal");
			w.vfx("ring", x, y + 6, 2.6, 0.7f);
			for (Mob m : w.mobs) {
				if (m == this || !m.alive || m.isBoss() || Math.hypot(m.x - x, m.y - y) > 170)
					continue;
				int h = Math.min(m.maxHp - m.hp, (int) Math.round(m.maxHp * 0.35));
				if (h > 0) {
					m.hp += h;
					w.text(m.x, m.y - 24, "+" + h, new Color(120, 255, 140));
				}
			}
			break;
		}
		case SHIELD:
			Audio.play("powerup");
			shield = 170;
			w.vfx("sanctuary", x, y + 6, 0.7, 0.8f);
			break;
		case RALLY:
			Audio.play("boss_roar");
			w.shake = Math.max(w.shake, 5);
			w.vfx("ring", x, y + 6, 4.4, 0.6f);
			for (Mob m : w.mobs)
				if (m instanceof Enemy && m.alive && !m.isBoss() && Math.hypot(m.x - x, m.y - y) < 240) {
					((Enemy) m).haste = 420;
					w.text(m.x, m.y - 24, "⚡", new Color(255, 220, 90));
				}
			break;
		case BARRAGE: // ba loạt đạn lửa liên tiếp
			fireVolley(w);
			burst = enraged() ? 3 : 2;
			burstT = 12;
			break;
		case SUMMON:
			Audio.play("boss_roar");
			if (summons < 2 && w.liveMobs() < 90) {
				summons++;
				for (int s = -2; s <= 2; s++) {
					if (s == 0)
						continue;
					Enemy e = new Enemy(EnemyType.BAT, x + s * 22, y + 6);
					if (e.blockedAt(w, e.x, e.y)) continue;
					w.effect(Effect.Kind.SMOKE, e.x, e.y);
					w.mobs.add(e);
				}
			}
			break;
		default:
			break;
		}
	}

	private void fireVolley(World w) {
		Audio.play("fireball");
		Player p = w.player;
		double base = Math.atan2(p.y - y, p.x - x);
		for (int i = -1; i <= 1; i++) {
			double a = base + i * 0.2;
			w.projectiles.add(Projectile.enemyShot(type.shot != null ? type.shot : ShotKind.FIRE, x, y, Math.cos(a), Math.sin(a)));
		}
	}

	/** Bị trúng đòn thì có thể phản công ngay bằng chiêu thức của mình. */
	@Override
	public void damage(World w, int dmg, double dirX, double dirY, boolean provoke, boolean crit) {
		boolean could = targetable();
		if (shield > 0) {
			dmg = Math.max(1, (int) Math.round(dmg * 0.35));
			w.vfx("hit_spark", x, y, 0.7, 0.7f);
		}
		super.damage(w, dmg, dirX, dirY, provoke, crit);
		if (!provoke || !could || !alive || castPhase >= 0 || skill == EnemyType.Skill.NONE || skill == EnemyType.Skill.HEAL
				|| skill == EnemyType.Skill.SHIELD || skill == EnemyType.Skill.RALLY || retaliateCd > 0 || !w.player.alive)
			return;
		double d = Math.hypot(w.player.x - x, w.player.y - y);
		if (skill == EnemyType.Skill.LUNGE && d > 300)
			return;
		if (skill != EnemyType.Skill.SLAM && skill != EnemyType.Skill.SPORES && skill != EnemyType.Skill.SUMMON
				&& skill != EnemyType.Skill.DETONATE && skill != EnemyType.Skill.BLINK && !los)
			return;
		if (d < 80 || w.rnd.nextDouble() < 0.3) {
			retaliateCd = 150;
			beginCast(16);
			w.text(x, y - hh - 20, "!", new Color(255, 120, 90));
		}
	}

	@Override
	protected void die(World w) {
		super.die(w);
		if (elite > 0) {
			w.run.elites++;
			game.core.Medals.earn(game.core.Medals.ELITE);
			w.pickups.add(new Pickup(Pickup.Kind.CHEST, x, y));
		}
		// slime vỡ ra thành 2 con nhỏ, nhanh
		if (!mini && (type == EnemyType.SLIME || type == EnemyType.SLIME_B) && w.liveMobs() < 170) {
			for (int i = -1; i <= 1; i += 2) {
				Enemy e = new Enemy(type, x + i * 10, y + 4);
				e.makeMini();
				e.hpScale = hpScale;
				e.maxHp = e.hp = (int) Math.round(e.maxHp * hpScale);
				w.effect(Effect.Kind.SMOKE, e.x, e.y);
				w.mobs.add(e);
			}
		}
	}

	private void wander(World w) {
		if (--wanderTimer <= 0) {
			wanderTimer = 60 + w.rnd.nextInt(80);
			double a = w.rnd.nextDouble() * Math.PI * 2;
			dirX = Math.cos(a);
			dirY = Math.sin(a);
		}
	}

	@Override
	public void render(Graphics2D g, int offY) {
		if (spawnTimer > 0)
			return;
		if (elite > 0 || hp < maxHp) {
			int cx = (int) x, cy = (int) y + offY, width = elite > 0 ? 64 : 30;
			Color color = new Color(COLORS[elite]);
			if (elite > 0) {
				if (elite == 2) {
					g.setColor(new Color(73, 191, 255, 50));
					g.fillOval(cx - 80, cy - 80, 160, 160);
				}
				g.setColor(color);
				g.drawOval(cx - 22, cy - 22, 44, 44);
				g.setFont(Assets.ui(java.awt.Font.BOLD, 13));
				g.drawString(TITLES[elite], cx - g.getFontMetrics().stringWidth(TITLES[elite]) / 2, cy - 36);
			}
			g.setColor(Color.BLACK);
			g.fillRect(cx - width / 2 - 1, cy - 31, width + 2, 6);
			g.setColor(color);
			g.fillRect(cx - width / 2, cy - 30, width * hp / maxHp, 4);
		}
		int drawX = (int) x - 16, drawY = offY + (int) y - 20 - (int) bounce;
		if (!flying) {
			g.setColor(new Color(0, 0, 0, 80));
			g.fillOval((int) x - 11, offY + (int) y + 3, 22, 8);
		}
		if (castPhase == C_WIND) {
			double f = 1 - castTimer / (double) castTotal;
			g.setColor(new Color(255, 70, 50, (int) (50 + 90 * f)));
			EnemyType.Skill sk = skill;
			if (sk == EnemyType.Skill.HEAL)
				g.setColor(new Color(80, 255, 120, (int) (30 + 70 * f)));
			else if (sk == EnemyType.Skill.BLINK)
				g.setColor(new Color(190, 90, 255, (int) (50 + 90 * f)));
			else if (sk == EnemyType.Skill.SHIELD)
				g.setColor(new Color(90, 170, 255, (int) (40 + 80 * f)));
			else if (sk == EnemyType.Skill.RALLY)
				g.setColor(new Color(255, 200, 60, (int) (25 + 60 * f)));
			if (sk == EnemyType.Skill.SLAM || sk == EnemyType.Skill.SPORES || sk == EnemyType.Skill.SUMMON || sk == EnemyType.Skill.DETONATE
					|| sk == EnemyType.Skill.BLINK || sk == EnemyType.Skill.HEAL || sk == EnemyType.Skill.SHIELD || sk == EnemyType.Skill.RALLY) {
				double r = sk == EnemyType.Skill.SLAM ? slamRadius()
						: sk == EnemyType.Skill.DETONATE ? 74 : sk == EnemyType.Skill.HEAL ? 170
						: sk == EnemyType.Skill.RALLY ? 240 : sk == EnemyType.Skill.BLINK ? 30 : sk == EnemyType.Skill.SHIELD ? 36 : 52;
				int rr = (int) (r * f);
				g.fillOval((int) x - rr, offY + (int) y + 6 - rr, rr * 2, rr * 2);
				g.setColor(new Color(255, 90, 60, 200));
				g.drawOval((int) x - (int) r, offY + (int) y + 6 - (int) r, (int) r * 2, (int) r * 2);
			} else {
				double len = skill == EnemyType.Skill.LUNGE ? 110 : 150;
				java.awt.Stroke old = g.getStroke();
				g.setStroke(new java.awt.BasicStroke(skill == EnemyType.Skill.LUNGE ? 14 : 6));
				g.drawLine((int) x, offY + (int) y, (int) (x + aimX * len * f), offY + (int) (y + aimY * len * f));
				g.setStroke(old);
			}
		}
		// bay: vỗ cánh theo thời gian; đi bộ: đổi khung theo từng bước chân (~7px)
		int fi = flying ? (tick / 7) % 4 : ((int) (walkDist / 7)) % 4;
		BufferedImage img = frames[facing][fi];
		boolean telegraph = (castPhase == C_WIND && (tick / 3) % 2 == 0) || (type.ai == EnemyType.Ai.CHARGER && state == WINDUP && (tick / 3) % 2 == 0)
				|| (type.ai == EnemyType.Ai.HOPPER && state == WINDUP && (tick / 3) % 2 == 0)
				|| (type.ai == EnemyType.Ai.SHOOTER && shootTimer < 14 && (tick / 3) % 2 == 0);
		if (flash > 0 && (flash / 2) % 2 == 0 || telegraph)
			img = Assets.whiten(img);
		else if (shield > 0)
			img = Assets.tint(img, 0.7f, 0.95f, 1.6f);
		else if (haste > 0)
			img = Assets.tint(img, 1.4f, 1.25f, 0.7f);
		else if (enraged())
			img = Assets.tint(img, 1.45f, 0.7f, 0.7f);
		if (flying)
			drawY -= 10 + (int) (Math.sin(tick / 8.0) * 3);
		if (scale != 1) {
			int iw = (int) (img.getWidth() * scale), ih = (int) (img.getHeight() * scale);
			g.drawImage(img, (int) x - iw / 2, drawY + img.getHeight() - ih, iw, ih, null);
		} else
			g.drawImage(img, drawX, drawY, null);
		if (hp < maxHp) { // thanh máu nhỏ trên đầu
			int bw = 28, bx = (int) x - bw / 2, by = drawY - 4;
			g.setColor(new Color(0, 0, 0, 160));
			g.fillRect(bx - 1, by - 1, bw + 2, 5);
			g.setColor(new Color(220, 60, 60));
			g.fillRect(bx, by, Math.max(1, bw * hp / maxHp), 3);
		}
	}
}
