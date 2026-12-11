package game.gfx;

import java.awt.image.BufferedImage;

/** Hoạt ảnh theo thời gian (đếm theo tick 60 UPS). */
public class Anim {
	private final BufferedImage[] frames;
	private final int ticksPerFrame;
	private final boolean loop;
	private int tick;

	public Anim(BufferedImage[] frames, int ticksPerFrame, boolean loop) {
		this.frames = frames;
		this.ticksPerFrame = Math.max(1, ticksPerFrame);
		this.loop = loop;
	}

	public void update() {
		tick++;
	}

	public void reset() {
		tick = 0;
	}

	public int index() {
		int i = tick / ticksPerFrame;
		return loop ? i % frames.length : Math.min(i, frames.length - 1);
	}

	public BufferedImage frame() {
		return frames[index()];
	}

	public boolean finished() {
		return !loop && tick / ticksPerFrame >= frames.length;
	}

	public int length() {
		return frames.length * ticksPerFrame;
	}
}
