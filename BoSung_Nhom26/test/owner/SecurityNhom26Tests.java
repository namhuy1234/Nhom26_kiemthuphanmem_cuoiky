package org.springframework.samples.petclinic.owner;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** Nhom 26 - kiem thu bao mat co ban: S01-S03. */
@SpringBootTest
@Transactional
class SecurityNhom26Tests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private OwnerRepository owners;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		this.mvc = MockMvcBuilders.webAppContextSetup(this.context).build();
	}

	@Test
	@DisplayName("S01 XSS: mã script trong tên chủ nuôi phải được escape khi hiển thị")
	void scriptInNameIsEscaped() throws Exception {
		Owner owner = owners.findById(1).orElseThrow();
		owner.setFirstName("<script>x()</script>");
		owners.save(owner);
		mvc.perform(get("/owners/1"))
			.andExpect(status().isOk())
			.andExpect(content().string(not(containsString("<script>x()</script>"))))
			.andExpect(content().string(containsString("&lt;script&gt;")));
	}

	@Test
	@DisplayName("S02 SQL injection: chuỗi điều kiện luôn đúng không được trả về chủ nuôi nào")
	void sqlInjectionInSearchFindsNothing() throws Exception {
		mvc.perform(get("/owners").param("lastName", "' OR '1'='1"))
			.andExpect(status().isOk())
			.andExpect(view().name("owners/findOwners"));
	}

	@Test
	@DisplayName("S03 Mass assignment: gửi kèm id khác không được ghi đè chủ nuôi khác")
	void idFromFormIsIgnored() throws Exception {
		String before = owners.findById(2).orElseThrow().getFirstName();
		mvc.perform(post("/owners/1/edit").param("id", "2")
			.param("firstName", "Hacker")
			.param("lastName", "Franklin")
			.param("address", "x")
			.param("city", "x")
			.param("telephone", "0123456789")).andExpect(status().is3xxRedirection());
		assertEquals(before, owners.findById(2).orElseThrow().getFirstName());
	}

}
