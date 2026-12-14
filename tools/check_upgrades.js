// Dùng Playwright với web/ trên cổng 3000. SCREENSHOTS=1 để chụp thẻ và sổ tay.
const { chromium } = require('playwright');

(async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({ viewport: {width: 1280, height: 720} });
    const errors = [];
    page.on('pageerror', e => errors.push(String(e)));
    page.on('response', r => { if (r.status() >= 400) errors.push(r.url()); });
    await page.addInitScript(() => { window.requestAnimationFrame = () => 0; });
    await page.goto('http://localhost:3000/');
    await page.waitForFunction(() => Game.screen?.ready, null, {polling: 100});
    await page.evaluate(() => {
      const check = (ok, label) => { if (!ok) throw Error(label); };
      const rng = new Rand(73);
      for (const main of Object.keys(STARTERS)) {
        for (const side of WEAPONS.filter(k => UPG[k].kind === 'effect')) {
          const r = new Run(0, main);
          const needs = new Set([EVO[main].passive, EVO[side].passive]);
          r.build[side] = 1;
          const sorted = Build.choices(r, rng);
          check(sorted[0] === main && sorted[1] === side, 'order');
          for (const k in UPG) {
            if (Build.count(r, 'passive') === MAX_PASSIVES - needs.size) break;
            if (UPG[k].kind === 'passive' && !needs.has(k)) r.build[k] = 1;
          }
          const cards = Build.choices(r, rng);
          for (const k of needs) check(cards.includes(k), 'reserved ' + k);
          for (const k of cards) check(UPG[k].kind !== 'passive' || r.build[k] || needs.has(k), 'slots');
          for (const k of needs) r.build[k] = 1;
          check(!Build.choices(r, rng).includes('evo_' + side), 'too early');
          r.build[main] = 5; r.build[side] = 2;
          const eligible = Build.choices(r, rng);
          for (const k of [main, side]) {
            check(eligible.includes('evo_' + k), 'evo ' + k);
            Build.apply(r, {hp: 10, maxHp: 100, heal() {}}, 'evo_' + k, {text() {}, vfx() {}});
            check(r.build[k] === EVO_LEVEL, 'applied');
          }
          check(!Build.choices(r, rng).some(k => UPG[k].kind === 'evo'), 'repeat');
        }
      }
      const r = new Run(0, 'blade');
      Object.assign(r.build, {might: 1, crit: 1, speed: 1, agility: 1});
      check(Build.stats(r).crit === 0.1 && Math.abs(Build.stats(r).dashCd - 0.84) < 1e-6, 'synergy');
      r.build = {blade: 1}; r.level = 3; r.pending = 1;
      Game.setScreen(new PlayScreen(r));
      const s = Game.screen;
      s.openChoices();
      const reroll = () => {
        s.choiceTicks = 21;
        Game.input.pending.add('KeyR'); Game.input.poll(); s.updateChoices(Game.input);
      };
      for (let i = 0; i < 3; i++) {
        const old = s.choices;
        check(old.map(k => ROLE[k]).join() === 'Hộ thân,Truy kích,Dọn đàn', 'roles');
        reroll();
        check(s.choices.every(k => !old.includes(k)) && r.pending === 1, 'reroll');
      }
      const last = s.choices;
      reroll();
      check(r.rerolls === 0 && last === s.choices, 'limit');
      r.rerolls = 3; r.pendingCore = 1;
      s.openChoices(); reroll();
      check(r.rerolls === 3 && s.coreMode && s.tiers.every(t => t === s.tiers[0]), 'cores');
      r.pendingCore = 0; r.level = 12; r.build = {blade: 5, thunder: 2, armor: 1, speed: 1, heart: 1};
      check(Build.stats(r).armor === 2, 'armor');
      s.openChoices(); reroll();
      check(s.choices.includes('evo_blade') && s.choices.includes('evo_thunder'), 'keep evo');
      s.fade = 0; s.world.rnd = new Rand(123);
      s.openChoices(); s.render(Game.ctx);
    });
    if (process.env.SCREENSHOTS) {
      await page.screenshot({path: 'docs/screenshots/evolution.png'});
      for (const name of ['thunder', 'passives']) {
        await page.evaluate(name => {
          const s = Game.screen;
          s.codex = new Codex(s.run);
          s.codex.page = name === 'passives' ? s.codex.nW + 1 : Object.keys(EVO).indexOf(name) + 1;
          s.render(Game.ctx);
        }, name);
        await page.screenshot({path: 'docs/screenshots/' + name + '.png'});
      }
    }
    if (errors.length) throw Error(errors.join(', '));
    console.log('OK: 36 cặp vũ khí, giữ ô, tiến hoá, đổi thẻ, cộng hưởng và lõi.');
  } finally {
    await browser.close();
  }
})();
