package game.entity;

import java.awt.Color;
import java.util.ArrayList;
import game.audio.Audio;

/** Năng lượng đi theo ván, hiệu ứng đang thi triển chỉ tồn tại trong ải. */
public final class Jutsu {
	public static final int FULL = 1200;
	public static final String[] NAMES = {"Vạn Mộc", "Thủy Ngục", "Ảnh Phân Thân", "Hỏa Long", "Bão Kiếm"};
	public static final String[] HELP = {"Trói địch và hồi 12% máu", "Đóng băng địch trong 3 giây",
			"Ba phân thân liên kích", "Quét lửa về phía địch gần nhất", "Hút và chém địch quanh mình"};
	private int ticks;
	private boolean shadow;

	public void stop() {
		ticks = 0;
	}

	public boolean cloning() {
		return shadow && ticks > 0;
	}
	private double ax, ay;

	public double angle(int i) {
		return ticks * 0.045 + i * Math.PI * 2 / 3;
	}

	public void update(World w, boolean pressed) {
		Player p = w.player;
		if (p.dead) return;
		int skin = w.run.skin;
		Mob target = null;
		double near = Double.MAX_VALUE;
		for (Mob m : w.mobs) {
			double d = Math.hypot(m.x - p.x, m.y - p.y);
			if (m.targetable() && d < near) {
				target = m;
				near = d;
			}
		}
		if (target == null) {
			ticks = 0;
			return;
		}
		if (w.run.energy < FULL) w.run.energy += w.run.cores.contains("focus") && w.run.energy % 3 == 0 ? 2 : 1;
		if (pressed && w.run.energy == FULL) {
			if (near > (skin == 3 ? 600 : skin == 2 ? 420 : 280)) {
				w.text(p.x, p.y - 44, "Ngoài tầm", Color.WHITE);
				return;
			}
			w.run.energy = 0;
			shadow = skin == 2;
			ticks = skin == 2 ? 180 : skin == 4 ? 90 : 1;
			ax = (target.x - p.x) / Math.max(1, near);
			ay = (target.y - p.y) / Math.max(1, near);
			if (near < 1) ax = 1;
			w.text(p.x, p.y - 44, NAMES[skin], new Color(0x61ffdc));
			Audio.play("magic");
			w.vfx("ring", p.x, p.y, 3, 0.8f);
			if (skin == 0) p.heal(w, (int) Math.round(p.maxHp * 0.12));
			if (skin == 3)
				for (int i = 1; i <= 8; i++)
					w.vfx("fireball_hit", p.x + ax * i * 75, p.y + ay * i * 75, 2, 0.85f);
		}
		if (ticks == 0) return;
		int power = 1 + w.run.stage;
		if (skin == 2) {
			if (ticks % 15 == 0 && near <= 420) {
				double a = angle((ticks / 15) % 3);
				double x = p.x + Math.cos(a) * 64, y = p.y + Math.sin(a) * 64;
				w.vfx("thrust", x, y, Math.hypot(target.x - x, target.y - y) / 60, 0.85f, Math.atan2(target.y - y, target.x - x));
				target.damage(w, 8 + power, 0, 0, false);
			}
		} else {
			// Quái chết có thể sinh thêm quái.
			for (Mob m : new ArrayList<Mob>(w.mobs)) {
				if (!m.targetable()) continue;
				double dx = m.x - p.x, dy = m.y - p.y, d = Math.hypot(dx, dy);
				if (skin == 3) {
					double along = dx * ax + dy * ay;
					if (along >= -32 && along <= 600 && Math.abs(dx * ay - dy * ax) <= 90)
						m.damage(w, 72 + 10 * power, ax, ay, false);
				} else if (d <= 280 && skin == 4) {
					if (!m.isBoss() && d > 78) m.moveBy(w, -dx * 4 / d, -dy * 4 / d);
					if (ticks % 15 == 0) m.damage(w, 9 + power, 0, 0, false);
				} else if (d <= 280) {
					if (!m.isBoss()) {
						if (skin == 0) m.root = 150;
						else m.freeze = 180;
					}
					w.vfx(skin == 0 ? "sanctuary" : "ice_hit", m.x, m.y, 1, 0.8f);
					m.damage(w, (skin == 0 ? 16 : 32) + 4 * power, 0, 0, false);
				}
			}
			if (skin == 4 && ticks % 15 == 0) w.vfx("spin_slash", p.x, p.y, 5, 0.7f);
		}
		ticks--;
	}
}
