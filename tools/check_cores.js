// Chạy với Playwright khi web/ được phục vụ ở cổng 3000.
const { chromium } = require('playwright');

(async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage();
    await page.addInitScript(() => { window.requestAnimationFrame = () => 0; });
    await page.goto('http://localhost:3000/');
    await page.waitForFunction(() => Game.screen?.ready, null, { polling: 100 });
    await page.evaluate(() => {
      function check(ok, label) { if (!ok) throw Error(label); }
      for (const weapon of Object.keys(STARTERS)) for (let tier = 0; tier < 3; tier++) {
        const run = new Run(0, weapon);
        run.cores = { rage: tier, burst: tier, guard: tier, volt: tier, revive: tier };
        Game.setScreen(new PlayScreen(run));
        const w = Game.screen.world, p = w.player;
        const tick = () => { w.stats = Build.stats(run); p.update(w); };
        p.hp = p.maxHp / 2;
        const base = w.stats.cd;
        tick();
        check(Math.abs(w.stats.cd - base / (1 + [20,35,50][tier] / 200)) < 1e-6, 'rage');
        p.hp = 40; p.invuln = 0;
        p.hurt(w, 10, p.x, p.y);
        check(run.shield === [20,35,50][tier], 'guard');
        p.invuln = 0; p.hurt(w, 15, p.x, p.y);
        check(p.hp === 30, 'absorb');
        p.heal(w, 10);
        for (let t = 0; t < 300; t++) tick();
        check(run.shield === 0 && run.guardCd === 1500, 'expiry');
        p.hurt(w, 1000, p.x, p.y);
        check(run.reviveUsed && p.hp > 0 && !run.shield, 'revive');
        const a = new Mob(), b = new Mob(), boss = new GiantSlime(120, 0);
        a.hp = b.hp = 1; b.x = 60;
        w.mobs = [a, b, boss];
        w.rnd.nextDouble = () => 0;
        a.damage(w, 10, 0, 0);
        check(!b.alive && boss.hp === boss.maxHp, 'burst radius / chain');
        p.autoActive = false;
        boss.x = p.x; boss.y = p.y;
        p.dashTicks = 2; p.dashX = 1; p.dashY = 0;
        run.build = {};
        tick(); tick();
        check(boss.maxHp - boss.hp === [15,25,40][tier], 'volt once');
      }
    });
    console.log('OK: 6 vũ khí × 3 phẩm cấp × 4 lõi');
  } finally {
    await browser.close();
  }
})();
