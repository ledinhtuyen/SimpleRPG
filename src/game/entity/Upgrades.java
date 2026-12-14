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

/** Dữ liệu trang bị và phần thưởng dùng chung cho trận thường và Vô tận. */
public final class Upgrades {
	public enum Kind { WEAPON, EFFECT, PASSIVE, EVO, CORE, EXTRA }
	public static final String[] MAIN = {"bow", "fan", "kunai", "blade", "shuriken"};
	public static final String[] TRAITS = {"Hạ 10 địch hồi 2% máu", "20% làm chậm khi đánh", "Chí mạng hồi lướt nhanh", "Đòn đánh thiêu đốt", "Lướt tăng 40% tốc đánh"};
	public static final int EVO_LEVEL = 4, MAX_PASSIVES = 4;
	public static final Map<String, Upg> ALL = new LinkedHashMap<>();

	public static final class Upg {
		public final String key, name, icon;
		public final Kind kind;
		public final int max, tint;
		public final String[] desc;

		Upg(String key, Kind kind, String name, String icon, int tint, String... desc) {
			this.key = key;
			this.kind = kind;
			this.name = name;
			this.icon = icon;
			this.tint = tint;
			this.desc = desc;
			max = kind == Kind.PASSIVE ? 3 : desc.length;
		}
	}

	private static void add(Upg u) { ALL.put(u.key, u); }

	static {
		add(new Upg("bow", Kind.WEAPON, "Cung", "items/up/BowIcon.png", 0, "Bắn xuyên kẻ địch theo đường thẳng.", "Xuyên 2 địch, tăng tốc bắn.", "Xuyên 3 địch, tăng tầm bắn."));
		add(new Upg("fan", Kind.WEAPON, "Quạt", "items/up/FanIcon.png", 0, "Bắn tỏa, luồng giữa mạnh gấp đôi.", "Bắn 5 luồng gió.", "Tăng sát thương và tầm quạt."));
		add(new Upg("kunai", Kind.WEAPON, "Kunai Tự Dẫn", "items/up/Kunai.png", 0, "Bám mục tiêu đang di chuyển.", "Phóng 2 kunai cùng lúc.", "Phóng 3 kunai cùng lúc."));
		add(new Upg("blade", Kind.WEAPON, "Đao", "items/up/BladeIcon.png", 0, "Quét tròn quanh người.", "Tăng tầm quét và sát thương.", "Quét rộng và nhanh hơn."));
		add(new Upg("shuriken", Kind.WEAPON, "Phi Tiêu", "items/up/Shuriken.png", 0, "Tự ngắm, giữ chuột hoặc kéo để đổi hướng.", "Xuyên một kẻ địch.", "Ném hai phi tiêu mỗi lượt."));
		add(new Upg("orbit", Kind.EFFECT, "Hỏa Cầu Hộ Thể", "items/up/BookFire.png", 0, "Cầu lửa xoay quanh người.", "Thêm một cầu lửa.", "Ba cầu lửa xoay nhanh hơn."));
		add(new Upg("thunder", Kind.EFFECT, "Sấm Sét", "items/up/ScrollThunder.png", 0, "Sét đánh từ xa.", "Gọi sét nhanh hơn.", "Hai tia sét mỗi lần đánh."));
		add(new Upg("bomb", Kind.EFFECT, "Mìn Nổ", "items/up/BookFire.png", 2, "Đặt mìn tại vị trí đang đứng.", "Tăng bán kính nổ.", "Thả hai mìn liên tiếp."));
		add(new Upg("boomerang", Kind.EFFECT, "Phi Đao Quay Lại", "items/up/Kunai.png", 1, "Phi đao gây sát thương cả hai chiều.", "Bay xa hơn.", "Hai phi đao bay nhanh hơn."));
		add(new Upg("might", Kind.PASSIVE, "Sức Mạnh", "items/up/Meat.png", 0, "+10% sát thương."));
		add(new Upg("crit", Kind.PASSIVE, "Bạo Kích", "items/up/Kunai.png", 2, "+8% chí mạng. Đòn chí mạng mạnh gấp 1,8 lần."));
		add(new Upg("tome", Kind.PASSIVE, "Tốc Đánh", "items/up/Hourglass.png", 0, "Giảm 8% thời gian hồi đòn đánh."));
		add(new Upg("speed", Kind.PASSIVE, "Giày Gió", "items/up/BootsWinged.png", 0, "+7% tốc độ chạy."));
		add(new Upg("heart", Kind.PASSIVE, "Sinh Lực", "items/up/Heart.png", 0, "+20 máu tối đa và hồi 20 máu."));
		add(new Upg("armor", Kind.PASSIVE, "Giáp Ninja", "items/up/ArmorNinja.png", 0, "Giảm 1 sát thương mỗi đòn nhận vào."));
		add(new Upg("area", Kind.PASSIVE, "Phạm Vi", "items/up/PendantBlue.png", 1, "+12% tầm và vùng đánh."));
		add(new Upg("agility", Kind.PASSIVE, "Linh Hoạt", "items/up/BootsWinged.png", 1, "Giảm 10% thời gian hồi lướt."));
		add(new Upg("volt", Kind.CORE, "Lướt Sét", "items/up/ScrollThunder.png", 0, "Lướt qua địch gây 25 sát thương mỗi mục tiêu."));
		add(new Upg("burst", Kind.CORE, "Bùng Nổ", "items/GemRed.png", 0, "25% khi hạ địch gây 20 sát thương trong 90 px."));
		add(new Upg("rage", Kind.CORE, "Cuồng Chiến", "items/up/BladeIcon.png", 0, "Càng ít máu, tốc đánh càng tăng, tối đa 35%."));
		add(new Upg("guard", Kind.CORE, "Bất Khuất", "items/up/PendantBlue.png", 0, "Nhận 30 khiên trong 5 giây mỗi 20 giây."));
		add(new Upg("revive", Kind.CORE, "Hồi Sinh", "items/Heart.png", 0, "Hồi sinh một lần với 35% máu."));
		add(new Upg("thorns", Kind.CORE, "Phản Đòn", "items/up/BookFire.png", 0, "Khi bị đánh, gây 22 sát thương lên địch ở gần."));
		add(new Upg("focus", Kind.CORE, "Tụ Khí", "items/up/Hourglass.png", 0, "Nạp năng lượng nhẫn thuật nhanh hơn 50%."));
		add(new Upg("echo", Kind.CORE, "Tàn Ảnh", "items/up/Kunai.png", 0, "Lướt để lại một phân thân đánh 3 lần trong 1 giây."));
		add(new Upg("bowA", Kind.EVO, "Xuyên Vân", "items/up/BowIcon.png", 1, "Tên mạnh hơn 35%, xuyên mọi địch trên đường bay."));
		add(new Upg("bowB", Kind.EVO, "Mưa Tên", "items/up/BowIcon.png", 2, "Bắn ba hướng, mỗi tên xuyên 2 mục tiêu."));
		add(new Upg("fanA", Kind.EVO, "Băng Phong", "items/up/FanIcon.png", 1, "Gió có 30% đóng băng quái trong 1 giây."));
		add(new Upg("fanB", Kind.EVO, "Cuồng Phong", "items/up/FanIcon.png", 2, "Mỗi lần quạt tạo lốc hút địch về mục tiêu và gây sát thương."));
		add(new Upg("kunaiA", Kind.EVO, "Vô Ảnh", "items/up/Kunai.png", 1, "Mỗi kunai nảy thêm một lần sang địch gần."));
		add(new Upg("kunaiB", Kind.EVO, "Đoạt Mệnh", "items/up/Kunai.png", 2, "Dồn cả loạt vào một mục tiêu, tăng 35% sát thương."));
		add(new Upg("bladeA", Kind.EVO, "Huyết Đao", "items/up/BladeIcon.png", 1, "Hút 2% sát thương thành máu, tối đa 5 máu mỗi lần quét."));
		add(new Upg("bladeB", Kind.EVO, "Viêm Đao", "items/up/BladeIcon.png", 2, "Mỗi nhát chém trúng tạo vụ nổ lửa quanh địch gần nhất."));
		add(new Upg("shurikenA", Kind.EVO, "Bão Phi Tiêu", "items/up/Shuriken.png", 1, "Ném 5 phi tiêu hình quạt, mỗi chiếc xuyên 2 địch."));
		add(new Upg("shurikenB", Kind.EVO, "Lôi Tiêu", "items/up/Shuriken.png", 2, "Phi tiêu trúng địch giật sét sang tối đa 2 địch lân cận."));
		add(new Upg("food", Kind.EXTRA, "Cơm Nắm", "items/Onigiri.png", 0, "Hồi 50 máu."));
		add(new Upg("gold", Kind.EXTRA, "Túi Vàng", "items/up/MoneyBag.png", 0, "+100 điểm và +10 vàng."));
	}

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
		return WSTAT.get(w).get(name)[Math.max(0, Math.min(WSTAT.get(w).get(name).length - 1, l))];
	}

	static {
		stat("bow", "dmg", 0, 23, 29, 36, 43);
		stat("bow", "rng", 0, 420, 480, 540, 600);
		stat("bow", "cd", 0, 62, 54, 46, 40);
		stat("bow", "pierce", 0, 1, 2, 3, 5);
		stat("fan", "dmg", 0, 10, 14, 17, 21);
		stat("fan", "rng", 0, 310, 365, 430, 495);
		stat("fan", "cd", 0, 68, 61, 54, 46);
		stat("fan", "cnt", 0, 3, 5, 5, 7);
		stat("kunai", "dmg", 0, 21, 16, 15, 15);
		stat("kunai", "cnt", 0, 1, 2, 3, 4);
		stat("kunai", "cd", 0, 48, 42, 39, 35);
		stat("blade", "dmg", 0, 26, 34, 45, 56);
		stat("blade", "rng", 0, 125, 145, 168, 200);
		stat("blade", "cd", 0, 84, 72, 60, 50);
		stat("shuriken", "dmg", 0, 9, 11, 12, 14);
		stat("shuriken", "cnt", 0, 1, 1, 2, 3);
		stat("shuriken", "pierce", 0, 0, 1, 1, 2);
		stat("shuriken", "cd", 0, 21, 19, 18, 16);
		stat("orbit", "dmg", 0, 8, 8, 9);
		stat("orbit", "cnt", 0, 1, 2, 3);
		stat("orbit", "r", 0, 58, 58, 68);
		stat("thunder", "dmg", 0, 14, 16, 16);
		stat("thunder", "cnt", 0, 1, 1, 2);
		stat("thunder", "cd", 0, 82, 76, 72);
		stat("thunder", "rng", 0, 260, 300, 350);
		stat("bomb", "dmg", 0, 14, 18, 18);
		stat("bomb", "cnt", 0, 1, 1, 2);
		stat("bomb", "cd", 0, 96, 90, 88);
		stat("bomb", "r", 0, 56, 62, 68);
		stat("boomerang", "dmg", 0, 6, 8, 8);
		stat("boomerang", "cnt", 0, 1, 1, 2);
		stat("boomerang", "cd", 0, 74, 70, 68);
		stat("boomerang", "rng", 0, 190, 210, 225);
		WCOLS.put("bow", new String[][] {{"dmg", "Sát thương", "d"}, {"rng", "Tầm đánh", "n"}, {"cd", "Hồi", "s"}, {"pierce", "Xuyên", "n"}});
		WCOLS.put("fan", new String[][] {{"dmg", "Sát thương", "d"}, {"rng", "Tầm đánh", "n"}, {"cd", "Hồi", "s"}, {"cnt", "Số luồng", "n"}});
		WCOLS.put("kunai", new String[][] {{"dmg", "Sát thương", "d"}, {"cnt", "Số kunai", "n"}, {"cd", "Hồi", "s"}});
		WCOLS.put("blade", new String[][] {{"dmg", "Sát thương", "d"}, {"rng", "Tầm đánh", "n"}, {"cd", "Hồi", "s"}});
		WCOLS.put("shuriken", new String[][] {{"dmg", "Sát thương", "d"}, {"cnt", "Số tiêu", "n"}, {"pierce", "Xuyên quái", "n"}, {"cd", "Hồi", "s"}});
		WCOLS.put("orbit", new String[][] {{"dmg", "Sát thương", "d"}, {"cnt", "Số cầu", "n"}, {"r", "Bán kính", "n"}});
		WCOLS.put("thunder", new String[][] {{"dmg", "Sát thương", "d"}, {"cnt", "Số tia sét", "n"}, {"rng", "Tầm đánh", "n"}, {"cd", "Hồi", "s"}});
		WCOLS.put("bomb", new String[][] {{"dmg", "Sát thương", "d"}, {"cnt", "Số mìn", "n"}, {"r", "Bán kính nổ", "n"}, {"cd", "Hồi", "s"}});
		WCOLS.put("boomerang", new String[][] {{"dmg", "Sát thương", "d"}, {"cnt", "Số phi đao", "n"}, {"rng", "Tầm bay", "n"}, {"cd", "Hồi", "s"}});
	}

	public static String cell(String k, String[] col, int l, Stats st) {
		int v = ws(k, col[0], l);
		if (col[0].equals("rng") || col[0].equals("r")) return String.valueOf(Math.round(v * st.area));
		if (col[2].equals("d"))
			return String.valueOf((int) Math.round(v * st.dmg));
		if (col[2].equals("s"))
			return String.format("%.2f", v * st.cd / 60.0).replace('.', ',') + "s";
		return String.valueOf(v);
	}

	public static String lvText(int l) {
		return l >= EVO_LEVEL ? "★" : String.valueOf(l);
	}

	public static int lv(Run run, String k) {
		Integer v = run.build.get(k);
		return v == null ? 0 : v;
	}

	public static int count(Run run, Kind kind) {
		int n = 0;
		for (String k : run.build.keySet())
			if (ALL.get(k).kind == kind)
				n++;
		return n;
	}

	public static List<String> statLines(Run run, String k) {
		Upg u = ALL.get(k);
		int l = lv(run, k);
		Stats st = stats(run);
		List<String> out = new ArrayList<String>();
		if (u.kind == Kind.EVO) {
			String base = run.weapon;
			for (String[] c : WCOLS.get(base)) {
				String value = cell(base, c, EVO_LEVEL, st);
				if (c[0].equals("pierce") && base.equals("bow")) value = k.equals("bowA") ? "Tất cả" : "2";
				if (c[0].equals("cnt") && k.equals("shurikenA")) value = "5";
				if (c[0].equals("dmg") && (k.equals("bowA") || k.equals("kunaiB")))
					value = String.valueOf(Math.round(Integer.parseInt(value) * 1.35));
				out.add(c[1] + "  " + cell(base, c, 3, st) + " → " + value);
			}
		}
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
		}
		return out;
	}

	public static final class Stats {
		public int rage, burst, volt, guard, thorns, armor, maxHp;
		public double dmg, speed, cd, crit, area, dashCd, revive, magnet = 130;
	}

	public static Stats stats(Run r) {
		Stats s = new Stats();
		int[] hp = {120, 125, 115, 145, 120};
		s.maxHp = hp[r.skin] + 20 * lv(r, "heart");
		s.dmg = 1 + .10 * lv(r, "might");
		s.crit = (r.skin == 2 ? .12 : 0) + .08 * lv(r, "crit");
		s.speed = 1 + .07 * lv(r, "speed");
		s.cd = 1 - .08 * lv(r, "tome");
		s.dashCd = 1 - .10 * lv(r, "agility");
		s.area = 1 + .12 * lv(r, "area");
		s.armor = lv(r, "armor");
		s.rage = r.cores.contains("rage") ? 35 : 0;
		s.volt = r.cores.contains("volt") ? 25 : 0;
		s.burst = r.cores.contains("burst") ? 25 : 0;
		s.thorns = r.cores.contains("thorns") ? 22 : 0;
		s.guard = r.cores.contains("guard") ? 30 : 0;
		s.revive = r.cores.contains("revive") ? .35 : 0;
		return s;
	}

	public static boolean complete(Run r) {
		if (count(r, Kind.PASSIVE) < MAX_PASSIVES || count(r, Kind.EFFECT) == 0) return false;
		for (String k : r.build.keySet()) if (lv(r, k) < 3) return false;
		return true;
	}

	public static int xpNeed(int level) {
		return (int) Math.round((4 + level * 3) * 1.45 * (1 + .15 * Math.max(0, level - 8)));
	}

	public static void milestone(Run r) {
		if (r.loops > 0) return;
		switch (r.stage + 1) {
		case 1: r.reward = Kind.EFFECT; break;
		case 3: r.build.put(r.weapon, 3); break;
		case 4: r.reward = Kind.EVO; break;
		case 2: case 5: case 6:
			if (r.cores.size() < 3) r.reward = Kind.CORE;
			break;
		}
	}

	public static List<String> choices(Run r, Random rnd) {
		return choices(r, rnd, Collections.emptyList());
	}

	public static List<String> choices(Run r, Random rnd, List<String> previous) {
		List<String> pool = new ArrayList<>();
		if (r.reward == Kind.EVO)
			return java.util.Arrays.asList(r.weapon + "A", r.weapon + "B");
		if (r.reward != null) {
			for (Upg u : ALL.values())
				if (u.kind == r.reward && !r.cores.contains(u.key)) pool.add(u.key);
			if (r.reward == Kind.EFFECT) return pool;
			Collections.shuffle(pool, rnd);
			return pool.subList(0, 3);
		}
		for (String k : r.build.keySet())
			if (ALL.get(k).kind != Kind.PASSIVE && lv(r, k) < 3) pool.add(k);
		boolean free = count(r, Kind.PASSIVE) < MAX_PASSIVES;
		List<String> pass = new ArrayList<>();
		for (Upg u : ALL.values())
			if (u.kind == Kind.PASSIVE && lv(r, u.key) < 3 && (free || lv(r, u.key) > 0)) pass.add(u.key);
		Collections.shuffle(pass, rnd);
		pool.addAll(pass);
		if (pool.isEmpty()) return java.util.Arrays.asList("food", "gold");
		pool.sort(java.util.Comparator.comparing(previous::contains));
		return pool.subList(0, Math.min(3, pool.size()));
	}

	public static void apply(Run r, Player p, String k, World w) {
		Upg u = ALL.get(k);
		if (u.kind == Kind.CORE) {
			if (r.reward == Kind.CORE && r.cores.size() < 3) r.cores.add(k);
		} else if (u.kind == Kind.EVO) {
			if (r.reward != Kind.EVO || !k.startsWith(r.weapon) || lv(r, r.weapon) != 3) return;
			r.branch = k;
			r.build.put(r.weapon, EVO_LEVEL);
			game.core.Medals.earn(game.core.Medals.EVOLUTION);
			w.vfx("nova", p.x, p.y, 2);
		} else if ("food".equals(k)) p.heal(w, 50);
		else if ("gold".equals(k)) { r.coins += 10; r.score += 100; }
		else {
			int l = lv(r, k);
			if (l >= u.max || (l == 0 && (u.kind == Kind.WEAPON ||
					(u.kind == Kind.PASSIVE && count(r, u.kind) >= MAX_PASSIVES) ||
					(u.kind == Kind.EFFECT && (r.reward != u.kind || count(r, u.kind) > 0))))) return;
			r.build.put(k, l + 1);
			if ("heart".equals(k)) {
				p.maxHp = stats(r).maxHp;
				p.heal(w, 20, true);
			}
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

}
