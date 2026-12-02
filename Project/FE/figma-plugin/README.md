# Morning Leaf Cafe – Figma screen generator

Plugin vẽ toàn bộ 32 màn hình của Group Project vào Figma theo design system Morning Leaf.

## Cách import

1. Mở **Figma Desktop** (plugin dev chỉ chạy trên bản Desktop), tạo một file Design mới.
2. Menu **Plugins → Development → Import plugin from manifest…**, chọn file `manifest.json` trong thư mục này.
3. Chạy **Plugins → Development → Morning Leaf Cafe Screens**.
4. Chờ vài giây, plugin tạo 5 trang:

| Trang | Màn hình |
|---|---|
| 00 · Cover & Design System | Màu, chữ, component, danh sách màn hình |
| 01 · Customer & Guest | C01–C09, G01–G03 (12) |
| 02 · Staff | S01–S03 (3) |
| 03 · Branch Manager | M01–M07 (7) |
| 04 · Admin | A01–A10 (10) |

Phía trên mỗi frame có một dòng chú thích màu xanh ghi **mã nhiệm vụ** (khớp file `Project/Phan_Cong_Nhiem_Vu.xlsx`) và quy tắc nghiệp vụ liên quan.

## Lưu ý

- Font: nếu máy chưa cài **Alata, Instrument Sans, Spline Sans Mono** (Google Fonts) thì plugin tự dùng Inter / Roboto Mono. Cài 3 font này rồi chạy lại để giống thiết kế nhất.
- Icon là hình tròn giữ chỗ, tên layer `icon/<tên Material Symbol>` để biết cần dùng icon nào.
- Ảnh là khung giữ chỗ `Image/<tên>`, lấy ảnh thật từ các trang HTML trong `stitch_morning_green_cafe_ordering`.
- Chạy lại plugin sẽ tạo thêm 5 trang mới (không ghi đè), xóa trang cũ nếu cần.
