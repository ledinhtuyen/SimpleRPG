'use strict';
/* Chọn một vũ khí chính, sau đó nhận đúng một vũ khí phụ và nâng chỉ số.
   Mỗi cấp được chọn 1 trong 3 thẻ KỸ NĂNG (tăng cấp vũ khí / nội tại / tiến hoá).
   Tới các cấp nhất định (CORE_LEVELS) được chọn LÕI: 3 lõi, mỗi lõi có phẩm cấp Bạc / Vàng / Kim cương. */

const EFFECT_MAX = 2;
const UPG = {
  shuriken: { kind: 'weapon', name: 'Phi Tiêu', icon: 'items/up/Shuriken.png', max: 5, aim: true,
    blurb: 'Tự ngắm bằng chuột / chạm. Bắn nhanh, ổn định.',
    desc: ['Ném phi tiêu theo hướng ngắm.', '+1 sát thương, ném nhanh hơn.', '+1 sát thương, ném nhanh hơn.', 'Phi tiêu xuyên qua 1 quái.', '+1 phi tiêu mỗi lần ném.'] },
  kunai: { kind: 'weapon', name: 'Kunai Tự Dẫn', icon: 'items/up/Kunai.png', max: 5,
    blurb: 'Tự phóng vào quái gần nhất. Không cần ngắm.',
    desc: ['Tự phóng kunai vào quái gần nhất.', 'Phóng nhanh hơn, +1 sát thương.', '+1 kunai mỗi lượt.', '+2 sát thương, phóng nhanh hơn.', '+1 kunai, phóng nhanh hơn nữa.'] },
  orbit: { kind: 'effect', name: 'Hỏa Cầu Hộ Thể', icon: 'items/up/BookFire.png', max: EFFECT_MAX,
    blurb: 'Cầu lửa xoay quanh người, chặn quái áp sát.',
    desc: ['Một quả cầu lửa xoay quanh người.', '+1 quả cầu lửa.', '+1 sát thương, vòng xoay rộng hơn.', '+1 quả cầu lửa.', '+1 sát thương, vòng rộng hơn.'] },
  aura: { kind: 'effect', name: 'Hào Quang', icon: 'items/up/Sun.png', max: EFFECT_MAX,
    blurb: 'Vòng sáng đốt mọi quái đứng gần bạn.',
    desc: ['Vòng sáng liên tục đốt quái ở gần.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rộng hơn, đốt nhanh hơn.', 'Vòng rộng hơn, +1 sát thương.', 'Vòng rộng hơn, đốt nhanh hơn.'] },
  thunder: { kind: 'effect', name: 'Sấm Sét', icon: 'items/up/ScrollThunder.png', max: EFFECT_MAX,
    blurb: 'Sét chỉ đánh quái trong một vòng quanh bạn.',
    desc: ['Sét đánh quái trong vòng quanh bạn.', '+2 sát thương, tầm rộng hơn.', '+1 tia sét mỗi lượt.', '+3 sát thương, đánh nhanh hơn.', '+1 tia sét, tầm rộng hơn.'] },
  boomerang: { kind: 'effect', name: 'Phi Đao Quay Lại', icon: 'items/up/Kunai.png', max: EFFECT_MAX, tint: true,
    blurb: 'Phi đao bay ra rồi quay về, chém cả hai chiều.',
    desc: ['Ném phi đao ra rồi quay về, chém quái trên đường.', '+2 sát thương, bay xa hơn.', '+1 phi đao mỗi lượt.', '+2 sát thương, ném nhanh hơn.', '+1 phi đao, bay xa hơn.'] },
  bomb: { kind: 'effect', name: 'Mìn Nổ', icon: 'items/up/BookFire.png', max: EFFECT_MAX, tint2: true,
    blurb: 'Thả mìn dưới chân, vài giây sau nổ lan rộng.',
    desc: ['Thả mìn gần quái, nổ sau ít giây.', '+4 sát thương, nổ rộng hơn.', '+1 quả mìn mỗi lượt.', '+4 sát thương, thả nhanh hơn.', '+1 mìn, nổ rộng hơn.'] },
  slash: { kind: 'effect', name: 'Kiếm Khí', icon: 'items/up/Sword.png', max: EFFECT_MAX, tint3: true,
    blurb: 'Chém một nhát rộng về phía quái gần nhất.',
    desc: ['Chém hình quạt vào quái gần nhất.', '+2 sát thương, chém xa hơn.', 'Chém thêm một nhát phía sau.', '+2 sát thương, chém nhanh hơn.', 'Thêm nhát thứ ba, chém xa hơn.'] },
  blade: { kind: 'weapon', name: 'Đao', icon: 'items/up/BladeIcon.png', max: 5,
    desc: ['Chém mạnh quanh người.', 'Tăng sát thương và tầm đánh.', 'Tăng tầm và giảm hồi chiêu.', 'Tăng sát thương, đánh nhanh hơn.', 'Tăng sức mạnh và tầm đánh.'] },
  sword: { kind: 'weapon', name: 'Kiếm', icon: 'items/up/SwordIcon.png', max: 5,
    desc: ['Đâm xuyên một hàng địch.', 'Tăng sát thương và tầm đánh.', 'Tăng tầm và giảm hồi chiêu.', 'Tăng sát thương, đánh nhanh hơn.', 'Tăng sức mạnh và tầm đánh.'] },
  fan: { kind: 'weapon', name: 'Quạt', icon: 'items/up/FanIcon.png', max: 5,
    desc: ['Luồng gió giữa gây gấp đôi sát thương.', 'Tăng sát thương và tầm đánh.', 'Tăng tầm và giảm hồi chiêu.', 'Tăng sát thương, đánh nhanh hơn.', 'Tăng sức mạnh và tầm đánh.'] },
  bow: { kind: 'weapon', name: 'Cung', icon: 'items/up/BowIcon.png', max: 5,
    desc: ['Bắn tên xuyên hàng địch.', 'Tăng sát thương và tầm đánh.', 'Tăng tầm và giảm hồi chiêu.', 'Tăng sát thương, đánh nhanh hơn.', 'Tăng sức mạnh và tầm đánh.'] },
  might: { kind: 'passive', name: 'Sức Mạnh', icon: 'items/up/Meat.png', max: 5, desc: ['+6% sát thương.'] },
  speed: { kind: 'passive', name: 'Giày Gió', icon: 'items/up/BootsWinged.png', max: 5, desc: ['+5% tốc độ chạy.'] },
  heart: { kind: 'passive', name: 'Tim Bền', icon: 'items/up/Heart.png', max: 5, desc: ['+12 máu tối đa (hồi luôn 12 máu).'] },
  armor: { kind: 'passive', name: 'Giáp Ninja', icon: 'items/up/ArmorNinja.png', max: 3, desc: ['Giảm 1 sát thương mỗi đòn nhận vào.'] },
  tome: { kind: 'passive', name: 'Đồng Hồ Cát', icon: 'items/up/Hourglass.png', max: 5, desc: ['Giảm 5% thời gian hồi của vũ khí.'] },
  magnet: { kind: 'passive', name: 'Bùa Hút', icon: 'items/up/PendantBlue.png', max: 5, desc: ['+25% tầm hút ngọc và vật phẩm.'] },
  regen: { kind: 'passive', name: 'Hồi Phục', icon: 'items/up/Medipack.png', max: 5, desc: ['Tự hồi máu dần theo thời gian.'] },
  area: { kind: 'passive', name: 'Phạm Vi', icon: 'items/up/PendantBlue.png', max: 5, tint: true, desc: ['+8% tầm / vùng đánh của vũ khí.'] },
  crit: { kind: 'passive', name: 'Bạo Kích', icon: 'items/up/Kunai.png', max: 5, tint2: true, desc: ['+5% tỉ lệ chí mạng (sát thương x1,8).'] },
  agility: { kind: 'passive', name: 'Linh Hoạt', icon: 'items/up/BootsWinged.png', tint: true, max: 3, desc: ['-6% thời gian hồi lướt.'] },
  drain: { kind: 'passive', name: 'Hấp Thu', icon: 'items/LifePot.png', max: 3, desc: ['+5% cơ hội hồi 2 máu khi hạ địch.'] },
  growth: { kind: 'passive', name: 'Học Hỏi', icon: 'items/up/MoneyBag.png', max: 5, desc: ['+8% kinh nghiệm nhận được.'] },
  // khi mọi thứ đã tối đa
  gold: { kind: 'extra', name: 'Túi Vàng', icon: 'items/up/MoneyBag.png', max: 99, desc: ['+100 điểm và +10 vàng.'] },
  food: { kind: 'extra', name: 'Cơm Nắm', icon: 'items/Onigiri.png', max: 99, desc: ['Hồi 50 máu.'] },
};
const STARTERS = {
  shuriken: { hp: 120, speed: 6, crit: 0, haste: 0, area: 0 },
  bow: { hp: 110, speed: 0, crit: 10, haste: 0, area: 0 },
  fan: { hp: 118, speed: 0, crit: 0, haste: 0, area: 10 },
  blade: { hp: 145, speed: -4, crit: 0, haste: 0, area: 0 },
  sword: { hp: 132, speed: 4, crit: 0, haste: 0, area: 0 },
  kunai: { hp: 115, speed: 0, crit: 0, haste: 7, area: 0 },
};
const WEAPONS = ['shuriken', 'kunai', 'orbit', 'aura', 'thunder', 'boomerang', 'bomb', 'slash', 'blade', 'sword', 'fan', 'bow'];
const MAX_PASSIVES = 5;
/** Vũ khí phụ: chỉ 1, chọn một lần ở cấp 3. */
const MAX_EFFECTS = 1, EFFECT_LEVELS = [3];

/** Chỉ số từng cấp của vũ khí. Chỉ số [1..5] là cấp thường, [6] là dạng TIẾN HOÁ. Đã tiết chế để không phá game. */
const WSTAT = {
  blade: { dmg: [0, 26, 30, 34, 39, 45, 56], rng: [0, 125, 135, 145, 155, 168, 200], cd: [0, 84, 78, 72, 66, 60, 50] },
  sword: { dmg: [0, 16, 17, 19, 22, 25, 29], rng: [0, 160, 180, 200, 220, 240, 290], cd: [0, 47, 44, 41, 38, 35, 28] },
  fan: { dmg: [0, 10, 13, 14, 16, 17, 21], rng: [0, 310, 335, 365, 400, 430, 495], cd: [0, 68, 64, 61, 57, 54, 46], cnt: [0, 3, 3, 5, 5, 5, 7] },
  bow: { dmg: [0, 23, 26, 29, 32, 36, 43], rng: [0, 420, 450, 480, 510, 540, 600], cd: [0, 62, 58, 54, 50, 46, 40], pierce: [0, 1, 1, 2, 2, 3, 5] },
  shuriken: { dmg: [0, 9, 10, 11, 12, 12, 14], cnt: [0, 1, 1, 1, 1, 2, 3], pierce: [0, 0, 0, 0, 1, 1, 2], cd: [0, 21, 20, 19, 18, 18, 16] },
  kunai:    { dmg: [0, 21, 22, 16, 18, 15, 15], cnt: [0, 1, 1, 2, 2, 3, 4], cd: [0, 48, 44, 42, 40, 39, 35] },
  orbit:    { dmg: [0, 8, 8, 9, 9, 10, 9], cnt: [0, 1, 2, 2, 3, 3, 3], r: [0, 58, 58, 64, 64, 70, 68] },
  aura:     { dmg: [0, 4, 5, 5, 6, 7, 6], r: [0, 48, 54, 60, 66, 74, 66], cd: [0, 36, 34, 32, 30, 28, 31] },
  thunder:  { dmg: [0, 14, 16, 16, 19, 20, 16], cnt: [0, 1, 1, 2, 2, 3, 2], cd: [0, 82, 76, 72, 68, 64, 72], rng: [0, 140, 155, 165, 175, 190, 175] },
  boomerang:{ dmg: [0, 6, 8, 8, 10, 10, 8], cnt: [0, 1, 1, 2, 2, 3, 2], cd: [0, 74, 70, 68, 64, 62, 68], rng: [0, 190, 210, 215, 225, 250, 225] },
  bomb:     { dmg: [0, 14, 18, 18, 22, 22, 18], cnt: [0, 1, 1, 2, 2, 3, 2], cd: [0, 96, 90, 88, 84, 80, 88], r: [0, 56, 62, 62, 68, 76, 68] },
  slash:    { dmg: [0, 10, 12, 12, 14, 16, 12], cnt: [0, 1, 1, 2, 2, 3, 2], cd: [0, 54, 50, 46, 42, 38, 46], r: [0, 110, 120, 120, 128, 140, 128] },
};
/** Các cột hiển thị: [khoá, nhãn, kiểu] - d: sát thương (nhân Sức Mạnh), s: giây (nhân hồi chiêu), n: số. */
const WCOLS = {
  blade: [['dmg', 'Sát thương', 'd'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's']],
  sword: [['dmg', 'Sát thương', 'd'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's']],
  fan: [['dmg', 'Sát thương', 'd'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's'], ['cnt', 'Số luồng', 'n']],
  bow: [['dmg', 'Sát thương', 'd'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's'], ['pierce', 'Xuyên', 'n']],
  shuriken: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số tiêu', 'n'], ['pierce', 'Xuyên quái', 'n'], ['cd', 'Hồi', 's']],
  kunai: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số kunai', 'n'], ['cd', 'Hồi', 's']],
  orbit: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số cầu', 'n'], ['r', 'Bán kính', 'n']],
  aura: [['dmg', 'Sát thương', 'd'], ['r', 'Bán kính', 'n'], ['cd', 'Nhịp đốt', 's']],
  thunder: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số tia sét', 'n'], ['rng', 'Tầm đánh', 'n'], ['cd', 'Hồi', 's']],
  boomerang: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số phi đao', 'n'], ['rng', 'Tầm bay', 'n'], ['cd', 'Hồi', 's']],
  bomb: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số mìn', 'n'], ['r', 'Bán kính nổ', 'n'], ['cd', 'Hồi', 's']],
  slash: [['dmg', 'Sát thương', 'd'], ['cnt', 'Số nhát', 'n'], ['r', 'Tầm chém', 'n'], ['cd', 'Hồi', 's']],
};
/** Tiến hoá: vũ khí đạt cấp tối đa + có nội tại ghép (bất kỳ cấp) -> thẻ TIẾN HOÁ khi lên cấp. */
const EVO = {
  blade: { passive: 'armor', name: 'Huyết Đao', desc: 'Vòng chém rộng và mạnh.' },
  sword: { passive: 'crit', name: 'Kiếm Vô Ảnh', desc: 'Đâm xa và nhanh hơn.' },
  fan: { passive: 'growth', name: 'Thiên Phong', desc: 'Bảy luồng gió xuyên địch.' },
  bow: { passive: 'speed', name: 'Xuyên Vân', desc: 'Tên xuyên thêm nhiều mục tiêu.' },
  shuriken: { passive: 'might', name: 'Bão Phi Tiêu', desc: 'Tung 3 phi tiêu xuyên 2 quái, ném cực nhanh.' },
  kunai: { passive: 'tome', name: 'Kunai Vô Ảnh', desc: 'Mưa 4 kunai tự dẫn, phóng gần như liên tục.' },
  orbit: { passive: 'armor', name: 'Hỏa Long Hộ Giáp', desc: '3 cầu lửa xoay trên vòng rộng hơn.' },
  aura: { passive: 'heart', name: 'Thái Dương', desc: 'Hồi 1 máu mỗi nhịp trúng quái.' },
  thunder: { passive: 'speed', name: 'Thiên Lôi', desc: '2 tia sét mỗi lượt, tăng tầm đánh.' },
  boomerang: { passive: 'magnet', name: 'Bão Phi Đao', desc: '2 phi đao bay xa hơn.' },
  bomb: { passive: 'regen', name: 'Địa Lôi Liên Hoàn', desc: 'Thả 2 mìn với vùng nổ lớn hơn.' },
  slash: { passive: 'area', name: 'Nguyệt Trảm', desc: 'Hai nhát chém với tầm rộng hơn.' },
};
const EVO_LEVEL = 6;
/** Giá trị ngắn của nội tại theo cấp l (dùng cho thẻ và sổ tay). */
const PFMT = {
  might: l => '+' + 6 * l + '% sát thương', speed: l => '+' + 5 * l + '% tốc độ chạy', heart: l => '+' + 12 * l + ' máu tối đa',
  armor: l => '-' + l + ' sát thương nhận', tome: l => '-' + 5 * l + '% hồi chiêu', magnet: l => '+' + 25 * l + '% tầm hút',
  regen: l => '1 máu / ' + (Math.max(110, 360 - 50 * l) / 60).toFixed(1).replace('.', ',') + ' giây',
  agility: l => '-' + 6 * l + '% hồi lướt', drain: l => '+' + 5 * l + '% hút máu',
  area: l => '+' + 8 * l + '% tầm đánh', crit: l => '+' + 5 * l + '% chí mạng', growth: l => '+' + 8 * l + '% kinh nghiệm',
};
for (const k in EVO) UPG['evo_' + k] = { kind: 'evo', base: k, name: EVO[k].name, icon: UPG[k].icon, max: 1, tint: UPG[k].tint, tint2: UPG[k].tint2, tint3: UPG[k].tint3, desc: [EVO[k].desc] };

// ---------- LÕI (chọn 4 lần: tới các cấp CORE_LEVELS) ----------
const CORE_LEVELS = [4, 9, 15, 22];
/** Phẩm cấp lõi (như chọn lõi trong TFT): Bạc < Vàng < Kim cương. */
const TIERS = [
  { name: 'BẠC', main: '#cdd5e3', dark: '#59627a', glow: 'rgba(205,213,227,0.14)' },
  { name: 'VÀNG', main: '#ffd24a', dark: '#8a5a00', glow: 'rgba(255,210,74,0.16)' },
  { name: 'KIM CƯƠNG', main: '#7df3ff', dark: '#2a5bd7', glow: 'rgba(125,243,255,0.18)' },
];
/** Mỗi lõi: v = giá trị [Bạc, Vàng, Kim cương]; d(v) = mô tả hiệu ứng. */
const CORES = {
  hp:     { name: 'Thân Thép', icon: 'items/up/Heart.png', v: [20, 32, 48], d: v => '+' + v + ' máu tối đa.' },
  atk:    { name: 'Lưỡi Sắc', icon: 'items/up/Meat.png', v: [8, 14, 22], d: v => '+' + v + '% sát thương của vũ khí.' },
  rage: { name: 'Cuồng Chiến', icon: 'items/up/BladeIcon.png', v: [20, 35, 50], d: v => 'Máu càng thấp, tốc đánh càng tăng (tối đa ' + v + '%).' },
  time:   { name: 'Dòng Thời Gian', icon: 'items/up/Hourglass.png', v: [7, 12, 18], d: v => 'Vũ khí hồi chiêu nhanh hơn ' + v + '%.' },
  armor:  { name: 'Da Đá', icon: 'items/up/ArmorNinja.png', v: [1, 2, 3], d: v => 'Giảm ' + v + ' sát thương mỗi đòn nhận vào.' },
  crit:   { name: 'Mắt Sát Thủ', icon: 'items/up/Kunai.png', v: [10, 17.5, 27.5], d: v => '+' + String(v).replace('.', ',') + '% chí mạng (sát thương x1,8).' },
  vamp:   { name: 'Khát Máu', icon: 'items/LifePot.png', v: [15, 25, 40], d: v => 'Hạ gục quái có ' + v + '% hồi 2 máu.' },
  revive: { name: 'Thiên Thần Hộ Mệnh', icon: 'items/Heart.png', v: [18, 28, 42], d: v => 'Hồi sinh 1 lần khi chết, với ' + v + '% máu.' },
  burst: { name: 'Bùng Nổ', icon: 'items/GemRed.png', v: [15, 25, 40], d: v => 'Hạ quái có ' + v + '% nổ, gây 20 sát thương trong 90 px.' },
  thorns: { name: 'Gai Phản Đòn', icon: 'items/up/BookFire.png', v: [12, 22, 36], d: v => 'Khi bị đánh, gây ' + v + ' sát thương lên quái quanh bạn.' },
  volt: { name: 'Lướt Sét', icon: 'items/up/ScrollThunder.png', v: [15, 25, 40], d: v => 'Lướt gây ' + v + ' sát thương mỗi mục tiêu một lần.' },
  reach:  { name: 'Tầm Xa', icon: 'items/up/Sun.png', v: [8, 13, 20], d: v => '+' + v + '% tầm / vùng đánh của vũ khí.' },
  guard: { name: 'Bất Khuất', icon: 'items/up/PendantBlue.png', v: [20, 35, 50], d: v => 'Dưới 35% máu nhận ' + v + ' khiên trong 5 giây, hồi 30 giây.' },
};
/** Xác suất [Bạc, Vàng, Kim cương] theo lần chọn lõi thứ n (0..3): càng về sau càng dễ ra phẩm cấp cao. */
const CORE_ODDS = [[0.62, 0.33, 0.05], [0.42, 0.45, 0.13], [0.25, 0.5, 0.25], [0.15, 0.45, 0.4]];

const Build = {
  lv(run, k) { return run.build[k] || 0; },
  extraLevel(run) {
    const level = run.level - Math.max(1, run.pending) + 1;
    return EFFECT_LEVELS.includes(level) && this.count(run, 'effect') < MAX_EFFECTS;
  },
  coreV(run, k) { const t = run.cores && run.cores[k]; return t === undefined ? 0 : CORES[k].v[t]; },

  stats(run) {
    const L = k => run.build[k] || 0, C = k => this.coreV(run, k);
    const profile = STARTERS[run.weapon];
    const rg = L('regen') ? Math.max(110, 360 - 50 * L('regen')) : 0;
    return {
      dmg: (run.skin === 3 ? 0.1 : 0) + 1 + 0.06 * L('might') + C('atk') / 100,
      cd: Math.max(0.45, 1 - profile.haste / 100 - 0.05 * L('tome') - C('time') / 100),
      speed: (run.skin === 4 ? 0.1 : 0) + 1 + profile.speed / 100 + 0.05 * L('speed'),
      maxHp: profile.hp + 12 * L('heart') + C('hp'),
      armor: L('armor') + C('armor') + (L('heart') && L('armor') ? 1 : 0),
      magnet: 80 * (1 + 0.25 * L('magnet')),
      regenEvery: rg,
      rage: C('rage'), burst: C('burst'), volt: C('volt'), guard: C('guard'),
      area: 1 + profile.area / 100 + 0.08 * L('area') + C('reach') / 100,
      crit: (run.skin === 2 ? 0.08 : 0) + profile.crit / 100 + 0.05 * L('crit') + C('crit') / 100 + (L('might') && L('crit') ? 0.05 : 0),
      xp: (run.skin === 0 ? 0.1 : 0) + 1 + 0.08 * L('growth'),
      vamp: 0.05 * L('drain') + C('vamp') / 100,
      revive: C('revive') / 100,
      thorns: C('thorns'),
      dashCd: (run.skin === 1 ? -0.15 : 0) + 1 - 0.06 * L('agility') + (L('speed') && L('agility') ? -0.10 : 0),
    };
  },

  /** Kinh nghiệm cần để lên từ `level` lên level+1. */
  /** Kinh nghiệm cần: từ cấp 10 trở đi tăng thêm 10% mỗi cấp để build không đầy quá sớm. */
  xpNeed(level) { return Math.round((4 + level * 3) * 1.25 * (1 + 0.1 * Math.max(0, level - 10))); },

  count(run, kind) { return Object.keys(run.build).filter(k => UPG[k].kind === kind).length; },

  tierAt(n, r) {
    const o = CORE_ODDS[Math.min(n, CORE_ODDS.length - 1)];
    return r < o[2] ? 2 : r < o[2] + o[1] ? 1 : 0;
  },
  /** 3 lõi ngẫu nhiên (chưa có), kèm phẩm cấp: [{k, tier}]. */
  coreChoices(run, rnd) {
    const weapons = WEAPONS.filter(k => this.lv(run, k));
    const pool = Object.keys(CORES).filter(k => {
      if (run.cores[k] !== undefined) return false;
      if (k === 'time') return weapons.some(w => WSTAT[w].cd);
      if (k === 'reach') return weapons.some(w => WSTAT[w].r || WSTAT[w].rng);
      return true;
    });
    shuffle(pool, rnd);
    const tier = this.tierAt(run.corePicked, rnd.nextDouble());
    return pool.slice(0, 3).map(k => ({ k, tier }));
  },
  applyCore(run, player, k, tier, w) {
    run.cores[k] = tier; run.corePicked++;
    const st = this.stats(run);
    if (k === 'hp') { player.maxHp = st.maxHp; player.heal(w, CORES.hp.v[tier], true); }
    w.text(player.x, player.y - 34, CORES[k].name + '!', TIERS[tier].main);
    w.shake = 12;
  },

  /** 3 thẻ kỹ năng: nâng cấp vũ khí đang dùng, nội tại, hoặc tiến hoá. */
  choices(run, rnd, n = 3, previous = []) {
    if (this.extraLevel(run)) {
      const pool = WEAPONS.filter(k => UPG[k].kind === 'effect' && !run.build[k]);
      shuffle(pool, rnd);
      return pool.filter(k => !previous.includes(k)).slice(0, n);
    }
    const pn = this.count(run, 'passive');
    const weapons = WEAPONS.filter(k => run.build[k]);
    // Giữ đủ ô cho cả hai công thức, kể cả khi dùng chung nội tại.
    const missing = new Set(weapons.map(k => EVO[k].passive).filter(p => !run.build[p]));
    const reserve = pn + missing.size >= MAX_PASSIVES;
    const pass = Object.keys(UPG).filter(k => UPG[k].kind === 'passive' &&
      (run.build[k] || !reserve || missing.has(k)) && this.lv(run, k) < UPG[k].max);
    shuffle(weapons, rnd);
    shuffle(pass, rnd);
    const out = [], upgrades = [];
    for (const k of weapons) {
      const l = run.build[k], p = EVO[k].passive;
      const limit = UPG[k].max;
      if (l === limit && run.build[p]) out.push('evo_' + k);
      if (l < limit) upgrades.push(k);
      if (l >= limit - 1 && pass.includes(p)) {
        pass.splice(pass.indexOf(p), 1);
        pass.unshift(p);
      }
    }
    if (reserve) {
      for (const p of missing) {
        out.push(p);
        pass.splice(pass.indexOf(p), 1);
      }
    }
    if (previous.length) {
      // Giữ thẻ tiến hoá, ưu tiên thẻ mới cho các vị trí còn lại.
      const pool = upgrades.concat(pass);
      out.push(...pool.filter(k => !previous.includes(k)), ...pool.filter(k => previous.includes(k)));
    } else {
      if (upgrades.length) out.push(upgrades.shift());
      if (pass.length) out.push(pass.shift());
      out.push(...upgrades, ...pass);
    }
    out.splice(n);
    shuffle(out, rnd);
    if (out.length === 0) return ['gold', 'food'];
    return out;
  },

  apply(run, player, k, w) {
    if (k === 'gold') { run.score += 100; run.coins += 10; return; }
    if (k === 'food') { player.heal(w, 50); return; }
    if (UPG[k].kind === 'effect' && !run.build[k] && this.count(run, 'effect') >= MAX_EFFECTS) return;
    if (UPG[k].kind === 'evo') {
      const base = UPG[k].base;
      if (run.build[base] !== UPG[base].max || !run.build[EVO[base].passive]) return;
      run.build[base] = EVO_LEVEL; Medals.earn(2);
      player.heal(w, 30, true);
      w.vfx('nova', player.x, player.y, 1.4, 0.85);
      w.text(player.x, player.y - 34, 'TIẾN HOÁ!', 'rgb(255,140,255)');
      w.shake = 14;
      return;
    }
    if (this.lv(run, k) >= UPG[k].max) return;
    run.build[k] = (run.build[k] || 0) + 1;
    if (k === 'heart') {
      player.maxHp = this.stats(run).maxHp;
      player.heal(w, 12, true);
    }
  },

  /** Dòng mô tả cho lần nâng cấp kế tiếp của k. */
  nextDesc(run, k) {
    const u = UPG[k], l = run.build[k] || 0;
    return (u.kind === 'weapon' || u.kind === 'effect') ? u.desc[Math.min(l, u.desc.length - 1)] : u.desc[0];
  },

  /** Giá trị một ô trong bảng chỉ số của vũ khí k ở cấp l. */
  cell(k, col, l, st) {
    const v = WSTAT[k][col[0]][l];
    if (col[2] === 'd') return String(Math.round(v * st.dmg));
    if (col[2] === 's') return (v * st.cd / 60).toFixed(2).replace('.', ',') + 's';
    return String(v);
  },
  lvText(l) { return l >= EVO_LEVEL ? '★' : String(l); },

  /** Các dòng chỉ số "hiện tại → sau nâng" cho thẻ lên cấp. */
  statLines(run, k) {
    const u = UPG[k], l = run.build[k] || 0, st = this.stats(run);
    if (u.kind === 'weapon' || u.kind === 'effect') {
      return WCOLS[k].map(c => {
        const b = this.cell(k, c, l + 1, st);
        if (!l) return c[1] + ': ' + b;
        const a = this.cell(k, c, l, st);
        return c[1] + ': ' + (a === b ? b : a + ' → ' + b);
      });
    }
    if (u.kind === 'passive') {
      const lines = [l ? PFMT[k](l) + ' → ' + PFMT[k](l + 1) : PFMT[k](1)];
      if (!l) {
        if ((k === 'might' && run.build.crit) || (k === 'crit' && run.build.might)) lines.push('Cộng hưởng: +5% chí mạng');
        if ((k === 'heart' && run.build.armor) || (k === 'armor' && run.build.heart)) lines.push('Cộng hưởng: +1 giáp');
        if ((k === 'speed' && run.build.agility) || (k === 'agility' && run.build.speed)) lines.push('Cộng hưởng: −10% hồi lướt');
      }
      return lines;
    }
    if (u.kind === 'evo') return WCOLS[u.base].map(c => c[1] + ': ' + this.cell(u.base, c, UPG[u.base].max, st) + ' → ' + this.cell(u.base, c, EVO_LEVEL, st));
    return [];
  },
  /** Gợi ý ghép tiến hoá hiển thị cuối thẻ. */
  evoHint(run, k) {
    const u = UPG[k];
    if ((u.kind === 'weapon' || u.kind === 'effect') && EVO[k]) return 'Tiến hoá: cấp ' + u.max + ' + ' + UPG[EVO[k].passive].name;
    if (u.kind === 'passive') {
      const w = WEAPONS.find(w => run.build[w] && EVO[w].passive === k);
      if (w) return 'Ghép ' + UPG[w].name + ' cấp ' + UPG[w].max + ' → ' + EVO[w].name;
    }
    if (u.kind === 'evo') return 'Cần: ' + UPG[u.base].name + ' cấp ' + UPG[u.base].max + ' + ' + UPG[EVO[u.base].passive].name;
    return '';
  },

  /** Ảnh biểu tượng phóng nguyên lần sao cho cạnh lớn nhất ~ size px (tint*: đổi màu để phân biệt biểu tượng dùng chung). */
  icon(k, size) {
    const u = UPG[k] || { icon: CORES[k].icon };
    const path = u.icon;
    return Assets.cached('icon' + k + path + size, () => {
      let im = Assets.img(path);
      if (u.tint) im = Assets.tint(im, 0.7, 1.1, 1.5);
      else if (u.tint2) im = Assets.tint(im, 1.5, 0.8, 0.7);
      else if (u.tint3) im = Assets.tint(im, 0.8, 1.4, 1.0);
      return Assets.scale(im, Math.max(1, Math.floor(size / Math.max(im.width, im.height))));
    });
  },
  coreIcon(k, size) {
    return Assets.cached('cicon' + k + size, () => {
      const im = Assets.img(CORES[k].icon);
      return Assets.scale(im, Math.max(1, Math.floor(size / Math.max(im.width, im.height))));
    });
  },
};

// ======================= Sổ tay nâng cấp =======================
/** Bảng hướng dẫn: công thức tiến hoá, chỉ số từng cấp của vũ khí và nội tại. Dùng làm lớp phủ trong menu / lúc tạm dừng. */
class Codex {
  constructor(run) {
    this.run = run || null; this.page = 0; this.nW = Object.keys(EVO).length; this.pages = this.nW + 3;
    this.prev = { x: 96, y: 330, w: 56, h: 90 }; this.next = { x: 1128, y: 330, w: 56, h: 90 };
    this.close = { x: W / 2 - 110, y: 604, w: 220, h: 44 };
  }
  rects() { return [this.prev, this.next, this.close]; }

  /** Trả về true khi người chơi đóng sổ tay. */
  update(inp) {
    if (inp.anyPressed('ArrowLeft', 'KeyA') || inp.clickedIn(this.prev)) { this.page = (this.page + this.pages - 1) % this.pages; Audio_.play('move'); }
    if (inp.anyPressed('ArrowRight', 'KeyD') || inp.clickedIn(this.next)) { this.page = (this.page + 1) % this.pages; Audio_.play('move'); }
    if (inp.confirmPressed() || inp.pausePressed() || inp.wasPressed('KeyH') || inp.clickedIn(this.close)) { Audio_.play('cancel'); return true; }
    return false;
  }

  stats() { return this.run ? Build.stats(this.run) : { dmg: 1, cd: 1 }; }

  render(g) {
    const X = 90, Y = 60, PW = 1100, PH = 600;
    g.fillStyle = 'rgba(0,0,0,0.78)'; g.fillRect(0, 0, W, H);
    Ui.panel(g, X, Y, PW, PH);
    const titles = ['SỔ TAY · TIẾN HOÁ VŨ KHÍ'].concat(Object.keys(EVO).map(k => 'SỔ TAY · ' + UPG[k].name.toUpperCase())).concat(['SỔ TAY · NỘI TẠI', 'SỔ TAY · LÕI']);
    Ui.centered(g, titles[this.page], W / 2, Y + 50, Ui.font(true, 32), GOLD);
    if (this.page === 0) this.renderOverview(g);
    else if (this.page <= this.nW) this.renderWeapon(g, Object.keys(EVO)[this.page - 1]);
    else if (this.page === this.nW + 1) this.renderPassives(g);
    else this.renderCores(g);
    // mũi tên + chấm trang + nút đóng
    Ui.centered(g, '◀', this.prev.x + 28, this.prev.y + 58, Ui.font(true, 40), 'rgb(190,235,255)');
    Ui.centered(g, '▶', this.next.x + 28, this.next.y + 58, Ui.font(true, 40), 'rgb(190,235,255)');
    for (let i = 0; i < this.pages; i++) {
      g.fillStyle = i === this.page ? GOLD : 'rgba(255,255,255,0.3)';
      g.fillRect(W / 2 - this.pages * 11 + i * 22, Y + 66, 14, 6);
    }
    Ui.button(g, this.close, 'Đóng', false);
    Ui.centered(g, Game.input.touchMode ? 'Chạm ◀ ▶ để chuyển trang' : '◀ ▶ hoặc A / D chuyển trang · H / Esc / Enter đóng', W / 2, Y + PH - 4 + 22, Ui.font(false, 15), 'rgb(200,200,215)');
  }

  icon(g, k, x, y, size) {
    const im = Build.icon(k, size);
    g.drawImage(im, x + (size - im.width) / 2, y + (size - im.height) / 2);
  }

  renderOverview(g) {
    const run = this.run;
    Ui.centered(g, 'Chính cấp 5 hoặc phụ cấp 2 + nội tại cấp 1 trở lên. Game giữ ô cho nội tại còn thiếu.', W / 2, 160, Ui.font(false, 17), '#fff');
    let y = 178;
    for (const k in EVO) {
      const e = EVO[k], have = run ? (run.build[k] || 0) : 0;
      g.fillStyle = have === EVO_LEVEL ? 'rgba(255,215,90,0.14)' : have > 0 ? 'rgba(120,200,255,0.12)' : 'rgba(255,255,255,0.05)'; g.fillRect(130, y, 1020, 33);
      this.icon(g, k, 140, y + 3, 26);
      Ui.shadowText(g, UPG[k].name + ' · C' + UPG[k].max, 182, y + 23, Ui.font(true, 16), '#fff');
      Ui.shadowText(g, '+', 380, y + 24, Ui.font(true, 26), GOLD);
      this.icon(g, e.passive, 410, y + 3, 26);
      Ui.shadowText(g, UPG[e.passive].name, 452, y + 23, Ui.font(true, 18), '#fff');
      Ui.shadowText(g, '=', 640, y + 24, Ui.font(true, 26), GOLD);
      Ui.shadowText(g, '★ ' + e.name, 672, y + 23, Ui.font(true, 18), 'rgb(255,200,255)');
      y += 35;
    }
  }

  renderWeapon(g, k) {
    const run = this.run, st = this.stats(), cols = WCOLS[k], have = run ? (run.build[k] || 0) : 0;
    this.icon(g, k, 130, 128, 40);
    Ui.shadowText(g, UPG[k].name, 182, 160, Ui.font(true, 24), '#fff');
    Ui.shadowText(g, UPG[k].desc[0], 182 + 260, 160, Ui.font(false, 17), 'rgb(210,210,225)');
    const x0 = 130, cw = 130, noteX = x0 + 90 + cols.length * cw;
    let y = 206;
    Ui.shadowText(g, 'Cấp', x0 + 10, y, Ui.font(true, 17), 'rgb(255,230,150)');
    cols.forEach((c, i) => Ui.shadowText(g, c[1], x0 + 90 + i * cw, y, Ui.font(true, 17), 'rgb(255,230,150)'));
    Ui.shadowText(g, 'Thay đổi', noteX, y, Ui.font(true, 17), 'rgb(255,230,150)');
    y += 16;
    for (let l = 1; l <= EVO_LEVEL; l++) {
      const evo = l === EVO_LEVEL;
      if (!evo && l > UPG[k].max) continue;
      g.fillStyle = evo ? 'rgba(255,140,255,0.13)' : l === have ? 'rgba(255,215,90,0.18)' : (l % 2 ? 'rgba(255,255,255,0.05)' : 'rgba(255,255,255,0.0)');
      g.fillRect(x0, y, 1020, 42);
      const cy = y + 28, col = evo ? 'rgb(255,200,255)' : '#fff';
      Ui.shadowText(g, (evo ? '★ Tiến hoá' : 'Cấp ' + l) + (l === have && !evo ? ' •' : ''), x0 + 10, cy, Ui.font(true, evo ? 14 : 18), col);
      cols.forEach((c, i) => Ui.shadowText(g, Build.cell(k, c, l, st), x0 + 90 + i * cw, cy, Ui.font(false, 19), col));
      Ui.shadowText(g, evo ? EVO[k].name + ': ' + EVO[k].desc : UPG[k].desc[l - 1], noteX, cy, Ui.font(false, 15), evo ? 'rgb(255,200,255)' : 'rgb(210,210,225)');
      y += 46;
    }
    const pk = EVO[k].passive;
    this.icon(g, pk, 130, y + 12, 32);
    Ui.shadowText(g, 'Tiến hoá: ' + UPG[k].name + ' cấp ' + UPG[k].max + ' + ' + UPG[pk].name + ' (' + PFMT[pk](1) + ' ở cấp 1)  →  ' + EVO[k].name, 172, y + 34, Ui.font(true, 18), 'rgb(255,200,255)');
    if (st.dmg !== 1) Ui.shadowText(g, 'Sát thương / thời gian hồi trong bảng đã tính nội tại của bạn.', 130, y + 66, Ui.font(false, 14), 'rgb(170,170,190)');
  }

  renderPassives(g) {
    const run = this.run;
    const hdr = Ui.font(true, 17), c = 'rgb(255,230,150)';
    Ui.shadowText(g, 'Nội tại', 190, 164, hdr, c);
    Ui.shadowText(g, 'Mỗi cấp', 400, 164, hdr, c);
    Ui.shadowText(g, 'Tối đa', 690, 164, hdr, c);
    Ui.shadowText(g, 'Ghép tiến hoá', 900, 164, hdr, c);
    let y = 172;
    for (const k in UPG) {
      if (UPG[k].kind !== 'passive') continue;
      const have = run ? (run.build[k] || 0) : 0;
      g.fillStyle = have ? 'rgba(255,215,90,0.16)' : 'rgba(255,255,255,0.05)'; g.fillRect(130, y, 1020, 33);
      this.icon(g, k, 138, y + 3, 26);
      Ui.shadowText(g, UPG[k].name, 180, y + 24, Ui.font(true, 17), '#fff');
      if (have) Ui.shadowText(g, 'cấp ' + have, 330, y + 24, Ui.font(false, 12), GOLD);
      Ui.shadowText(g, UPG[k].desc[0], 400, y + 24, Ui.font(false, 14), 'rgb(210,210,225)');
      Ui.shadowText(g, PFMT[k](UPG[k].max), 690, y + 24, Ui.font(true, 15), 'rgb(120,255,140)');
      const names = WEAPONS.filter(w => EVO[w].passive === k).map(w => UPG[w].name);
      Ui.shadowText(g, names.join(' / '), 900, y + 24, Ui.font(false, 12), 'rgb(255,200,255)');
      y += 33;
    }
    Ui.centered(g, 'Cộng hưởng · Sức Mạnh + Bạo Kích: +5% chí mạng     |     Tim Bền + Giáp Ninja: +1 giáp     |     Giày Gió + Linh Hoạt: −10% hồi lướt',
      W / 2, 591, Ui.font(true, 14), GOLD);
  }

  renderCores(g) {
    const run = this.run;
    Ui.centered(g, 'Tới cấp ' + CORE_LEVELS.join(' / ') + ' bạn được chọn 1 trong 3 LÕI.', W / 2, 160, Ui.font(false, 17), '#fff');
    const hx = [190, 420, 690, 830, 960];
    ['Lõi', 'Hiệu ứng', 'Bạc', 'Vàng', 'Kim cương'].forEach((t, i) => Ui.shadowText(g, t, [190, 400, 760, 880, 1000][i], 192, Ui.font(true, 15), 'rgb(255,230,150)'));
    let y = 200;
    for (const k in CORES) {
      const c = CORES[k], have = run && run.cores && run.cores[k] !== undefined;
      g.fillStyle = have ? 'rgba(255,215,90,0.16)' : 'rgba(255,255,255,0.05)'; g.fillRect(130, y, 1020, 26);
      const ic = Build.coreIcon(k, 24); g.drawImage(ic, 138 + (24 - ic.width) / 2, y + 1);
      Ui.shadowText(g, c.name, 190, y + 19, Ui.font(true, 15), '#fff');
      Ui.shadowText(g, c.d('…'), 400, y + 19, Ui.font(false, 12), 'rgb(210,210,225)');
      for (let t = 0; t < 3; t++) Ui.shadowText(g, String(c.v[t]).replace('.', ','), [760, 880, 1000][t], y + 19, Ui.font(true, 15), TIERS[t].main);
      y += 28;
    }
    Ui.centered(g, 'Số lõi được chọn: ' + (run ? run.corePicked : 0) + ' / ' + CORE_LEVELS.length + '  ·  Lần chọn sau càng dễ ra Vàng / Kim cương.', W / 2, y + 20, Ui.font(false, 14), 'rgb(200,200,215)');
  }
}
