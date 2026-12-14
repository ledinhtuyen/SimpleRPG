'use strict';

class Shop {
  constructor(world) {
    this.w = world;
    this.sold = new Set();
    this.offers = [
      ['Cơm nắm', 'Hồi 25% máu tối đa', 15, 'items/Onigiri.png'],
      ['Đổi vận', 'Thêm 1 lượt đổi thẻ', 20, 'items/up/Hourglass.png'],
      ['Ngọc kinh nghiệm', 'Nhận 20 EXP cơ bản', 25, 'items/GemGreen.png'],
      ['Tu luyện', 'Tăng 1 cấp nội tại ngẫu nhiên đang có', 40, 'items/up/BookFire.png'],
      ['Bí kíp', 'Chọn thêm 1 thẻ nâng cấp', 60, 'items/up/ScrollThunder.png'],
    ];
    this.tea = Build.complete(world.run);
    if (this.tea) this.offers[2] = ['Trà xanh', 'Nạp 50% năng lượng nhẫn thuật', 25, 'items/GemGreen.png'];
    this.rects = this.offers.map((_, i) => ({x: 210, y: 170 + 76 * i, w: 860, h: 64}));
    this.rects.push({x: 465, y: 580, w: 350, h: 56});
  }

  passives() {
    const b = this.w.run.build;
    return Object.keys(b).filter(k => UPG[k].kind === 'passive' && b[k] < UPG[k].max);
  }

  status(i) {
    if (this.sold.has(i)) return 'Đã mua';
    if (i === 2 && this.tea && this.w.run.energy === JUTSU_FULL) return 'Đã đầy';
    if (!i && this.w.player.hp >= this.w.player.maxHp) return 'Đầy máu';
    if ((i === 1 || i === 4) && Build.complete(this.w.run)) return 'Đã tối đa';
    if (i === 3 && !this.passives().length) return 'Chưa thể nâng';
    return '';
  }

  buy(i) {
    const w = this.w, r = w.run, p = w.player, price = this.offers[i][2];
    if (this.status(i) || r.coins < price) { Audio_.play('cancel'); return; }
    r.coins -= price;
    this.sold.add(i);
    this.note = this.offers[i][0] + ' · Đã mua';
    if (i === 0) p.heal(w, Math.ceil(p.maxHp / 4));
    if (i === 1) r.rerolls++;
    if (i === 2) {
      if (this.tea) r.energy = Math.min(JUTSU_FULL, r.energy + JUTSU_FULL / 2);
      else p.gainXp(w, 20);
    }
    if (i === 3) {
      const pool = this.passives(), k = pool[w.rnd.nextInt(pool.length)];
      Build.apply(r, p, k, w);
      this.note = UPG[k].name + ' · Cấp ' + r.build[k];
    }
    if (i === 4) r.pending++;
    w.stats = Build.stats(r);
    Audio_.play('coin');
  }

  update(input) {
    if (input.confirmPressed() || input.pausePressed() || input.clickedIn(this.rects[5])) return true;
    for (let i = 0; i < 5; i++) {
      if (input.wasPressed('Digit' + (i + 1)) || input.clickedIn(this.rects[i])) { this.buy(i); break; }
    }
    return false;
  }

  render(g) {
    const p = this.w.player, r = this.w.run;
    g.fillStyle = 'rgba(7,8,22,.85)'; g.fillRect(0,0,W,H);
    Ui.panel(g, 168, 44, 944, 626);
    Ui.centered(g, 'TRẠM NGHỈ   /   ẢI ' + (r.stage + 1), 640, 104, Ui.font(true, 36), GOLD);
    Ui.centered(g, r.coins + ' vàng     ·     ' + p.hp + '/' + p.maxHp + ' máu     ·     ' + r.rerolls + ' lượt đổi thẻ', 640, 142, Ui.font(true, 20), '#a1f2db');
    this.offers.forEach(([name, desc, price, icon], i) => {
      const box = this.rects[i], y = box.y, status = this.status(i);
      const ok = !status && price <= r.coins;
      g.fillStyle = ok ? '#253451' : '#222236'; g.fillRect(box.x,y,box.w,box.h);
      Ui.centered(g, String(i + 1), 238, y + 40, Ui.font(true, 20), GOLD);
      g.drawImage(Assets.img(icon), 264, y + 14, 36, 36);
      Ui.shadowText(g, name, 320, y + 40, Ui.font(true, 20), ok ? '#fff' : '#aaaabc');
      Ui.shadowText(g, desc, 553, y + 39, Ui.font(false, 17), '#c6cde4');
      Ui.rightAligned(g, status || price + ' vàng', 1042, y + 40, Ui.font(true, 18), ok ? GOLD : '#a0a3b9');
    });
    Ui.centered(g, this.note || 'Mỗi món mua một lần tại trạm. Vàng dư được giữ qua ải.', 640, 562, Ui.font(false, 17), '#aadfff');
    Ui.button(g, this.rects[5], 'Qua ải tiếp theo', true);
  }
}
