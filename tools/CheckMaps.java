import game.gfx.Assets;
import game.world.*;
import java.util.ArrayDeque;
import java.util.Queue;

public class CheckMaps {
	public static void main(String[] args) {
		Assets.init();
		for (int seed = 0; seed < 10; seed++) {
			int[] prev = null;
			for (int i = 0; i < Stages.COUNT; i++) {
				boolean arena = Stages.hasArena(i);
				Level l = LevelGenerator.generate(Stages.get(i).theme, seed * 71 + i, arena, prev);
				prev = new int[]{l.exit.side, l.exit.a};
				assert l.cols == 60 && l.rows == 34;
				assert Math.hypot(l.entry.cx() - l.exit.cx(), l.entry.cy() - l.exit.cy()) >= 960;
				boolean[][] seen = new boolean[l.cols][l.rows];
				Queue<int[]> queue = new ArrayDeque<>();
				queue.add(l.entry.innerCell());
				while (!queue.isEmpty()) {
					int[] cell = queue.remove();
					int x = cell[0], y = cell[1];
					if (l.isSolidCell(x, y) || seen[x][y]) continue;
					seen[x][y] = true;
					queue.add(new int[]{x + 1, y});
					queue.add(new int[]{x - 1, y});
					queue.add(new int[]{x, y + 1});
					queue.add(new int[]{x, y - 1});
				}
				int[] exit = l.exit.innerCell();
				assert seen[exit[0]][exit[1]] : "stage " + i + ", seed " + seed;
				if (arena) for (int x = 18; x <= 42; x++) for (int y = 7; y <= 26; y++)
					assert seen[x][y] && l.type[x][y] == Level.GROUND;
			}
		}
		System.out.println("OK: đường tới cổng và đấu trường trên 100 bản đồ");
	}
}
