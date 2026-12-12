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
		Level lv = new Level();
		Random rnd = new Random(seed);
		int C = lv.cols, R = lv.rows;
		// cổng vào / cổng ra ở hàng ngẫu nhiên: người chơi phải tự mò tìm lối ra trong bóng tối
		lv.startR = 6 + rnd.nextInt(R - 12);
		lv.exitR0 = 6 + rnd.nextInt(R - 14);
		lv.exitR1 = lv.exitR0 + 3;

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

		// 2. Vùng luôn trống: chỗ xuất phát, chỗ cổng ra, đấu trường
		clear(solid, 1, lv.startR - 3, 6, lv.startR + 3);
		clear(solid, C - 7, lv.exitR0 - 2, C - 2, lv.exitR1 + 2);
		if (arena)
			clear(solid, 28, 12, 52, 31);

		// 3. Đào đường nối xuất phát -> cổng nếu bị chặn
		if (!reachable(solid, lv.startC, lv.startR, C - 3, lv.exitR0 + 1))
			carve(solid, rnd, lv.startC, lv.startR, C - 3, lv.exitR0 + 1);

		if (arena && !reachable(solid, lv.startC, lv.startR, lv.arenaC, lv.arenaR))
			carve(solid, rnd, lv.startC, lv.startR, lv.arenaC, lv.arenaR);

		// 4. Lấp các ô trống không với tới được
		boolean[][] seen = flood(solid, lv.startC, lv.startR);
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
				boolean isExit = c == lv.exitC && r >= lv.exitR0 && r <= lv.exitR1;
				boolean border = !isExit && (c == 0 || r == 0 || c == C - 1 || r == R - 1);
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
				if (solid[c][r] && !used[c][r])
					g.drawImage(pick(th.obstacles, rnd, 0.0), c * Level.T, r * Level.T, null);

		// 6. Nhiệt (dung nham) và trang trí trên ô trống không nằm trong vùng an toàn
		for (int c = 1; c < C - 1; c++)
			for (int r = 1; r < R - 1; r++) {
				if (lv.type[c][r] != Level.GROUND)
					continue;
				boolean safe = c <= 6 || c >= C - 7 || (arena && c >= 28 && c <= 52 && r >= 12 && r <= 31);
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
	public static List<int[]> openCells(Level lv, int minColFromStart) {
		List<int[]> out = new ArrayList<int[]>();
		for (int c = 1; c < lv.cols - 1; c++)
			for (int r = 1; r < lv.rows - 1; r++)
				if (lv.type[c][r] == Level.GROUND && c >= lv.startC + minColFromStart && c <= lv.cols - 3)
					out.add(new int[] { c, r });
		return out;
	}
}
