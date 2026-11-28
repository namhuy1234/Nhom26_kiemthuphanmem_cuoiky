package org.springframework.samples.petclinic.owner;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.stream.Collectors;

import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.MapBindingResult;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import jakarta.validation.Validator;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Assume;
import net.jqwik.api.ForAll;
import net.jqwik.api.Label;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/**
 * Nhom 26 - Property kiem chung 3 gia thuyet loi H1-H3 (giai doan cuoi ky).
 *
 * Moi property phat bieu HANH VI MONG DOI theo dac ta. Neu jqwik tim ra phan vi du thi
 * do la mot loi (defect) cua he thong, khong phai loi cua test.
 *
 * H1: Ten chi gom khoang trang Unicode (U+00A0, U+2007, U+202F, U+3000...) nhin nhu
 * "trong" co lot qua @NotBlank / PetValidator khong? (P19, P20)
 * H2: "Leo" va "Leo " (khac nhau khoang trang dau/cuoi) co bi coi la trung ten? (P21)
 * H3: Ten chi khac hoa/thuong (ke ca chu co dau tieng Viet) co bi coi la trung? (P22)
 */
class HypothesisPropertyTests {

	private static final Validator VALIDATOR = createValidator();

	/** Cac ky tu khoang trang Unicode (khong phai dau cach ASCII). */
	private static final String UNICODE_SPACES = "   　      ";

	private static final String VIET_LETTERS = "abcdefghijklmnopqrstuvwxyzăâđêôơư"
			+ "áàảãạắằẳẵặấầẩẫậéèẻẽẹếềểễệíìỉĩịóòỏõọốồổỗộớờởỡợúùủũụứừửữựýỳỷỹỵ";

	private static Validator createValidator() {
		LocalValidatorFactoryBean factory = new LocalValidatorFactoryBean();
		factory.afterPropertiesSet();
		return factory;
	}

	// P19 (H1): Ten chu nuoi chi gom khoang trang Unicode phai bi tu choi (@NotBlank).
	@Property(tries = 200)
	@Label("P19 - H1: tên chủ nuôi chỉ gồm khoảng trắng Unicode phải bị từ chối")
	void unicodeBlankFirstNameIsRejected(@ForAll("unicodeBlank") String name) {
		Owner owner = new Owner();
		owner.setFirstName(name);

		assertFalse(VALIDATOR.validateProperty(owner, "firstName").isEmpty(),
				"Tên nhìn như trống lại được chấp nhận: " + codePoints(name));
	}

	// P20 (H1): Ten thu cung chi gom khoang trang Unicode phai bi PetValidator bao
	// "required".
	@Property(tries = 200)
	@Label("P20 - H1: tên thú cưng chỉ gồm khoảng trắng Unicode phải bị từ chối")
	void unicodeBlankPetNameIsRejected(@ForAll("unicodeBlank") String name) {
		Pet pet = new Pet();
		pet.setName(name);
		pet.setType(new PetType());
		pet.setBirthDate(LocalDate.now().minusYears(1));
		Errors errors = new MapBindingResult(new HashMap<>(), "pet");

		new PetValidator().validate(pet, errors);

		assertTrue(errors.hasFieldErrors("name"), "Tên thú cưng nhìn như trống lại hợp lệ: " + codePoints(name));
	}

	// P21 (H2): Them thu cung co ten chi khac ten da co o khoang trang dau/cuoi
	// ("Leo" vs "Leo ") phai bi bao trung va khong duoc luu.
	@Property(tries = 200)
	@Label("P21 - H2: tên chỉ khác khoảng trắng đầu/cuối phải bị báo trùng")
	void nameDifferingOnlyByOuterSpacesIsDuplicate(@ForAll("baseNames") String base, @ForAll("paddings") String left,
			@ForAll("paddings") String right) {
		Assume.that(!(left.isEmpty() && right.isEmpty()));
		OwnerRepository owners = mock(OwnerRepository.class);
		PetController controller = new PetController(owners, mock(PetTypeRepository.class));
		Owner owner = ownerWithExistingPet(base);
		Pet pet = newPet(left + base + right);
		BindingResult result = new BeanPropertyBindingResult(pet, "pet");

		controller.processCreationForm(owner, pet, result, new RedirectAttributesModelMap());

		assertTrue(result.hasFieldErrors("name"),
				"'" + pet.getName() + "' trùng với '" + base + "' nhưng không bị báo trùng");
		verify(owners, never()).saveAndFlush(any(Owner.class));
	}

	// P22 (H3): Ten chi khac hoa/thuong (ke ca chu co dau) phai bi bao trung.
	@Property(tries = 200)
	@Label("P22 - H3: tên chỉ khác hoa/thường phải bị báo trùng")
	void nameDifferingOnlyByCaseIsDuplicate(@ForAll("vietNames") String base, @ForAll long caseSeed) {
		Assume.that(!flipCase(base, caseSeed).equals(base));
		OwnerRepository owners = mock(OwnerRepository.class);
		PetController controller = new PetController(owners, mock(PetTypeRepository.class));
		Owner owner = ownerWithExistingPet(base);
		Pet pet = newPet(flipCase(base, caseSeed));
		BindingResult result = new BeanPropertyBindingResult(pet, "pet");

		controller.processCreationForm(owner, pet, result, new RedirectAttributesModelMap());

		assertTrue(result.hasFieldErrors("name"), "'" + pet.getName() + "' không bị báo trùng với '" + base + "'");
		verify(owners, never()).saveAndFlush(any(Owner.class));
	}

	@Provide
	Arbitrary<String> unicodeBlank() {
		return Arbitraries.strings().withChars(UNICODE_SPACES).ofMinLength(1).ofMaxLength(5);
	}

	@Provide
	Arbitrary<String> baseNames() {
		return Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(10);
	}

	@Provide
	Arbitrary<String> paddings() {
		return Arbitraries.strings().withChars(' ').ofMinLength(0).ofMaxLength(2);
	}

	@Provide
	Arbitrary<String> vietNames() {
		return Arbitraries.strings().withChars(VIET_LETTERS).ofMinLength(1).ofMaxLength(15);
	}

	private static Owner ownerWithExistingPet(String name) {
		Owner owner = new Owner();
		owner.setId(1);
		Pet existing = newPet(name);
		existing.setId(100);
		owner.addPet(existing);
		return owner;
	}

	private static Pet newPet(String name) {
		PetType type = new PetType();
		type.setName("dog");
		Pet pet = new Pet();
		pet.setName(name);
		pet.setType(type);
		pet.setBirthDate(LocalDate.now().minusYears(2));
		return pet;
	}

	private static String flipCase(String text, long seed) {
		StringBuilder sb = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			boolean upper = ((seed >>> (i % 64)) & 1L) == 1L;
			sb.append(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
		}
		return sb.toString();
	}

	private static String codePoints(String s) {
		return s.codePoints().mapToObj(c -> String.format("U+%04X", c)).collect(Collectors.joining(" "));
	}

}
