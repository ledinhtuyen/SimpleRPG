package game.entity;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import game.core.Run;
import game.gfx.Assets;

/**
 * Hệ thống lên cấp kiểu Vampire Survivors: quái rơi ngọc kinh nghiệm, đủ kinh nghiệm thì lên cấp và chọn 1
 * trong 3 nâng cấp (vũ khí mới, tăng cấp vũ khí, hoặc chỉ số nội tại).
 */
public final class Upgrades {
	public enum Kind {
		WEAPON, PASSIVE, EXTRA
	}

	public static final class Upg {
		public final String key, name, icon;
		public final Kind kind;
		public final int max;
		public final String[] desc;

		Upg(String key, Kind kind, String name, String icon, int max, String... desc) {
			this.key = key;
			this.kind = kind;
			this.name = name;
			this.icon = icon;
			this.max = max;
			this.desc = desc;
		}
	}

	/** Chỉ số tổng hợp từ các nội tại. */
	public static final class Stats {
		public double dmg = 1, cd = 1, speed = 1, magnet = 80;
		public int maxHp = Run.MAX_HP, armor, regenEvery;
	}

	public static final Map<String, Upg> ALL = new LinkedHashMap<String, Upg>();
	public static final int MAX_WEAPONS = 4, MAX_PASSIVES = 4;

	private static void add(Upg u) {
		ALL.put(u.key, u);
	}

	static {
		add(new Upg("shuriken", Kind.WEAPON, "Phi Tiêu", "items/up/Shuriken.png", 5, "Ném phi tiêu theo hướng ngắm.",
				"+4 sát thương.", "+1 phi tiêu mỗi lần ném.", "Phi tiêu xuyên qua 1 quái.",
				"+1 phi tiêu, ném nhanh hơn, +4 sát thương."));
		add(new Upg("kunai", Kind.WEAPON, "Kunai Tự Dẫn", "items/up/Kunai.png", 5, "Tự phóng kunai vào quái gần nhất.",
				"Phóng nhanh hơn, +3 sát thương.", "+1 kunai mỗi lượt.", "+5 sát thương, phóng nhanh hơn.",
				"+1 kunai, phóng nhanh hơn nữa."));
		add(new Upg("orbit", Kind.WEAPON, "Hỏa Cầu Hộ Thể", "items/up/BookFire.png", 5, "Một quả cầu lửa xoay quanh người.",
				"+1 quả cầu lửa.", "+4 sát thương, vòng xoay rộng hơn.", "+1 quả cầu lửa.", "+1 quả cầu lửa, +4 sát thương."));
		add(new Upg("aura", Kind.WEAPON, "Hào Quang", "items/up/Sun.png", 5, "Vòng sáng liên tục đốt quái ở gần.",
				"Vòng rộng hơn, +1 sát thương.", "Vòng rộng hơn, +1 sát thương.", "Vòng rộng hơn, +1 sát thương.",
				"Vòng rất rộng, +2 sát thương."));
		add(new Upg("thunder", Kind.WEAPON, "Sấm Sét", "items/up/ScrollThunder.png", 5, "Sét đánh ngẫu nhiên vào quái quanh bạn.",
				"+6 sát thương, đánh nhanh hơn.", "+1 tia sét mỗi lượt.", "+6 sát thương, đánh nhanh hơn.",
				"+1 tia sét, +8 sát thương."));
		add(new Upg("might", Kind.PASSIVE, "Sức Mạnh", "items/up/Meat.png", 5, "+10% sát thương của mọi vũ khí."));
		add(new Upg("speed", Kind.PASSIVE, "Giày Gió", "items/up/BootsWinged.png", 5, "+8% tốc độ chạy."));
		add(new Upg("heart", Kind.PASSIVE, "Tim Bền", "items/up/Heart.png", 5, "+20 máu tối đa (hồi luôn 20 máu)."));
		add(new Upg("armor", Kind.PASSIVE, "Giáp Ninja", "items/up/ArmorNinja.png", 5, "Giảm 1 sát thương mỗi đòn nhận vào."));
		add(new Upg("tome", Kind.PASSIVE, "Đồng Hồ Cát", "items/up/Hourglass.png", 5, "Giảm 8% thời gian hồi của vũ khí."));
		add(new Upg("magnet", Kind.PASSIVE, "Bùa Hút", "items/up/PendantBlue.png", 5, "+35% tầm hút ngọc và vật phẩm."));
		add(new Upg("regen", Kind.PASSIVE, "Hồi Phục", "items/up/Medipack.png", 5, "Tự hồi máu dần theo thời gian."));
		// khi mọi thứ đã tối đa
		add(new Upg("gold", Kind.EXTRA, "Túi Vàng", "items/up/MoneyBag.png", 99, "+100 điểm và +10 vàng."));
		add(new Upg("food", Kind.EXTRA, "Cơm Nắm", "items/Onigiri.png", 99, "Hồi 50 máu."));
	}

	private Upgrades() {
	}

	public static int lv(Run run, String k) {
		Integer v = run.build.get(k);
		return v == null ? 0 : v;
	}

	public static Stats stats(Run run) {
		Stats s = new Stats();
		s.dmg = 1 + 0.1 * lv(run, "might");
		s.cd = 1 - 0.08 * lv(run, "tome");
		s.speed = 1 + 0.08 * lv(run, "speed");
		s.maxHp = Run.MAX_HP + 20 * lv(run, "heart");
		s.armor = lv(run, "armor");
		s.magnet = 80 * (1 + 0.35 * lv(run, "magnet"));
		int r = lv(run, "regen");
		s.regenEvery = r > 0 ? Math.max(40, 240 - 40 * r) : 0;
		return s;
	}

	/** Kinh nghiệm cần để lên từ level lên level+1. */
	public static int xpNeed(int level) {
		return 4 + level * 3;
	}

	public static int count(Run run, Kind kind) {
		int n = 0;
		for (String k : run.build.keySet())
			if (ALL.get(k).kind == kind)
				n++;
		return n;
	}

	public static List<String> choices(Run run, Random rnd) {
		int w = count(run, Kind.WEAPON), p = count(run, Kind.PASSIVE);
		List<String> pool = new ArrayList<String>();
		for (Upg u : ALL.values()) {
			int l = lv(run, u.key);
			if (u.kind == Kind.EXTRA || l >= u.max)
				continue;
			if (l == 0 && (u.kind == Kind.WEAPON ? w >= MAX_WEAPONS : p >= MAX_PASSIVES))
				continue;
			pool.add(u.key);
		}
		Collections.shuffle(pool, rnd);
		List<String> out = new ArrayList<String>(pool.subList(0, Math.min(3, pool.size())));
		if (out.isEmpty()) {
			out.add("gold");
			out.add("food");
		}
		return out;
	}

	public static void apply(Run run, Player player, String k, World w) {
		if (k.equals("gold")) {
			run.score += 100;
			run.coins += 10;
			return;
		}
		if (k.equals("food")) {
			player.heal(w, 50);
			return;
		}
		run.build.put(k, lv(run, k) + 1);
		if (k.equals("heart")) {
			player.maxHp = stats(run).maxHp;
			player.hp = Math.min(player.maxHp, player.hp + 20);
		}
	}

	/** Dòng mô tả cho lần nâng cấp kế tiếp của k. */
	public static String nextDesc(Run run, String k) {
		Upg u = ALL.get(k);
		int l = lv(run, k);
		return u.kind == Kind.WEAPON ? u.desc[Math.min(l, u.desc.length - 1)] : u.desc[0];
	}

	private static final Map<String, BufferedImage> icons = new HashMap<String, BufferedImage>();

	/** Ảnh biểu tượng phóng nguyên lần sao cho cạnh lớn nhất ~ size px. */
	public static BufferedImage icon(String k, int size) {
		String path = ALL.get(k).icon, key = path + size;
		BufferedImage im = icons.get(key);
		if (im == null) {
			BufferedImage src = Assets.img(path);
			im = Assets.scale(src, Math.max(1, size / Math.max(src.getWidth(), src.getHeight())));
			icons.put(key, im);
		}
		return im;
	}
}
