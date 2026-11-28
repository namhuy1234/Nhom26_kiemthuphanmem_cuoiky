package org.springframework.samples.petclinic.owner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Label;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.state.Action;
import net.jqwik.api.state.ActionChain;
import net.jqwik.api.state.Transformer;

/**
 * Nhom 26 - P35: property co trang thai (Action Chains). Sinh ngau nhien chuoi thao tac
 * them va doi ten thu cung qua PetController, sau moi buoc kiem tra danh sach hop le.
 */
class StatefulPetPropertyTests {

	/** Mot chu nuoi va controller that, kho du lieu duoc gia lap. */
	static class Clinic {

		final Owner owner = new Owner();

		final PetController controller;

		private int nextId = 100;

		Clinic() {
			OwnerRepository owners = mock(OwnerRepository.class);
			when(owners.saveAndFlush(any(Owner.class))).thenAnswer(call -> {
				// CSDL cap id cho thu cung moi khi luu
				this.owner.getPets().stream().filter(Pet::isNew).forEach(p -> p.setId(this.nextId++));
				return this.owner;
			});
			this.controller = new PetController(owners, mock(PetTypeRepository.class));
			this.owner.setId(1);
		}

		void add(String name) {
			Pet pet = form(name);
			BindingResult result = validate(pet);
			this.controller.processCreationForm(this.owner, pet, result, new RedirectAttributesModelMap());
		}

		void rename(int index, String name) {
			if (this.owner.getPets().isEmpty()) {
				return;
			}
			Pet target = this.owner.getPets().get(index % this.owner.getPets().size());
			Pet pet = form(name);
			pet.setId(target.getId());
			BindingResult result = validate(pet);
			this.controller.processUpdateForm(this.owner, pet, result, new RedirectAttributesModelMap());
		}

		// Spring chay PetValidator truoc khi vao controller (@Valid)
		private static BindingResult validate(Pet pet) {
			BindingResult result = new BeanPropertyBindingResult(pet, "pet");
			new PetValidator().validate(pet, result);
			return result;
		}

		private static Pet form(String name) {
			PetType type = new PetType();
			type.setName("dog");
			Pet pet = new Pet();
			pet.setName(name);
			pet.setType(type);
			pet.setBirthDate(LocalDate.now().minusYears(1));
			return pet;
		}

	}

	@Property(tries = 300)
	@Label("P35 - sau mọi chuỗi thêm/đổi tên, tên thú cưng không trống và không trùng")
	void petListStaysValid(@ForAll("chains") ActionChain<Clinic> chain) {
		chain.withInvariant(clinic -> {
			Set<String> seen = new HashSet<>();
			for (Pet pet : new ArrayList<>(clinic.owner.getPets())) {
				String visible = trimAll(pet.getName());
				assertFalse(visible.isEmpty(), "tên nhìn như trống");
				assertEquals(true, seen.add(visible.toLowerCase(Locale.ROOT)), "trùng tên: [" + visible + "]");
			}
		}).run();
	}

	@Provide
	Arbitrary<ActionChain<Clinic>> chains() {
		Action.Independent<Clinic> add = () -> names()
			.map(name -> Transformer.mutate("add [" + name + "]", (Clinic c) -> c.add(name)));
		Action.Independent<Clinic> rename = () -> names().flatMap(name -> Arbitraries.integers()
			.between(0, 5)
			.map(i -> Transformer.mutate("rename " + i + " [" + name + "]", (Clinic c) -> c.rename(i, name))));
		return ActionChain.startWith(Clinic::new).withAction(2, add).withAction(1, rename).withMaxTransformations(15);
	}

	private static Arbitrary<String> names() {
		return Arbitraries.of(List.of("a", "A", "b", "c", " a", "b ", "a ", " ", " ", ""));
	}

	private static String trimAll(String s) {
		int from = 0;
		int to = s.length();
		while (from < to && (Character.isWhitespace(s.charAt(from)) || Character.isSpaceChar(s.charAt(from)))) {
			from++;
		}
		while (to > from && (Character.isWhitespace(s.charAt(to - 1)) || Character.isSpaceChar(s.charAt(to - 1)))) {
			to--;
		}
		return s.substring(from, to);
	}

}
