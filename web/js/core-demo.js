'use strict';

// Chỉ tải trong chế độ thử lõi. Mỗi lần chọn bắt đầu một lượt độc lập.
export function showCoreDemo() {
  const panel = document.createElement('dialog');
  panel.id = 'core-demo';
  panel.innerHTML = `
    <small>NINJA ADVENTURE &nbsp; / &nbsp; PHÒNG THỬ</small>
    <h1>Lõi thức tỉnh</h1>
    <p>Chọn ninja, rồi chọn một lõi để vào ải. Điểm thử không được lưu.</p>
    <div class="weapons"></div><section></section>
    <footer>Di chuyển bằng WASD · Lướt bằng Space · Nhấn T để thử lại</footer>`;
  let weapon = 'blade';
  for (const k of MAIN) {
    const b = document.createElement('button');
    b.textContent = SKIN_NAMES[MAIN.indexOf(k)] + ' · ' + UPG[k].name;
    b.onclick = () => {
      weapon = k;
      for (const el of panel.querySelectorAll('.weapons button')) el.classList.toggle('active', el === b);
    };
    panel.querySelector('.weapons').append(b);
    if (k === weapon) b.className = 'active';
  }
  for (const [k, c] of Object.entries(UPG)) {
    if (c.kind !== 'core') continue;
    const card = document.createElement('article');
    card.innerHTML = `<img src="res/${c.icon}" alt=""><h2>${c.name}</h2><p>${c.desc[0]}</p>`;
    const b = document.createElement('button');
    b.textContent = 'Thử ngay';
    b.onclick = () => {
      Audio_.unlock();
      const run = new Run(MAIN.indexOf(weapon));
      run.cores[k] = true;
      if (k === 'rage') run.hp = Math.floor(run.hp * 0.3);
      panel.close(); panel.remove();
      Game.setScreen(new PlayScreen(run));
    };
    card.append(b);
    panel.querySelector('section').append(card);
  }
  document.body.append(panel);
  panel.oncancel = e => e.preventDefault();
  panel.showModal();
}
