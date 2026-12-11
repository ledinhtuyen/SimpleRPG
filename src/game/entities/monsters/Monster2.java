package game.entities.monsters;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import game.entities.Entity;
import game.entities.Player;
import game.gfx.Animation;
import game.gfx.Assets;
import game.maps.Map;
import game.tiles.Tile;
import game.utils.HealthBar;
import game.utils.Utils;

/**
 * Bộ xương: ít máu, không bắn, nhưng thấy người chơi là lao tới đánh cận chiến.
 * Khi chưa thấy người chơi thì đi lang thang quanh chỗ xuất hiện.
 */
public class Monster2 extends Monster {
	private static final int WANDER_TILES = 4;

	protected float chaseSpeed = 1.5f;
	protected int chaseRange = 220;
	protected int meleeDamage = 8;
	protected int drawScale = 2;
	protected boolean chasing = false;

	private final int xStart, yStart;
	private long lastWander = 0, lastMelee = 0;
	// Phần lẻ của quãng đường chưa đi (vị trí là int nên tốc độ < 1 sẽ bị mất)
	private float xRem = 0, yRem = 0;
	private long meleeCooldown = 800;

	public Monster2(int x, int y) {
		super(x, y);
		speed = 1.0f;
		scoreValue = 25;

		health = 50;
		maxHealth = 50;
		healthBar = new HealthBar(this);

		animationDown = new Animation(200, Assets.zombie2_down);
		animationUp = new Animation(200, Assets.zombie2_up);
		animationLeft = new Animation(200, Assets.zombie2_left);
		animationRight = new Animation(200, Assets.zombie2_right);
		currentAnimation = animationDown;

		xStart = x;
		yStart = y;
	}

	@Override
	public void update() {
		think();
		currentAnimation.updateFrame();
		move();
		meleeAttack();
		healthBar.update();
	}

	/** Chọn hướng đi: đuổi theo người chơi nếu ở gần, nếu không thì đi lang thang. */
	protected void think() {
		Player p = Map.player;
		float dist = (float) Utils.distance(p.getX(), p.getY(), x, y);
		chasing = p.isActive() && dist <= chaseRange;
		if (chasing) {
			targetX = p.getX();
			targetY = p.getY();
			float rads = (float) Math.atan2(targetY - y, targetX - x);
			xMove = chaseSpeed * (float) Math.cos(rads);
			yMove = chaseSpeed * (float) Math.sin(rads);
		} else if (System.currentTimeMillis() - lastWander >= 2000) {
			lastWander = System.currentTimeMillis();
			double angle;
			if (Utils.distance(x, y, xStart, yStart) > WANDER_TILES * Tile.TILEWIDTH) {
				angle = Math.atan2(yStart - y, xStart - x); // quay về chỗ cũ
			} else {
				angle = Math.random() * Math.PI * 2;
			}
			xMove = speed * (float) Math.cos(angle);
			yMove = speed * (float) Math.sin(angle);
		}
	}

	protected void meleeAttack() {
		Player p = Map.player;
		if (!p.isActive() || System.currentTimeMillis() - lastMelee < meleeCooldown)
			return;
		Rectangle reach = getCollisionBounds(0, 0);
		reach.grow(8, 8);
		if (reach.intersects(p.getCollisionBounds(0, 0))) {
			lastMelee = System.currentTimeMillis();
			p.hurt(meleeDamage);
		}
	}

	protected BufferedImage getCurrentFrame() {
		float angle = (float) Math.atan2(yMove, xMove);
		if (xMove != 0 || yMove != 0) {
			if (angle > 3 * Math.PI / 4 || angle < -3 * Math.PI / 4) {
				currentAnimation = animationLeft;
			} else if (angle > -Math.PI / 4 && angle <= Math.PI / 4) {
				currentAnimation = animationRight;
			} else if (angle <= -Math.PI / 4) {
				currentAnimation = animationUp;
			} else {
				currentAnimation = animationDown;
			}
		}
		return currentAnimation.getCurrentFrame();
	}

	@Override
	public void render(Graphics g) {
		g.drawImage(getCurrentFrame(), x, y, width * drawScale, height * drawScale, null);
		healthBar.render(g);
	}

	@Override
	public void move() {
		if (!checkEntityCollision(xMove, 0f))
			moveX();
		if (!checkEntityCollision(0f, yMove))
			moveY();
	}

	@Override
	public void moveX() {
		float total = xMove + xRem;
		int step = (int) total;
		xRem = total - step;
		if (step == 0)
			return;
		int tx = (x + step + bounds.x + (step > 0 ? bounds.width : 0)) / Tile.TILEWIDTH;
		int top = (y + bounds.y) / Tile.TILEHEIGHT;
		int bottom = (y + bounds.y + bounds.height) / Tile.TILEHEIGHT;
		if (!collisionWithTile(tx, top) && !collisionWithTile(tx, bottom)) {
			x += step;
		} else {
			lastWander = 0; // vướng tường: đổi hướng sớm
		}
	}

	@Override
	public void moveY() {
		float total = yMove + yRem;
		int step = (int) total;
		yRem = total - step;
		if (step == 0)
			return;
		int ty = (y + step + bounds.y + (step > 0 ? bounds.height : 0)) / Tile.TILEHEIGHT;
		int left = (x + bounds.x) / Tile.TILEWIDTH;
		int right = (x + bounds.x + bounds.width) / Tile.TILEWIDTH;
		if (!collisionWithTile(left, ty) && !collisionWithTile(right, ty)) {
			y += step;
		} else {
			lastWander = 0;
		}
	}
}
