# Nhóm 26 – R01 Spring PetClinic + K01 Property-Based Testing (jqwik)

Học phần Kiểm thử phần mềm – GVHD: ThS. Nguyễn Thế Lâm.
Thành viên: Trần Tấn Khải (nhóm trưởng), Đặng Nam Huy, Trần Hữu Phan Lâm, Hoàng Thăng Long.

## 1. Phiên bản đã khóa
| Thành phần | Phiên bản |
|---|---|
| Mã nguồn | spring-projects/spring-petclinic, commit `500158f732419217507c7656904b8e6aa1bcc0d6` (29/09/2026) |
| JDK | 17 (đã kiểm chứng với Eclipse Temurin 17.0.20) |
| Gradle | Wrapper 9.5.1 đi kèm mã nguồn |
| jqwik | 1.8.2 |
| Spring Boot | 4.1.0 (JUnit 6.0.3, Mockito, MockMvc, H2) |

## 2. Cách nhanh nhất: chạy script
Thư mục `GoiChayKiemThu_Nhom26` (chứa chính README này) có 4 file test và `junit-platform.properties`
trong `test\`, cùng `build.gradle` đã cấu hình sẵn và script `chay_kiem_thu_nhom26.bat`.
1. Cài JDK 17 và đặt biến `JAVA_HOME`; cài Git (hoặc đặt file `spring-petclinic.zip` của commit trên cạnh script).
2. Nhấp đúp `chay_kiem_thu_nhom26.bat`. Script tự lấy mã nguồn đúng commit vào thư mục `run`, chép file
   của nhóm vào, chạy Gradle với các thiết lập tránh lỗi trên Windows, rồi gom báo cáo vào thư mục `ket_qua`.
   Script chỉ làm việc trên bản sao trong `run`, không đụng tới mã nguồn khác.

## 3. Chuẩn bị (nếu muốn làm thủ công)
1. Cài JDK 17, đặt biến `JAVA_HOME`, kiểm tra bằng `java -version`.
2. Lấy mã nguồn đúng commit:
```bat
git clone https://github.com/spring-projects/spring-petclinic.git
cd spring-petclinic
git checkout 500158f732419217507c7656904b8e6aa1bcc0d6
```
3. Chép **đủ 4 file test** vào `src\test\java\org\springframework\samples\petclinic\owner\`:
   `OwnerPropertyTests.java` (P1–P5), `OwnerPetPropertyTests.java` (P6–P18),
   `HypothesisPropertyTests.java` (P19–P22), `PetClinicBehaviorTests.java` (B01–B20).
4. Chép `junit-platform.properties` vào `src\test\resources\`.
5. Thay `build.gradle` bằng file trong gói, hoặc tự sửa 3 chỗ:
   - thêm `testImplementation 'net.jqwik:jqwik:1.8.2'` vào khối `dependencies`;
   - thêm `ignoreFailures = true` vào khối `tasks.named('test')` có sẵn:
```groovy
tasks.named('test') {
  useJUnitPlatform()
  ignoreFailures = true   // vẫn tạo báo cáo khi có property FAIL
}
```
   - thêm vào cuối file:
```groovy
apply plugin: 'jacoco'
jacocoTestReport {
  dependsOn test
  reports { xml.required = true; csv.required = true; html.required = true }
}
```

## 4. Chạy kiểm thử
Dừng ứng dụng web (nếu đang chạy `bootRun`) và đóng VS Code trước khi chạy.
```bat
chcp 65001
mkdir C:\Users\Public\jtmp
set JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Users\Public\jtmp -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8
.\gradlew.bat test --tests "*PropertyTests" --tests "*BehaviorTests" jacocoTestReport
```
Chạy toàn bộ test của dự án: `.\gradlew.bat test jacocoTestReport`.
Nếu muốn để VS Code mở: tạo `outbuild.gradle` gồm một dòng
`allprojects { layout.buildDirectory.set(file("C:/Users/Public/petclinic_build")) }`
rồi chạy `.\gradlew.bat --init-script outbuild.gradle test jacocoTestReport`.

Kết quả: `build\reports\tests\test\index.html`, `build\test-results\test\TEST-*.xml`,
`build\reports\jacoco\test\html\index.html`.

## 5. Kết quả lần chạy cuối
- Toàn dự án: 123 ca, 5 FAIL, 4 bỏ qua (test MySQL/PostgreSQL cần Docker); SUCCESSFUL in 2m 53s.
- Của nhóm: 42 ca (22 property + 20 kịch bản hành vi). FAIL: P19, P20, P21, B11, B12.
- 3 lỗi của hệ thống, cùng mức S3 – Medium, độ ưu tiên mức 2:
  - DEF-01: tên chủ nuôi chỉ gồm U+00A0 vẫn được lưu (P19, B12).
  - DEF-02: PetValidator chấp nhận tên thú cưng chỉ gồm U+00A0 (P20).
  - DEF-03: "Leo" và "Leo " không bị coi là trùng tên (P21, B11).
- Độ bao phủ package owner (toàn bộ test): dòng 246/251 = 98,0 %, nhánh 94/110 = 85,5 %.

## 6. Chạy lại đúng ca lỗi
Thêm seed vào annotation rồi chạy riêng lớp `HypothesisPropertyTests`:
```java
@Property(tries = 200, seed = "4320626392878665738")   // P19
@Property(tries = 200, seed = "9135676126637577599")   // P20
@Property(tries = 200, seed = "-5752332064565199416")   // P21
```
```bat
.\gradlew.bat test --tests "*HypothesisPropertyTests"
```
Lưu ý: phản ví dụ còn được lưu trong `build\.jqwik-database`, nhưng thư mục này mất khi chạy
`gradlew clean`; seed ở trên là cách tái lập chắc chắn nhất.
