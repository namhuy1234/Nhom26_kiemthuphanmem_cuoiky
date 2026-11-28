package org.springframework.samples.petclinic.owner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.MapBindingResult;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Label;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.NumericChars;
import net.jqwik.api.constraints.Size;
import net.jqwik.api.constraints.StringLength;
import net.jqwik.api.statistics.Statistics;

/**
 * Bo property bo sung (K01 - Property-Based Testing) cho module owner cua Spring
 * PetClinic. Nguoi viet: Dang Nam Huy, Tran Huu Phan Lam - Nhom 26.
 * Danh so P6-P18 (P1-P5 nam trong OwnerPropertyTests).
 *
 * Khac voi OwnerPropertyTests (kiem tra setter/getter), cac property o day goi THAT
 * vao co che cua he thong: Bean Validation (@Pattern, @Size, @NotBlank), PetValidator,
 * logic Owner.addPet/getPet va quy tac ngay thang trong PetController, VisitController.
 *
 * Chay: gradlew.bat test --tests "*PropertyTests"
 */
class OwnerPetPropertyTests {

	private static final Validator VALIDATOR = createValidator();

	private static final String PET_FORM_VIEW = "pets/createOrUpdatePetForm";

	private static final String VISIT_FORM_VIEW = "pets/createOrUpdateVisitForm";

	private static final String REDIRECT_OWNER = "redirect:/owners/{ownerId}";

	/** Bang chu cai co dau tieng Viet (dang dung san NFC) + chu Latin. */
	private static final String VIET_LETTERS = "abcdefghijklmnopqrstuvwxyzăâđêôơư"
			+ "áàảãạắằẳẵặấầẩẫậéèẻẽẹếềểễệíìỉĩịóòỏõọốồổỗộớờởỡợúùủũụứừửữựýỳỷỹỵ";

	private static Validator createValidator() {
		LocalValidatorFactoryBean factory = new LocalValidatorFactoryBean();
		factory.afterPropertiesSet();
		return factory;
	}

	// =====================================================================
	// NHOM 1 - Bean Validation cua Owner (so dien thoai, ho ten)
	// =====================================================================

	// P6: Moi chuoi dung 10 chu so ASCII deu duoc chap nhan (khong co vi pham tren
	// truong telephone).
	@Property
	@Label("P6 - SĐT đúng 10 chữ số luôn hợp lệ")
	void tenDigitTelephoneIsAlwaysValid(@ForAll @NumericChars @StringLength(10) String phone) {
		Owner owner = new Owner();
		owner.setTelephone(phone);

		Set<ConstraintViolation<Owner>> violations = VALIDATOR.validateProperty(owner, "telephone");

		assertTrue(violations.isEmpty(), "SĐT hợp lệ bị từ chối: " + phone);
	}

	// P7: Chuoi chi gom chu so nhung do dai KHAC 10 (0..20) luon bi tu choi.
	// Bao phu ca bien 9 va 11 ky tu.
	@Property
	@Label("P7 - SĐT sai độ dài luôn bị từ chối")
	void telephoneWithWrongLengthIsRejected(@ForAll("digitsNotTenLong") String phone) {
		Owner owner = new Owner();
		owner.setTelephone(phone);

		Statistics.collect(phone.length() < 10 ? "ngắn hơn 10" : "dài hơn 10");
		Set<ConstraintViolation<Owner>> violations = VALIDATOR.validateProperty(owner, "telephone");

		assertFalse(violations.isEmpty(), "SĐT sai độ dài lại được chấp nhận: '" + phone + "'");
	}

	// P8: Lay 1 SĐT hop le roi thay 1 ky tu bang ky tu KHONG phai chu so ASCII
	// (chu cai, dau cach, '-', '+', chu so A-rap, chu so full-width) -> luon bi tu
	// choi.
	@Property
	@Label("P8 - SĐT chứa ký tự lạ luôn bị từ chối")
	void telephoneWithForeignCharacterIsRejected(@ForAll("telephoneWithOneBadChar") String phone) {
		Owner owner = new Owner();
		owner.setTelephone(phone);

		Set<ConstraintViolation<Owner>> violations = VALIDATOR.validateProperty(owner, "telephone");

		assertFalse(violations.isEmpty(), "SĐT chứa ký tự lạ lại được chấp nhận: '" + phone + "'");
	}

	// P9: Ho va ten (firstName, lastName) gom chu cai co dau, do dai 1..60. Bat bien: vi
	// pham khi va chi khi do dai > 30 (bien 29/30/31 duoc jqwik uu tien sinh).
	@Property
	@Label("P9 - Họ, tên chủ nuôi bị từ chối khi và chỉ khi dài hơn 30")
	void nameRejectedIffLongerThan30(@ForAll("vietnameseNames") String name, @ForAll("nameFields") String field) {
		Owner owner = new Owner();
		owner.setFirstName(name);
		owner.setLastName(name);
		Statistics.collect(name.length() <= 30 ? "<= 30 ký tự" : "> 30 ký tự");
		boolean rejected = !VALIDATOR.validateProperty(owner, field).isEmpty();

		assertEquals(name.length() > 30, rejected, "Sai quy tắc độ dài ở " + field + ", dài " + name.length());
	}

	// P10: Moi truong bat buoc (@NotBlank): ho, ten, dia chi, thanh pho cua Owner va mo
	// ta cua Visit. Gia tri rong hoac chi gom khoang trang (space, tab, xuong dong) luon
	// bi tu choi.
	@Property
	@Label("P10 - Trường bắt buộc rỗng/chỉ có khoảng trắng luôn bị từ chối")
	void blankRequiredFieldIsRejected(@ForAll("blankStrings") String value, @ForAll("requiredFields") String field) {
		Object target = "description".equals(field) ? visitWithDescription(value) : ownerWithAllFields(value);
		Statistics.collect(field);

		assertFalse(VALIDATOR.validateProperty(target, field).isEmpty(), "Trường " + field + " rỗng lại hợp lệ");
	}

	// =====================================================================
	// NHOM 2 - PetValidator (ten thu cung, ngay sinh bat buoc)
	// =====================================================================

	// P11: Ten thu cung: rong/khoang trang -> "required"; > 30 ky tu -> "size"; con
	// lai -> khong co loi o truong name.
	@Property
	@Label("P11 - PetValidator: quy tắc tên thú cưng")
	void petValidatorNameRule(@ForAll("petNamesAnyKind") String name) {
		Pet pet = new Pet();
		pet.setName(name);
		pet.setType(new PetType());
		pet.setBirthDate(LocalDate.now().minusYears(1));
		Errors errors = new MapBindingResult(new HashMap<>(), "pet");

		new PetValidator().validate(pet, errors);

		String expectedCode;
		if (name.isBlank()) {
			expectedCode = "required";
		}
		else if (name.length() > 30) {
			expectedCode = "size";
		}
		else {
			expectedCode = null;
		}
		Statistics.collect(expectedCode == null ? "hợp lệ" : expectedCode);

		if (expectedCode == null) {
			assertFalse(errors.hasFieldErrors("name"), "Tên hợp lệ bị báo lỗi: '" + name + "'");
		}
		else {
			assertTrue(errors.hasFieldErrors("name"), "Tên sai không bị bắt: '" + name + "'");
			assertEquals(expectedCode, errors.getFieldError("name").getCode());
		}
	}

	// P12: Ngay sinh bat buoc: null -> loi birthDate; moi ngay khac null -> validator
	// khong bao loi birthDate (quy tac "khong o tuong lai" nam o Controller, xem P16).
	@Property
	@Label("P12 - PetValidator: ngày sinh là bắt buộc")
	void petValidatorBirthDateRequired(@ForAll @IntRange(min = -1, max = 7300) int daysAgo) {
		Pet pet = new Pet();
		pet.setName("Milo");
		pet.setType(new PetType());
		LocalDate birthDate = daysAgo < 0 ? null : LocalDate.now().minusDays(daysAgo);
		pet.setBirthDate(birthDate);
		Errors errors = new MapBindingResult(new HashMap<>(), "pet");

		new PetValidator().validate(pet, errors);

		assertEquals(birthDate == null, errors.hasFieldErrors("birthDate"));
	}

	// =====================================================================
	// NHOM 3 - Logic nghiep vu Owner.addPet / getPet
	// =====================================================================

	// P13: Them cung mot danh sach Pet hai lan (va them null) khong lam tang so luong
	// -> addPet co tinh luy dang (idempotent), khong tao ban sao.
	@Property
	@Label("P13 - addPet lũy đẳng: thêm lại không tạo bản sao")
	void addPetIsIdempotent(@ForAll @Size(min = 0, max = 10) List<@StringLength(min = 1, max = 10) String> names) {
		Owner owner = new Owner();
		List<Pet> pets = new ArrayList<>();
		for (String name : names) {
			Pet pet = new Pet();
			pet.setName(name);
			pets.add(pet);
		}

		pets.forEach(owner::addPet);
		int sizeAfterFirstRound = owner.getPets().size();
		pets.forEach(owner::addPet);
		owner.addPet(null);

		assertEquals(names.size(), sizeAfterFirstRound);
		assertEquals(sizeAfterFirstRound, owner.getPets().size());
	}

	// P14: Them nhieu Pet da luu (co id) voi id lap lai ngau nhien -> so Pet cua Owner
	// bang dung so id khac nhau, va getPet(id) tim ra du moi id.
	@Property
	@Label("P14 - addPet không nhận 2 Pet trùng id")
	void petsWithSameIdAreNotDuplicated(
			@ForAll @Size(min = 1, max = 15) List<@IntRange(min = 1, max = 5) Integer> ids) {
		Owner owner = new Owner();
		for (Integer id : ids) {
			Pet pet = new Pet();
			pet.setId(id);
			pet.setName("pet" + id);
			owner.addPet(pet);
		}

		Set<Integer> distinctIds = new HashSet<>(ids);
		Statistics.collect("số id khác nhau = " + distinctIds.size());

		assertEquals(distinctIds.size(), owner.getPets().size());
		for (Integer id : distinctIds) {
			assertNotNull(owner.getPet(id), "Không tìm thấy Pet id=" + id);
		}
	}

	// P15: Tim Pet theo ten khong phan biet hoa thuong: dao chu hoa/thuong ngau nhien
	// tung ky tu (ke ca chu co dau) van tim ra dung Pet; ten khac thi khong tim thay.
	@Property
	@Label("P15 - getPet(name) không phân biệt hoa/thường")
	void getPetByNameIgnoresCase(@ForAll("vietnameseShortNames") String name, @ForAll long caseSeed) {
		Owner owner = new Owner();
		Pet pet = new Pet();
		pet.setName(name);
		owner.addPet(pet);

		String query = flipCase(name, caseSeed);

		assertSame(pet, owner.getPet(query));
		assertNull(owner.getPet(name + "x"));
	}

	// =====================================================================
	// NHOM 4 - Quy tac ngay thang trong Controller (goi truc tiep, mock Repository)
	// =====================================================================

	// P16: Ngay sinh o TUONG LAI (1..3650 ngay toi) -> PetController tra lai form, co
	// loi birthDate va KHONG BAO GIO goi luu xuong CSDL.
	@Property(tries = 300)
	@Label("P16 - PetController từ chối ngày sinh ở tương lai")
	void futureBirthDateIsRejectedAndNotSaved(@ForAll @IntRange(min = 1, max = 3650) int daysAhead) {
		OwnerRepository owners = mock(OwnerRepository.class);
		PetController controller = new PetController(owners, mock(PetTypeRepository.class));
		Owner owner = new Owner();
		owner.setId(1);
		Pet pet = newPet("Milo", LocalDate.now().plusDays(daysAhead));
		BindingResult result = new BeanPropertyBindingResult(pet, "pet");

		String view = controller.processCreationForm(owner, pet, result, new RedirectAttributesModelMap());

		assertEquals(PET_FORM_VIEW, view);
		assertTrue(result.hasFieldErrors("birthDate"));
		assertFalse(owner.getPets().contains(pet));
		verify(owners, never()).saveAndFlush(any(Owner.class));
	}

	// P17: Ngay sinh hom nay hoac trong qua khu (0..7300 ngay truoc) -> duoc them va
	// luu dung 1 lan.
	@Property(tries = 300)
	@Label("P17 - PetController nhận ngày sinh quá khứ/hôm nay và lưu 1 lần")
	void pastBirthDateIsAcceptedAndSavedOnce(@ForAll @IntRange(min = 0, max = 7300) int daysAgo) {
		OwnerRepository owners = mock(OwnerRepository.class);
		PetController controller = new PetController(owners, mock(PetTypeRepository.class));
		Owner owner = new Owner();
		owner.setId(1);
		Pet pet = newPet("Milo", LocalDate.now().minusDays(daysAgo));
		BindingResult result = new BeanPropertyBindingResult(pet, "pet");

		String view = controller.processCreationForm(owner, pet, result, new RedirectAttributesModelMap());

		assertEquals(REDIRECT_OWNER, view);
		assertFalse(result.hasErrors());
		assertTrue(owner.getPets().contains(pet));
		verify(owners, times(1)).saveAndFlush(owner);
	}

	// P18: Lich kham chi hop le khi ngay kham SAU hom nay. Voi moi do lech -3650..3650
	// ngay: hop le -> redirect + luu; khong hop le -> form + loi "date" + khong luu.
	@Property(tries = 300)
	@Label("P18 - VisitController: ngày khám phải sau hôm nay")
	void visitDateMustBeInTheFuture(@ForAll @IntRange(min = -3650, max = 3650) int offsetDays) {
		OwnerRepository owners = mock(OwnerRepository.class);
		VisitController controller = new VisitController(owners);
		Owner owner = new Owner();
		owner.setId(1);
		Pet pet = newPet("Milo", LocalDate.now().minusYears(2));
		pet.setId(7);
		owner.addPet(pet);
		Visit visit = new Visit();
		visit.setDescription("Khám định kỳ");
		visit.setDate(LocalDate.now().plusDays(offsetDays));
		BindingResult result = new BeanPropertyBindingResult(visit, "visit");

		String view = controller.processNewVisitForm(owner, 7, visit, result, new RedirectAttributesModelMap());

		boolean shouldBeAccepted = offsetDays > 0;
		Statistics.collect(shouldBeAccepted ? "ngày tương lai" : "hôm nay/quá khứ");
		if (shouldBeAccepted) {
			assertEquals(REDIRECT_OWNER, view);
			assertTrue(pet.getVisits().contains(visit));
			verify(owners, times(1)).save(owner);
		}
		else {
			assertEquals(VISIT_FORM_VIEW, view);
			assertTrue(result.hasFieldErrors("date"));
			assertFalse(pet.getVisits().contains(visit));
			verify(owners, never()).save(any(Owner.class));
		}
	}

	// =====================================================================
	// Generator (bo sinh du lieu)
	// =====================================================================

	@Provide
	Arbitrary<String> digitsNotTenLong() {
		return Arbitraries.strings().numeric().ofMinLength(0).ofMaxLength(20).filter(s -> s.length() != 10);
	}

	@Provide
	Arbitrary<String> telephoneWithOneBadChar() {
		Arbitrary<String> validPhone = Arbitraries.strings().numeric().ofLength(10);
		Arbitrary<Integer> position = Arbitraries.integers().between(0, 9);
		Arbitrary<Character> badChar = Arbitraries.oneOf(Arbitraries.chars().alpha(),
				Arbitraries.of(' ', '-', '+', '.', '(', ')', '٣', '３'));
		return Combinators.combine(validPhone, position, badChar)
			.as((phone, pos, c) -> phone.substring(0, pos) + c + phone.substring(pos + 1));
	}

	@Provide
	Arbitrary<String> vietnameseNames() {
		return Arbitraries.strings().withChars(VIET_LETTERS).ofMinLength(1).ofMaxLength(60);
	}

	@Provide
	Arbitrary<String> vietnameseShortNames() {
		return Arbitraries.strings().withChars(VIET_LETTERS).ofMinLength(1).ofMaxLength(30);
	}

	@Provide
	Arbitrary<String> blankStrings() {
		return Arbitraries.strings().withChars(' ', '\t', '\n', '\r').ofMinLength(0).ofMaxLength(10);
	}

	@Provide
	Arbitrary<String> petNamesAnyKind() {
		return Arbitraries.oneOf(blankStrings(), vietnameseNames(),
				Arbitraries.strings().alpha().ofMinLength(28).ofMaxLength(32));
	}

	@Provide
	Arbitrary<String> nameFields() {
		return Arbitraries.of("firstName", "lastName");
	}

	@Provide
	Arbitrary<String> requiredFields() {
		return Arbitraries.of("firstName", "lastName", "address", "city", "description");
	}

	// =====================================================================
	// Ham tro giup
	// =====================================================================

	private static Pet newPet(String name, LocalDate birthDate) {
		PetType type = new PetType();
		type.setName("dog");
		Pet pet = new Pet();
		pet.setName(name);
		pet.setType(type);
		pet.setBirthDate(birthDate);
		return pet;
	}

	/** Owner co ca 4 truong bat buoc cung nhan mot gia tri. */
	private static Owner ownerWithAllFields(String value) {
		Owner owner = new Owner();
		owner.setFirstName(value);
		owner.setLastName(value);
		owner.setAddress(value);
		owner.setCity(value);
		return owner;
	}

	private static Visit visitWithDescription(String value) {
		Visit visit = new Visit();
		visit.setDescription(value);
		return visit;
	}

	/** Dao chu hoa/thuong tung ky tu theo cac bit cua seed. */
	private static String flipCase(String text, long seed) {
		StringBuilder sb = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			boolean upper = ((seed >>> (i % 64)) & 1L) == 1L;
			sb.append(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
		}
		return sb.toString();
	}

}
