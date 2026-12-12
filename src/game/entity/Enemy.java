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

	private int tick, animTick;
	private int facing = Assets.DOWN;
	private boolean moving;

	// trạng thái dùng chung cho các kiểu AI
	private int state, stateTimer;
	private double dirX, dirY;
	private int shootTimer;
	private int wanderTimer;
	private double bounce;

	private static final int REST = 0, ACT = 1, WINDUP = 2, DIZZY = 3;

	// ---- chiêu thức & phản đòn ----
	private static final int C_WIND = 0, C_ACT = 1, C_REC = 2;
	private final EnemyType.Skill skill;
	private int skillCd, retaliateCd, castPhase = -1, castTimer, castTotal;
	private double aimX, aimY;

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
		tick++;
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

		if (skillCd > 0)
			skillCd--;
		if (retaliateCd > 0)
			retaliateCd--;
		if (castPhase >= 0) {
			runCast(w, p, ux, uy);
			if (p.alive && overlaps(p))
				p.hurt(w, contactDamage, x, y);
			return;
		}
		if (skill != EnemyType.Skill.NONE && skillCd <= 0 && p.alive && canUse(dist))
			beginCast(34);

		switch (type.ai) {
		case CHASER:
			if (dist < 320 && p.alive) {
				vx = ux * type.speed;
				vy = uy * type.speed;
			} else {
				wander(w);
				vx = dirX * type.speed * 0.5;
				vy = dirY * type.speed * 0.5;
			}
			break;

		case FLYER: {
			// Bay lượn hình sin quanh hướng tới người chơi, bay được qua vật cản
			double side = Math.sin(tick / 18.0 + type.hp) * 0.9;
			vx = (ux + -uy * side) * type.speed;
			vy = (uy + ux * side) * type.speed;
			break;
		}

		case HOPPER:
			stateTimer--;
			if (state == REST) {
				if (stateTimer <= 0) {
					state = ACT;
					stateTimer = 26;
					double j = (w.rnd.nextDouble() - 0.5) * 0.9;
					dirX = ux * Math.cos(j) - uy * Math.sin(j);
					dirY = ux * Math.sin(j) + uy * Math.cos(j);
				}
			} else {
				vx = dirX * type.speed * 2.6;
				vy = dirY * type.speed * 2.6;
				bounce = Math.sin((1 - stateTimer / 26.0) * Math.PI) * 9;
				if (stateTimer <= 0) {
					state = REST;
					stateTimer = 40 + w.rnd.nextInt(30);
				}
			}
			break;

		case SHOOTER: {
			double want = 210;
			if (dist < want - 50) { // lùi lại giữ khoảng cách
				vx = -ux * type.speed;
				vy = -uy * type.speed;
			} else if (dist > want + 70) {
				vx = ux * type.speed;
				vy = uy * type.speed;
			} else { // đi vòng quanh
				double s = (type.hp % 2 == 0) ? 1 : -1;
				vx = -uy * s * type.speed * 0.7;
				vy = ux * s * type.speed * 0.7;
			}
			if (--shootTimer <= 0 && dist < 460 && p.alive) {
				shootTimer = 105 + w.rnd.nextInt(60);
				w.projectiles.add(Projectile.enemyShot(type.shot, x, y, ux, uy));
				Audio.play("fireball");
			}
			break;
		}

		case CHARGER:
			stateTimer--;
			if (state == REST) {
				if (dist < 330 && p.alive) {
					vx = ux * type.speed * 0.6;
					vy = uy * type.speed * 0.6;
				}
				if (dist < 250 && stateTimer <= 0 && p.alive) {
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
				vx = dirX * type.speed * 4.6;
				vy = dirY * type.speed * 4.6;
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

		if (vx != 0 || vy != 0) {
			boolean moved = moveBy(w, vx, vy);
			moving = moved;
			if (!moved) {
				wanderTimer = 0; // vướng thì đổi hướng
				if (state == ACT && type.ai == EnemyType.Ai.CHARGER)
					stateTimer = Math.min(stateTimer, 1);
			}
		}
		if (moving)
			animTick++;

		if (Math.abs(vx) > 0.01 || Math.abs(vy) > 0.01)
			facing = faceOf(vx, vy);
		else
			facing = faceOf(ux, uy);

		if (p.alive && overlaps(p))
			p.hurt(w, contactDamage, x, y);
	}

	private boolean canUse(double d) {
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
		default:
			return false;
		}
	}

	private void beginCast(int windup) {
		castPhase = C_WIND;
		castTimer = castTotal = windup;
		skillCd = 260 + (int) (Math.random() * 140);
		Audio.play("alert");
	}

	private double slamRadius() {
		return (type == EnemyType.CYCLOPE || type == EnemyType.BEAST) ? 84 : 62;
	}

	private void runCast(World w, Player p, double ux, double uy) {
		facing = faceOf(ux, uy);
		castTimer--;
		if (castPhase == C_WIND) {
			if (castTimer > 6) { // khóa hướng ở 6 tick cuối để người chơi kịp né
				aimX = ux;
				aimY = uy;
			}
			if (castTimer <= 0)
				perform(w, p);
		} else if (castPhase == C_ACT) { // lao tới (LUNGE)
			animTick++;
			if (!moveBy(w, aimX * type.speed * 4.8, aimY * type.speed * 4.8) || castTimer <= 0) {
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
				p.hurt(w, (int) Math.round(contactDamage * 1.3), x, y);
			break;
		}
		case SPORES:
			Audio.play("magic");
			for (int i = 0; i < 8; i++) {
				double a = i * Math.PI / 4 + 0.3;
				w.projectiles.add(Projectile.enemyShot(ShotKind.WATER, x, y, Math.cos(a), Math.sin(a)));
			}
			break;
		case FAN:
		case FIRE_FAN: {
			Audio.play("fireball");
			ShotKind k = type.shot != null ? type.shot : ShotKind.WATER;
			int n = skill == EnemyType.Skill.FIRE_FAN ? 5 : 3;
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
		case SUMMON:
			Audio.play("boss_roar");
			if (w.liveMobs() < 14) {
				for (int s = -1; s <= 1; s += 2) {
					Enemy e = new Enemy(EnemyType.BAT, x + s * 26, y + 6);
					w.effect(Effect.Kind.SMOKE, e.x, e.y);
					w.mobs.add(e);
				}
			}
			break;
		default:
			break;
		}
	}

	/** Bị trúng đòn thì có thể phản công ngay bằng chiêu thức của mình. */
	@Override
	public void damage(World w, int dmg, double dirX, double dirY) {
		boolean could = targetable();
		super.damage(w, dmg, dirX, dirY);
		if (!could || !alive || castPhase >= 0 || skill == EnemyType.Skill.NONE || retaliateCd > 0 || !w.player.alive)
			return;
		double d = Math.hypot(w.player.x - x, w.player.y - y);
		if (skill == EnemyType.Skill.LUNGE && d > 300)
			return;
		if (d < 80 || w.rnd.nextDouble() < 0.3) {
			retaliateCd = 150;
			beginCast(16);
			w.text(x, y - hh - 20, "!", new Color(255, 120, 90));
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

	private static int faceOf(double dx, double dy) {
		if (Math.abs(dx) > Math.abs(dy))
			return dx < 0 ? Assets.LEFT : Assets.RIGHT;
		return dy < 0 ? Assets.UP : Assets.DOWN;
	}

	@Override
	public void render(Graphics2D g, int offY) {
		if (spawnTimer > 0)
			return;
		int drawX = (int) x - 16, drawY = offY + (int) y - 20 - (int) bounce;
		if (!flying) {
			g.setColor(new Color(0, 0, 0, 80));
			g.fillOval((int) x - 11, offY + (int) y + 3, 22, 8);
		}
		if (castPhase == C_WIND) {
			double f = 1 - castTimer / (double) castTotal;
			g.setColor(new Color(255, 70, 50, (int) (50 + 90 * f)));
			if (skill == EnemyType.Skill.SLAM || skill == EnemyType.Skill.SPORES || skill == EnemyType.Skill.SUMMON) {
				double r = skill == EnemyType.Skill.SLAM ? slamRadius() : 52;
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
		BufferedImage img = frames[facing][(animTick / 8) % 4];
		boolean telegraph = (castPhase == C_WIND && (tick / 3) % 2 == 0) || (type.ai == EnemyType.Ai.CHARGER && state == WINDUP && (tick / 3) % 2 == 0)
				|| (type.ai == EnemyType.Ai.SHOOTER && shootTimer < 14 && (tick / 3) % 2 == 0);
		if (flash > 0 && (flash / 2) % 2 == 0 || telegraph)
			img = Assets.whiten(img);
		if (flying)
			drawY -= 10 + (int) (Math.sin(tick / 8.0) * 3);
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
