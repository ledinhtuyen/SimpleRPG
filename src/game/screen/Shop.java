package game.screen;

import game.audio.Audio;
import game.core.Input;
import game.core.Run;
import game.entity.Player;
import game.entity.Upgrades;
import game.entity.World;
import game.gfx.Assets;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;

final class Shop {
	private static final String[] NAMES = {"Cơm nắm", "Đổi vận", "Ngọc kinh nghiệm", "Tu luyện", "Bí kíp"};
	private static final int[] PRICES = {15, 20, 25, 40, 60};
	private static final String[] DESC = {"Hồi 25% máu tối đa", "Thêm 1 lượt đổi thẻ", "Nhận 20 EXP cơ bản",
			"Tăng 1 cấp nội tại ngẫu nhiên đang có", "Chọn thêm 1 thẻ nâng cấp"};
	private static final String[] ICONS = {"Onigiri", "up/Hourglass", "GemGreen", "up/BookFire", "up/ScrollThunder"};
	private final boolean tea;
	private final World world;
	private final Player p;
	private final Run r;
	private final boolean[] sold = new boolean[5];
	private String note = "Mỗi món mua một lần tại trạm. Vàng dư được giữ qua ải.";

	Shop(World w) {
		world = w;
		p = w.player;
		r = w.run;
		tea = Upgrades.complete(r);
	}

	private ArrayList<String> passives() {
		ArrayList<String> keys = new ArrayList<>();
		for (String k : r.build.keySet()) {
			Upgrades.Upg u = Upgrades.ALL.get(k);
			if (u.kind == Upgrades.Kind.PASSIVE && r.build.get(k) < u.max) keys.add(k);
		}
		return keys;
	}

	private String status(int i) {
		if (sold[i]) return "Đã mua";
		if (i == 0 && p.hp >= p.maxHp) return "Đầy máu";
		if ((i == 1 || i == 4) && Upgrades.complete(r)) return "Đã tối đa";
		if (i == 2 && tea && r.energy == game.entity.Jutsu.FULL) return "Đã đầy";
		if (i == 3 && passives().isEmpty()) return "Chưa thể nâng";
		return "";
	}

	void buy(int i) {
		if (!status(i).isEmpty() || r.coins < PRICES[i]) {
			Audio.play("cancel");
			return;
		}
		sold[i] = true;
		r.coins -= PRICES[i];
		note = NAMES[i] + " · Đã mua";
		if (i == 0) p.heal(world, (p.maxHp + 3) / 4);
		if (i == 1) r.rerolls++;
		if (i == 2) {
			if (tea) r.energy = Math.min(game.entity.Jutsu.FULL, r.energy + game.entity.Jutsu.FULL / 2);
			else p.gainXp(world, 20);
		}
		if (i == 3) {
			ArrayList<String> pool = passives();
			String key = pool.get(world.rnd.nextInt(pool.size()));
			Upgrades.apply(r, p, key, world);
			note = Upgrades.ALL.get(key).name + " · Cấp " + r.build.get(key);
		}
		if (i == 4) r.pending++;
		world.stats = Upgrades.stats(r);
		Audio.play("coin");
	}

	boolean update(Input in) {
		if (in.confirmPressed() || in.pausePressed() ||
				(in.mouseClicked && new Rectangle(465, 580, 350, 56).contains(in.mouseX, in.mouseY))) return true;
		for (int i = 0; i < 5; i++) {
			if (in.wasPressed(KeyEvent.VK_1 + i) || (in.mouseClicked &&
					new Rectangle(210, 170 + i * 76, 860, 64).contains(in.mouseX, in.mouseY))) {
				buy(i);
				break;
			}
		}
		return false;
	}

	void render(Graphics2D g) {
		g.setColor(new Color(7,8,22,216));
		g.fillRect(0,0,1280,720);
		Ui.panel(g, 168, 44, 944, 626);
		Ui.centered(g, "TRẠM NGHỈ   /   ẢI " + (r.stage + 1), 640, 104, Assets.ui(Font.BOLD, 36), Ui.GOLD);
		Ui.centered(g, r.coins + " vàng     ·     " + p.hp + "/" + p.maxHp + " máu     ·     " + r.rerolls + " lượt đổi thẻ",
				640, 142, Assets.ui(Font.BOLD, 20), new Color(0xa1f2db));
		for (int i = 0; i < 5; i++) {
			int y = 170 + i * 76;
			String status = status(i);
			boolean ok = status.isEmpty() && PRICES[i] <= r.coins;
			g.setColor(new Color(ok ? 0x253451 : 0x222236));
			g.fillRect(210, y, 860, 64);
			Ui.centered(g, String.valueOf(i + 1), 238, y + 40, Assets.ui(Font.BOLD, 20), Ui.GOLD);
			g.drawImage(Assets.img("items/" + ICONS[i] + ".png"), 264, y + 14, 36, 36, null);
			Ui.shadowText(g, tea && i == 2 ? "Trà xanh" : NAMES[i], 320, y + 40, Assets.ui(Font.BOLD, 20), ok ? Color.WHITE : Color.LIGHT_GRAY);
			Ui.shadowText(g, tea && i == 2 ? "Nạp 50% năng lượng nhẫn thuật" : DESC[i], 553, y + 39, Assets.ui(Font.PLAIN, 17), new Color(0xc6cde4));
			Ui.rightAligned(g, status.isEmpty() ? PRICES[i] + " vàng" : status, 1042, y + 40, Assets.ui(Font.BOLD, 18), ok ? Ui.GOLD : Color.GRAY);
		}
		Ui.centered(g, note, 640, 562, Assets.ui(Font.PLAIN, 17), new Color(0xaadfff));
		Ui.panel(g, 465, 580, 350, 56);
		Ui.centered(g, "Qua ải tiếp theo (Enter)", 640, 615, Assets.ui(Font.BOLD, 20), Ui.GOLD);
	}
}
