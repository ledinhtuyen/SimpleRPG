'use strict';
/* Hệ thống lên cấp kiểu Vampire Survivors: quái rơi ngọc kinh nghiệm, đủ kinh nghiệm thì lên cấp
   và chọn 1 trong 3 nâng cấp (vũ khí mới, tăng cấp vũ khí, hoặc chỉ số nội tại). */

const UPG = {
  shuriken: { kind: 'weapon', name: 'Phi Tiêu', icon: 'items/up/Shuriken.png', max: 5,
    desc: ['Ném phi tiêu theo hướng ngắm.', '+4 sát thương.', '+1 phi tiêu mỗi lần ném.', 'Phi tiêu xuyên qua 1 quái.', '+1 phi tiêu, ném nhanh hơn, +4 sát thương.'] },
  kunai: { kind: 'weapon', name: 'Kunai Tự Dẫn', icon: 'items/up/Kunai.png', max: 5,
    desc: ['Tự phóng kunai vào quái gần nhất.', 'Phóng nhanh hơn, +3 sát thương.', '+1 kunai mỗi lượt.', '+5 sát thương, phóng nhanh hơn.', '+1 kunai, phóng nhanh hơn nữa.'] },
  orbit: { kind: 'weapon', name: 'Hỏa Cầu Hộ Thể', icon: 'items/up/BookFire.png', max: 5,
    desc: ['Một quả cầu lửa xoay quanh người.', '+1 quả cầu lửa.', '+4 sát thương, vòng xoay rộng hơn.', '+1 quả cầu lửa.', '+1 quả cầu lửa, +4 sát thương.'] },
  aura: { kind: 'weapon', name: 'Hào Quang', icon: 'items/up/Sun.png', max: 5,
    desc: ['Vòng sáng liên tục đốt quái ở gần.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rất rộng, +2 sát thương.'] },
  thunder: { kind: 'weapon', name: 'Sấm Sét', icon: 'items/up/ScrollThunder.png', max: 5,
    desc: ['Sét đánh ngẫu nhiên vào quái quanh bạn.', '+6 sát thương, đánh nhanh hơn.', '+1 tia sét mỗi lượt.', '+6 sát thương, đánh nhanh hơn.', '+1 tia sét, +8 sát thương.'] },
  might: { kind: 'passive', name: 'Sức Mạnh', icon: 'items/up/Meat.png', max: 5, desc: ['+10% sát thương của mọi vũ khí.'] },
  speed: { kind: 'passive', name: 'Giày Gió', icon: 'items/up/BootsWinged.png', max: 5, desc: ['+8% tốc độ chạy.'] },
  heart: { kind: 'passive', name: 'Tim Bền', icon: 'items/up/Heart.png', max: 5, desc: ['+20 máu tối đa (hồi luôn 20 máu).'] },
  armor: { kind: 'passive', name: 'Giáp Ninja', icon: 'items/up/ArmorNinja.png', max: 5, desc: ['Giảm 1 sát thương mỗi đòn nhận vào.'] },
  tome: { kind: 'passive', name: 'Đồng Hồ Cát', icon: 'items/up/Hourglass.png', max: 5, desc: ['Giảm 8% thời gian hồi của vũ khí.'] },
  magnet: { kind: 'passive', name: 'Bùa Hút', icon: 'items/up/PendantBlue.png', max: 5, desc: ['+35% tầm hút ngọc và vật phẩm.'] },
  regen: { kind: 'passive', name: 'Hồi Phục', icon: 'items/up/Medipack.png', max: 5, desc: ['Tự hồi máu dần theo thời gian.'] },
  // khi mọi thứ đã tối đa
  gold: { kind: 'extra', name: 'Túi Vàng', icon: 'items/up/MoneyBag.png', max: 99, desc: ['+100 điểm và +10 vàng.'] },
  food: { kind: 'extra', name: 'Cơm Nắm', icon: 'items/Onigiri.png', max: 99, desc: ['Hồi 50 máu.'] },
};
const MAX_WEAPONS = 4, MAX_PASSIVES = 4;

const Build = {
  lv(run, k) { return run.build[k] || 0; },

  stats(run) {
    const L = k => run.build[k] || 0;
    return {
      dmg: 1 + 0.1 * L('might'),
      cd: 1 - 0.08 * L('tome'),
      speed: 1 + 0.08 * L('speed'),
      maxHp: MAX_HP + 20 * L('heart'),
      armor: L('armor'),
      magnet: 80 * (1 + 0.35 * L('magnet')),
      regenEvery: L('regen') ? Math.max(40, 240 - 40 * L('regen')) : 0,
    };
  },

  /** Kinh nghiệm cần để lên từ `level` lên level+1. */
  xpNeed(level) { return 4 + level * 3; },

  count(run, kind) { return Object.keys(run.build).filter(k => UPG[k].kind === kind).length; },

  choices(run, rnd, n = 3) {
    const w = this.count(run, 'weapon'), p = this.count(run, 'passive');
    const pool = [];
    for (const k in UPG) {
      const u = UPG[k], l = run.build[k] || 0;
      if (u.kind === 'extra' || l >= u.max) continue;
      if (!l && (u.kind === 'weapon' ? w >= MAX_WEAPONS : p >= MAX_PASSIVES)) continue;
      pool.push(k);
    }
    shuffle(pool, rnd);
    const out = pool.slice(0, n);
    if (out.length === 0) out.push('gold', 'food');
    return out;
  },

  apply(run, player, k, w) {
    if (k === 'gold') { run.score += 100; run.coins += 10; return; }
    if (k === 'food') { player.heal(w, 50); return; }
    run.build[k] = (run.build[k] || 0) + 1;
    if (k === 'heart') {
      player.maxHp = this.stats(run).maxHp;
      player.hp = Math.min(player.maxHp, player.hp + 20);
    }
  },

  /** Dòng mô tả cho lần nâng cấp kế tiếp của k. */
  nextDesc(run, k) {
    const u = UPG[k], l = run.build[k] || 0;
    return u.kind === 'weapon' ? u.desc[Math.min(l, u.desc.length - 1)] : u.desc[0];
  },

  /** Ảnh biểu tượng phóng nguyên lần sao cho cạnh lớn nhất ~ size px. */
  icon(k, size) {
    const path = UPG[k].icon;
    return Assets.cached('icon' + path + size, () => {
      const im = Assets.img(path);
      return Assets.scale(im, Math.max(1, Math.floor(size / Math.max(im.width, im.height))));
    });
  },
};
