# Ninja Adventure – Truy Quét Yêu Quái

Game hành động nhìn từ trên xuống viết bằng Java thuần (AWT/Swing, không thư viện ngoài).
Bạn là một ninja trẻ băng qua **5 ải**, mỗi ải gồm **2 đợt yêu quái**, để phong ấn **Tướng Quân Quỷ Đỏ**.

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
- Quái rơi vàng, thuốc hồi máu, cơm nắm và ngọc phi tiêu ba.
- 5 ninja để chọn ở menu; điểm cao nhất lưu trong `highscore.txt`.

## Cấu trúc mã nguồn

```
src/game/
  Launcher.java        điểm vào
  core/                cửa sổ + vòng lặp (Game), input, cấu hình, điểm cao
  gfx/                 nạp/cắt ảnh (Assets), hoạt ảnh
  audio/               SFX và nhạc nền
  world/               tile, sinh bản đồ (LevelGenerator), định nghĩa 5 ải (Stages)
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
