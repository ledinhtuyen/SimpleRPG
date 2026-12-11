package game.audio;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;

/** SFX (nạp sẵn vào RAM) và nhạc nền lặp. Không có thiết bị âm thanh thì im lặng, không lỗi. */
public class Audio {
	private static final class Sfx {
		AudioFormat format;
		byte[] data;
	}

	private static final Map<String, Sfx> sfx = new HashMap<String, Sfx>();
	private static final AtomicInteger active = new AtomicInteger();
	private static boolean enabled = true;
	private static boolean muted = false;
	private static Clip music;
	private static String musicName;

	public static void init() {
		File dir = new File("res/audio/sfx");
		File[] files = dir.listFiles();
		if (files == null)
			return;
		for (File f : files) {
			if (!f.getName().endsWith(".wav"))
				continue;
			try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) {
				Sfx s = new Sfx();
				s.format = in.getFormat();
				s.data = readAll(in);
				sfx.put(f.getName().replace(".wav", ""), s);
			} catch (Exception e) {
				System.err.println("Không nạp được âm thanh " + f.getName() + ": " + e.getMessage());
			}
		}
	}

	private static byte[] readAll(AudioInputStream in) throws java.io.IOException {
		java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		int n;
		while ((n = in.read(buf)) > 0)
			out.write(buf, 0, n);
		return out.toByteArray();
	}

	public static void play(String name) {
		if (!enabled || muted)
			return;
		Sfx s = sfx.get(name);
		if (s == null || active.get() >= 12)
			return;
		try {
			final Clip c = AudioSystem.getClip();
			c.open(s.format, s.data, 0, s.data.length);
			setGain(c, -6f);
			active.incrementAndGet();
			c.addLineListener(new LineListener() {
				public void update(LineEvent e) {
					if (e.getType() == LineEvent.Type.STOP) {
						c.close();
						active.decrementAndGet();
					}
				}
			});
			c.start();
		} catch (Throwable t) {
			enabled = false; // máy không có thiết bị âm thanh
		}
	}

	public static void playMusic(String name) {
		if (name.equals(musicName) && music != null)
			return;
		stopMusic();
		musicName = name;
		if (!enabled)
			return;
		try {
			AudioInputStream in = AudioSystem.getAudioInputStream(new File("res/audio/music/" + name + ".wav"));
			Clip c = AudioSystem.getClip();
			c.open(in);
			setGain(c, -10f);
			c.loop(Clip.LOOP_CONTINUOUSLY);
			if (muted)
				c.stop();
			music = c;
		} catch (Throwable t) {
			enabled = false;
		}
	}

	public static void stopMusic() {
		if (music != null) {
			music.stop();
			music.close();
			music = null;
		}
		musicName = null;
	}

	public static void toggleMute() {
		muted = !muted;
		if (music != null) {
			if (muted)
				music.stop();
			else
				music.loop(Clip.LOOP_CONTINUOUSLY);
		}
	}

	public static boolean isMuted() {
		return muted;
	}

	private static void setGain(Clip c, float db) {
		try {
			FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
			g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
		} catch (IllegalArgumentException e) {
			// không hỗ trợ chỉnh âm lượng
		}
	}
}
