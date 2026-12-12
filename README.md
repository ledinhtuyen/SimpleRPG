# Ninja Adventure – Truy Quét Yêu Quái

Game hành động nhìn từ trên xuống viết bằng Java thuần (AWT/Swing, không thư viện ngoài).
Bạn là một ninja trẻ băng qua **7 ải**, mỗi ải gồm **2 đợt yêu quái**, để phong ấn **Tướng Quân Quỷ Đỏ**.

## Chạy game

Cần JDK 8 trở lên. Từ thư mục gốc của dự án:

```bash
./run.sh        # Linux/macOS
run.bat         # Windows
```

Hoặc mở dự án trong Eclipse (đã có `.project`/`.classpath`) và chạy `game.Launcher`.
Game phải được chạy từ thư mục gốc để tìm thấy thư mục `res/`.

## Điều khiển

| Phím / chuột | Hành động |
| --- | --- |
| `W A S D` hoặc phím mũi tên | Di chuyển |
| Chuột trái (giữ) | Ném phi tiêu theo hướng con trỏ |
| `Space` / `Shift` | Lướt né (bất tử trong chốc lát) |
| `P` / `Esc` | Tạm dừng |
| `M` | Tắt/bật âm thanh |

## Nội dung

- **Ải 1 – Rừng Lá**, **Ải 2 – Đầm Nước**, **Ải 3 – Sa Mạc Cát** (trùm *Slime Khổng Lồ*),
  **Ải 4 – Núi Lửa** (dung nham gây sát thương), **Ải 5 – Đền Quỷ** (trùm *Tướng Quân Quỷ Đỏ*).
- Bản đồ được sinh ngẫu nhiên (cố định theo ải) và luôn đảm bảo đi được tới cổng.
- Cổng sang ải kế mở khi diệt được từ 70% quái của đợt cuối (ải có trùm thì phải hạ trùm).
- 5 kiểu AI quái: đuổi theo, bay lượn, nhảy bật, bắn đạn, lao húc.
- Quái rơi vàng, thuốc hồi máu, cơm nắm, ngọc phi tiêu ba và ngọc kinh nghiệm để lên cấp.
- 5 ninja để chọn ở menu; điểm cao nhất lưu trong `highscore.txt`.

## Cấu trúc mã nguồn

```
src/game/
  Launcher.java        điểm vào
  core/                cửa sổ + vòng lặp (Game), input, cấu hình, điểm cao
  gfx/                 nạp/cắt ảnh (Assets), hoạt ảnh
  audio/               SFX và nhạc nền
  world/               tile, sinh bản đồ (LevelGenerator), định nghĩa 7 ải (Stages)
  entity/              người chơi, quái, trùm, đạn, vật phẩm, hiệu ứng, World
  screen/              menu, dẫn truyện, màn chơi, màn kết thúc
res/                   đồ họa và âm thanh đã chọn lọc từ gói Ninja Adventure
```

## Đồ họa & âm thanh

Toàn bộ đồ họa, nhạc và hiệu ứng âm thanh lấy từ gói
[Ninja Adventure Asset Pack](https://pixel-boy.itch.io/ninja-adventure-asset-pack)
của **pixel-boy** (CC0). Xem `res/LICENSE-NinjaAdventure.txt`.
Repo chỉ chứa phần đang dùng; muốn dùng thêm asset khác, tải gói đầy đủ từ trang trên và copy vào `res/`.
Nhạc đã được đổi sang WAV mono 22 kHz để Java đọc trực tiếp.

> Các file `.docx`/`.pdf` ở thư mục gốc là tài liệu của phiên bản game cũ.

## Bản web (chơi trên trình duyệt, kể cả iPhone/iPad)

Thư mục `web/` là bản HTML5 Canvas viết lại từ bản Java, chơi được bằng bàn phím/chuột
hoặc cảm ứng (cần trái di chuyển, giữ bên phải để ném phi tiêu và tự ngắm, nút LƯỚT).

- Chạy thử trên máy: `cd web && python3 -m http.server 8000` rồi mở `http://localhost:8000`.
- Đưa lên mạng: bật GitHub Pages cho thư mục `web/` (hoặc copy thư mục này lên bất kỳ máy chủ tĩnh nào).
- Nhớ xoay ngang điện thoại. Âm thanh chỉ bật sau lần chạm đầu tiên (quy định của iOS).

## Quái phản đòn và chiêu thức

Mỗi loại quái có một chiêu riêng, báo hiệu trước bằng vòng đỏ lớn dần hoặc vệt đỏ chỉ hướng và nhấp nháy trắng:
- **Dập đất (SLAM)** - slime, chuột chũi, gấu mèo, cyclope, quái thú: vòng sóng xung kích quanh thân.
- **Bào tử (SPORES)** - nấm: bắn 8 viên theo vòng tròn.
- **Quạt đạn (FAN / FIRE_FAN)** - kappa, bạch tuộc (3 viên), hỏa quái, rồng (5 viên lửa).
- **Lao tới (LUNGE)** - dơi, linh hồn, rắn, đầu lâu: lao thẳng vào chỗ bạn đứng.
- **Triệu hồi (SUMMON)** - đèn lồng đỏ: gọi 2 con dơi.

Khi bị trúng phi tiêu, quái có thể **phản đòn** ngay bằng chiêu của mình (chắc chắn nếu bạn đứng sát, 30% nếu ở xa; hồi 2,5 giây). Có dấu "!" đỏ báo hiệu.

## Quái tìm đường theo bản đồ

Quái đi bộ không còn lao thẳng vào tường nữa. Mỗi khi ninja sang ô mới (và cứ 0,5 giây), game tính một **bản đồ hướng đi** (BFS 8 hướng, không cắt góc) từ vị trí người chơi. Quái nhìn thấy bạn thì đi thẳng tới, bị chắn thì đi theo bản đồ đó vòng qua cây, đá, tường. Quái bắn đạn sẽ di chuyển tới chỗ nhìn thấy bạn rồi mới bắn, và chiêu nhắm hướng chỉ tung ra khi không bị tường chắn.

## Lên cấp kiểu Vampire Survivors

- Quái chết rơi **ngọc kinh nghiệm** (xanh lá < tím < đỏ). Đi lại gần thì ngọc tự bay về, dọn xong ải thì toàn bộ ngọc còn lại bị hút về.
- Đủ kinh nghiệm thì **LÊN CẤP**: game tạm dừng và hiện 3 thẻ ngẫu nhiên, chọn bằng phím 1/2/3, mũi tên + Enter, chuột hoặc chạm.
- **Vũ khí** (tối đa 4, mỗi món 5 cấp): Phi Tiêu (thêm tiêu, xuyên quái), Kunai Tự Dẫn, Hỏa Cầu Hộ Thể, Hào Quang, Sấm Sét.
- **Nội tại** (tối đa 4, mỗi món 5 cấp): Sức Mạnh (+sát thương), Giày Gió (+tốc độ), Tim Bền (+máu tối đa), Giáp Ninja (giảm sát thương), Đồng Hồ Cát (giảm hồi chiêu), Bùa Hút (+tầm hút), Hồi Phục (tự hồi máu).
- Khi mọi thứ đã tối đa thì thẻ thưởng là Túi Vàng hoặc Cơm Nắm. Cấp và trang bị giữ nguyên qua các ải.
- Mỗi thẻ hiện **chỉ số hiện tại → sau khi nâng** (sát thương, số lượng, thời gian hồi, bán kính...) và gợi ý nội tại ghép để tiến hoá.

### Tiến hoá

Vũ khí đạt **cấp 5** + có **nội tại ghép** (cấp nào cũng được) thì lần lên cấp sau sẽ có thẻ **TIẾN HOÁ** (luôn hiện đầu tiên, hồi thêm 30 máu):

| Vũ khí (cấp 5) | + Nội tại | = Tiến hoá |
|---|---|---|
| Phi Tiêu | Sức Mạnh | Bão Phi Tiêu - 5 tiêu xuyên 3 quái |
| Kunai Tự Dẫn | Đồng Hồ Cát | Kunai Vô Ảnh - 5 kunai, phóng gần như liên tục |
| Hỏa Cầu Hộ Thể | Giáp Ninja | Hỏa Long Hộ Giáp - 6 cầu lửa, vòng rộng |
| Hào Quang | Tim Bền | Thái Dương - vòng khổng lồ, hồi 1 máu mỗi nhịp |
| Sấm Sét | Giày Gió | Thiên Lôi - 6 tia sét, đánh gần như liên tục |

Vũ khí cấp 4+ chưa có nội tại ghép sẽ hay được gợi ý nội tại đó trong thẻ.

### Sổ tay nâng cấp

Mở bằng mục **Sổ tay nâng cấp** ở menu, nút **Sổ tay (H)** khi tạm dừng hoặc khi đang chọn thẻ lên cấp. Có 7 trang: bảng công thức tiến hoá, bảng chỉ số từng cấp (1-5 và dạng tiến hoá) của 5 vũ khí, và bảng nội tại. Trong game, dòng "đang có" và số đã tính nội tại của bạn.

## Hoạt ảnh bước chân

Ninja và quái chỉ quay theo 4 hướng lên / xuống / trái / phải theo **hướng thực sự bước đi**. Khung hình đổi theo quãng đường đi được nên đứng yên thì không "chạy tại chỗ". Có độ trễ khi đổi hướng (chỉ đổi trục khi trục kia trội hẳn, và giữ hướng tối thiểu vài khung hình), nên sprite không còn bị nháy hướng liên tục như đang xoay tròn. Khi đứng yên và ném phi tiêu thì ninja quay theo hướng ngắm.

## Hiệu ứng kỹ năng
Hiệu ứng sấm sét, phi tiêu, hỏa cầu, vòng hào quang... dùng pack CC0 [PVFX Foundry](https://nerijs.itch.io/pvfx-foundry) (nerijs). Cắt sprite sheet bằng `python3 tools/pvfx_import.py <thư-mục-pack>`.
