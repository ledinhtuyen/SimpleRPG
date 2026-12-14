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
      for (const [i, name] of ['xp', 'dashCd', 'crit', 'dmg', 'speed'].entries())
        check(Build.stats(new Run(i, 'blade'))[name] === [1.1, 0.85, 0.08, 1.1, 1.06][i], name);
      const r = new Run(0, 'blade');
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
      check(s.shop, 'shop');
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
      r.stage = 6;
      Game.setScreen(new EndScreen(r, true));
      Game.screen.tick = 32;
      Game.input.pending.add('KeyV'); Game.input.poll(); Game.screen.update();
      if (!r.endless || r.stage !== 0 || r.loops !== 1 || !(Game.screen instanceof PlayScreen)) throw Error('continue');
      r.stage = 6; Game.screen.nextStage();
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
      if (!(Game.screen instanceof WeaponScreen) || !Game.endless) throw Error('menu');
    });
    if (errors.length) throw Error(errors.join('; '));
    console.log('OK: ninja, tinh anh, rương, sát thương, cửa hàng, tổng kết');
  } finally {
    await browser.close();
  }
})();
