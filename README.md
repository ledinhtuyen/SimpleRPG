# Ninja Adventure – Truy Quét Yêu Quái

Chọn một ninja, vượt 10 ải và đánh bại **Tướng Quân Quỷ Đỏ** ở Đền Quỷ.

- **Desktop** dùng JDK 8 trở lên, chạy `bash run.sh` hoặc `run.bat` trên Windows.
- **Web** chạy `python3 -m http.server 8000 --directory web` rồi mở [trò chơi](http://localhost:8000/) hoặc [phòng thử 8 lõi](http://localhost:8000/?demo=cores).

## Hành trình và phần thưởng

Hạ hết đợt quái cuối và trùm nếu có để mở cổng. Bản đồ rộng 60 × 34 ô, địa hình thay đổi theo ván.

| Ải | Bản đồ | Điểm đáng chú ý |
|---|---|---|
| 1 | Rừng Lá | Chọn Hỏa Cầu Hộ Thể, Sấm Sét, Mìn Nổ hoặc Phi Đao Quay Lại khi qua cổng |
| 2 | Đầm Nước | Chọn lõi đầu tiên |
| 3 | Hang Dơi | Vũ khí chính tự lên cấp 3 nếu chưa đạt |
| 4 | Sa Mạc Cát | Hạ Slime khổng lồ, qua cổng chọn một trong hai nhánh tiến hóa |
| 5–6 | Núi Lửa và Hang Dung Nham | Mỗi ải nhận thêm một lõi |
| 7 | [Hồ Băng](docs/screenshots/ice.png) | Lách qua các khoảng nước để tiếp cận thủy quái |
| 8 | [Rừng Đom Đóm](docs/screenshots/night.png) | Giữ khoảng cách với đàn dơi trong bóng tối |
| 9 | [Thành Đá](docs/screenshots/fort.png) | Tìm đường qua ba lớp tường có lối mở so le |
| 10 | Đền Quỷ | Đối đầu Tướng Quân Quỷ Đỏ |

## Ninja và nâng cấp

Dùng **A/D** hoặc mũi tên trái/phải ở menu để chọn ninja. Mỗi ninja mang sẵn vũ khí chính.

| Ninja | Vũ khí | Đặc tính | Hai nhánh tiến hóa |
|---|---|---|---|
| Lá Xanh | Cung | Hạ 10 địch hồi 2% máu | Xuyên Vân / Mưa Tên |
| Lam Thủy | Quạt | 20% cơ hội làm chậm | Băng Phong / Cuồng Phong |
| Hắc Ảnh | Kunai Tự Dẫn | Chí mạng giúp hồi lướt nhanh hơn | Vô Ảnh / Đoạt Mệnh |
| Hỏa Long | Đao | Đòn đánh thiêu đốt | Huyết Đao / Viêm Đao |
| Thanh Phong | Phi Tiêu | Lướt tăng 40% tốc đánh | Bão Phi Tiêu / Lôi Tiêu |

- Thu ngọc kinh nghiệm để nâng vũ khí chính, một vũ khí phụ và tối đa 4 trong 8 nội tại. Mỗi món có 3 cấp. Tiến hóa vũ khí chính không yêu cầu nội tại.
- Nhấn **R** để đổi thẻ khi lên cấp, ban đầu có 3 lượt mỗi ván. Phần thưởng qua cổng không đổi được. Nhấn **H** khi chọn thẻ hoặc tạm dừng để xem Sổ tay.
- Mỗi lần nhận lõi, chọn một trong ba thẻ. Tám lõi gồm Lướt Sét, Bùng Nổ, Cuồng Chiến, Bất Khuất, Hồi Sinh, Phản Đòn, Tụ Khí và Tàn Ảnh. Mỗi lõi chỉ nhận một lần.

## Nhẫn thuật

Nhấn **Q** hoặc chạm **TẤT SÁT** khi đầy năng lượng. Bắt đầu với 50%, cần 20 giây giao chiến để nạp từ 0% lên 100%. Năng lượng giữ qua ải. Khi tạm dừng, dùng **Backspace** để về menu.

| Ninja | Nhẫn thuật | Tác dụng |
|---|---|---|
| Lá Xanh | Vạn Mộc | Trói địch 2,5 giây và hồi 12% máu tối đa |
| Lam Thủy | Thủy Ngục | Đóng băng địch 3 giây |
| Hắc Ảnh | Ảnh Phân Thân | Ba phân thân tấn công liên tục trong 3 giây |
| Hỏa Long | Hỏa Long | Quét một đường lửa về phía mục tiêu gần nhất |
| Thanh Phong | Bão Kiếm | Hút và chém quái gần đó trong 1,5 giây |

Trùm vẫn nhận sát thương nhưng miễn nhiễm trói, đóng băng và hút.

## Tinh anh và trạm nghỉ

Từ ải 2, mỗi đợt có một tinh anh. Cuồng Nộ tăng tốc khi yếu máu, Băng Giá làm chậm, Hộ Vệ tạo khiên, Hư Không dịch chuyển và Sinh Trưởng hồi máu. Rương của tinh anh chứa 12 vàng và hồi tối đa 15 máu.

Giữa các ải, bấm phím **1–5** hoặc chọn từng món ở trạm. Mỗi món mua được một lần mỗi trạm. Nhấn **Enter** để đi tiếp. Vàng dư giữ đến hết ván.

| Món | Giá | Tác dụng |
|---|---:|---|
| Cơm nắm | 15 | Hồi 25% máu tối đa |
| Đổi vận | 20 | Thêm một lượt đổi thẻ |
| Ngọc kinh nghiệm | 25 | Nhận 20 EXP cơ bản |
| Tu luyện | 40 | Nâng một nội tại ngẫu nhiên đang có và chưa tối đa |
| Bí kíp | 60 | Nhận một lượt chọn thẻ |

Khi trang bị đã đạt tối đa, trạm tiếp theo thay Ngọc kinh nghiệm bằng **Trà xanh** giá 25 vàng để nạp 50% năng lượng nhẫn thuật. Đổi vận và Bí kíp cũng ngừng bán.

## Thành tựu và Vô tận

Hạ tinh anh, tiến hóa vũ khí và vượt 10 ải để đạt ba thành tựu. Chiến thắng ải 10 mở **Vô tận**. Nhấn **V** ở màn chiến thắng để giữ trang bị và sang vòng mới, hoặc chọn **Vô tận** từ menu để bắt đầu ván mới. Mỗi vòng đổi bản đồ, tăng sức mạnh của quái và máu trùm. Thời gian từng ải được cộng dồn qua các vòng.

Thành tựu được lưu tại máy chơi trong `medals.dat` trên Java và bộ nhớ cục bộ của trình duyệt trên Web. Không lưu giữa ván.
