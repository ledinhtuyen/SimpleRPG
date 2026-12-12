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
import game.entity.Player;
import game.entity.RedSamurai;
import game.entity.World;
import game.gfx.Assets;
import game.world.Level;
import game.world.LevelGenerator;
import game.world.Stages;
import game.world.Stages.StageDef;

/** Màn chơi chính: điều phối các đợt quái, trùm, cổng ra và HUD. */
public class PlayScreen extends Screen {
	private enum State {
		INTRO, FIGHT, BREAK, CLEARED, FADEOUT
	}

	private final Run run;
	private StageDef def;
	private World world;
	private State state;
	private int wave;
	private int stateTicks;
	private int stageTicks;
	private boolean paused;
	private int fade; // 0..60
	private String banner = "";
	private String bannerSub = "";
	private int bannerTicks;
	private BufferedImage face;
	private BufferedImage heart;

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
		Level lv = LevelGenerator.generate(def.theme, run.stage * 7919L + 13, Stages.hasArena(run.stage));
		world = new World(lv, run);
		if (run.stage > 0)
			run.hp = Math.min(Player.MAX_HP, run.hp + 30);
		world.player = new Player(run.skin, run.hp, lv.startX(), lv.startY());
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
		if (paused) {
			if (in.pausePressed() || in.confirmPressed()) {
				paused = false;
				Audio.play("accept");
			} else if (in.wasPressed(KeyEvent.VK_Q)) {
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
		world.update();

		Player p = world.player;
		if (p.dead) {
			if (p.deathTicks > 80) {
				run.hp = Player.MAX_HP;
				Game.get().setScreen(new EndScreen(run, false));
			}
			return;
		}

		switch (state) {
		case INTRO:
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
			if (p.x > world.level.exitC * Level.T + 6) {
				state = State.FADEOUT;
				stateTicks = 0;
				world.level.exitOpen = false; // cổng đóng sập lại sau lưng
				gateFx();
			}
			break;
		case FADEOUT:
			fade = Math.min(60, stateTicks * 2);
			if (stateTicks >= 30)
				nextStage();
			break;
		}
	}

	/** Khói + rung + tiếng khi cổng mở/đóng. */
	private void gateFx() {
		Level lv = world.level;
		double x = lv.exitC * Level.T + Level.T / 2.0;
		for (int r = lv.exitR0; r <= lv.exitR1; r += 2)
			world.effect(Effect.Kind.SMOKE, x - 10, (r + 0.5) * Level.T);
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
		int count = def.waves[i];
		Audio.play("alert");
		showBanner("Đợt " + (i + 1) + "/" + def.waves.length, "", 90);

		List<int[]> cells = LevelGenerator.openCells(world.level, 8);
		Collections.shuffle(cells, world.rnd);
		List<double[]> placed = new ArrayList<double[]>();
		for (int[] c : cells) {
			if (placed.size() >= count)
				break;
			double px = c[0] * Level.T + Level.T / 2.0, py = c[1] * Level.T + Level.T / 2.0;
			if (Math.hypot(px - world.player.x, py - world.player.y) < 280)
				continue;
			boolean close = false;
			for (double[] o : placed)
				if (Math.hypot(o[0] - px, o[1] - py) < 70)
					close = true;
			if (close)
				continue;
			placed.add(new double[] { px, py });
			EnemyType t = def.roster[world.rnd.nextInt(def.roster.length)];
			Enemy e = new Enemy(t, px, py);
			world.mobs.add(e);
			world.effect(Effect.Kind.SMOKE, px, py);
		}

		if (last && def.boss != Stages.Boss.NONE) {
			double bx = 27 * Level.T, by = 10 * Level.T;
			Mob boss = def.boss == Stages.Boss.GIANT_SLIME ? new GiantSlime(bx, by) : new RedSamurai(bx, by);
			world.mobs.add(boss);
			world.effect(Effect.Kind.SMOKE, bx, by);
			world.shake = 20;
			Audio.play("boss_roar");
			showBanner("TRÙM: " + boss.displayName(), "Hạ gục nó để mở cổng!", 150);
		}
		waveTotal = world.liveMobs();
	}

	private void waveCleared() {
		if (wave + 1 < def.waves.length) {
			state = State.BREAK;
			stateTicks = 0;
			Audio.play("stage_clear");
			return;
		}
		state = State.CLEARED;
		stateTicks = 0;
		world.level.exitOpen = true;
		gateFx();
		Audio.play("stage_clear");
		int seconds = stageTicks / 60;
		int bonus = 150 + Math.max(0, 150 - seconds) * 3;
		run.score += bonus;
		showBanner("Cổng đã mở!", "Thưởng ải +" + bonus + "  -  chạy sang phải  >>", 210);
	}

	private void nextStage() {
		run.hp = world.player.hp;
		if (run.stage >= Stages.COUNT - 1) {
			Game.get().setScreen(new EndScreen(run, true));
			return;
		}
		run.stage++;
		buildStage();
	}

	@Override
	public void render(Graphics2D g) {
		world.render(g, Config.HUD_H);
		renderHud(g);
		renderBossBar(g);
		renderBanner(g);

		if (state == State.CLEARED && (stateTicks / 25) % 2 == 0) {
			Ui.shadowText(g, ">>", Config.W - 70, Config.HUD_H + 10 * Level.T + 8, Assets.pixel(40), Ui.GOLD);
		}
		if (fade > 0) {
			g.setColor(new Color(0, 0, 0, Math.min(255, fade * 255 / 60)));
			g.fillRect(0, 0, Config.W, Config.H);
		}
		if (paused) {
			g.setColor(new Color(0, 0, 0, 160));
			g.fillRect(0, 0, Config.W, Config.H);
			Ui.panel(g, 440, 250, 400, 190);
			Ui.centered(g, "TẠM DỪNG", Config.W / 2, 312, Assets.ui(Font.BOLD, 40), Ui.GOLD);
			Ui.centered(g, "P / Esc / Enter - Tiếp tục", Config.W / 2, 360, Assets.ui(Font.PLAIN, 20), Color.WHITE);
			Ui.centered(g, "Q - Về menu chính", Config.W / 2, 395, Assets.ui(Font.PLAIN, 20), Color.WHITE);
		}
	}

	private void renderHud(Graphics2D g) {
		Player p = world.player;
		g.setColor(new Color(20, 16, 30));
		g.fillRect(0, 0, Config.W, Config.HUD_H);
		g.setColor(Ui.EDGE);
		g.fillRect(0, Config.HUD_H - 3, Config.W, 3);
		g.drawImage(face, 8, 2, null);

		g.drawImage(heart, 96, 12, null);
		Ui.bar(g, 130, 14, 280, 20, p.hp / (double) Player.MAX_HP, new Color(215, 55, 55), new Color(70, 20, 25));
		Ui.shadowText(g, p.hp + "/" + Player.MAX_HP, 140, 31, Assets.pixel(18), Color.WHITE);

		Ui.bar(g, 130, 46, 280, 10, p.dashCooldownFraction(), new Color(80, 170, 255), new Color(20, 40, 70));
		Ui.shadowText(g, "Lướt (Space)", 420, 56, Assets.ui(Font.PLAIN, 14), new Color(170, 210, 255));
		if (p.tripleTicks > 0) {
			Ui.bar(g, 130, 62, 280, 8, p.tripleTicks / 600.0, new Color(255, 215, 70), new Color(70, 55, 10));
			Ui.shadowText(g, "Phi tiêu x3", 420, 70, Assets.ui(Font.PLAIN, 14), new Color(255, 235, 140));
		}

		int cx = Config.W / 2 + 20;
		Ui.centered(g, "Ải " + (run.stage + 1) + "/" + Stages.COUNT + " · " + def.name, cx, 30,
				Assets.ui(Font.BOLD, 22), Color.WHITE);
		String w = wave < 0 ? "Chuẩn bị..." : "Đợt " + (wave + 1) + "/" + def.waves.length;
		String left = state == State.CLEARED ? "Đã dọn sạch!" : "Quái còn: " + world.liveMobs();
		Ui.centered(g, w + "  ·  " + left, cx, 58, Assets.ui(Font.PLAIN, 18), new Color(210, 210, 225));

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
