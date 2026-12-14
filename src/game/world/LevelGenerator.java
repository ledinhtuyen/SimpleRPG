package game.world;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;


/** Sinh bản đồ ngẫu nhiên (cố định theo seed) bằng automata tế bào, đảm bảo luôn đi được tới cổng. */
public class LevelGenerator {

	public static Level generate(Theme th, long seed, boolean arena) {
		return generate(th, seed, arena, null);
	}

	/** prev: {tường, vị trí} cổng ra của ải trước (null nếu là ải đầu). */
	public static Level generate(Theme th, long seed, boolean arena, int[] prev) {
		Level lv = new Level();
		Random rnd = new Random(seed);
		int C = lv.cols, R = lv.rows;
		// Cổng VÀO ở tường đối diện cổng RA của ải trước (cùng vị trí dọc tường) để có cảm giác sang map mới
		int es, ea;
		if (prev != null) {
			es = Gate.OPP[prev[0]];
			ea = Math.min(prev[1], (es < 2 ? R : C) - 9);
		} else {
			es = rnd.nextInt(4);
			ea = 5 + rnd.nextInt((es < 2 ? R : C) - 13);
		}
		Gate entry = new Gate(es, ea), exit = null;
		// Hai cổng cách nhau ít nhất nửa chiều rộng bản đồ.
		for (int i = 0; i < 80 && exit == null; i++) {
			int xs = rnd.nextInt(4);
			Gate g2 = new Gate(xs, 5 + rnd.nextInt((xs < 2 ? R : C) - 13));
			if (Math.hypot(g2.cx() - entry.cx(), g2.cy() - entry.cy()) / Level.T >= C / 2.0)
				exit = g2;
		}
		if (exit == null) {
			int xs = Gate.OPP[es];
			exit = new Gate(xs, 5 + rnd.nextInt((xs < 2 ? R : C) - 13));
		}
		lv.entry = entry;
		lv.exit = exit;
		lv.dark = th.dark;
		lv.fireflies = th.fireflies;

		// 1. Rải ngẫu nhiên, làm mịn bằng automata
		boolean[][] solid = new boolean[C][R];
		double dens = arena ? th.obstacleDensity * 0.8 : th.obstacleDensity;
		for (int c = 1; c < C - 1; c++)
			for (int r = 1; r < R - 1; r++)
				solid[c][r] = rnd.nextDouble() < dens;
		for (int it = 0; it < 3; it++) {
			boolean[][] n = new boolean[C][R];
			for (int c = 1; c < C - 1; c++)
				for (int r = 1; r < R - 1; r++) {
					int k = 0;
					for (int dc = -1; dc <= 1; dc++)
						for (int dr = -1; dr <= 1; dr++)
							if ((dc != 0 || dr != 0) && solid[c + dc][r + dr])
								k++;
					n[c][r] = solid[c][r] ? k >= 3 : k >= 5;
				}
			solid = n;
		}

		// Ba lớp thành có cửa lệch nhau. Vẫn kiểm tra đường đi sau khi dựng tường.
		if (th.ramparts) {
			for (int i = 1; i <= 3; i++) {
				int c = C * i / 4, gap = (i == 2 ? 8 : R - 9) + rnd.nextInt(5) - 2;
				for (int r = 3; r < R - 3; r++) solid[c][r] = Math.abs(r - gap) > 2;
				clear(solid, c - 2, gap - 2, c + 2, gap + 2);
			}
		}

		// 2. Vùng luôn trống: chỗ xuất phát, chỗ cổng ra, đấu trường
		clearGate(solid, entry);
		clearGate(solid, exit);
		int left = lv.arenaC - 12, right = lv.arenaC + 12, top = lv.arenaR - 10, bottom = lv.arenaR + 9;
		if (arena)
			clear(solid, left, top, right, bottom);

		// 3. Đào đường nối cổng vào -> cổng ra nếu bị chặn
		int[] ei = entry.innerCell(), xi = exit.innerCell();
		if (!reachable(solid, ei[0], ei[1], xi[0], xi[1]))
			carve(solid, rnd, ei[0], ei[1], xi[0], xi[1]);
		if (arena && !reachable(solid, ei[0], ei[1], lv.arenaC, lv.arenaR))
			carve(solid, rnd, ei[0], ei[1], lv.arenaC, lv.arenaR);

		// 4. Lấp các ô trống không với tới được
		boolean[][] seen = flood(solid, ei[0], ei[1]);
		for (int c = 1; c < C - 1; c++)
			for (int r = 1; r < R - 1; r++)
				if (!solid[c][r] && !seen[c][r])
					solid[c][r] = true;

		// 5. Điền loại ô + ảnh
		BufferedImage img = new BufferedImage(C * Level.T, R * Level.T, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		boolean[][] used = new boolean[C][R];
		for (int c = 0; c < C; c++)
			for (int r = 0; r < R; r++) {
				boolean isGate = entry.contains(c, r) || exit.contains(c, r);
				boolean border = !isGate && (c == 0 || r == 0 || c == C - 1 || r == R - 1);
				g.drawImage(pick(th.ground, rnd, th.variantChance), c * Level.T, r * Level.T, null);
				if (border)
					lv.type[c][r] = Level.WALL;
				else if (solid[c][r])
					lv.type[c][r] = Level.OBSTACLE;
			}
		// Viền tường
		for (int c = 0; c < C; c++)
			for (int r = 0; r < R; r++)
				if (lv.type[c][r] == Level.WALL)
					g.drawImage(th.wall, c * Level.T, r * Level.T, null);
		// Vật cản: ưu tiên ghép khối 2x2 thành cây/tảng đá lớn, phần lẻ dùng vật 1x1
		for (int c = 1; c < C - 2; c++)
			for (int r = 1; r < R - 2; r++) {
				if (th.big.length == 0 || used[c][r])
					continue;
				if (solid[c][r] && solid[c + 1][r] && solid[c][r + 1] && solid[c + 1][r + 1] && !used[c + 1][r]
						&& !used[c][r + 1] && !used[c + 1][r + 1] && rnd.nextDouble() < 0.8) {
					g.drawImage(th.big[rnd.nextInt(th.big.length)], c * Level.T, r * Level.T, null);
					used[c][r] = used[c + 1][r] = used[c][r + 1] = used[c + 1][r + 1] = true;
				}
			}
		for (int c = 1; c < C - 1; c++)
			for (int r = 1; r < R - 1; r++)
				if (solid[c][r] && !used[c][r]) {
					// hang động: khối đá đen, chỉ ô trên cùng (giáp nền) có viền nâu
					BufferedImage tile = th.rim != null ? (r > 0 && solid[c][r - 1] ? th.fill : th.rim)
							: pick(th.obstacles, rnd, 0.0);
					g.drawImage(tile, c * Level.T, r * Level.T, null);
				}

		// 6. Nhiệt (dung nham) và trang trí trên ô trống không nằm trong vùng an toàn
		for (int c = 1; c < C - 1; c++)
			for (int r = 1; r < R - 1; r++) {
				if (lv.type[c][r] != Level.GROUND)
					continue;
				boolean nearGate = Math.hypot(c - (entry.c0 + entry.c1) / 2.0, r - (entry.r0 + entry.r1) / 2.0) < 9
						|| Math.hypot(c - (exit.c0 + exit.c1) / 2.0, r - (exit.r0 + exit.r1) / 2.0) < 9;
				boolean safe = nearGate || (arena && c >= left && c <= right && r >= top && r <= bottom);
				if (!safe && th.hazard != null && rnd.nextDouble() < th.hazardDensity) {
					lv.type[c][r] = Level.HAZARD;
					g.drawImage(th.hazard, c * Level.T, r * Level.T, null);
				} else if (th.deco.length > 0 && rnd.nextDouble() < th.decoDensity) {
					g.drawImage(th.deco[rnd.nextInt(th.deco.length)], c * Level.T, r * Level.T, null);
				}
			}
		g.dispose();
		lv.image = img;
		lv.gateClosed = th.wall;
		return lv;
	}

	private static BufferedImage pick(BufferedImage[] a, Random rnd, double rareBias) {
		// Phần tử đầu là loại phổ biến nhất: chọn nó với xác suất (1 - rareBias)
		if (a.length == 1 || rnd.nextDouble() >= rareBias)
			return a[0];
		return a[1 + rnd.nextInt(a.length - 1)];
	}

	/** Chừa một vùng trống 6 ô trước cổng. */
	private static void clearGate(boolean[][] s, Gate gt) {
		int a = gt.a, C = s.length, R = s[0].length;
		if (gt.side == Gate.LEFT)
			clear(s, 1, a - 2, 6, a + 3);
		else if (gt.side == Gate.RIGHT)
			clear(s, C - 7, a - 2, C - 2, a + 3);
		else if (gt.side == Gate.TOP)
			clear(s, a - 2, 1, a + 3, 6);
		else
			clear(s, a - 2, R - 7, a + 3, R - 2);
	}

	private static void clear(boolean[][] s, int c0, int r0, int c1, int r1) {
		for (int c = Math.max(1, c0); c <= Math.min(s.length - 2, c1); c++)
			for (int r = Math.max(1, r0); r <= Math.min(s[0].length - 2, r1); r++)
				s[c][r] = false;
	}

	private static boolean[][] flood(boolean[][] s, int sc, int sr) {
		boolean[][] seen = new boolean[s.length][s[0].length];
		ArrayDeque<int[]> q = new ArrayDeque<int[]>();
		q.add(new int[] { sc, sr });
		seen[sc][sr] = true;
		int[] dc = { 1, -1, 0, 0 }, dr = { 0, 0, 1, -1 };
		while (!q.isEmpty()) {
			int[] p = q.poll();
			for (int i = 0; i < 4; i++) {
				int nc = p[0] + dc[i], nr = p[1] + dr[i];
				if (nc < 1 || nr < 1 || nc >= s.length - 1 || nr >= s[0].length - 1 || seen[nc][nr] || s[nc][nr])
					continue;
				seen[nc][nr] = true;
				q.add(new int[] { nc, nr });
			}
		}
		return seen;
	}

	private static boolean reachable(boolean[][] s, int sc, int sr, int tc, int tr) {
		return flood(s, sc, sr)[tc][tr];
	}

	/** Đường đi ngẫu nhiên có xu hướng về đích, rộng 3 ô, để đào thông. */
	private static void carve(boolean[][] s, Random rnd, int sc, int sr, int tc, int tr) {
		int c = sc, r = sr;
		while (c != tc || r != tr) {
			if (c != tc && (r == tr || rnd.nextInt(3) != 0))
				c += Integer.signum(tc - c);
			else
				r += Integer.signum(tr - r);
			clear(s, c - 1, r - 1, c + 1, r + 1);
		}
	}

	/** Danh sách ô trống đi được (cột,hàng) dùng để rải quái. */
	public static List<int[]> openCells(Level lv) {
		List<int[]> out = new ArrayList<int[]>();
		for (int c = 1; c < lv.cols - 1; c++)
			for (int r = 1; r < lv.rows - 1; r++)
				if (lv.type[c][r] == Level.GROUND)
					out.add(new int[] { c, r });
		return out;
	}
}
