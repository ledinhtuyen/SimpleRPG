package game.core;

/** Hằng số kích thước của cửa sổ và bản đồ. */
public final class Config {
	public static final int W = 1280, H = 720;
	public static final int HUD_H = 80;
	public static final int TILE = 32, COLS = 80, ROWS = 44;
	/** Bán kính vùng sáng quanh nhân vật (px); ngoài ra là bóng tối. */
	public static final int FOG_R = 340;

	private Config() {
	}
}
