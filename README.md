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
│   └── voucher   #   Voucher, CustomerVoucher + enum
├── repository    # Spring Data JPA repository (account / branch / menu / order / payment / voucher)
├── dto           # Form object + Bean Validation (account / branch / menu / order / payment / voucher)
├── service       # Interface service (account / branch / menu / order / payment / voucher / report)
│   └── impl      # Cài đặt service, cùng các thư mục con như trên
├── controller    # @Controller (admin / manager / staff / customer)
├── config        # SecurityConfig, AppSettings
└── exception     # BusinessException, @ControllerAdvice

src/main/resources
├── db/migration  # Flyway: V1__create_schema.sql, V2__seed_data.sql
├── templates     # View (Thymeleaf)
└── static        # css, js, images
```

Schema do **Flyway** quản lý, Hibernate chỉ `validate`. Muốn đổi bảng thì thêm file mới `V3__mo_ta.sql`, **không sửa** V1/V2 đã chạy.

Luồng gọi: `Controller → Service → Repository → SQL Server`.

## Vai trò trong hệ thống

| Vai trò | Phụ trách |
|---|---|
| Admin | Quản lý toàn bộ chi nhánh (mở, tạm đóng, đóng hẳn), tạo Branch Manager, danh mục và món ăn toàn hệ thống (ảnh/video), voucher, báo cáo toàn chuỗi |
| Branch Manager | Quản lý 1 chi nhánh: tạo Staff, món bán và quota, **combo của chi nhánh mình**, khung giờ, duyệt đơn lớn |
| Staff | Xử lý đơn của chi nhánh, xác nhận thanh toán, báo hết món |
| Customer | Chọn chi nhánh, đặt món / combo, đặt trước theo ngày giờ, đặt định kỳ theo tuần, dùng voucher, thanh toán QR |

## Nhóm và nhánh làm việc

| Thành viên | Nhánh Git | Phạm vi |
|---|---|---|
| Việt (trưởng nhóm) | `Viet` (nhánh tích hợp) | Bảo mật, tài khoản, layout chung, dữ liệu mẫu, tích hợp |
| Gia Long | `GiaLong` | Admin: chi nhánh, danh mục, món, combo |
| Phúc | `Phuc` | Trang chủ Three.js, menu chi nhánh, chi tiết món, giỏ hàng |
| Gia Anh | `GiaAnh` | Khung giờ, checkout, luồng trạng thái đơn, đơn của khách |
| Tiến Phát | `TienPhat` | Thanh toán, màn hình nhân viên, duyệt đơn lớn, báo cáo |

Chi tiết từng nhiệm vụ (file cần tạo, cách làm, quy tắc nghiệp vụ, tiêu chí hoàn thành) nằm trong [`Project/Phan_Cong_Nhiem_Vu.xlsx`](Project/Phan_Cong_Nhiem_Vu.xlsx). Mỗi thành viên làm trên nhánh của mình rồi tạo Pull Request vào nhánh `Viet`.

## Chạy project

1. Tạo database **trống** trong SQL Server (Flyway tự tạo bảng và dữ liệu mẫu khi chạy lần đầu):
   ```sql
   CREATE DATABASE MorningLeafCafeDB;
   ```
   Tài khoản mẫu: `admin`, `manager1`, `manager2`, `staff1`–`staff3`, `customer1`, `customer2`, mật khẩu `123456`.
2. Sửa `spring.datasource.username` / `password` trong `Project/All/MorningLeafCafe/src/main/resources/application.properties` cho đúng máy của bạn.
3. Mở thư mục `Project/All/MorningLeafCafe` bằng IntelliJ và chạy `MorningLeafCafeApplication`, hoặc:
   ```
   cd Project/All/MorningLeafCafe
   mvnw spring-boot:run
   ```
4. Mở http://localhost:8080/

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
