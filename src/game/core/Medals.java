package game.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;

/** Ba mốc độc lập, vẫn sử dụng được trong phiên nếu thư mục không ghi được. */
public final class Medals {
	private static final Path FILE = Paths.get("medals.dat");
	public static final int ELITE = 1, EVOLUTION = 2, VICTORY = 4;
	private static int bits;
	static {
		try {
			byte[] data = Files.readAllBytes(FILE);
			if (data.length == 1) bits = data[0] & 7;
		} catch (IOException ignored) {}
	}

	public static boolean has(int flag) { return (bits & flag) != 0; }

	public static void earn(int flag) {
		if (has(flag)) return;
		bits |= flag;
		try {
			Files.write(FILE, new byte[] {(byte) bits});
		} catch (IOException ignored) {}
	}
}
