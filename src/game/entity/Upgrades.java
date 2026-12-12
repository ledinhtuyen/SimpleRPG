package game.entity;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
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
		WEAPON, PASSIVE, EXTRA, EVO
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

	/** Tiến hoá: vũ khí đạt cấp 5 + có nội tại ghép (cấp bất kỳ) -> thẻ TIẾN HOÁ khi lên cấp. */
	public static final Map<String, Evo> EVOS = new LinkedHashMap<String, Evo>();
	/** Nội tại -> vũ khí ghép. */
	public static final Map<String, String> PARTNER = new HashMap<String, String>();

	static {
		stat("shuriken", "dmg", 0, 14, 18, 18, 18, 22, 30);
		stat("shuriken", "cnt", 0, 1, 1, 2, 2, 3, 5);
		stat("shuriken", "pierce", 0, 0, 0, 0, 1, 1, 3);
		stat("shuriken", "cd", 0, 14, 14, 14, 14, 11, 8);
		stat("kunai", "dmg", 0, 12, 15, 15, 20, 20, 28);
		stat("kunai", "cnt", 0, 1, 1, 2, 2, 3, 5);
		stat("kunai", "cd", 0, 70, 58, 52, 44, 36, 22);
		stat("orbit", "dmg", 0, 10, 10, 14, 14, 18, 26);
		stat("orbit", "cnt", 0, 1, 2, 2, 3, 4, 6);
		stat("orbit", "r", 0, 60, 60, 70, 70, 78, 96);
		stat("aura", "dmg", 0, 5, 6, 7, 8, 10, 16);
		stat("aura", "r", 0, 52, 60, 68, 76, 92, 130);
		stat("aura", "cd", 0, 36, 36, 36, 36, 36, 30);
		stat("thunder", "dmg", 0, 20, 26, 26, 32, 40, 60);
		stat("thunder", "cnt", 0, 1, 1, 2, 2, 3, 6);
		stat("thunder", "cd", 0, 110, 95, 85, 72, 60, 40);
		WCOLS.put("shuriken", new String[][] { { "dmg", "Sát thương", "d" }, { "cnt", "Số tiêu", "n" },
				{ "pierce", "Xuyên quái", "n" }, { "cd", "Hồi", "s" } });
		WCOLS.put("kunai", new String[][] { { "dmg", "Sát thương", "d" }, { "cnt", "Số kunai", "n" }, { "cd", "Hồi", "s" } });
		WCOLS.put("orbit", new String[][] { { "dmg", "Sát thương", "d" }, { "cnt", "Số cầu", "n" }, { "r", "Bán kính", "n" } });
		WCOLS.put("aura", new String[][] { { "dmg", "Sát thương", "d" }, { "r", "Bán kính", "n" }, { "cd", "Nhịp đốt", "s" } });
		WCOLS.put("thunder", new String[][] { { "dmg", "Sát thương", "d" }, { "cnt", "Số tia sét", "n" }, { "cd", "Hồi", "s" } });
		EVOS.put("shuriken", new Evo("might", "Bão Phi Tiêu", "Tung 5 phi tiêu xuyên 3 quái, ném cực nhanh."));
		EVOS.put("kunai", new Evo("tome", "Kunai Vô Ảnh", "Mưa 5 kunai tự dẫn, phóng gần như liên tục."));
		EVOS.put("orbit", new Evo("armor", "Hỏa Long Hộ Giáp", "6 cầu lửa xoay trên vòng rộng, đốt rất đau."));
		EVOS.put("aura", new Evo("heart", "Thái Dương", "Vòng sáng khổng lồ, đốt nhanh, hồi 1 máu mỗi nhịp."));
		EVOS.put("thunder", new Evo("speed", "Thiên Lôi", "6 tia sét mỗi lượt, đánh gần như liên tục."));
		for (Map.Entry<String, Evo> e : EVOS.entrySet()) {
			Upg b = ALL.get(e.getKey());
			add(new Upg("evo_" + e.getKey(), Kind.EVO, e.getValue().name, b.icon, 1, e.getValue().desc));
			PARTNER.put(e.getValue().passive, e.getKey());
		}
	}

	/** Giá trị ngắn của nội tại theo cấp l (dùng cho thẻ và sổ tay). */
	public static String pfmt(String k, int l) {
		switch (k) {
		case "might":
			return "+" + 10 * l + "% sát thương";
		case "speed":
			return "+" + 8 * l + "% tốc độ chạy";
		case "heart":
			return "+" + 20 * l + " máu tối đa";
		case "armor":
			return "-" + l + " sát thương nhận";
		case "tome":
			return "-" + 8 * l + "% hồi chiêu";
		case "magnet":
			return "+" + 35 * l + "% tầm hút";
		default:
			return "1 máu / " + String.format("%.1f", Math.max(40, 240 - 40 * l) / 60.0).replace('.', ',') + " giây";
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
		return statLines(run, k, 0);
	}

	public static List<String> statLines(Run run, String k, int tier) {
		Upg u = ALL.get(k);
		int l = lv(run, k), g = gain(run, k, tier);
		Stats st = stats(run);
		List<String> out = new ArrayList<String>();
		if (u.kind == Kind.WEAPON) {
			for (String[] c : WCOLS.get(k)) {
				String b = cell(k, c, l + g, st);
				if (l == 0)
					out.add(c[1] + ": " + b);
				else {
					String a = cell(k, c, l, st);
					out.add(c[1] + ": " + (a.equals(b) ? b : a + " → " + b));
				}
			}
		} else if (u.kind == Kind.PASSIVE) {
			out.add(l > 0 ? pfmt(k, l) + " → " + pfmt(k, l + g) : pfmt(k, l + g));
		} else if (u.kind == Kind.EVO) {
			String base = k.substring(4);
			for (String[] c : WCOLS.get(base))
				out.add(c[1] + ": " + cell(base, c, 5, st) + " → " + cell(base, c, EVO_LEVEL, st));
		}
		return out;
	}

	/** Gợi ý ghép tiến hoá hiển thị cuối thẻ. */
	public static String evoHint(String k) {
		Upg u = ALL.get(k);
		if (u.kind == Kind.WEAPON && EVOS.containsKey(k))
			return "Tiến hoá: cấp 5 + " + ALL.get(EVOS.get(k).passive).name;
		if (u.kind == Kind.PASSIVE && PARTNER.containsKey(k))
			return "Ghép " + ALL.get(PARTNER.get(k)).name + " cấp 5 → " + EVOS.get(PARTNER.get(k)).name;
		if (u.kind == Kind.EVO) {
			String b = k.substring(4);
			return "Cần: " + ALL.get(b).name + " cấp 5 + " + ALL.get(EVOS.get(b).passive).name;
		}
		return "";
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

	/** Phẩm cấp thẻ (như chọn lõi trong TFT): Bạc +1 cấp, Vàng +2 cấp, Kim cương +3 cấp (tối đa tới cấp 5). */
	public static final String[] TIER_NAME = { "BẠC", "VÀNG", "KIM CƯƠNG" };
	public static final java.awt.Color[] TIER_MAIN = { new java.awt.Color(0xcd, 0xd5, 0xe3), new java.awt.Color(0xff, 0xd2, 0x4a),
			new java.awt.Color(0x7d, 0xf3, 0xff) };
	public static final java.awt.Color[] TIER_DARK = { new java.awt.Color(0x59, 0x62, 0x7a), new java.awt.Color(0x8a, 0x5a, 0x00),
			new java.awt.Color(0x2a, 0x5b, 0xd7) };

	/** Gieo phẩm cấp cho một thẻ: lên cấp càng cao càng dễ ra Vàng / Kim cương. */
	public static int rollTier(Run run, Random rnd) {
		int L = Math.max(1, run.level);
		double dia = Math.min(0.16, 0.04 + 0.006 * L), gold = Math.min(0.42, 0.24 + 0.01 * L), r = rnd.nextDouble();
		return r < dia ? 2 : r < dia + gold ? 1 : 0;
	}

	/** Số cấp thực tế thẻ k phẩm cấp tier cộng được. */
	public static int gain(Run run, String k, int tier) {
		Upg u = ALL.get(k);
		if (u.kind == Kind.EXTRA || u.kind == Kind.EVO)
			return 1;
		return Math.max(1, Math.min(tier + 1, u.max - lv(run, k)));
	}

	public static List<String> choices(Run run, Random rnd) {
		int w = count(run, Kind.WEAPON), p = count(run, Kind.PASSIVE);
		List<String> pool = new ArrayList<String>(), evos = new ArrayList<String>(), boost = new ArrayList<String>();
		for (Upg u : ALL.values()) {
			int l = lv(run, u.key);
			if (u.kind == Kind.EXTRA || u.kind == Kind.EVO || l >= u.max)
				continue;
			if (l == 0 && (u.kind == Kind.WEAPON ? w >= MAX_WEAPONS : p >= MAX_PASSIVES))
				continue;
			pool.add(u.key);
		}
		for (Map.Entry<String, Evo> e : EVOS.entrySet()) {
			int wl = lv(run, e.getKey()), pl = lv(run, e.getValue().passive);
			if (wl == 5 && pl >= 1)
				evos.add("evo_" + e.getKey());
			else if (wl >= 4 && pl == 0 && pool.contains(e.getValue().passive))
				boost.add(e.getValue().passive);
		}
		Collections.shuffle(pool, rnd);
		List<String> out = new ArrayList<String>(evos.subList(0, Math.min(3, evos.size())));
		out.addAll(pool.subList(0, Math.min(3 - out.size(), pool.size())));
		// vũ khí gần tối đa: ưu tiên đưa nội tại ghép vào thẻ để người chơi biết đường tiến hoá
		if (!boost.isEmpty() && !out.contains(boost.get(0)) && rnd.nextDouble() < 0.6 && !out.isEmpty())
			out.set(out.size() - 1, boost.get(0));
		if (out.isEmpty()) {
			out.add("gold");
			out.add("food");
		}
		return out;
	}

	public static void apply(Run run, Player player, String k, World w) {
		apply(run, player, k, w, 0);
	}

	public static void apply(Run run, Player player, String k, World w, int tier) {
		if (k.equals("gold")) {
			run.score += 100;
			run.coins += 10;
			return;
		}
		if (k.equals("food")) {
			player.heal(w, 50);
			return;
		}
		if (ALL.get(k).kind == Kind.EVO) {
			run.build.put(k.substring(4), EVO_LEVEL);
			player.hp = Math.min(player.maxHp, player.hp + 30);
			w.text(player.x, player.y - 34, "TIẾN HOÁ!", new java.awt.Color(255, 140, 255));
			w.shake = 14;
			return;
		}
		int g = gain(run, k, tier);
		run.build.put(k, lv(run, k) + g);
		if (k.equals("heart")) {
			player.maxHp = stats(run).maxHp;
			player.hp = Math.min(player.maxHp, player.hp + 20 * g);
		}
		if (tier > 0)
			w.text(player.x, player.y - 34, TIER_NAME[tier] + "! +" + g + " cấp", TIER_MAIN[tier]);
	}

	/** Dòng mô tả cho lần nâng cấp kế tiếp của k. */
	public static String nextDesc(Run run, String k) {
		return nextDesc(run, k, 0);
	}

	public static String nextDesc(Run run, String k, int tier) {
		Upg u = ALL.get(k);
		int l = lv(run, k), g = gain(run, k, tier);
		return u.kind == Kind.WEAPON ? u.desc[Math.min(l + g - 1, u.desc.length - 1)] : u.desc[0];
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
