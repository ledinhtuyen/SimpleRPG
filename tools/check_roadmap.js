const { chromium } = require('playwright');
(async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({viewport: {width: 1280, height: 720}});
    const errors = [];
    page.on('pageerror', e => errors.push(String(e)));
    page.on('response', r => { if (r.status() >= 400) errors.push(r.url()); });
    await page.addInitScript(() => { window.requestAnimationFrame = () => 0; });
    await page.goto(process.env.GAME_URL || 'http://localhost:3000/');
    await page.waitForFunction(() => Game.screen?.ready, null, {polling: 100});
    await page.evaluate(() => {
      function check(ok, label) { if (!ok) throw Error(label); }
      for (let skin = 0; skin < 5; skin++) {
        const run = new Run(skin);
        Game.setScreen(new PlayScreen(run));
        const world = Game.screen.world, hero = world.player;
        hero.hp = 50;
        const target = new Enemy(EnemyType.SLIME, hero.x + 750, hero.y);
        target.hp = target.maxHp = 1000;
        target.spawnTimer = 0;
        world.mobs.push(target);
        run.energy = JUTSU_FULL;
        hero.jutsu.update(world, true);
        check(run.energy === JUTSU_FULL, 'out of range');
        target.x = hero.x + 60;
        hero.jutsu.update(world, true);
        check(run.energy === 0 && target.hp < 1000, 'cast');
        if (skin === 0) check(hero.hp > 50 && target.root === 150, 'root');
        if (skin === 1) check(target.freeze === 180, 'freeze');
        Game.screen.render(Game.ctx);
        for (let i = 0; i < 180; i++) hero.jutsu.update(world, false);
        check(!hero.jutsu.ticks && run.energy === 180, 'recharge');
        check(target.hp === [980, 964, 892, 918, 940][skin], 'damage ' + skin);
      }
      const arena = new World(new Level(), new Run(2));
      arena.stats.crit = 0;
      arena.player = new Player(2, 100, 100, 100, arena.run);
      const one = new Enemy(EnemyType.SLIME, 180, 100), two = new Enemy(EnemyType.SLIME, 110, 200);
      one.spawnTimer = two.spawnTimer = 0;
      one.hp = two.hp = 100;
      arena.mobs.push(one, two);
      const dart = Projectile.kunai(100, 100, one, 10, true);
      one.y = 160;
      for (let i = 0; i < 40 && dart.alive; i++) dart.update(arena);
      check(one.hp === 90 && two.hp === 90 && !dart.alive, 'kunai');
      const r = new Run(3);
      r.stage = 1; r.level = 8; r.build.thunder = 2; r.build.armor = 1;
      Game.setScreen(new PlayScreen(r));
      const s = Game.screen, w = s.world, p = w.player;
      s.startWave(0);
      check(w.mobs.filter(m => m.elite).length === 1, 'elite spawn');
      w.mobs = [];
      for (let i = 1; i <= 5; i++) {
        const m = new Enemy(EnemyType.SLIME, p.x + 60, p.y);
        m.promote(i); m.spawnTimer = 0; w.mobs.push(m);
        m.tick = 299; m.update(w); m.render(Game.ctx, 80);
        const hp = m.hp;
        w.hit(m, hp * 10, 1, 0, false, i % 2 === 0);
        check(!m.alive, 'elite kill');
      }
      check(r.totalDamage === r.mainDamage + r.sideDamage && r.sideDamage > 0, 'damage');
      for (const chest of w.pickups.filter(v => v.kind === 'CHEST')) {
        chest.x = p.x; chest.y = p.y; chest.update(w);
      }
      check(r.elites === 5 && r.coins === 60, 'chests');
      w.mobs = []; w.pickups = []; p.hp = 55;
      s.fade = 60; s.state = 'FADEOUT'; s.stateTicks = 30; s.update();
      check(s.shop && r.reward === 'core', 'shop');
      s.choiceTicks = 21; Game.input.pending.add('Digit1'); Game.input.poll(); s.update();
      check(!r.reward && Object.keys(r.cores).length === 1, 'milestone');
      s.shop.buy(0); s.shop.buy(0);
      check(r.coins === 45 && p.hp === 92, 'heal once');
      s.shop.buy(4); check(r.coins === 45, 'budget');
      s.shop.buy(3); check(r.coins === 5 && r.build.armor === 2, 'passive');
      r.coins = 105;
      s.shop.buy(1); s.shop.buy(2); s.shop.buy(4);
      check(r.rerolls === 4 && r.coins === 0 && r.pending >= 1 && r.xp > 0, 'purchases');
      s.shop = new Shop(w); r.coins = 73;
      s.render(Game.ctx);
    });
    if (process.env.SCREENSHOTS) await page.screenshot({path: 'docs/screenshots/shop.png'});
    await page.evaluate(() => {
      const r = Game.screen.run;
      r.cause = 'Đạn của quái'; r.times[0] = 6100; r.times[1] = 4100;
      Game.setScreen(new EndScreen(r, false));
      Game.screen.render(Game.ctx);
    });
    if (process.env.SCREENSHOTS) await page.screenshot({path: 'docs/screenshots/report.png'});
    await page.evaluate(() => {
      const r = Game.screen.run;
      r.stage = Stages.COUNT - 1;
      Game.setScreen(new EndScreen(r, true));
      Game.screen.tick = 32;
      Game.input.pending.add('KeyV'); Game.input.poll(); Game.screen.update();
      if (!r.endless || r.stage !== 0 || r.loops !== 1 || !(Game.screen instanceof PlayScreen)) throw Error('continue');
      r.stage = Stages.COUNT - 1; Game.screen.nextStage();
      if (r.stage !== 0 || r.loops !== 2 || r.build.thunder !== 2) throw Error('loop');
    });
    await page.reload();
    await page.waitForFunction(() => Game.screen?.ready, null, {polling: 100});
    await page.evaluate(() => {
      if (!(Medals.bits & 4)) throw Error('unlock');
      Game.setScreen(new MenuScreen());
      Game.screen.render(Game.ctx);
    });
    if (process.env.SCREENSHOTS) await page.screenshot({path: 'docs/screenshots/menu.png'});
    await page.evaluate(() => {
      Game.input.pending.add('KeyV'); Game.input.poll(); Game.screen.update();
      if (!(Game.screen instanceof PlayScreen) || !Game.endless) throw Error('menu');
    });
    if (errors.length) throw Error(errors.join('; '));
    console.log('OK: ninja, tinh anh, rương, sát thương, cửa hàng, tổng kết');
  } finally {
    await browser.close();
  }
})();
