import game.core.Run;
import game.entity.*;
import game.gfx.Assets;
import java.util.*;
import static game.entity.Upgrades.*;

public class CheckUpgrades {
	public static void main(String[] args) {
		Assets.init();
		Random rng = new Random(73);
		for (int skin = 0; skin < MAIN.length; skin++)
			for (int branch = 0; branch < 2; branch++)
				for (int side = 0; side < 4; side++) {
					Run r = new Run(skin);
					World w = new World(null, r);
					Player p = w.player = new Player(skin, 60, 60, 60, r);
					List<String> cards = choices(r, rng);
					assert cards.get(0).equals(MAIN[skin]);
					assert Collections.disjoint(cards, choices(r, rng, cards));
					for (int stage = 0; stage < 10; stage++) {
						r.stage = stage;
						milestone(r);
						if (stage == 2) assert lv(r, r.weapon) == 3;
						if (r.reward == null) continue;
						cards = choices(r, rng);
						assert cards.size() == (stage == 0 ? 4 : stage == 3 ? 2 : 3);
						assert Collections.disjoint(cards, r.cores);
						apply(r, p, cards.get(stage == 0 ? side : stage == 3 ? branch : 0), w);
						r.reward = null;
					}
					assert r.cores.size() == 3 && count(r, Kind.EFFECT) == 1;
					assert r.branch.equals(MAIN[skin] + (branch == 0 ? "A" : "B"));
					for (int i = 0; i < 14; i++) apply(r, p, choices(r, rng).get(0), w);
					assert count(r, Kind.PASSIVE) == 4 && choices(r, rng).contains("gold");
					r.nextLoop();
					milestone(r);
					assert r.reward == null && r.cores.size() == 3;
				}
		System.out.println("OK: 40 bộ trang bị và Vô tận");
	}
}
