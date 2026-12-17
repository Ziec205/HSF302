# HSF302 – Working with Spring Framework

Kho lưu trữ học tập và Group Project của môn **HSF302 – Working with Spring Framework** (3 tín chỉ, tiên quyết: PRJ301).

Group Project: **Morning Leaf Cafe – Coffee and Breakfast Ordering System**, hệ thống đặt cà phê và đồ ăn sáng cho chuỗi nhiều chi nhánh (đề tài #5).

## Môi trường

| Thành phần | Phiên bản |
|---|---|
| JDK | 21 |
| IDE | IntelliJ IDEA |
| Build | Maven (Maven Wrapper đi kèm project) |
| Framework | Spring Boot 4.0.9 (Spring MVC, Spring Data JPA, Spring Security, Validation) |
| View | Thymeleaf + Tailwind (theo thiết kế Morning Leaf) + Three.js |
| ORM | Hibernate / Jakarta Persistence |
| CSDL | Microsoft SQL Server |

## Cấu trúc thư mục

```
HSF302/
├── Business Plan/
│   └── Business_Plan.md            # Kế hoạch nghiệp vụ: vai trò, quy tắc BR01–BR26, chống bơm đơn S1–S9, kiến trúc
├── Conceptual DB/
│   ├── Conceptual_DB.drawio        # ERD khái niệm (bản cũ; bản mới: Dish, Voucher, 4 vai trò)
│   └── Conceptual_DB.png
├── Project/
│   ├── All/MorningLeafCafe/        # Source code Spring Boot của Group Project
│   └── Phan_Cong_Nhiem_Vu.xlsx     # Phân công nhiệm vụ chi tiết cho 5 thành viên
├── Tes_Exam/                       # Bài luyện đề Practical Exam
├── Document/                       # Slide môn học (chỉ lưu cục bộ)
└── README.md
```

### Cấu trúc package của project

```
com.morningleaf.mvc
├── MorningLeafCafeApplication.java
├── entity        # JPA entity + enum, chia theo nghiệp vụ:
│   ├── account   #   Account, Role, AccountStatus
│   ├── branch    #   Branch, PickupSlot, BranchStatus
│   ├── menu      #   Category, Dish, DishMedia, BranchDish, Combo, ComboDish
│   ├── order     #   Order, OrderDish, OrderCombo, RecurringOrder, ...
│   ├── payment   #   Payment + enum
│   ├── voucher   #   Voucher, CustomerVoucher, VoucherCampaign (voucher theo sự kiện)
│   ├── inventory #   Unit, Ingredient, DishIngredient (nguyên liệu, công thức món)
│   ├── finance   #   ReceivingAccount, Reconciliation (tài khoản nhận tiền, đối soát)
│   └── setting   #   SystemSetting (cài đặt kinh doanh của Admin)
├── repository    # Spring Data JPA repository (account / branch / menu / order / payment / voucher)
├── dto           # Form object + Bean Validation (account / branch / menu / order / payment / voucher)
├── service       # Interface service (account / branch / menu / order / payment / voucher / report)
│   └── impl      # Cài đặt service, cùng các thư mục con như trên
├── controller    # @Controller (admin / manager / staff / customer)
├── config        # SecurityConfig, AppSettings, PayOSConfig, ScheduledJobs (job định kỳ)
└── exception     # BusinessException, @ControllerAdvice

src/main/resources
├── db/migration  # Flyway: V1 schema, V2 dữ liệu mẫu, V3–V20 thay đổi sau đó (không dùng V12, V13; V15 dành cho kho chi nhánh)
├── templates     # View (Thymeleaf)
└── static        # css, js, images
```

**CSS Tailwind** được build sẵn vào `static/css/tailwind.css` để trang hiện đúng giao diện ngay, không bị giật khi chuyển trang. Class mới chưa build vẫn chạy nhờ bản CDN, nên lúc code không cần làm gì. Trước khi nộp hoặc demo thì build lại (cần Node.js), chạy trong `Project/All/MorningLeafCafe`:

```
npm install --no-save --no-package-lock tailwindcss@3.4.17 @tailwindcss/forms @tailwindcss/container-queries
npx tailwindcss -c tailwind.build.cjs -o src/main/resources/static/css/tailwind.css --minify
```

Schema do **Flyway** quản lý, Hibernate chỉ `validate`. Muốn đổi bảng thì thêm file mới với số tiếp theo (hiện mới nhất là `V22`, file kế tiếp là `V23__mo_ta.sql`), **không sửa** file đã chạy. Hai người không được dùng trùng một số version.

Luồng gọi: `Controller → Service → Repository → SQL Server`.

## Vai trò trong hệ thống

| Vai trò | Phụ trách |
|---|---|
| Admin | Quản lý toàn bộ chi nhánh (mở, tạm đóng, đóng hẳn), tạo Branch Manager, danh mục và món ăn toàn hệ thống (ảnh/video), voucher, báo cáo toàn chuỗi |
| Branch Manager | Quản lý 1 chi nhánh: tạo Staff, món bán và quota, **combo của chi nhánh mình**, khung giờ, duyệt đơn lớn |
| Staff | Xử lý đơn của chi nhánh, xác nhận thanh toán, báo hết món |
| Customer | Chọn chi nhánh, đặt món / combo, đặt trước theo ngày giờ, đặt định kỳ theo tuần, dùng voucher, thanh toán QR |

## Nhóm và cách làm việc với Git

| Thành viên | Phạm vi |
|---|---|
| Việt (trưởng nhóm) | Tài khoản, layout chung, Flyway, thanh toán PayOS, Admin (tài khoản, voucher, tổng quan, cài đặt kinh doanh), tài chính và đối soát, job định kỳ, tích hợp |
| Gia Long | Admin: chi nhánh, đóng chi nhánh, danh mục, món, ảnh/video món, nguyên liệu và công thức; Manager: combo |
| Phúc | Trang chủ Three.js, menu chi nhánh, chi tiết món, giỏ hàng, món của chi nhánh, báo hết món, ví voucher |
| Gia Anh | Khung giờ, checkout, luồng trạng thái đơn, giao hàng, đơn của khách, đặt định kỳ |
| Tiến Phát | Đăng nhập/đăng ký, hồ sơ, màn hình Staff, lý do từ chối, duyệt đơn lớn, báo cáo, voucher và voucher theo sự kiện |

Chi tiết từng nhiệm vụ nằm trong [`Project/Phan_Cong_Nhiem_Vu.xlsx`](Project/Phan_Cong_Nhiem_Vu.xlsx).

- `Dev` là nhánh tích hợp, `main` được bảo vệ.
- Mỗi tính năng làm trên một nhánh riêng tách từ `Dev` (ví dụ `feature/p7-cart-page`), xong thì tạo Pull Request vào `Dev`.
- Trước khi tạo PR: kéo `Dev` mới nhất về, build được (`mvnw compile`) và **không commit file `.env`**.

## Chạy project

### 1. Cần cài

- JDK 21, IntelliJ IDEA (Maven đi kèm qua `mvnw`, không cần cài riêng)
- SQL Server 2019 trở lên, bật đăng nhập bằng tài khoản SQL (ví dụ `sa`)

### 2. Tạo database trống

```sql
CREATE DATABASE MorningLeafCafeDB;
```

Lần chạy app đầu tiên, **Flyway** tự tạo bảng (V1 → V22). Sau đó nạp dữ liệu chung của nhóm ở bước 5.

### 3. Tạo file `.env`

Trong thư mục `Project/All/MorningLeafCafe`, copy `.env.example` thành `.env` rồi điền giá trị của máy mình:

| Biến | Bắt buộc? | Ý nghĩa |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Có (nếu khác mặc định) | Kết nối SQL Server. Mặc định: `localhost:1433`, DB `MorningLeafCafeDB`, user `sa` |
| `APP_BASE_URL` | Không | Mặc định `http://localhost:8080`. Dùng cho link xác thực email và link trả về của PayOS |
| `MAIL_*` | Không | SMTP gửi email xác thực khi đăng ký (Gmail cần App Password) |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Không | Đăng nhập bằng Google |
| `PAYOS_CLIENT_ID`, `PAYOS_API_KEY`, `PAYOS_CHECKSUM_KEY` | Khi cần trả QR thật | Đơn khách đặt online luôn trả bằng QR qua PayOS. Để trống thì vẫn đặt được đơn nhưng không có mã QR; Staff có thể bấm xác nhận đã nhận chuyển khoản để thử tiếp. Đơn tạo tại quầy vẫn trả tiền mặt được |
| `CLOUDINARY_*` | Khi cần upload ảnh/video | Admin upload ảnh/video món lên Cloudinary. Ảnh mẫu đã có sẵn nên để trống vẫn xem menu bình thường, chỉ không upload được ảnh mới |

`.env` chứa mật khẩu và khóa thật nên **chỉ để trên máy mình**. File này đã nằm trong `.gitignore`, không được commit hay gửi lên GitHub.

### 4. Chạy

Mở thư mục `Project/All/MorningLeafCafe` bằng IntelliJ rồi chạy `MorningLeafCafeApplication`, hoặc dùng terminal:

```
cd Project/All/MorningLeafCafe
mvnw spring-boot:run
```

Mở http://localhost:8080/

### 5. Nạp dữ liệu chung của nhóm (bắt buộc)

Cả nhóm dùng chung bộ dữ liệu trong [`demo_data.sql`](Project/All/MorningLeafCafe/demo/demo_data.sql): 3 chi nhánh (Quận 1, Thủ Đức, Phú Nhuận), 18 món có ảnh, 5 combo, kho, voucher và đơn mẫu. Không dùng dữ liệu mẫu cũ nữa.

> **Script xóa hết** đơn hàng, chi nhánh, tài khoản đang có trong `MorningLeafCafeDB` rồi tạo lại. Sao lưu trước nếu còn cần dữ liệu cũ.

1. Pull nhánh `Dev` mới nhất và chạy app một lần để Flyway lên đủ `V22`, rồi tắt app.
2. Mở terminal ở `Project/All/MorningLeafCafe/demo` và chạy (nhập mật khẩu `sa` khi được hỏi):

```
sqlcmd -S localhost -U sa -C -I -f 65001 -d MorningLeafCafeDB -i demo_data.sql
```

   Không có `sqlcmd` thì mở file bằng SSMS, chọn database `MorningLeafCafeDB` rồi bấm Execute.
3. Dòng kết quả cuối phải có 3 chi nhánh và 18 món. Chạy lại app.

Đơn mẫu tính theo ngày chạy script, nên chạy lại khi cần dữ liệu mới cho buổi demo. Thay đổi cấu trúc bảng vẫn làm bằng file migration mới, không sửa vào script này.

### 6. Tài khoản mẫu (mật khẩu đều là `123456`)

| Tài khoản | Vai trò | Trang đầu tiên |
|---|---|---|
| `admin` | Admin | `/admin` |
| `manager1`, `manager2`, `manager3` | Branch Manager (Quận 1, Thủ Đức, Phú Nhuận) | `/manager` |
| `staff1`, `staff2` (Quận 1), `staff3`, `staff4` (Thủ Đức), `staff5`, `staff6` (Phú Nhuận) | Staff | `/staff` |
| `customer1` đến `customer4` | Customer | `/` |

### 7. Luồng chạy thử nhanh

1. **Customer** (`customer1`): chọn chi nhánh ở `/menu` → thêm món vào giỏ → Checkout → chọn **đến lấy** hoặc **giao hàng** (người nhận, SĐT, vị trí trên bản đồ), ngày và khung giờ, voucher `WELCOME10` → trả QR → theo dõi đơn ở `/orders`.
2. **Staff** (`staff1`): ở `/staff` mở đơn → xác nhận đã nhận chuyển khoản (nếu không có PayOS) → Confirmed → Preparing → Ready → thu phần còn lại nếu đơn mới cọc → Completed. Đơn giao hàng: Ready → Out for delivery → Delivered hoặc Delivery failed. Đơn tại quầy: `/staff/orders/new`. Hoàn tiền: `/staff/refunds`.
3. **Manager** (`manager1`): món và quota, combo, khung giờ, duyệt đơn lớn, nhân viên, báo cáo của chi nhánh.
4. **Admin** (`admin`): chi nhánh, tài khoản, danh mục, món, nguyên liệu và công thức, voucher, voucher theo sự kiện, báo cáo toàn chuỗi, `/admin/settings` và `/admin/finance`.

**Quy tắc thanh toán** (Admin chỉnh được ở `/admin/settings`): đơn tối đa 5 món trả đủ 100%, trên 5 món cọc 50%; đơn lớn (BULK) cần Manager duyệt; chưa trả trong 15 phút thì đơn tự hủy.

**Tài chính và đối soát** (`/admin/finance`):

- Tiền QR vào tài khoản ngân hàng của chuỗi, tiền mặt vào két của từng chi nhánh. Mỗi khoản thu, hoàn đều ghi rõ tài khoản.
- Doanh thu ghi nhận khi đơn Completed hoặc Delivered, cộng phần tiền quán được giữ lại. Tiền của đơn chưa xong là tiền khách trả trước.
- Tiền chuyển khoản về sau khi đơn đã đóng, hoặc đơn bị trả hai lần, vẫn được ghi nhận rồi tự tạo yêu cầu hoàn tiền.
- Admin nhập số tiền thực tế theo ngày và tài khoản; hệ thống tính chênh lệch và đánh dấu Matched / Mismatch.
- Admin trả được các khoản hoàn tiền còn chờ của mọi chi nhánh, kể cả chi nhánh đã đóng.

**Đóng chi nhánh** (`/admin/branches`): tạm ngưng → xử lý hết đơn đang mở (chờ làm xong, hoặc hủy và hoàn tiền) → đóng hẳn.

Job tự chạy khi app đang mở:

| Khi nào | Việc |
|---|---|
| Mỗi phút | Hủy đơn quá hạn thanh toán; tặng voucher cho đơn trễ |
| Mỗi giờ | Cho voucher cá nhân hết hạn |
| 00:05 | Tạo đơn từ kế hoạch đặt định kỳ |
| 00:10 | Phát voucher theo sự kiện (sinh nhật, ngày lễ, khuyến mãi) |

### 8. Lỗi thường gặp

| Lỗi | Cách xử lý |
|---|---|
| `Login failed for user 'sa'` | Sai `DB_USERNAME` / `DB_PASSWORD` trong `.env` |
| Flyway báo `checksum mismatch` hoặc `Detected applied migration not resolved` | Một file migration đã chạy bị sửa, hoặc DB cũ chạy migration từ nhánh khác. Với DB dùng thử: xóa database, tạo lại DB trống rồi chạy lại |
| Flyway báo `Found more than one migration with version` | Hai file migration trùng số version. Đổi tên file của mình sang số kế tiếp |
| Port 8080 đang bị dùng | Tắt app đang chạy, hoặc thêm `--server.port=8081` khi chạy |
| Trang thanh toán QR báo chưa có PayOS | Chưa điền `PAYOS_*` trong `.env`. Đăng nhập Staff và xác nhận đã nhận chuyển khoản ở trang chi tiết đơn để thử tiếp |

## Lộ trình nội dung môn học

| Chương | Chủ đề |
|---|---|
| 00 | Giới thiệu môn học |
| 01 | JPA, JPA Mapping (One-to-Many, Many-to-Many) |
| 02 | Spring Framework: IoC, DI, Bean, AOP |
| 03 | Spring Boot Concepts |
| 04 | Spring Data JPA |
| 05 | Spring MVC (Controller, Model, View, Validation, i18n) |
| 06 | Spring Web Development (Thymeleaf, REST, Security, WebFlux) |
| 07 | Ứng dụng CRUD với Spring Boot + Spring Data JPA + Thymeleaf |
| 08 | Giới thiệu JavaFX |
| 09 | Ứng dụng JavaFX + JPA |

## Đánh giá

| Thành phần | Trọng số |
|---|---|
| Progress Test (2) | 10% |
| Assignment (2) | 10% |
| Group Project | 25% |
| Practical Exam (PE) | 25% |
| Final Exam – lý thuyết (FE) | 30% |

Điều kiện qua môn: mọi thành phần on-going > 0, **PE ≥ 4**, **FE ≥ 4** và **tổng ≥ 5**.
