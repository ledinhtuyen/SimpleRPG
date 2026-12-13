package game.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Lưu điểm cao nhất vào file highscore.txt cạnh thư mục chạy game. */
public class HighScore {
	private static final Path FILE = Paths.get("highscore.txt");

	public static int load() {
		try {
			return Integer.parseInt(new String(Files.readAllBytes(FILE), StandardCharsets.UTF_8).trim());
		} catch (IOException | NumberFormatException e) {
			return 0;
		}
	}

	public static void save(int score) {
		try {
			Files.write(FILE, String.valueOf(score).getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			// Không lưu được thì bỏ qua, không ảnh hưởng gameplay
		}
	}
}
