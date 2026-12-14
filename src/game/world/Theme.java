package game.world;

import java.awt.image.BufferedImage;

/** Bộ tile của một ải: nền, vật cản, tường viền, trang trí và nhiệt (dung nham). */
public class Theme {
	public BufferedImage[] ground;
	public BufferedImage[] deco;
	/** Vật cản 1x1. */
	public BufferedImage[] obstacles;
	/** Vật cản 2x2 ô (cây to, tảng đá) - dùng khi có đủ khối 2x2 ô đặc. */
	public BufferedImage[] big = new BufferedImage[0];
	public BufferedImage wall;
	public BufferedImage hazard; // có thể null
	/** Hang động: khối đá đen, ô trên cùng (giáp nền) dùng rim, các ô còn lại dùng fill. */
	public BufferedImage rim, fill;
	/** Hang động: tầm nhìn bị giới hạn trong vòng sáng quanh nhân vật. */
	public boolean dark, fireflies, ramparts;
	public double obstacleDensity = 0.30;
	public double hazardDensity = 0;
	public double decoDensity = 0.07;
	/** Xác suất một ô nền dùng biến thể (ground[1..]) thay vì ô chính ground[0]. */
	public double variantChance = 0.35;
}
