package org.springframework.samples.petclinic.owner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.List;

import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import jakarta.validation.Validator;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Label;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;

/**
 * Nhom 26 - Property bo sung P23-P34: thay cho cho yeu cua P1-P4, gioi han do dai, khoang
 * trang Unicode tren cac truong con lai va form sua thu cung.
 */
class SupplementPropertyTests {

	private static final Validator VALIDATOR = createValidator();

	private static final String UNICODE_SPACES = "   　  ";

	private static Validator createValidator() {
		LocalValidatorFactoryBean factory = new LocalValidatorFactoryBean();
		factory.afterPropertiesSet();
		return factory;
	}

	private static boolean accepts(Object bean, String field) {
		return VALIDATOR.validateProperty(bean, field).isEmpty();
	}

	@Property(tries = 1000)
	@Label("P23 - số điện thoại hợp lệ khi và chỉ khi đúng 10 chữ số ASCII")
	void telephoneAcceptedIffTenDigits(@ForAll("phones") String phone) {
		Owner owner = new Owner();
		owner.setTelephone(phone);
		assertEquals(phone.matches("[0-9]{10}"), accepts(owner, "telephone"), "telephone = " + phone);
	}

	@Property(tries = 300)
	@Label("P24 - form sửa thú cưng từ chối ngày sinh ở tương lai")
	void updateFormChecksBirthDate(@ForAll @IntRange(min = -3650, max = 3650) int offset) {
		OwnerRepository owners = mock(OwnerRepository.class);
		PetController controller = new PetController(owners, mock(PetTypeRepository.class));
		Owner owner = ownerWith("Leo");
		Pet edited = pet("Leo");
		edited.setId(100);
		edited.setBirthDate(LocalDate.now().plusDays(offset));
		BindingResult result = new BeanPropertyBindingResult(edited, "pet");

		controller.processUpdateForm(owner, edited, result, new RedirectAttributesModelMap());

		assertEquals(offset > 0, result.hasFieldErrors("birthDate"));
		if (offset > 0) {
			verify(owners, never()).saveAndFlush(any(Owner.class));
		}
	}

	@Property(tries = 1000)
	@Label("P25 - tên được lưu không còn khoảng trắng ở hai đầu")
	void storedNameHasNoOuterSpaces(@ForAll("padded") String raw) {
		Owner owner = new Owner();
		owner.setFirstName(raw);
		String stored = owner.getFirstName();
		assertTrue(stored.isEmpty() || (!isSpace(stored.charAt(0)) && !isSpace(stored.charAt(stored.length() - 1))),
				"còn khoảng trắng ở đầu/cuối: [" + stored + "]");
	}

	@Property(tries = 1000)
	@Label("P26 - mọi thú cưng tên khác nhau đã thêm đều tìm lại được")
	void everyAddedPetCanBeFound(@ForAll("petNameLists") List<String> names) {
		Owner owner = new Owner();
		List<Pet> pets = names.stream().map(SupplementPropertyTests::pet).toList();
		pets.forEach(owner::addPet);
		assertEquals(names.size(), owner.getPets().size());
		pets.forEach(p -> assertSame(p, owner.getPet(p.getName().toUpperCase())));
	}

	@Property(tries = 1000)
	@Label("P27 - địa chỉ hợp lệ khi và chỉ khi dài không quá 255")
	void addressLength(@ForAll @IntRange(min = 1, max = 400) int length) {
		Owner owner = new Owner();
		owner.setAddress("a".repeat(length));
		assertEquals(length <= 255, accepts(owner, "address"), "length = " + length);
	}

	@Property(tries = 1000)
	@Label("P28 - thành phố hợp lệ khi và chỉ khi dài không quá 80")
	void cityLength(@ForAll @IntRange(min = 1, max = 200) int length) {
		Owner owner = new Owner();
		owner.setCity("a".repeat(length));
		assertEquals(length <= 80, accepts(owner, "city"), "length = " + length);
	}

	@Property(tries = 1000)
	@Label("P29 - mô tả lịch khám hợp lệ khi và chỉ khi dài không quá 255")
	void descriptionLength(@ForAll @IntRange(min = 1, max = 400) int length) {
		Visit visit = new Visit();
		visit.setDescription("a".repeat(length));
		assertEquals(length <= 255, accepts(visit, "description"), "length = " + length);
	}

	@Property(tries = 200)
	@Label("P30 - họ chỉ gồm khoảng trắng Unicode phải bị từ chối")
	void unicodeBlankLastName(@ForAll("unicodeBlank") String value) {
		Owner owner = new Owner();
		owner.setLastName(value);
		assertFalse(accepts(owner, "lastName"));
	}

	@Property(tries = 200)
	@Label("P31 - địa chỉ chỉ gồm khoảng trắng Unicode phải bị từ chối")
	void unicodeBlankAddress(@ForAll("unicodeBlank") String value) {
		Owner owner = new Owner();
		owner.setAddress(value);
		assertFalse(accepts(owner, "address"));
	}

	@Property(tries = 200)
	@Label("P32 - thành phố chỉ gồm khoảng trắng Unicode phải bị từ chối")
	void unicodeBlankCity(@ForAll("unicodeBlank") String value) {
		Owner owner = new Owner();
		owner.setCity(value);
		assertFalse(accepts(owner, "city"));
	}

	@Property(tries = 200)
	@Label("P33 - mô tả khám chỉ gồm khoảng trắng Unicode phải bị từ chối")
	void unicodeBlankDescription(@ForAll("unicodeBlank") String value) {
		Visit visit = new Visit();
		visit.setDescription(value);
		assertFalse(accepts(visit, "description"));
	}

	@Property(tries = 200)
	@Label("P34 - form sửa: tên thú cưng khác kèm khoảng trắng phải bị báo trùng")
	void updateFormRejectsPaddedDuplicate(@ForAll("petNames") String name, @ForAll("unicodeBlank") String padding) {
		OwnerRepository owners = mock(OwnerRepository.class);
		PetController controller = new PetController(owners, mock(PetTypeRepository.class));
		Owner owner = ownerWith(name);
		Pet edited = pet(name + padding);
		edited.setId(200);
		BindingResult result = new BeanPropertyBindingResult(edited, "pet");

		controller.processUpdateForm(owner, edited, result, new RedirectAttributesModelMap());

		assertTrue(result.hasFieldErrors("name"));
		verify(owners, never()).saveAndFlush(any(Owner.class));
	}

	@Provide
	Arbitrary<String> phones() {
		return Arbitraries.oneOf(Arbitraries.strings().numeric().ofLength(10),
				Arbitraries.strings().numeric().ofMaxLength(20),
				Arbitraries.strings().withChars("0123456789 -+a٣").ofLength(10));
	}

	@Provide
	Arbitrary<String> padded() {
		return Arbitraries.strings().withChars("ab  　\t").ofMaxLength(8);
	}

	@Provide
	Arbitrary<String> petNames() {
		return Arbitraries.strings().withCharRange('a', 'z').ofMinLength(1).ofMaxLength(10);
	}

	@Provide
	Arbitrary<List<String>> petNameLists() {
		return petNames().list().uniqueElements().ofMinSize(1).ofMaxSize(8);
	}

	@Provide
	Arbitrary<String> unicodeBlank() {
		return Arbitraries.strings().withChars(UNICODE_SPACES).ofMinLength(1).ofMaxLength(5);
	}

	private static boolean isSpace(char c) {
		return Character.isWhitespace(c) || Character.isSpaceChar(c);
	}

	private static Pet pet(String name) {
		PetType type = new PetType();
		type.setName("dog");
		Pet pet = new Pet();
		pet.setName(name);
		pet.setType(type);
		pet.setBirthDate(LocalDate.now().minusYears(2));
		return pet;
	}

	private static Owner ownerWith(String petName) {
		Owner owner = new Owner();
		owner.setId(1);
		Pet existing = pet(petName);
		existing.setId(100);
		owner.addPet(existing);
		return owner;
	}

}
