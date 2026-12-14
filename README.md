# Ninja Adventure – Truy Quét Yêu Quái

Bạn vào vai một ninja vượt qua 7 ải để phong ấn **Tướng Quân Quỷ Đỏ**.

## Cách chơi

- **Chiến đấu** bằng cách vừa di chuyển vừa ném phi tiêu. Lướt đúng lúc để né đòn và thoát khỏi vòng vây.
- **Lên cấp** bằng cách thu thập ngọc kinh nghiệm do yêu quái đánh rơi. Mỗi lần lên cấp, chọn một trong ba thẻ ngẫu nhiên để nâng cấp vũ khí hoặc tăng sức mạnh cho ninja.
- **Vượt ải** bằng cách hạ đủ yêu quái ở đợt cuối để mở cổng. Nếu ải có trùm, bạn phải đánh bại trùm trước khi đi tiếp.

## Thử lõi trên Web

Chạy `python3 -m http.server 3000 --directory web` rồi mở [phòng thử](http://localhost:3000/?demo=cores). Chọn vũ khí và bấm phẩm cấp để thử một lõi. Nhấn **T** hoặc **Thử lõi khác** để bắt đầu lại. Phòng thử không lưu điểm cao.

- **Lướt Sét** gây sát thương một lần cho mỗi quái trên đường lướt.
- **Bùng Nổ** có cơ hội gây sát thương quanh quái vừa hạ. Vụ nổ không kích hoạt nổ dây chuyền.
- **Cuồng Chiến** tăng tốc đánh theo phần máu đã mất.
- **Bất Khuất** tạo khiên trong 5 giây khi máu dưới 35%, hồi sau 30 giây.

Phòng thử cho Cuồng Chiến và Bất Khuất bắt đầu với 30% máu. Trong [chế độ thường](http://localhost:3000/), bạn chọn lõi ở cấp 4, 9, 15 và 22.
