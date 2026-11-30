# HSF302 – Working with Spring Framework

Kho lưu trữ học tập cho môn **HSF302 – Working with Spring Framework** (3 tín chỉ, tiên quyết: PRJ301).

Nội dung môn học: **JPA/Hibernate**, **Spring Framework** (IoC/DI, AOP), **Spring Boot**, **Spring Data JPA**, **Spring MVC / Thymeleaf** và **JavaFX** để xây dựng ứng dụng desktop.

## Môi trường

| Thành phần | Phiên bản |
|---|---|
| JDK | 21 |
| IDE | IntelliJ IDEA |
| Build | Maven |
| ORM | Jakarta Persistence 3.1 / Hibernate 6.x |
| Framework | Spring Framework 6 / Spring Boot 3 |
| CSDL | Microsoft SQL Server |
| UI desktop | JavaFX + Scene Builder 23 |

## Cấu trúc thư mục

```
HSF302/
├── Document/                 # Tài liệu môn học (chỉ lưu cục bộ, không đẩy lên repo)
│   └── Slides/               # Slide bài giảng Chapter 00 → 09
├── Project/                  # Mã nguồn bài tập, lab, assignment, group project
└── README.md
```

### Quy ước tổ chức mã nguồn trong `Project/`

Mỗi bài là một Maven project riêng, đặt trong `Project/<TênBài>/`, theo kiến trúc phân lớp giống các demo trên slide:

```
<TênBài>/
├── pom.xml
└── src/main/
    ├── java/<package>/
    │   ├── pojo/          # Entity (@Entity, @Table, @Id, quan hệ @OneToMany/@ManyToMany…)
    │   ├── dao/           # Truy cập dữ liệu bằng EntityManager (bài JPA thuần)
    │   ├── repository/    # Repository interface (+ Impl, hoặc extends JpaRepository)
    │   ├── service/       # Service interface + ServiceImpl (business logic)
    │   └── controller/    # Spring MVC Controller hoặc JavaFX Controller
    └── resources/
        ├── META-INF/persistence.xml   # (JPA thuần)
        ├── application.properties     # (Spring Boot)
        ├── templates/ | static/       # (Thymeleaf)
        └── *.fxml, *.css              # (JavaFX)
```

Luồng gọi: `Controller → Service → Repository/DAO → Database`.

## Lộ trình nội dung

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
| 08 | Giới thiệu JavaFX (Stage, Scene, FXML, Layout, Controls) |
| 09 | Ứng dụng JavaFX + JPA (Student Management System) |

## Đánh giá

| Thành phần | Trọng số |
|---|---|
| Progress Test (2) | 10% |
| Assignment (2) | 10% |
| Group Project | 25% |
| Practical Exam (PE) | 25% |
| Final Exam – lý thuyết (FE) | 30% |

Điều kiện qua môn: mọi thành phần on-going > 0, **PE ≥ 4**, **FE ≥ 4** và **tổng ≥ 5**.

## Tài liệu tham khảo

- [Spring Data JPA Reference](https://docs.spring.io/spring-data/jpa/reference/jpa.html)
- [Spring Framework – Core Technologies](https://docs.spring.io/spring-framework/reference/core.html)
- [Spring Framework Essentials – Spring Academy](https://spring.academy/courses/spring-framework-essentials)
- [Spring Framework Specialization – Coursera](https://www.coursera.org/specializations/spring-framework)
- [OpenJFX Docs](https://openjfx.io/openjfx-docs/)
- [Spring 6 & Spring Boot 3 for Beginners – Udemy](https://www.udemy.com/course/learn-spring-boot/)
- *Beginning Spring Data* – Andres Sacco, Apress, 2022
