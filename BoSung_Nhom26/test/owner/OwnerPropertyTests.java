package org.springframework.samples.petclinic.owner;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;
import net.jqwik.time.api.Dates;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Kiểm thử Property-Based Testing (K01) cho mô hình PetClinic.
 * Kỹ thuật sử dụng: Jqwik framework.
 */
class OwnerPropertyTests {

    // =========================================================================
    // Property 1: Kiểm thử tính chất số điện thoại (Telephone Invariant)
    // Tính chất: Nếu một chuỗi chỉ gồm đúng 10 chữ số, sau khi gán vào Owner
    // thì chuỗi thu được phải giữ nguyên độ dài là 10 và chứa toàn bộ là chữ số.
    // =========================================================================
    @Property
    void telephoneWithTenDigitsShouldMaintainLengthTen(@ForAll @NumericChars @StringLength(value = 10) String telephone) {
        Owner owner = new Owner();
        owner.setTelephone(telephone);

        // Invariant: Độ dài số điện thoại luôn bằng 10 và hợp lệ
        assertNotNull(owner.getTelephone());
        assertEquals(10, owner.getTelephone().length());
        assertTrue(owner.getTelephone().matches("\\d{10}"));
    }

    // =========================================================================
    // Property 2: Kiểm thử tính chất Ngày sinh của Pet (Pet BirthDate Invariant)
    // Tính chất: Thú cưng không thể có ngày sinh nằm ở tương lai so với ngày hiện tại.
    // =========================================================================
    @Property
    void petBirthDateInPastOrPresentShouldBeValid(@ForAll("pastAndPresentDates") LocalDate birthDate) {
        Pet pet = new Pet();
        pet.setName("Buddy");
        pet.setBirthDate(birthDate);

        // Invariant: Ngày sinh sinh ra luôn nhỏ hơn hoặc bằng ngày hiện tại
        assertFalse(pet.getBirthDate().isAfter(LocalDate.now()));
    }

    // Generator cung cấp dữ liệu ngày tháng trong quá khứ và hiện tại
    @Provide
    Arbitrary<LocalDate> pastAndPresentDates() {
        LocalDate minDate = LocalDate.now().minusYears(20);
        LocalDate maxDate = LocalDate.now();
        return Dates.dates().between(minDate, maxDate);
    }

    // =========================================================================
    // Property 3: Kiểm thử tính chất tên Owner (First/Last Name Invariant)
    // Tính chất: Tên không chứa khoảng trắng sau khi trim() phải có độ dài bằng
    // chính độ dài chuỗi ban đầu.
    // =========================================================================
    @Property
    void ownerNamesWithoutWhitespaceShouldKeepSameLengthAfterTrim(@ForAll @AlphaChars @NotEmpty String name) {
        Owner owner = new Owner();
        owner.setFirstName(name);

        assertNotNull(owner.getFirstName());
        // Invariant: Với mọi chuỗi chỉ chứa chữ cái, length trước và sau trim() bằng nhau
        assertEquals(owner.getFirstName().length(), owner.getFirstName().trim().length());
    }
    // =========================================================================
    // Property 4: Kiểm thử logic nghiệp vụ thêm thú cưng (Add Pet Logic)
    // Tính chất: Khi gọi hàm addPet() để thêm thú cưng cho Chủ sở hữu, 
    // danh sách thú cưng của Chủ phải chứa chính xác Pet vừa được thêm vào.
    // =========================================================================
    @Property
    void addingPetShouldAddItToOwnerPetList(@ForAll @AlphaChars @StringLength(min = 2, max = 20) String petName) {
        // Chuẩn bị dữ liệu
        Owner owner = new Owner();
        owner.setFirstName("John");

        Pet pet = new Pet();
        pet.setName(petName);

        // Thực thi hàm logic nghiệp vụ của hệ thống
        owner.addPet(pet);

        // Invariant: Danh sách thú cưng của Owner phải chứa Pet vừa thêm
        assertTrue(owner.getPets().contains(pet), "Owner phải chứa Pet vừa thêm");
    }

    // =========================================================================
    // Property 5: Tính bất biến (Idempotence) khi thêm thú cưng trùng lặp
    // =========================================================================
    @Property
    void addingSamePetMultipleTimesShouldNotDuplicate(@ForAll @AlphaChars @StringLength(min = 3, max = 15) String petName) {
        Owner owner = new Owner();
        Pet pet = new Pet();
        pet.setName(petName);

        // Thử cố tình add cùng 1 đối tượng Pet 3 lần
        owner.addPet(pet);
        owner.addPet(pet);
        owner.addPet(pet);

        // Invariant: Số lượng thú cưng trong danh sách vẫn chỉ là 1
        assertEquals(1, owner.getPets().size(), "Hệ thống không được phép lưu trùng lặp thú cưng");
    }
}