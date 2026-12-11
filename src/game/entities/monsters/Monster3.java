package game.entities.monsters;

import java.awt.Graphics;
import java.util.ArrayList;
import java.util.Iterator;

import game.entities.Bullet;
import game.entities.Player;
import game.gfx.Animation;
import game.gfx.Assets;
import game.maps.Map;
import game.utils.HealthBar;

/**
 * Trùm minotaur: nhiều máu, đi chậm, bắn đạn tỏa quạt.
 * Khi còn dưới nửa máu sẽ bắn dày hơn và nhanh hơn.
 */
public class Monster3 extends Monster2 {
	private static final int SHOOT_RANGE = 260;

	private ArrayList<Bullet> bullets = new ArrayList<Bullet>();
	private long lastShot = 0;

	public Monster3(int x, int y) {
		super(x, y);
		scoreValue = 200;
		chaseSpeed = 0.9f;
		chaseRange = 400;
		meleeDamage = 20;
		drawScale = 3;

		bounds.x = 9;
		bounds.y = 3;
		bounds.width = 51;
		bounds.height = 66;

		health = 300;
		maxHealth = 300;
		healthBar = new HealthBar(this, 70);

		animationDown = new Animation(250, Assets.zombie3_down);
		animationUp = new Animation(250, Assets.zombie3_up);
		animationLeft = new Animation(250, Assets.zombie3_left);
		animationRight = new Animation(250, Assets.zombie3_right);
		currentAnimation = animationDown;
	}

	@Override
	public void update() {
		super.update();

		Iterator<Bullet> it = bullets.iterator();
		while (it.hasNext()) {
			Bullet b = it.next();
			b.update();
			if (!b.isActive())
				it.remove();
		}
		shoot();
	}

	private void shoot() {
		boolean enraged = health < maxHealth / 2;
		long cooldown = enraged ? 900 : 1600;
		Player p = Map.player;
		if (!p.isActive() || System.currentTimeMillis() - lastShot < cooldown)
			return;
		if (game.utils.Utils.distance(p.getX(), p.getY(), x, y) > SHOOT_RANGE)
			return;
		lastShot = System.currentTimeMillis();

		// Nhắm vào hitbox (chân) của người chơi chứ không phải góc ảnh
		java.awt.Rectangle pb = p.getCollisionBounds(0, 0);
		targetX = pb.x + pb.width / 2;
		targetY = pb.y + pb.height / 2;
		int cx = x + width * drawScale / 2;
		int cy = y + height * drawScale / 2;
		float rads = (float) Math.atan2(targetY - cy, targetX - cx);
		int spawnDist = Math.max(bounds.width, bounds.height) / 2 + 22;
		int sx = cx + (int) (spawnDist * Math.cos(rads));
		int sy = cy + (int) (spawnDist * Math.sin(rads));

		int shots = enraged ? 5 : 3;
		float step = (float) Math.toRadians(18);
		for (int i = 0; i < shots; i++) {
			Bullet b = new Bullet(this, sx, sy);
			b.rotate((i - shots / 2) * step);
			bullets.add(b);
		}
	}

	@Override
	public void render(Graphics g) {
		super.render(g);
		bullets.forEach((b) -> {
			if (b.isActive())
				b.render(g);
		});
	}
}
