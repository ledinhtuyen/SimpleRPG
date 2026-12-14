// Chạy với Playwright và web/ trên cổng 3000. SCREENSHOTS=1 để cập nhật ảnh.
const { chromium } = require('playwright');
(async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({viewport: {width: 1280, height: 720}, hasTouch: true});
    const errors = [];
    page.on('pageerror', e => errors.push(String(e)));
    page.on('response', r => { if (r.status() >= 400) errors.push(r.url()); });
    await page.addInitScript(() => { window.requestAnimationFrame = () => 0; });
    await page.goto(process.env.GAME_URL || 'http://localhost:3000/');
    await page.waitForFunction(() => Game.screen?.ready, null, {polling: 100});
    await page.evaluate(() => {
      const check = (ok, label) => { if (!ok) throw Error(label); };
      const rng = new Rand(73);
      for (let skin = 0; skin < 5; skin++) for (let branch = 0; branch < 2; branch++) for (let side = 0; side < 4; side++) {
        const r = new Run(skin);
        const p = {heal() {}}, w = {vfx() {}};
        const first = Build.choices(r, rng);
        check(first[0] === MAIN[skin] && Build.choices(r, rng, 3, first).every(k => !first.includes(k)), 'reroll');
        for (let stage = 0; stage < 10; stage++) {
          r.stage = stage;
          Build.milestone(r);
          if (stage === 2) check(r.build[r.weapon] === 3, 'guaranteed level');
          if (!r.reward) continue;
          const cards = Build.choices(r, rng);
          check(cards.length === (stage === 0 ? 4 : stage === 3 ? 2 : 3), 'card count');
          check(cards.every(k => !r.cores[k]), 'duplicate core');
          Build.apply(r, p, cards[stage === 0 ? side : stage === 3 ? branch : 0], w);
          r.reward = null;
        }
        check(Object.keys(r.cores).length === 3 && Build.count(r, 'effect') === 1, 'slots');
        check(r.branch === MAIN[skin] + (branch ? 'B' : 'A'), 'branch');
        for (let i = 0; i < 14; i++) Build.apply(r, p, Build.choices(r, rng)[0], w);
        check(Build.count(r, 'passive') === 4 && Build.choices(r, rng).includes('gold'), 'cap');
        r.coins = 100;
        r.energy = 0;
        const shop = new Shop({run: r, player: p});
        shop.buy(1);
        shop.buy(4);
        shop.buy(2);
        check(r.coins === 75 && r.energy === JUTSU_FULL / 2, 'shop at cap');
        r.nextLoop(); Build.milestone(r);
        check(!r.reward && Object.keys(r.cores).length === 3, 'loop');
      }
      for (let seed = 0; seed < 10; seed++) {
        let prev = null;
        for (let i = 0; i < Stages.COUNT; i++) {
          const arena = Stages.hasArena(i);
          const l = LevelGenerator.generate(Stages.get(i).theme, seed * 71 + i, arena, prev);
          prev = l.exit;
          const solid = l.type.map((col, x) => col.map((_, y) => l.isSolidCell(x, y)));
          const seen = LevelGenerator.flood(solid, ...l.entry.innerCell());
          const [x, y] = l.exit.innerCell();
          check(seen[x][y] && l.cols === 60 && l.rows === 34, 'map ' + i);
          check(Math.hypot(l.entry.cx - l.exit.cx, l.entry.cy - l.exit.cy) >= 960, 'gate distance');
          if (arena) for (let a = 18; a <= 42; a++) for (let b = 7; b <= 26; b++)
            check(seen[a][b] && l.type[a][b] === TYPE_GROUND, 'arena');
        }
      }
      for (let stage = 0; stage < Stages.COUNT; stage++) {
        const r = new Run(4);
        r.stage = stage; r.seed = 71;
        Game.setScreen(new PlayScreen(r));
        const s = Game.screen;
        for (let i = 0; i < 160; i++) s.update();
        check(s.world.mobs.length, 'wave');
        s.wave = s.def.waves.length - 1; s.world.mobs = []; s.update();
        check(s.world.level.exitOpen, 'gate');
        s.render(Game.ctx);
      }
    });
    for (const name of ['effect-choice', 'evolution', 'cores', 'passives', 'branches', 'ice', 'night', 'fort']) {
      await page.evaluate(name => {
        const r = new Run(2);
        r.stage = {'effect-choice':0, evolution:3, cores:1, ice:6, night:7, fort:8}[name] || 0;
        r.seed = 219;
        Game.setScreen(new PlayScreen(r));
        const s = Game.screen;
        if (r.stage >= 6) {
          for (let i = 0; i < 225; i++) s.update();
        } else if (name === 'passives' || name === 'branches') {
          s.codex = new Codex(r); s.codex.page = name === 'passives' ? 3 : 2;
        } else {
          r.build[r.weapon] = 3;
          s.openShop(); s.choiceTicks = 25; s.setUi();
        }
        s.fade = s.bannerTicks = 0; s.render(Game.ctx);
      }, name);
      if (process.env.SCREENSHOTS) await page.screenshot({path: 'docs/screenshots/' + name + '.png'});
      if (name === 'effect-choice') {
        await page.touchscreen.tap(1100, 320);
        await page.evaluate(() => {
          Game.input.poll(); Game.screen.update();
          if (!Game.screen.run.build.boomerang || Game.screen.choices) throw Error('fourth card');
        });
      }
    }
    if (errors.length) throw Error(errors.join('; '));
    console.log('OK: 40 bộ trang bị, 10 ải, cảm ứng và Vô tận');
  } finally { await browser.close(); }
})();
