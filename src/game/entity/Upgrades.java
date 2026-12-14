package game.entity;

import java.awt.Color;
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
 * Chọn một vũ khí chính, sau đó nhận đúng một vũ khí phụ và nâng chỉ số.
 * KỸ NĂNG; tới các cấp CORE_LEVELS được chọn LÕI (3 lõi, phẩm cấp Bạc / Vàng / Kim cương).
 */
public final class Upgrades {
	public enum Kind {
		WEAPON, EFFECT, PASSIVE, EXTRA, EVO
	}

	public static final class Upg {
		public final String key, name, icon;
		public final Kind kind;
		public final int max;
		public final String[] desc;
		public String blurb = "";
		public boolean aim;
		/** 0: giữ nguyên màu biểu tượng; 1 xanh; 2 đỏ; 3 lục. */
		public int tint;

		Upg(String key, Kind kind, String name, String icon, int max, String... desc) {
			this.key = key;
			this.kind = kind;
			this.name = name;
			this.icon = icon;
			this.max = max;
			this.desc = desc;
		}

		Upg blurb(String b) {
			blurb = b;
			return this;
		}

		Upg tint(int t) {
			tint = t;
			return this;
		}
	}

	/** Chỉ số tổng hợp từ nội tại + lõi. */
	public static final class Stats {
		public int rage, burst, volt, guard;
		public double dmg = 1, cd = 1, speed = 1, magnet = 80, area = 1, crit = 0, xp = 1, vamp = 0, revive = 0, dashCd = 1;
		public int maxHp = Run.MAX_HP, armor, regenEvery, thorns;
	}

	public static final Map<String, Upg> ALL = new LinkedHashMap<String, Upg>();
	public static final class Profile {
		public final int hp, speed, crit, haste, area;

		Profile(int hp, int speed, int crit, int haste, int area) {
			this.hp = hp;
			this.speed = speed;
			this.crit = crit;
			this.haste = haste;
			this.area = area;
		}

		public String summary() {
			String text = hp + " máu";
			if (speed != 0) text += " · " + (speed > 0 ? "+" : "") + speed + "% tốc chạy";
			if (crit > 0) text += " · +" + crit + "% chí mạng";
			if (haste > 0) text += " · -" + haste + "% hồi chiêu";
			if (area > 0) text += " · +" + area + "% tầm đánh";
			return text;
		}
	}

	public static final Map<String, Profile> STARTERS = new LinkedHashMap<String, Profile>();
	static {
		STARTERS.put("shuriken", new Profile(120, 6, 0, 0, 0));
		STARTERS.put("bow", new Profile(110, 0, 10, 0, 0));
		STARTERS.put("fan", new Profile(118, 0, 0, 0, 10));
		STARTERS.put("blade", new Profile(145, -4, 0, 0, 0));
		STARTERS.put("sword", new Profile(132, 4, 0, 0, 0));
		STARTERS.put("kunai", new Profile(115, 0, 0, 7, 0));
	}

	/** Vũ khí phụ: chỉ 1, chọn một lần ở cấp 3. */
	public static final int MAX_EFFECTS = 1, EFFECT_MAX = 2; // vũ khí phụ tối đa cấp 2 (chọn + 1 lần nâng)
	public static final String[] WEAPONS = { "shuriken", "kunai", "orbit", "aura", "thunder", "boomerang", "bomb", "slash", "blade", "sword", "fan", "bow" };
	public static final int MAX_PASSIVES = 5;

	private static void add(Upg u) {
		ALL.put(u.key, u);
	}

	static {
		Upg s = new Upg("shuriken", Kind.WEAPON, "Phi Tiêu", "items/up/Shuriken.png", 5, "Ném phi tiêu theo hướng ngắm.",
				"+1 sát thương, ném nhanh hơn.", "+1 sát thương, ném nhanh hơn.", "Phi tiêu xuyên qua 1 quái.",
				"+1 phi tiêu mỗi lần ném.").blurb("Tự ngắm bằng chuột / chạm. Bắn nhanh, ổn định.");
		s.aim = true;
		add(s);
		add(new Upg("kunai", Kind.WEAPON, "Kunai Tự Dẫn", "items/up/Kunai.png", 5, "Kunai bám theo mục tiêu di chuyển.",
				"Phóng nhanh hơn, +1 sát thương.", "2 kunai, sát thương mỗi chiếc giảm.", "+2 sát thương, phóng nhanh hơn.",
				"3 kunai, sát thương mỗi chiếc giảm.").blurb("Tự phóng vào quái gần nhất. Không cần ngắm."));
		add(new Upg("orbit", Kind.EFFECT, "Hỏa Cầu Hộ Thể", "items/up/BookFire.png", EFFECT_MAX, "Một quả cầu lửa xoay quanh người.",
				"+1 quả cầu lửa.")
						.blurb("Cầu lửa xoay quanh người, chặn quái áp sát."));
		add(new Upg("aura", Kind.EFFECT, "Hào Quang", "items/up/Sun.png", EFFECT_MAX, "Vòng sáng liên tục đốt quái ở gần.",
				"Vòng rộng hơn, +1 sát thương.").blurb("Vòng sáng đốt mọi quái đứng gần bạn."));
		add(new Upg("thunder", Kind.EFFECT, "Sấm Sét", "items/up/ScrollThunder.png", EFFECT_MAX, "Sét đánh quái trong vòng quanh bạn.",
				"+2 sát thương, tầm rộng hơn.").blurb("Sét chỉ đánh quái trong một vòng quanh bạn."));
		add(new Upg("boomerang", Kind.EFFECT, "Phi Đao Quay Lại", "items/up/Kunai.png", EFFECT_MAX,
				"Ném phi đao ra rồi quay về, chém quái trên đường.", "+2 sát thương, bay xa hơn.").blurb("Phi đao bay ra rồi quay về, chém cả hai chiều.")
						.tint(1));
		add(new Upg("bomb", Kind.EFFECT, "Mìn Nổ", "items/up/BookFire.png", EFFECT_MAX, "Thả mìn gần quái, nổ sau ít giây.",
				"+4 sát thương, nổ rộng hơn.")
						.blurb("Thả mìn gần quái, vài giây sau nổ lan rộng.").tint(2));
		add(new Upg("slash", Kind.EFFECT, "Kiếm Khí", "items/up/Sword.png", EFFECT_MAX, "Chém hình quạt vào quái gần nhất.",
				"+2 sát thương, chém xa hơn.").blurb("Chém một nhát rộng về phía quái gần nhất.").tint(3));
		add(new Upg("blade", Kind.WEAPON, "Đao", "items/up/BladeIcon.png", 5, "Chém mạnh quanh người.",
				"Tăng sát thương và tầm đánh.",
				"Tăng tầm và giảm hồi chiêu.",
				"Tăng sát thương, đánh nhanh hơn.",
				"Tăng sức mạnh và tầm đánh."));
		add(new Upg("sword", Kind.WEAPON, "Kiếm", "items/up/SwordIcon.png", 5, "Đâm xuyên một hàng địch.",
				"Tăng sát thương và tầm đánh.",
				"Tăng tầm và giảm hồi chiêu.",
				"Tăng sát thương, đánh nhanh hơn.",
				"Tăng sức mạnh và tầm đánh."));
		add(new Upg("fan", Kind.WEAPON, "Quạt", "items/up/FanIcon.png", 5, "Luồng gió giữa gây gấp đôi sát thương.",
				"Tăng sát thương và tầm đánh.",
				"Tăng từ 3 lên 5 luồng gió.",
				"Tăng sát thương, đánh nhanh hơn.",
				"Tăng sức mạnh và tầm đánh."));
		add(new Upg("bow", Kind.WEAPON, "Cung", "items/up/BowIcon.png", 5, "Bắn tên xuyên hàng địch.",
				"Tăng sát thương và tầm đánh.",
				"Tên xuyên thêm 1 mục tiêu.",
				"Tăng sát thương, đánh nhanh hơn.",
				"Tăng sức mạnh và tầm đánh."));
		add(new Upg("might", Kind.PASSIVE, "Sức Mạnh", "items/up/Meat.png", 5, "+6% sát thương."));
		add(new Upg("speed", Kind.PASSIVE, "Giày Gió", "items/up/BootsWinged.png", 5, "+5% tốc độ chạy."));
		add(new Upg("heart", Kind.PASSIVE, "Tim Bền", "items/up/Heart.png", 5, "+12 máu tối đa (hồi luôn 12 máu)."));
		add(new Upg("armor", Kind.PASSIVE, "Giáp Ninja", "items/up/ArmorNinja.png", 3, "Giảm 1 sát thương mỗi đòn nhận vào."));
		add(new Upg("tome", Kind.PASSIVE, "Đồng Hồ Cát", "items/up/Hourglass.png", 5, "Giảm 5% thời gian hồi của vũ khí."));
		add(new Upg("magnet", Kind.PASSIVE, "Bùa Hút", "items/up/PendantBlue.png", 5, "+25% tầm hút ngọc và vật phẩm."));
		add(new Upg("regen", Kind.PASSIVE, "Hồi Phục", "items/up/Medipack.png", 5, "Tự hồi máu dần theo thời gian."));
		add(new Upg("area", Kind.PASSIVE, "Phạm Vi", "items/up/PendantBlue.png", 5, "+8% tầm / vùng đánh của vũ khí.").tint(1));
		add(new Upg("crit", Kind.PASSIVE, "Bạo Kích", "items/up/Kunai.png", 5, "+5% tỉ lệ chí mạng (sát thương x1,8).").tint(2));
		add(new Upg("agility", Kind.PASSIVE, "Linh Hoạt", "items/up/BootsWinged.png", 3, "-6% thời gian hồi lướt.").tint(1));
		add(new Upg("drain", Kind.PASSIVE, "Hấp Thu", "items/LifePot.png", 3, "+5% cơ hội hồi 2 máu khi hạ địch."));
		add(new Upg("growth", Kind.PASSIVE, "Học Hỏi", "items/up/MoneyBag.png", 5, "+8% kinh nghiệm nhận được."));
		// khi mọi thứ đã tối đa
		add(new Upg("gold", Kind.EXTRA, "Túi Vàng", "items/up/MoneyBag.png", 99, "+100 điểm và +10 vàng."));
		add(new Upg("food", Kind.EXTRA, "Cơm Nắm", "items/Onigiri.png", 99, "Hồi 50 máu."));
	}

	/** Cấp "tiến hoá" của vũ khí (cấp thường là 1..5). */
	public static final int EVO_LEVEL = 6;

	/** Chỉ số từng cấp của vũ khí: [1..5] cấp thường, [6] dạng tiến hoá. */
	private static final Map<String, Map<String, int[]>> WSTAT = new HashMap<String, Map<String, int[]>>();
	/** Các cột hiển thị: {khoá, nhãn, kiểu}. Kiểu: d = sát thương (nhân Sức Mạnh), s = giây (nhân hồi chiêu), n = số. */
	public static final Map<String, String[][]> WCOLS = new HashMap<String, String[][]>();

	private static void stat(String w, String name, int... v) {
		Map<String, int[]> m = WSTAT.get(w);
		if (m == null)
			WSTAT.put(w, m = new HashMap<String, int[]>());
		m.put(name, v);
	}

	/** Tra chỉ số của vũ khí w ở cấp l (tự giới hạn trong 0..EVO_LEVEL). */
	public static int ws(String w, String name, int l) {
		return WSTAT.get(w).get(name)[Math.max(0, Math.min(EVO_LEVEL, l))];
	}

	public static final class Evo {
		public final String passive, name, desc;

		Evo(String passive, String name, String desc) {
			this.passive = passive;
			this.name = name;
			this.desc = desc;
		}
	}

	/** Tiến hoá: vũ khí đạt cấp tối đa + có nội tại ghép (cấp bất kỳ) -> thẻ TIẾN HOÁ khi lên cấp. */
	public static final Map<String, Evo> EVOS = new LinkedHashMap<String, Evo>();

	private static String[] col(String k, String label, String type) {
		return new String[] { k, label, type };
	}

	static {
		stat("shuriken", "dmg", 0, 9, 10, 11, 12, 12, 14);
		stat("shuriken", "cnt", 0, 1, 1, 1, 1, 2, 3);
		stat("shuriken", "pierce", 0, 0, 0, 0, 1, 1, 2);
		stat("shuriken", "cd", 0, 21, 20, 19, 18, 18, 16);
		stat("kunai", "dmg", 0, 21, 22, 16, 18, 15, 15);
		stat("kunai", "cnt", 0, 1, 1, 2, 2, 3, 4);
		stat("kunai", "cd", 0, 48, 44, 42, 40, 39, 35);
		stat("orbit", "dmg", 0, 8, 8, 9, 9, 10, 9);
		stat("orbit", "cnt", 0, 1, 2, 2, 3, 3, 3);
		stat("orbit", "r", 0, 58, 58, 64, 64, 70, 68);
		stat("aura", "dmg", 0, 4, 5, 5, 6, 7, 6);
		stat("aura", "r", 0, 48, 54, 60, 66, 74, 66);
		stat("aura", "cd", 0, 36, 34, 32, 30, 28, 31);
		stat("thunder", "dmg", 0, 14, 16, 16, 19, 20, 16);
		stat("thunder", "cnt", 0, 1, 1, 2, 2, 3, 2);
		stat("thunder", "cd", 0, 82, 76, 72, 68, 64, 72);
		stat("thunder", "rng", 0, 140, 155, 165, 175, 190, 175);
		stat("boomerang", "dmg", 0, 6, 8, 8, 10, 10, 8);
		stat("boomerang", "cnt", 0, 1, 1, 2, 2, 3, 2);
		stat("boomerang", "cd", 0, 74, 70, 68, 64, 62, 68);
		stat("boomerang", "rng", 0, 190, 210, 215, 225, 250, 225);
		stat("bomb", "dmg", 0, 14, 18, 18, 22, 22, 18);
		stat("bomb", "cnt", 0, 1, 1, 2, 2, 3, 2);
		stat("bomb", "cd", 0, 96, 90, 88, 84, 80, 88);
		stat("bomb", "r", 0, 56, 62, 62, 68, 76, 68);
		stat("slash", "dmg", 0, 10, 12, 12, 14, 16, 12);
		stat("slash", "cnt", 0, 1, 1, 2, 2, 3, 2);
		stat("slash", "cd", 0, 54, 50, 46, 42, 38, 46);
		stat("slash", "r", 0, 110, 120, 120, 128, 140, 128);
		stat("blade", "dmg", 0, 26, 30, 34, 39, 45, 56);
		stat("blade", "rng", 0, 125, 135, 145, 155, 168, 200);
		stat("blade", "cd", 0, 84, 78, 72, 66, 60, 50);
		stat("sword", "dmg", 0, 16, 17, 19, 22, 25, 29);
		stat("sword", "rng", 0, 160, 180, 200, 220, 240, 290);
		stat("sword", "cd", 0, 47, 44, 41, 38, 35, 28);
		stat("fan", "dmg", 0, 10, 13, 14, 16, 17, 21);
		stat("fan", "rng", 0, 310, 335, 365, 400, 430, 495);
		stat("fan", "cd", 0, 68, 64, 61, 57, 54, 46);
		stat("fan", "cnt", 0, 3, 3, 5, 5, 5, 7);
		stat("bow", "dmg", 0, 23, 26, 29, 32, 36, 43);
		stat("bow", "rng", 0, 420, 450, 480, 510, 540, 600);
		stat("bow", "cd", 0, 62, 58, 54, 50, 46, 40);
		stat("bow", "pierce", 0, 1, 1, 2, 2, 3, 5);
		WCOLS.put("shuriken", new String[][] { col("dmg", "Sát thương", "d"), col("cnt", "Số tiêu", "n"),
				col("pierce", "Xuyên quái", "n"), col("cd", "Hồi", "s") });
		WCOLS.put("kunai", new String[][] { col("dmg", "Sát thương", "d"), col("cnt", "Số kunai", "n"), col("cd", "Hồi", "s") });
		WCOLS.put("orbit", new String[][] { col("dmg", "Sát thương", "d"), col("cnt", "Số cầu", "n"), col("r", "Bán kính", "n") });
		WCOLS.put("aura", new String[][] { col("dmg", "Sát thương", "d"), col("r", "Bán kính", "n"), col("cd", "Nhịp đốt", "s") });
		WCOLS.put("thunder", new String[][] { col("dmg", "Sát thương", "d"), col("cnt", "Số tia sét", "n"), col("rng", "Tầm đánh", "n"),
				col("cd", "Hồi", "s") });
		WCOLS.put("boomerang", new String[][] { col("dmg", "Sát thương", "d"), col("cnt", "Số phi đao", "n"), col("rng", "Tầm bay", "n"),
				col("cd", "Hồi", "s") });
		WCOLS.put("bomb", new String[][] { col("dmg", "Sát thương", "d"), col("cnt", "Số mìn", "n"), col("r", "Bán kính nổ", "n"),
				col("cd", "Hồi", "s") });
		WCOLS.put("slash", new String[][] { col("dmg", "Sát thương", "d"), col("cnt", "Số nhát", "n"), col("r", "Tầm chém", "n"),
				col("cd", "Hồi", "s") });
		WCOLS.put("blade", new String[][] { col("dmg", "Sát thương", "d"), col("rng", "Tầm đánh", "n"), col("cd", "Hồi", "s") });
		WCOLS.put("sword", new String[][] { col("dmg", "Sát thương", "d"), col("rng", "Tầm đánh", "n"), col("cd", "Hồi", "s") });
		WCOLS.put("fan", new String[][] { col("dmg", "Sát thương", "d"), col("rng", "Tầm đánh", "n"), col("cd", "Hồi", "s"), col("cnt", "Số luồng", "n") });
		WCOLS.put("bow", new String[][] { col("dmg", "Sát thương", "d"), col("rng", "Tầm đánh", "n"), col("cd", "Hồi", "s"), col("pierce", "Xuyên", "n") });
		EVOS.put("blade", new Evo("armor", "Huyết Đao", "Vòng chém rộng và mạnh."));
		EVOS.put("sword", new Evo("crit", "Kiếm Vô Ảnh", "Đâm xa và nhanh hơn."));
		EVOS.put("fan", new Evo("growth", "Thiên Phong", "Bảy luồng gió xuyên địch."));
		EVOS.put("bow", new Evo("speed", "Xuyên Vân", "Tên xuyên thêm nhiều mục tiêu."));
		EVOS.put("shuriken", new Evo("might", "Bão Phi Tiêu", "Tung 3 phi tiêu xuyên 2 quái, ném cực nhanh."));
		EVOS.put("kunai", new Evo("tome", "Kunai Vô Ảnh", "4 kunai, mỗi chiếc nảy sang 1 địch gần."));
		EVOS.put("orbit", new Evo("armor", "Hỏa Long Hộ Giáp", "3 cầu lửa xoay trên vòng rộng hơn."));
		EVOS.put("aura", new Evo("heart", "Thái Dương", "Hồi 1 máu mỗi nhịp trúng quái."));
		EVOS.put("thunder", new Evo("speed", "Thiên Lôi", "2 tia sét mỗi lượt, tăng tầm đánh."));
		EVOS.put("boomerang", new Evo("magnet", "Bão Phi Đao", "2 phi đao bay xa hơn."));
		EVOS.put("bomb", new Evo("regen", "Địa Lôi Liên Hoàn", "Thả 2 mìn với vùng nổ lớn hơn."));
		EVOS.put("slash", new Evo("area", "Nguyệt Trảm", "Hai nhát chém với tầm rộng hơn."));
		for (Map.Entry<String, Evo> e : EVOS.entrySet()) {
			Upg b = ALL.get(e.getKey());
			add(new Upg("evo_" + e.getKey(), Kind.EVO, e.getValue().name, b.icon, 1, e.getValue().desc).tint(b.tint));
		}
	}

	// ---------- LÕI (chọn 4 lần: tới các cấp CORE_LEVELS) ----------
	public static final int[] CORE_LEVELS = { 4, 9, 15, 22 };
	public static final String[] TIER_NAME = { "BẠC", "VÀNG", "KIM CƯƠNG" };
	public static final Color[] TIER_MAIN = { new Color(0xcd, 0xd5, 0xe3), new Color(0xff, 0xd2, 0x4a), new Color(0x7d, 0xf3, 0xff) };
	public static final Color[] TIER_DARK = { new Color(0x59, 0x62, 0x7a), new Color(0x8a, 0x5a, 0x00), new Color(0x2a, 0x5b, 0xd7) };
	/** Xác suất [Bạc, Vàng, Kim cương] theo lần chọn lõi thứ n: càng về sau càng dễ ra phẩm cấp cao. */
	private static final double[][] CORE_ODDS = { { 0.62, 0.33, 0.05 }, { 0.42, 0.45, 0.13 }, { 0.25, 0.5, 0.25 }, { 0.15, 0.45, 0.4 } };

	public static final class Core {
		public final String key, name, icon, fmt;
		public final double[] v;

		Core(String key, String name, String icon, double[] v, String fmt) {
			this.key = key;
			this.name = name;
			this.icon = icon;
			this.v = v;
			this.fmt = fmt;
		}

		/** Mô tả hiệu ứng với giá trị x. */
		public String desc(String x) {
			return fmt.replace("{v}", x);
		}

		public String val(int tier) {
			return v[tier] == Math.floor(v[tier]) ? String.valueOf((int) v[tier]) : String.valueOf(v[tier]).replace('.', ',');
		}
	}

	public static final Map<String, Core> CORES = new LinkedHashMap<String, Core>();

	private static void core(String k, String name, String icon, String fmt, double... v) {
		CORES.put(k, new Core(k, name, icon, v, fmt));
	}

	static {
		core("hp", "Thân Thép", "items/up/Heart.png", "+{v} máu tối đa.", 20, 32, 48);
		core("atk", "Lưỡi Sắc", "items/up/Meat.png", "+{v}% sát thương của vũ khí.", 8, 14, 22);
		core("rage", "Cuồng Chiến", "items/up/BladeIcon.png", "Máu càng thấp, tốc đánh càng tăng (tối đa {v}%).", 20, 35, 50);
		core("time", "Dòng Thời Gian", "items/up/Hourglass.png", "Vũ khí hồi chiêu nhanh hơn {v}%.", 7, 12, 18);
		core("armor", "Da Đá", "items/up/ArmorNinja.png", "Giảm {v} sát thương mỗi đòn nhận vào.", 1, 2, 3);
		core("crit", "Mắt Sát Thủ", "items/up/Kunai.png", "+{v}% chí mạng (sát thương x1,8).", 10, 17.5, 27.5);
		core("vamp", "Khát Máu", "items/LifePot.png", "Hạ gục quái có {v}% hồi 2 máu.", 15, 25, 40);
		core("revive", "Thiên Thần Hộ Mệnh", "items/Heart.png", "Hồi sinh 1 lần khi chết, với {v}% máu.", 18, 28, 42);
		core("burst", "Bùng Nổ", "items/GemRed.png", "Hạ quái có {v}% nổ, gây 20 sát thương trong 90 px.", 15, 25, 40);
		core("thorns", "Gai Phản Đòn", "items/up/BookFire.png", "Khi bị đánh, gây {v} sát thương lên quái quanh bạn.", 12, 22, 36);
		core("volt", "Lướt Sét", "items/up/ScrollThunder.png", "Lướt gây {v} sát thương mỗi mục tiêu một lần.", 15, 25, 40);
		core("reach", "Tầm Xa", "items/up/Sun.png", "+{v}% tầm / vùng đánh của vũ khí.", 8, 13, 20);
		core("guard", "Bất Khuất", "items/up/PendantBlue.png", "Dưới 35% máu nhận {v} khiên trong 5 giây, hồi 30 giây.", 20, 35, 50);
	}

	/** Giá trị ngắn của nội tại theo cấp l (dùng cho thẻ và sổ tay). */
	public static String pfmt(String k, int l) {
		switch (k) {
		case "might":
			return "+" + 6 * l + "% sát thương";
		case "speed":
			return "+" + 5 * l + "% tốc độ chạy";
		case "heart":
			return "+" + 12 * l + " máu tối đa";
		case "armor":
			return "-" + l + " sát thương nhận";
		case "tome":
			return "-" + 5 * l + "% hồi chiêu";
		case "magnet":
			return "+" + 25 * l + "% tầm hút";
		case "area":
			return "+" + 8 * l + "% tầm đánh";
		case "crit":
			return "+" + 5 * l + "% chí mạng";
		case "agility":
			return "-" + 6 * l + "% hồi lướt";
		case "drain":
			return "+" + 5 * l + "% hút máu";
		case "growth":
			return "+" + 8 * l + "% kinh nghiệm";
		default:
			return "1 máu / " + String.format("%.1f", Math.max(110, 360 - 50 * l) / 60.0).replace('.', ',') + " giây";
		}
	}

	/** Giá trị một ô trong bảng chỉ số của vũ khí k ở cấp l. */
	public static String cell(String k, String[] col, int l, Stats st) {
		int v = ws(k, col[0], l);
		if (col[2].equals("d"))
			return String.valueOf((int) Math.round(v * st.dmg));
		if (col[2].equals("s"))
			return String.format("%.2f", v * st.cd / 60.0).replace('.', ',') + "s";
		return String.valueOf(v);
	}

	public static String lvText(int l) {
		return l >= EVO_LEVEL ? "★" : String.valueOf(l);
	}

	/** Các dòng chỉ số "hiện tại → sau nâng" cho thẻ lên cấp. */
	public static List<String> statLines(Run run, String k) {
		Upg u = ALL.get(k);
		int l = lv(run, k);
		Stats st = stats(run);
		List<String> out = new ArrayList<String>();
		if (u.kind == Kind.WEAPON || u.kind == Kind.EFFECT) {
			for (String[] c : WCOLS.get(k)) {
				String b = cell(k, c, l + 1, st);
				if (l == 0)
					out.add(c[1] + ": " + b);
				else {
					String a = cell(k, c, l, st);
					out.add(c[1] + ": " + (a.equals(b) ? b : a + " → " + b));
				}
			}
		} else if (u.kind == Kind.PASSIVE) {
			out.add(l > 0 ? pfmt(k, l) + " → " + pfmt(k, l + 1) : pfmt(k, 1));
			if (l == 0) {
				if ((k.equals("might") && lv(run, "crit") > 0) || (k.equals("crit") && lv(run, "might") > 0))
					out.add("Cộng hưởng: +5% chí mạng");
				if ((k.equals("heart") && lv(run, "armor") > 0) || (k.equals("armor") && lv(run, "heart") > 0))
					out.add("Cộng hưởng: +1 giáp");
				if ((k.equals("speed") && lv(run, "agility") > 0) || (k.equals("agility") && lv(run, "speed") > 0))
					out.add("Cộng hưởng: −10% hồi lướt");
			}
		} else if (u.kind == Kind.EVO) {
			String base = k.substring(4);
			for (String[] c : WCOLS.get(base))
				out.add(c[1] + ": " + cell(base, c, ALL.get(base).max, st) + " → " + cell(base, c, EVO_LEVEL, st));
		}
		return out;
	}

	/** Gợi ý ghép tiến hoá hiển thị cuối thẻ. */
	public static String evoHint(Run run, String k) {
		Upg u = ALL.get(k);
		if ((u.kind == Kind.WEAPON || u.kind == Kind.EFFECT) && EVOS.containsKey(k))
			return "Cấp " + u.max + (lv(run, EVOS.get(k).passive) > 0 ? " + đã có " : " + cần ")
					+ ALL.get(EVOS.get(k).passive).name + " → " + EVOS.get(k).name;
		if (u.kind == Kind.PASSIVE)
			for (String w : WEAPONS)
				if (lv(run, w) > 0 && lv(run, w) < EVO_LEVEL && EVOS.get(w).passive.equals(k))
					return "Ghép " + ALL.get(w).name + " cấp " + ALL.get(w).max + " → " + EVOS.get(w).name;
		if (u.kind == Kind.EVO) {
			String b = k.substring(4);
			return "Cần: " + ALL.get(b).name + " cấp " + ALL.get(b).max + " + " + ALL.get(EVOS.get(b).passive).name;
		}
		return "";
	}

	private Upgrades() {
	}

	public static int lv(Run run, String k) {
		Integer v = run.build.get(k);
		return v == null ? 0 : v;
	}

	/** Giá trị số của lõi k (0 nếu chưa có). */
	public static double coreV(Run run, String k) {
		Integer t = run.cores.get(k);
		return t == null ? 0 : CORES.get(k).v[t];
	}

	public static Stats stats(Run run) {
		Stats s = new Stats();
		Profile profile = STARTERS.get(run.weapon);
		s.dmg = (run.skin == 3 ? 0.1 : 0) + 1 + 0.06 * lv(run, "might") + coreV(run, "atk") / 100;
		s.cd = Math.max(0.45, 1 - profile.haste / 100.0 - 0.05 * lv(run, "tome") - coreV(run, "time") / 100);
		s.speed = (run.skin == 4 ? 0.1 : 0) + 1 + profile.speed / 100.0 + 0.05 * lv(run, "speed");
		s.maxHp = profile.hp + 12 * lv(run, "heart") + (int) coreV(run, "hp");
		s.armor = lv(run, "armor") + (int) coreV(run, "armor");
		if (lv(run, "heart") > 0 && lv(run, "armor") > 0) s.armor += 1;
		s.magnet = 80 * (1 + 0.25 * lv(run, "magnet"));
		int r = lv(run, "regen");
		int rg = r > 0 ? Math.max(110, 360 - 50 * r) : 0;
		s.regenEvery = rg;
		s.rage = (int) coreV(run, "rage");
		s.burst = (int) coreV(run, "burst");
		s.volt = (int) coreV(run, "volt");
		s.guard = (int) coreV(run, "guard");
		s.area = 1 + profile.area / 100.0 + 0.08 * lv(run, "area") + coreV(run, "reach") / 100;
		s.crit = (run.skin == 2 ? 0.08 : 0) + profile.crit / 100.0 + 0.05 * lv(run, "crit") + coreV(run, "crit") / 100;
		if (lv(run, "might") > 0 && lv(run, "crit") > 0) s.crit += 0.05;
		s.xp = (run.skin == 0 ? 0.1 : 0) + 1 + 0.08 * lv(run, "growth");
		s.vamp = 0.05 * lv(run, "drain") + coreV(run, "vamp") / 100;
		s.revive = coreV(run, "revive") / 100;
		s.thorns = (int) coreV(run, "thorns");
		s.dashCd = (run.skin == 1 ? -0.15 : 0) + 1 - 0.06 * lv(run, "agility");
		if (lv(run, "speed") > 0 && lv(run, "agility") > 0) s.dashCd -= 0.10;
		return s;
	}

	/** Kinh nghiệm cần để lên từ level lên level+1. */
	public static int xpNeed(int level) {
		// từ cấp 10 trở đi tăng thêm 10% mỗi cấp để build không đầy quá sớm
		return (int) Math.round((4 + level * 3) * 1.25 * (1 + 0.1 * Math.max(0, level - 10)));
	}

	public static int count(Run run, Kind kind) {
		int n = 0;
		for (String k : run.build.keySet())
			if (ALL.get(k).kind == kind)
				n++;
		return n;
	}

	private static int tierAt(int n, double r) {
		double[] o = CORE_ODDS[Math.min(n, CORE_ODDS.length - 1)];
		return r < o[2] ? 2 : r < o[2] + o[1] ? 1 : 0;
	}

	public static final class CoreChoice {
		public final String key;
		public final int tier;

		CoreChoice(String key, int tier) {
			this.key = key;
			this.tier = tier;
		}
	}

	/** 3 lõi ngẫu nhiên (chưa có), kèm phẩm cấp. */
	public static List<CoreChoice> coreChoices(Run run, Random rnd) {
		List<String> pool = new ArrayList<String>();
		for (String k : CORES.keySet())
			if (!run.cores.containsKey(k))
				pool.add(k);
		boolean hasCooldown = false, hasRange = false;
		for (String weapon : WEAPONS) {
			if (lv(run, weapon) == 0)
				continue;
			Map<String, int[]> stats = WSTAT.get(weapon);
			hasCooldown |= stats.containsKey("cd");
			hasRange |= stats.containsKey("r") || stats.containsKey("rng");
		}
		if (!hasCooldown)
			pool.remove("time");
		if (!hasRange)
			pool.remove("reach");
		Collections.shuffle(pool, rnd);
		List<CoreChoice> out = new ArrayList<CoreChoice>();
		int tier = tierAt(run.corePicked, rnd.nextDouble());
		for (int i = 0; i < Math.min(3, pool.size()); i++)
			out.add(new CoreChoice(pool.get(i), tier));
		return out;
	}

	public static void applyCore(Run run, Player player, String k, int tier, World w) {
		run.cores.put(k, tier);
		run.corePicked++;
		if (k.equals("hp")) {
			player.maxHp = stats(run).maxHp;
			player.heal(w, (int) CORES.get("hp").v[tier], true);
		}
		w.text(player.x, player.y - 34, CORES.get(k).name + "!", TIER_MAIN[tier]);
		w.shake = 12;
	}

	public static boolean extraLevel(Run run) {
		int level = run.level - Math.max(1, run.pending) + 1;
		return level == 3 && count(run, Kind.EFFECT) < MAX_EFFECTS;
	}

	/** 3 thẻ kỹ năng: nâng cấp vũ khí đang dùng, nội tại, hoặc tiến hoá. */
	private static final String[][] SIDE_GROUPS = {
		{"orbit", "aura"}, {"thunder", "boomerang"}, {"bomb", "slash"}
	};

	public static String role(String k) {
		switch (k) {
		case "orbit": return "Hộ thân";
		case "aura": return "Hộ thân";
		case "thunder": return "Truy kích";
		case "boomerang": return "Truy kích";
		case "bomb": return "Dọn đàn";
		case "slash": return "Dọn đàn";
		case "blade": return "Cận chiến 360°";
		case "sword": return "Đâm xuyên";
		case "fan": return "Bắn tỏa";
		case "bow": return "Xuyên xa";
		case "shuriken": return "Ngắm tay";
		case "kunai": return "Tự tìm địch";
		default: return "";
		}
	}

	public static List<String> choices(Run run, Random rnd) {
		return choices(run, rnd, Collections.emptyList());
	}

	public static List<String> choices(Run run, Random rnd, List<String> previous) {
		List<String> weapons = new ArrayList<String>(), out = new ArrayList<String>();
		if (extraLevel(run)) {
			for (String[] pair : SIDE_GROUPS) {
				int i = rnd.nextInt(2);
				out.add(previous.contains(pair[i]) ? pair[1 - i] : pair[i]);
			}
			return out;
		}
		for (String k : run.build.keySet())
			if (EVOS.containsKey(k)) weapons.add(k);
		int pn = count(run, Kind.PASSIVE);
		// Hai vũ khí có thể dùng chung một nội tại.
		java.util.Set<String> missing = new java.util.LinkedHashSet<String>();
		for (String k : weapons) {
			String p = EVOS.get(k).passive;
			if (lv(run, p) == 0) missing.add(p);
		}
		boolean reserve = pn + missing.size() >= MAX_PASSIVES;
		List<String> pass = new ArrayList<String>(), upgrades = new ArrayList<String>();
		for (Upg u : ALL.values()) {
			int l = lv(run, u.key);
			if (u.kind == Kind.PASSIVE && l < u.max && (l > 0 || !reserve || missing.contains(u.key)))
				pass.add(u.key);
		}
		Collections.shuffle(pass, rnd);
		for (String k : weapons) {
			int l = lv(run, k);
			String p = EVOS.get(k).passive;
			int limit = ALL.get(k).max;
			if (l == limit && lv(run, p) > 0)
				out.add("evo_" + k);
			if (l < limit)
				upgrades.add(k);
			if (l == limit && missing.contains(p) && pass.remove(p))
				pass.add(0, p);
		}
		if (reserve) {
			out.addAll(missing);
			pass.removeAll(missing);
		}
		if (!previous.isEmpty()) {
			upgrades.addAll(pass);
			for (String k : upgrades)
				if (!previous.contains(k)) out.add(k);
			for (String k : upgrades)
				if (previous.contains(k)) out.add(k);
		} else {
			out.addAll(upgrades);
			out.addAll(pass);
		}
		if (out.size() > 3)
			out.subList(3, out.size()).clear();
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
		if (ALL.get(k).kind == Kind.EFFECT && lv(run, k) == 0 && count(run, Kind.EFFECT) >= MAX_EFFECTS)
			return;
		if (ALL.get(k).kind == Kind.EVO) {
			String base = k.substring(4);
			if (lv(run, base) != ALL.get(base).max || lv(run, EVOS.get(base).passive) == 0) return;
			run.build.put(base, EVO_LEVEL);
			game.core.Medals.earn(game.core.Medals.EVOLUTION);
			player.heal(w, 30, true);
			w.vfx("nova", player.x, player.y, 1.4, 0.85f);
			w.text(player.x, player.y - 34, "TIẾN HOÁ!", new Color(255, 140, 255));
			w.shake = 14;
			return;
		}
		if (lv(run, k) >= ALL.get(k).max) return;
		run.build.put(k, lv(run, k) + 1);
		if (k.equals("heart")) {
			player.maxHp = stats(run).maxHp;
			player.heal(w, 12, true);
		}
	}

	/** Dòng mô tả cho lần nâng cấp kế tiếp của k. */
	public static String nextDesc(Run run, String k) {
		Upg u = ALL.get(k);
		int l = lv(run, k);
		return u.kind == Kind.WEAPON || u.kind == Kind.EFFECT ? u.desc[Math.min(l, u.desc.length - 1)] : u.desc[0];
	}

	private static final Map<String, BufferedImage> icons = new HashMap<String, BufferedImage>();

	private static BufferedImage scaled(BufferedImage src, int size) {
		return Assets.scale(src, Math.max(1, size / Math.max(src.getWidth(), src.getHeight())));
	}

	/** Ảnh biểu tượng phóng nguyên lần sao cho cạnh lớn nhất ~ size px (có đổi màu để phân biệt biểu tượng dùng chung). */
	public static BufferedImage icon(String k, int size) {
		Upg u = ALL.get(k);
		String key = k + u.icon + size;
		BufferedImage im = icons.get(key);
		if (im == null) {
			BufferedImage src = Assets.img(u.icon);
			if (u.tint == 1)
				src = Assets.tint(src, 0.7f, 1.1f, 1.5f);
			else if (u.tint == 2)
				src = Assets.tint(src, 1.5f, 0.8f, 0.7f);
			else if (u.tint == 3)
				src = Assets.tint(src, 0.8f, 1.4f, 1.0f);
			im = scaled(src, size);
			icons.put(key, im);
		}
		return im;
	}

	public static BufferedImage coreIcon(String k, int size) {
		String key = "core" + k + size;
		BufferedImage im = icons.get(key);
		if (im == null) {
			im = scaled(Assets.img(CORES.get(k).icon), size);
			icons.put(key, im);
		}
		return im;
	}
}
