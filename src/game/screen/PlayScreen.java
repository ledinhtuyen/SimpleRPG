package game.screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import game.audio.Audio;
import game.core.Config;
import game.core.Game;
import game.core.Input;
import game.core.Run;
import game.entity.Effect;
import game.entity.Enemy;
import game.entity.EnemyType;
import game.entity.GiantSlime;
import game.entity.Mob;
import game.entity.Jutsu;
import game.entity.Player;
import game.entity.RedSamurai;
import game.entity.Upgrades;
import game.entity.World;
import game.gfx.Assets;
import game.world.Gate;
import game.world.Level;
import game.world.LevelGenerator;
import game.world.Stages;
import game.world.Stages.StageDef;

/** Màn chơi chính: điều phối các đợt quái, trùm, cổng ra và HUD. */
public class PlayScreen extends Screen {
	/** Hệ số số quái mỗi đợt theo ải: nhẹ ở đầu, nặng dần về sau. */
	private static final double[] WAVE_MUL = { 1.35, 1.8, 2.5, 3.0, 3.5, 4.0, 4.5 };

	private enum State {
		INTRO, FIGHT, BREAK, CLEARED, FADEOUT
	}

	private final Run run;
	private StageDef def;
	private World world;
	private State state;
	private int wave;
	private int stateTicks;
	private Shop shop;
	private int stageTicks;
	private boolean paused;
	private boolean doorsShut;
	private int fade; // 0..60
	private String banner = "";
	private String bannerSub = "";
	private int bannerTicks;
	private BufferedImage face;
	private BufferedImage heart;
	/** Các thẻ nâng cấp đang chờ chọn (null: không lên cấp). */
	private List<String> choices;
	private int[] tiers = new int[0];
	private boolean coreMode;
	private int sel, choiceTicks;
	private boolean noAlternatives;
	private final java.awt.Rectangle btnReroll = new java.awt.Rectangle(Config.W / 2 + 132, 624, 260, 46);
	private Codex codex;
	private final java.awt.Rectangle btnCodexLv = new java.awt.Rectangle(Config.W / 2 - 110, 624, 220, 46);

	public PlayScreen(Run run) {
		this.run = run;
	}

	@Override
	public void onEnter() {
		face = Assets.face(run.skin);
		heart = Assets.scale(Assets.img("items/Heart.png"), 3);
		buildStage();
	}

	private void buildStage() {
		def = Stages.get(run.stage);
		// cổng vào của ải này ở tường đối diện cổng ra của ải trước
		int[] prev = run.exitSide >= 0 ? new int[] { run.exitSide, run.exitA } : null;
		Level lv = LevelGenerator.generate(def.theme, run.seed + run.loops * 104729 + run.stage * 7919L + 13, Stages.hasArena(run.stage), prev);
		run.exitSide = lv.exit.side;
		run.exitA = lv.exit.a;
		world = new World(lv, run);
		if (run.stage > 0 || run.loops > 0) {
			int restored = Math.min(30, Upgrades.stats(run).maxHp - run.hp);
			run.hp += restored;
			run.healed += restored;
		}
		world.player = new Player(run.skin, run.hp, lv.startX(), lv.startY(), run);
		double[] wp = lv.entry.inner(4.5);
		world.player.walkTo(wp[0], wp[1]); // tự bước vào trong rồi cổng đóng lại
		doorsShut = false;
		choices = null;
		state = State.INTRO;
		stateTicks = 0;
		stageTicks = 0;
		wave = -1;
		fade = 60;
		showBanner("Ải " + (run.stage + 1) + ": " + def.name, def.story, 150);
		Audio.playMusic(def.music);
	}

	private void showBanner(String t, String sub, int ticks) {
		banner = t;
		bannerSub = sub;
		bannerTicks = ticks;
	}

	@Override
	public void update() {
		Input in = Game.get().input;
		if (codex != null) {
			if (codex.update(in))
				codex = null;
			return;
		}
		if (choices != null) {
			if (in.wasPressed(KeyEvent.VK_H) || (in.mouseClicked && btnCodexLv.contains(in.mouseX, in.mouseY))) {
				codex = new Codex(run);
				return;
			}
			updateChoices(in);
			return;
		}
		if (shop != null) {
			if (shop.update(in)) {
				shop = null;
				nextStage();
			} else if (run.pending > 0 || run.pendingCore > 0) openChoices();
			return;
		}
		if (paused) {
			if (in.wasPressed(KeyEvent.VK_H)) {
				codex = new Codex(run);
				Audio.play("accept");
				return;
			}
			if (in.pausePressed() || in.confirmPressed()) {
				paused = false;
				Audio.play("accept");
			} else if (in.wasPressed(KeyEvent.VK_BACK_SPACE)) {
				Game.get().setScreen(new MenuScreen());
			}
			return;
		}
		if (in.pausePressed() && state != State.FADEOUT) {
			paused = true;
			Audio.play("cancel");
			return;
		}

		stateTicks++;
		if (fade > 0 && state != State.FADEOUT)
			fade--;
		if (bannerTicks > 0)
			bannerTicks--;
		stageTicks++;
		run.times[run.stage]++;
		if (state == State.FIGHT)
			world.player.jutsu.update(world, in.wasPressed(KeyEvent.VK_Q));
		world.update();

		Player p = world.player;
		if ((run.pending > 0 || run.pendingCore > 0) && !p.dead && choices == null)
			openChoices();
		if (p.dead) {
			if (p.deathTicks > 80) {
				run.hp = Player.MAX_HP;
				Game.get().setScreen(new EndScreen(run, false));
			}
			return;
		}

		switch (state) {
		case INTRO:
			if (!doorsShut && stateTicks > 10 && (!p.autoActive || stateTicks > 110)) {
				doorsShut = true;
				p.autoActive = false;
				world.level.introOpen = false; // cổng vào và cổng ra cùng đóng sập lại
				gateFx(world.level.entry, world.level.exit);
			}
			if (stateTicks > 150)
				startWave(0);
			break;
		case FIGHT:
			if (waveDone())
				waveCleared();
			break;
		case BREAK:
			if (stateTicks > 90)
				startWave(wave + 1);
			break;
		case CLEARED:
			if (world.level.exitReached(p.x, p.y)) {
				state = State.FADEOUT;
				stateTicks = 0;
			}
			break;
		case FADEOUT:
			fade = Math.min(60, stateTicks * 2);
			if (stateTicks >= 30 && choices == null) {
				if (!run.endless && run.stage == Stages.COUNT - 1) nextStage();
				else shop = new Shop(world);
			}
			break;
		}
	}

	// ---------- Lên cấp kiểu Vampire Survivors ----------
	private void openChoices() {
		coreMode = run.pendingCore > 0;
		if (coreMode) {
			List<Upgrades.CoreChoice> cc = Upgrades.coreChoices(run, world.rnd);
			choices = new java.util.ArrayList<String>();
			tiers = new int[cc.size()];
			for (int i = 0; i < tiers.length; i++) {
				choices.add(cc.get(i).key);
				tiers[i] = cc.get(i).tier;
			}
		} else {
			choices = Upgrades.choices(run, world.rnd);
			tiers = new int[choices.size()];
		}
		sel = 0;
		noAlternatives = false;
		choiceTicks = 0;
		Audio.play("powerup");
	}

	private static final int CARD_W = 300, CARD_H_CORE = 430, CARD_H_SKILL = 400, CARD_GAP = 40, CARD_Y = 150;

	private static int cardX(int i, int n) {
		return (Config.W - (n * CARD_W + (n - 1) * CARD_GAP)) / 2 + i * (CARD_W + CARD_GAP);
	}

	private int cardAt(int mx, int my) {
		for (int i = 0; i < choices.size(); i++)
			if (mx >= cardX(i, choices.size()) && mx <= cardX(i, choices.size()) + CARD_W && my >= CARD_Y && my <= CARD_Y + (coreMode ? CARD_H_CORE : CARD_H_SKILL))
				return i;
		return -1;
	}

	private void updateChoices(Input in) {
		choiceTicks++;
		int n = choices.size();
		if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) {
			sel = (sel + n - 1) % n;
			Audio.play("move");
		}
		if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) {
			sel = (sel + 1) % n;
			Audio.play("move");
		}
		int hover = cardAt(in.mouseX, in.mouseY);
		if (hover >= 0)
			sel = hover;
		if (choiceTicks < 20)
			return; // tránh bấm nhầm khi đang giữ chuột ném phi tiêu
		if (!coreMode && (in.wasPressed(KeyEvent.VK_R) || (in.mouseClicked && btnReroll.contains(in.mouseX, in.mouseY)))) {
			if (run.rerolls == 0 || noAlternatives) return;
			List<String> next = Upgrades.choices(run, world.rnd, choices);
			noAlternatives = choices.containsAll(next);
			if (!noAlternatives) {
				run.rerolls--;
				choices = next;
				sel = choiceTicks = 0;
				Audio.play("move");
			}
			return;
		}
		int pick = -1;
		for (int i = 0; i < n; i++)
			if (in.wasPressed(KeyEvent.VK_1 + i) || in.wasPressed(KeyEvent.VK_NUMPAD1 + i))
				pick = i;
		if (pick < 0 && in.mouseClicked && hover >= 0)
			pick = hover;
		if (pick < 0 && (in.confirmPressed() || in.wasPressed(KeyEvent.VK_SPACE)))
			pick = sel;
		if (pick < 0)
			return;
		if (coreMode) {
			Upgrades.applyCore(run, world.player, choices.get(pick), tiers[pick], world);
			run.pendingCore--;
		} else {
			Upgrades.apply(run, world.player, choices.get(pick), world);
			run.pending--;
		}
		choices = null;
		Audio.play("accept");
		if (run.pending > 0 || run.pendingCore > 0)
			openChoices();
	}

	/** Chia chữ xuống dòng theo bề rộng tối đa, trả về y kế tiếp. */
	private int wrap(Graphics2D g, String txt, int cx, int y, int maxW, Font f, Color c, int step) {
		g.setFont(f);
		java.awt.FontMetrics fm = g.getFontMetrics();
		String line = "";
		for (String wd : txt.split(" ")) {
			String t = line.isEmpty() ? wd : line + " " + wd;
			if (fm.stringWidth(t) > maxW && !line.isEmpty()) {
				Ui.centered(g, line, cx, y, f, c);
				y += step;
				line = wd;
			} else
				line = t;
		}
		if (!line.isEmpty()) {
			Ui.centered(g, line, cx, y, f, c);
			y += step;
		}
		return y;
	}

	private static void gem(Graphics2D g, int x, int y, int sz, Color col) {
		int[] xs = { x, x + sz, x, x - sz }, ys = { y - sz, y, y + sz, y };
		g.setColor(col);
		g.fillPolygon(xs, ys, 4);
		g.setColor(new Color(255, 255, 255, 140));
		g.fillPolygon(new int[] { x, x + sz * 9 / 20, x, x - sz * 9 / 20 }, new int[] { y - sz, y - sz / 10, y, y - sz / 10 }, 4);
		g.setColor(new Color(0, 0, 0, 140));
		g.drawPolygon(xs, ys, 4);
	}

	private void renderChoices(Graphics2D g, List<String> choices) {
		g.setColor(new Color(0, 0, 0, 180));
		g.fillRect(0, 0, Config.W, Config.H);
		if (coreMode)
			Ui.centered(g, "CHỌN LÕI  (" + (run.corePicked + 1) + "/" + Upgrades.CORE_LEVELS.length + ")", Config.W / 2, 110,
					Assets.ui(Font.BOLD, 46), new Color(125, 243, 255));
		else
			Ui.centered(g, Upgrades.extraLevel(run) ? "CHỌN VŨ KHÍ PHỤ" : "LÊN CẤP!  Cấp " + (run.level - run.pending + 1), Config.W / 2, 110, Assets.ui(Font.BOLD, 46), Ui.GOLD);
		if (!coreMode) {
			String hint = Upgrades.extraLevel(run) ? "Chọn một vai trò · Đổi thẻ để xem ba món còn lại"
					: "Chính  " + Upgrades.ALL.get(run.weapon).name + "   ·   Nội tại  " + Upgrades.count(run, Upgrades.Kind.PASSIVE) + "/5";
			Ui.centered(g, hint, Config.W / 2, 136, Assets.ui(Font.BOLD, 16), new Color(0x8df2ce));
		}
		int CH = coreMode ? CARD_H_CORE : CARD_H_SKILL;
		for (int i = 0; i < choices.size(); i++) {
			String k = choices.get(i);
			int x = cardX(i, choices.size()), cx = x + CARD_W / 2;
			if (coreMode) {
				renderCoreCard(g, x, i, k, cx, CH);
				continue;
			}
			Upgrades.Upg u = Upgrades.ALL.get(k);
			boolean evo = u.kind == Upgrades.Kind.EVO;
			int lv = Upgrades.lv(run, k);
			Ui.panel(g, x, CARD_Y, CARD_W, CH);
			if (evo) {
				g.setColor(new Color(255, 120, 255, 30));
				g.fillRect(x + 6, CARD_Y + 6, CARD_W - 12, CH - 12);
			}
			if (i == sel || evo) {
				g.setColor(evo ? new Color(255, 150, 255) : Ui.GOLD);
				g.setStroke(new java.awt.BasicStroke(i == sel ? 4 : 2));
				g.drawRect(x - 3, CARD_Y - 3, CARD_W + 6, CH + 6);
				g.setStroke(new java.awt.BasicStroke(1));
			}
			BufferedImage ic = Upgrades.icon(k, 72);
			g.drawImage(ic, cx - ic.getWidth() / 2, CARD_Y + 20, null);
			Ui.centered(g, u.name, cx, CARD_Y + 128, Assets.ui(Font.BOLD, 25), evo ? new Color(255, 200, 255) : Color.WHITE);
			String tag = evo ? "★ TIẾN HOÁ ★" : u.kind == Upgrades.Kind.WEAPON ? "Vũ khí chính" : u.kind == Upgrades.Kind.EFFECT ? "Phụ · " + Upgrades.role(k) : u.kind == Upgrades.Kind.PASSIVE ? "Nội tại" : "Phần thưởng";
			String lvl = u.kind == Upgrades.Kind.EXTRA || evo ? "" : lv == 0 ? "" : "Cấp " + lv + " → " + (lv + 1);
			boolean isNew = lv == 0 && u.kind != Upgrades.Kind.EXTRA && !evo;
			Ui.centered(g, tag + (lvl.isEmpty() ? "" : "  ·  " + lvl), cx, CARD_Y + 156, Assets.ui(Font.BOLD, 17),
					evo ? new Color(255, 150, 255) : isNew ? new Color(120, 255, 140) : new Color(255, 220, 120));
			String desc = evo ? u.desc[0] : Upgrades.nextDesc(run, k);
			int y = wrap(g, desc, cx, CARD_Y + 188, 260, Assets.ui(Font.PLAIN, 17), new Color(220, 220, 235), 22);
			y = Math.max(y, CARD_Y + 232) + 6;
			g.setColor(new Color(255, 255, 255, 46));
			g.fillRect(x + 24, y - 14, CARD_W - 48, 1);
			for (String ln : Upgrades.statLines(run, k)) {
				int width = g.getFontMetrics(Assets.ui(Font.BOLD, 16)).stringWidth(ln);
				int size = Math.min(16, 16 * 272 / Math.max(1, width));
				Ui.centered(g, ln, cx, y + 6, Assets.ui(Font.BOLD, size), new Color(150, 230, 255));
				y += 22;
			}
			String hint = Upgrades.evoHint(run, k);
			if (!hint.isEmpty())
				wrap(g, hint, cx, CARD_Y + CH - 58, 262, Assets.ui(Font.PLAIN, 14), new Color(255, 190, 255), 18);
			Ui.centered(g, String.valueOf(i + 1), cx, CARD_Y + CH - 14, Assets.pixel(20), new Color(150, 150, 170));
		}
		Ui.centered(g, "Chọn: phím 1 / 2 / 3, mũi tên + Enter, hoặc bấm chuột  ·  H: sổ tay công thức", Config.W / 2, 602,
				Assets.ui(Font.PLAIN, 19), new Color(200, 200, 215));
		g.setColor(new Color(18, 16, 28, 225));
		if (!coreMode) {
			g.fillRoundRect(btnReroll.x, btnReroll.y, btnReroll.width, btnReroll.height, 12, 12);
			g.setColor(run.rerolls > 0 && !noAlternatives ? Ui.GOLD : Ui.EDGE);
			g.drawRoundRect(btnReroll.x, btnReroll.y, btnReroll.width, btnReroll.height, 12, 12);
			String label = noAlternatives ? "Không còn thẻ khác" : "Đổi thẻ (R) · " + run.rerolls;
			Ui.centered(g, label, btnReroll.x + btnReroll.width / 2, btnReroll.y + 31, Assets.ui(Font.BOLD, 20), Color.WHITE);
			g.setColor(new Color(18, 16, 28, 225));
		}
		g.fillRoundRect(btnCodexLv.x, btnCodexLv.y, btnCodexLv.width, btnCodexLv.height, 12, 12);
		g.setColor(Ui.EDGE);
		g.drawRoundRect(btnCodexLv.x, btnCodexLv.y, btnCodexLv.width, btnCodexLv.height, 12, 12);
		Ui.centered(g, "Sổ tay (H)", Config.W / 2, btnCodexLv.y + 31, Assets.ui(Font.BOLD, 22), Color.WHITE);
	}

	/** Thẻ LÕI kiểu TFT: dải phẩm cấp Bạc / Vàng / Kim cương. */
	private void renderCoreCard(Graphics2D g, int x, int i, String k, int cx, int CH) {
		int tier = tiers[i], O = 34;
		Upgrades.Core c = Upgrades.CORES.get(k);
		Color main = tier == 2 ? Color.getHSBColor((float) (((System.currentTimeMillis() / 1000.0) * 90 + i * 70) % 360 / 360.0), 0.55f, 1f)
				: Upgrades.TIER_MAIN[tier];
		Color dark = Upgrades.TIER_DARK[tier];
		Ui.panel(g, x, CARD_Y, CARD_W, CH);
		g.setPaint(new java.awt.GradientPaint(0, CARD_Y, new Color(main.getRed(), main.getGreen(), main.getBlue(), 80), 0, CARD_Y + CH,
				new Color(main.getRed(), main.getGreen(), main.getBlue(), 0)));
		g.fillRect(x + 4, CARD_Y + 4, CARD_W - 8, CH - 8);
		g.setPaint(new java.awt.LinearGradientPaint(x, 0, x + CARD_W, 0, new float[] { 0, 0.5f, 1 }, new Color[] { dark, main, dark }));
		g.fillRect(x + 4, CARD_Y + 4, CARD_W - 8, 30);
		g.setPaint(null);
		gem(g, x + 28, CARD_Y + 19, 9, main);
		gem(g, x + CARD_W - 28, CARD_Y + 19, 9, main);
		Ui.centered(g, Upgrades.TIER_NAME[tier], cx, CARD_Y + 26, Assets.ui(Font.BOLD, 19),
				tier == 1 ? new Color(0x3a, 0x24, 0) : tier == 0 ? new Color(0x1d, 0x22, 0x30) : new Color(0x06, 0x22, 0x3a));
		g.setColor(main);
		g.setStroke(new java.awt.BasicStroke(i == sel ? 5 : 3));
		g.drawRect(x - 3, CARD_Y - 3, CARD_W + 6, CH + 6);
		if (i == sel) {
			g.setColor(Color.WHITE);
			g.setStroke(new java.awt.BasicStroke(1.5f));
			g.drawRect(x - 7, CARD_Y - 7, CARD_W + 14, CH + 14);
		}
		g.setStroke(new java.awt.BasicStroke(1));
		BufferedImage ic = Upgrades.coreIcon(k, 72);
		g.drawImage(ic, cx - ic.getWidth() / 2, CARD_Y + 20 + O, null);
		Ui.centered(g, c.name, cx, CARD_Y + 128 + O, Assets.ui(Font.BOLD, 25), Color.WHITE);
		Ui.centered(g, "LÕI", cx, CARD_Y + 156 + O, Assets.ui(Font.BOLD, 16), main);
		wrap(g, c.desc(c.val(tier)), cx, CARD_Y + 192 + O, 260, Assets.ui(Font.PLAIN, 18), new Color(230, 230, 245), 24);
		int y0 = CARD_Y + CH - 96;
		g.setColor(new Color(255, 255, 255, 46));
		g.fillRect(x + 24, y0 - 12, CARD_W - 48, 1);
		for (int t = 0; t < 3; t++) {
			boolean on = t == tier;
			Ui.centered(g, Upgrades.TIER_NAME[t] + ": " + c.val(t), cx, y0 + 8 + t * 22, Assets.ui(on ? Font.BOLD : Font.PLAIN, on ? 16 : 14),
					on ? Upgrades.TIER_MAIN[t] : new Color(130, 130, 150));
		}
		Ui.centered(g, String.valueOf(i + 1), cx, CARD_Y + CH - 12, Assets.pixel(20), new Color(150, 150, 170));
	}

	/** Khói + rung + tiếng khi cổng mở/đóng. */
	private void gateFx(Gate... gates) {
		for (Gate gt : gates) {
			double[] q = gt.inner(0.35);
			for (int k = 0; k < 1; k++) {
				double ox = gt.vertical() ? 0 : (k - 0) * Level.T, oy = gt.vertical() ? (k - 0) * Level.T : 0;
				world.effect(Effect.Kind.SMOKE, q[0] + ox, q[1] + oy);
			}
		}
		world.shake = 10;
		Audio.play("bounce");
	}

	/** Số quái đã xuất hiện trong đợt hiện tại (dùng tính 70%). */
	private int waveTotal;

	/** Đợt xong khi đã diệt >= 70% quái (boss, nếu có, phải chết hẳn). */
	private boolean waveDone() {
		if (world.boss() != null)
			return false;
		return world.liveMobs() <= (int) Math.floor(waveTotal * 0.3);
	}

	private void startWave(int i) {
		wave = i;
		state = State.FIGHT;
		stateTicks = 0;
		boolean last = i == def.waves.length - 1;
		int count = (int) Math.round(def.waves[i] * WAVE_MUL[Math.min(WAVE_MUL.length - 1, run.stage)]); // đông dần theo ải: x1,35 ở ải 1 tới x4,5 ở ải 7
		Audio.play("alert");
		showBanner("Đợt " + (i + 1) + "/" + def.waves.length, "", 90);

		// Bầy quái kéo ra từ bóng tối: chia nhiều đàn, mỗi đàn phần lớn cùng một loại,
		// xuất hiện ngoài vùng sáng quanh người chơi rồi đồng loạt dồn tới.
		double px0 = world.player.x, py0 = world.player.y;
		List<double[]> all = new ArrayList<double[]>();
		for (int[] c : LevelGenerator.openCells(world.level))
			all.add(new double[] { c[0] * Level.T + Level.T / 2.0, c[1] * Level.T + Level.T / 2.0 });
		List<double[]> ring = new ArrayList<double[]>();
		for (double[] c : all) {
			double d = Math.hypot(c[0] - px0, c[1] - py0);
			if (d >= 560 && d <= 820)
				ring.add(c);
		}
		if (ring.size() < 60) {
			ring.clear();
			for (double[] c : all)
				if (Math.hypot(c[0] - px0, c[1] - py0) >= 300)
					ring.add(c);
		}
		Collections.shuffle(ring, world.rnd);
		int size = 14, nPacks = Math.max(1, (int) Math.ceil(count / (double) size));
		List<double[]> centers = new ArrayList<double[]>();
		for (double[] c : ring) {
			if (centers.size() >= nPacks)
				break;
			boolean far = true;
			for (double[] o : centers)
				if (Math.hypot(o[0] - c[0], o[1] - c[1]) <= 220)
					far = false;
			if (far)
				centers.add(c);
		}
		for (double[] c : ring)
			if (centers.size() < nPacks)
				centers.add(c); // map chật: cho phép đàn gần nhau
		int left = count, pack = -1;
		for (double[] ctr : centers) {
			pack++;
			EnemyType packType = def.roster[world.rnd.nextInt(def.roster.length)];
			List<double[]> near = new ArrayList<double[]>();
			for (double[] c : all)
				if (Math.hypot(c[0] - ctr[0], c[1] - ctr[1]) < 120)
					near.add(c);
			Collections.shuffle(near, world.rnd);
			List<double[]> placed = new ArrayList<double[]>();
			for (double[] c : near) {
				if (left <= 0 || placed.size() >= (int) Math.ceil(count / (double) nPacks))
					break;
				boolean close = false;
				for (double[] o : placed)
					if (Math.hypot(o[0] - c[0], o[1] - c[1]) < 26)
						close = true;
				if (close)
					continue;
				placed.add(c);
				left--;
				EnemyType t = world.rnd.nextDouble() < 0.75 ? packType : def.roster[world.rnd.nextInt(def.roster.length)];
				Enemy e = new Enemy(t, c[0], c[1]);
				e.hunt = true;
				e.applyStage(run.stage + 7 * run.loops);
				if (run.stage >= 1 && left == count - 1) e.promote(1 + (run.stage + wave - 1) % 5);
				e.spawnTimer = 36 + pack * 150; // các đàn kéo tới lần lượt, cách nhau 2,5 giây
				world.mobs.add(e);
			}
		}

		if (last && def.boss != Stages.Boss.NONE) {
			double bx = world.level.arenaC * Level.T, by = world.level.arenaR * Level.T;
			Mob boss = def.boss == Stages.Boss.GIANT_SLIME ? new GiantSlime(bx, by) : new RedSamurai(bx, by);
			boss.hp = boss.maxHp = (int) Math.round(boss.hp * (1 + run.loops * 0.5));
			world.mobs.add(boss);
			world.effect(Effect.Kind.SMOKE, bx, by);
			world.shake = 20;
			Audio.play("boss_roar");
			showBanner("TRÙM: " + boss.displayName(), "Hạ gục nó để mở cổng!", 150);
		}
		waveTotal = world.liveMobs();
	}

	private void waveCleared() {
		world.player.jutsu.stop();
		if (wave + 1 < def.waves.length) {
			state = State.BREAK;
			stateTicks = 0;
			Audio.play("stage_clear");
			return;
		}
		state = State.CLEARED;
		stateTicks = 0;
		world.level.exitOpen = true;
		world.xpVacuum = true;
		world.guide = true; // mũi tên nháy chỉ đường tới cổng ra
		gateFx(world.level.exit);
		Audio.play("stage_clear");
		int seconds = stageTicks / 60;
		int bonus = 150 + Math.max(0, 150 - seconds) * 3;
		run.score += bonus;
		showBanner("Cổng đã mở!", "Thưởng ải +" + bonus, 210);
	}

	private void nextStage() {
		run.hp = world.player.hp;
		if (run.stage >= Stages.COUNT - 1) {
			if (!run.endless) {
				Game.get().setScreen(new EndScreen(run, true));
				return;
			}
			run.nextLoop();
		} else run.stage++;
		buildStage();
	}

	@Override
	public void render(Graphics2D g) {
		world.render(g, Config.HUD_H);
		renderHud(g);
		renderBossBar(g);
		renderBanner(g);

		if (fade > 0) {
			g.setColor(new Color(0, 0, 0, Math.min(255, fade * 255 / 60)));
			g.fillRect(0, 0, Config.W, Config.H);
		}
		List<String> ch = choices;
		if (ch != null)
			renderChoices(g, ch);
		else if (shop != null) shop.render(g);
		if (paused) {
			g.setColor(new Color(0, 0, 0, 160));
			g.fillRect(0, 0, Config.W, Config.H);
			Ui.panel(g, 440, 250, 400, 220);
			Ui.centered(g, "TẠM DỪNG", Config.W / 2, 312, Assets.ui(Font.BOLD, 40), Ui.GOLD);
			Ui.centered(g, "P / Esc / Enter - Tiếp tục", Config.W / 2, 360, Assets.ui(Font.PLAIN, 20), Color.WHITE);
			Ui.centered(g, "H - Sổ tay nâng cấp", Config.W / 2, 395, Assets.ui(Font.PLAIN, 20), Color.WHITE);
			Ui.centered(g, "Backspace - Về menu chính", Config.W / 2, 430, Assets.ui(Font.PLAIN, 20), Color.WHITE);
		}
		if (codex != null)
			codex.render(g);
	}

	private void renderHud(Graphics2D g) {
		Player p = world.player;
		g.setColor(new Color(20, 16, 30));
		g.fillRect(0, 0, Config.W, Config.HUD_H);
		g.setColor(Ui.EDGE);
		g.fillRect(0, Config.HUD_H - 3, Config.W, 3);
		g.drawImage(face, 8, 2, null);

		g.drawImage(heart, 96, 12, null);
		Ui.bar(g, 130, 14, 280, 20, p.hp / (double) p.maxHp, new Color(215, 55, 55), new Color(70, 20, 25));
		Ui.shadowText(g, p.hp + "/" + p.maxHp, 140, 31, Assets.pixel(18), Color.WHITE);

		if (run.shield > 0) {
			Ui.bar(g, 130, 35, 280, 9, (double) run.shield / world.stats.guard, Color.CYAN, new Color(18, 53, 83));
			Ui.shadowText(g, "Khiên +" + run.shield, 420, 36, Assets.ui(Font.BOLD, 14), Color.CYAN);
		}
		Ui.bar(g, 130, 46, 280, 10, p.dashCooldownFraction(), new Color(80, 170, 255), new Color(20, 40, 70));
		Ui.bar(g, 18, 92, 180, 8, (double) run.energy / Jutsu.FULL, new Color(0x61ffdc), new Color(0x183544));
		Ui.shadowText(g, "Q  " + Jutsu.NAMES[run.skin] + (run.energy == Jutsu.FULL ? "  ✓" : "  " + run.energy * 100 / Jutsu.FULL + "%"),
				18, 119, Assets.ui(Font.BOLD, 16), run.energy == Jutsu.FULL ? new Color(0x61ffdc) : Color.WHITE);
		Ui.shadowText(g, "Lướt (Space)", 420, 56, Assets.ui(Font.PLAIN, 14), new Color(170, 210, 255));
		if (p.tripleTicks > 0) {
			Ui.bar(g, 130, 62, 280, 8, p.tripleTicks / 600.0, new Color(255, 215, 70), new Color(70, 55, 10));
			Ui.shadowText(g, "Phi tiêu x3", 420, 70, Assets.ui(Font.PLAIN, 14), new Color(255, 235, 140));
		}

		int cx = Config.W / 2 + 20;
		Ui.centered(g, (run.endless ? "∞ " + (run.loops + 1) + " · " : "") + "Ải " + (run.stage + 1) + "/" + Stages.COUNT + " · " + def.name, cx, 30,
				Assets.ui(Font.BOLD, 22), Color.WHITE);
		String w = wave < 0 ? "Chuẩn bị..." : "Đợt " + (wave + 1) + "/" + def.waves.length;
		String left = state == State.CLEARED ? "Đã dọn sạch!" : "Quái còn: " + world.liveMobs();
		Ui.centered(g, w + "  ·  " + left + "  ·  Cấp " + run.level, cx, 58, Assets.ui(Font.PLAIN, 18), new Color(210, 210, 225));
		// thanh kinh nghiệm
		Ui.bar(g, 96, 74, Config.W - 116, 6, run.xp / (double) Upgrades.xpNeed(run.level), new Color(90, 200, 255),
				new Color(20, 35, 60));
		// vũ khí và nội tại đang có
		int wx = 820, px = 820;
		for (java.util.Map.Entry<String, Integer> e : run.build.entrySet()) {
			Upgrades.Upg u = Upgrades.ALL.get(e.getKey());
			BufferedImage ic = Upgrades.icon(e.getKey(), 22);
			boolean isW = u.kind == Upgrades.Kind.WEAPON || u.kind == Upgrades.Kind.EFFECT;
			int x = isW ? wx : px, y = isW ? 6 : 38;
			g.setColor(new Color(0, 0, 0, 115));
			g.fillRect(x - 2, y - 2, 28, 28);
			g.drawImage(ic, x + (24 - ic.getWidth()) / 2, y + (24 - ic.getHeight()) / 2, null);
			Ui.shadowText(g, Upgrades.lvText(e.getValue()), x + 18, y + 26, Assets.pixel(13),
					e.getValue() >= Upgrades.EVO_LEVEL ? new Color(255, 200, 255) : Color.WHITE);
			if (isW)
				wx += 32;
			else
				px += 32;
		}

		int cxp = 900; // lõi đã chọn (viền theo phẩm cấp)
		for (java.util.Map.Entry<String, Integer> e : run.cores.entrySet()) {
			BufferedImage ic = Upgrades.coreIcon(e.getKey(), 20);
			g.setColor(Upgrades.TIER_MAIN[e.getValue()]);
			g.fillRect(cxp - 3, 5, 30, 30);
			g.setColor(new Color(0, 0, 0, 150));
			g.fillRect(cxp - 1, 7, 26, 26);
			g.drawImage(ic, cxp + (24 - ic.getWidth()) / 2, 8 + (24 - ic.getHeight()) / 2, null);
			cxp += 36;
		}
		Ui.rightAligned(g, String.valueOf(run.score), Config.W - 20, 36, Assets.pixel(34), Ui.GOLD);
		Ui.rightAligned(g, "Vàng " + run.coins + "   Hạ " + run.kills, Config.W - 20, 62, Assets.ui(Font.PLAIN, 16),
				new Color(210, 210, 225));
		if (Audio.isMuted())
			Ui.rightAligned(g, "Tắt tiếng (M)", Config.W - 20, 76, Assets.ui(Font.PLAIN, 12), new Color(255, 160, 160));
	}

	private void renderBossBar(Graphics2D g) {
		Mob boss = world.boss();
		if (boss == null)
			return;
		int w = 640, x = (Config.W - w) / 2, y = Config.HUD_H + 56;
		Ui.bar(g, x, y, w, 16, boss.hp / (double) boss.maxHp, new Color(190, 40, 60), new Color(50, 14, 20));
		Ui.centered(g, boss.displayName(), Config.W / 2, y - 4, Assets.ui(Font.BOLD, 18), Color.WHITE);
	}

	private void renderBanner(Graphics2D g) {
		if (bannerTicks <= 0)
			return;
		int a = Math.min(255, bannerTicks * 8);
		g.setColor(new Color(0, 0, 0, a * 130 / 255));
		g.fillRect(0, 250, Config.W, 130);
		Color c = new Color(255, 214, 90, a);
		g.setFont(Assets.ui(Font.BOLD, 46));
		int w = g.getFontMetrics().stringWidth(banner);
		g.setColor(new Color(0, 0, 0, a));
		g.drawString(banner, (Config.W - w) / 2 + 2, 322);
		g.setColor(c);
		g.drawString(banner, (Config.W - w) / 2, 320);
		if (!bannerSub.isEmpty()) {
			g.setFont(Assets.ui(Font.PLAIN, 22));
			int sw = g.getFontMetrics().stringWidth(bannerSub);
			g.setColor(new Color(255, 255, 255, a));
			g.drawString(bannerSub, (Config.W - sw) / 2, 360);
		}
	}
}
