package game.gfx;

import java.util.HashMap;
import java.util.Map;

/** Sinh tự động bởi tools/pvfx_import.py - thông số hiệu ứng từ PVFX Foundry (nerijs, CC0). */
final class VfxData {
	static final Map<String, int[]> INFO = new HashMap<String, int[]>();
	// {w, h, n, ms, px, py, loop}
	static {
		INFO.put("strike", new int[] { 96, 128, 18, 80, 38, 118, 0 });
		INFO.put("shuriken", new int[] { 36, 24, 8, 60, 22, 12, 1 });
		INFO.put("shuriken_hit", new int[] { 46, 48, 12, 60, 34, 18, 0 });
		INFO.put("fireball", new int[] { 72, 32, 6, 70, 58, 16, 1 });
		INFO.put("fireball_hit", new int[] { 64, 56, 13, 70, 42, 32, 0 });
		INFO.put("ice_shard", new int[] { 68, 32, 6, 70, 50, 16, 1 });
		INFO.put("ice_hit", new int[] { 70, 66, 14, 70, 48, 31, 0 });
		INFO.put("hit_spark", new int[] { 64, 64, 8, 80, 32, 32, 0 });
		INFO.put("sanctuary", new int[] { 132, 114, 40, 60, 66, 80, 1 });
		INFO.put("ring", new int[] { 120, 52, 16, 70, 60, 30, 0 });
		INFO.put("nova", new int[] { 128, 108, 25, 70, 64, 48, 0 });
		INFO.put("spin_slash", new int[] { 120, 72, 14, 60, 62, 38, 0 });
		INFO.put("thrust", new int[] { 72, 32, 10, 60, 12, 16, 0 });
		INFO.put("wave", new int[] { 84, 64, 14, 60, 14, 32, 0 });
	}
}
