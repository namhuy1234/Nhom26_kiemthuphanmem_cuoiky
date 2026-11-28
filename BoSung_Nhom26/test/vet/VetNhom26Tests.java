package org.springframework.samples.petclinic.vet;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Nhom 26 - kiem thu module vet: V01-V04 (hanh vi). */
@SpringBootTest
class VetNhom26Tests {

	@Autowired
	private WebApplicationContext context;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		this.mvc = MockMvcBuilders.webAppContextSetup(this.context).build();
	}

	@Test
	@DisplayName("V01 When mở danh sách bác sĩ trang 1, Then hiện 5 người")
	void firstPageShowsFiveVets() throws Exception {
		mvc.perform(get("/vets.html"))
			.andExpect(status().isOk())
			.andExpect(view().name("vets/vetList"))
			.andExpect(model().attribute("listVets", hasSize(5)));
	}

	@Test
	@DisplayName("V02 When xin trang ngoài phạm vi, Then quay về trang 1")
	void outOfRangePageRedirects() throws Exception {
		for (String page : List.of("0", "-1", "999")) {
			mvc.perform(get("/vets.html").param("page", page)).andExpect(status().is3xxRedirection());
		}
	}

	@Test
	@DisplayName("V03 When gọi /vets, Then trả JSON đủ 6 bác sĩ")
	void jsonListsAllVets() throws Exception {
		mvc.perform(get("/vets").accept("application/json"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.vetList", hasSize(6)));
	}

	@Test
	@DisplayName("V04 Given nhiều chuyên khoa, Then sắp theo tên và đếm đúng")
	void specialtiesSortedAndCounted() {
		Vet vet = new Vet();
		for (String name : List.of("surgery", "dentistry", "radiology")) {
			Specialty specialty = new Specialty();
			specialty.setName(name);
			vet.addSpecialty(specialty);
		}
		assertEquals(3, vet.getNrOfSpecialties());
		assertEquals(List.of("dentistry", "radiology", "surgery"),
				vet.getSpecialties().stream().map(Specialty::getName).toList());
	}

}
