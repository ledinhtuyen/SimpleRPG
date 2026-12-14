import game.core.Run;
import game.entity.*;
import game.gfx.Assets;
import java.util.*;
import static game.entity.Upgrades.*;

/** Biên dịch cùng src/, chạy java -ea -cp bin CheckUpgrades. */
public class CheckUpgrades {
	public static void main(String[] args) {
		Assets.init();
		Random rng = new Random(73);
		for (String main : WEAPONS) {
			if (ALL.get(main).kind != Kind.WEAPON) continue;
			for (String side : WEAPONS) {
				if (ALL.get(side).kind != Kind.EFFECT) continue;
				Run r = new Run(0, main);
				r.build.put(side, 1);
				assert choices(r, rng).subList(0, 2).equals(Arrays.asList(main, side));
				Set<String> needs = new HashSet<>(Arrays.asList(EVOS.get(main).passive, EVOS.get(side).passive));
				for (Upg u : ALL.values()) {
					if (count(r, Kind.PASSIVE) == MAX_PASSIVES - needs.size()) break;
					if (u.kind == Kind.PASSIVE && !needs.contains(u.key)) r.build.put(u.key, 1);
				}
				List<String> cards = choices(r, rng);
				assert cards.containsAll(needs);
				assert choices(r, rng, cards).containsAll(needs);
				for (String k : needs) r.build.put(k, 1);
				assert !choices(r, rng).contains("evo_" + side);
				r.build.put(main, 5);
				r.build.put(side, 2);
				World w = new World(null, r);
				Player p = w.player = new Player(0, 30, 100, 100, r);
				cards = choices(r, rng);
				for (String k : new String[] {main, side}) {
					assert cards.contains("evo_" + k);
					apply(r, p, "evo_" + k, w);
					assert lv(r, k) == EVO_LEVEL;
					assert !choices(r, rng).contains("evo_" + k);
				}
			}
		}
		Run r = new Run(0, "blade");
		r.level = 3;
		r.pending = 1;
		List<String> first = choices(r, rng);
		for (int i = 0; i < 3; i++)
			assert role(first.get(i)).equals(new String[]{"Hộ thân", "Truy kích", "Dọn đàn"}[i]);
		assert Collections.disjoint(first, choices(r, rng, first));
		r.build.put("heart", 1);
		r.build.put("armor", 1);
		assert stats(r).armor == 2;
		System.out.println("OK: 36 cặp vũ khí và đổi thẻ");
	}
}
