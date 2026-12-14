'use strict';

// Chỉ tải trong chế độ thử lõi. Mỗi lần chọn bắt đầu một lượt độc lập.
export function showCoreDemo() {
  const panel = document.createElement('dialog');
  panel.id = 'core-demo';
  panel.innerHTML = `
    <small>NINJA ADVENTURE &nbsp; / &nbsp; PHÒNG THỬ</small>
    <h1>Lõi thức tỉnh</h1>
    <p>Chọn vũ khí, rồi chọn phẩm cấp để vào ải. Điểm thử không được lưu.</p>
    <div class="weapons"></div><section></section>
    <footer>Di chuyển bằng WASD · Lướt bằng Space · Nhấn T để thử lại</footer>`;
  let weapon = 'blade';
  for (const k of Object.keys(STARTERS)) {
    const b = document.createElement('button');
    b.textContent = UPG[k].name;
    b.onclick = () => {
      weapon = k;
      for (const el of panel.querySelectorAll('.weapons button')) el.classList.toggle('active', el === b);
    };
    panel.querySelector('.weapons').append(b);
    if (k === weapon) b.className = 'active';
  }
  const descriptions = {
    volt: 'Lướt qua quái để gây sát thương một lần mỗi mục tiêu.',
    burst: 'Hạ quái có cơ hội phát nổ, gây 20 sát thương trong bán kính 90 px.',
    rage: 'Càng ít máu, đánh càng nhanh. Bắt đầu thử với 30% máu.',
    guard: 'Dưới 35% máu nhận khiên trong 5 giây. Hồi sau 30 giây.',
  };
  for (const k of Object.keys(descriptions)) {
    const c = CORES[k], card = document.createElement('article');
    card.innerHTML = `<img src="res/${c.icon}" alt=""><h2>${c.name}</h2><p>${descriptions[k]}</p>`;
    TIERS.forEach((t, i) => {
      const b = document.createElement('button');
      b.style.color = t.main;
      b.innerHTML = `${t.name} <strong>${c.v[i]}${['burst','rage'].includes(k) ? '%' : ''}</strong>`;
      b.onclick = () => {
        Audio_.unlock();
        const run = new Run(0, weapon);
        run.cores[k] = i;
        if (k === 'rage' || k === 'guard') run.hp = Math.floor(run.hp * 0.3);
        panel.close(); panel.remove();
        Game.setScreen(new PlayScreen(run));
      };
      card.append(b);
    });
    panel.querySelector('section').append(card);
  }
  document.body.append(panel);
  panel.oncancel = e => e.preventDefault();
  panel.showModal();
}
