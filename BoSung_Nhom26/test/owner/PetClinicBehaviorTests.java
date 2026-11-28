package org.springframework.samples.petclinic.owner;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Nhom 26 - Kiem thu hanh vi (Behavioral Testing) theo kieu BDD Given - When - Then.
 *
 * Chay toan bo ung dung (Spring context + CSDL H2 voi du lieu mau that), gui request
 * nhu nguoi dung qua MockMvc va kiem tra HANH VI quan sat duoc: view tra ve, loi tren
 * form, thong bao flash, du lieu hien thi. Moi test chay trong transaction va rollback
 * sau khi xong nen khong lam ban du lieu mau.
 */
@SpringBootTest
@Transactional
class PetClinicBehaviorTests {

	private static final String PET_FORM = "pets/createOrUpdatePetForm";

	private static final String VISIT_FORM = "pets/createOrUpdateVisitForm";

	private static final String OWNER_FORM = "owners/createOrUpdateOwnerForm";

	@Autowired
	private WebApplicationContext context;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		this.mvc = MockMvcBuilders.webAppContextSetup(this.context).build();
	}

	// ---------- Feature 1: Tim chu nuoi ----------

	@Test
	@DisplayName("B01 Given dữ liệu mẫu, When tìm họ 'Davis', Then hiện danh sách 2 chủ nuôi")
	void findOwnersReturnsList() throws Exception {
		mvc.perform(get("/owners").param("lastName", "Davis"))
			.andExpect(status().isOk())
			.andExpect(view().name("owners/ownersList"))
			.andExpect(model().attribute("listOwners", hasSize(2)));
	}

	@Test
	@DisplayName("B02 Given dữ liệu mẫu, When tìm họ 'Franklin', Then chuyển thẳng tới chủ nuôi id 1")
	void findSingleOwnerRedirectsToDetails() throws Exception {
		mvc.perform(get("/owners").param("lastName", "Franklin"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/1"));
	}

	@Test
	@DisplayName("B03 Given dữ liệu mẫu, When tìm họ không tồn tại, Then báo lỗi 'not found' ở ô họ")
	void findUnknownOwnerShowsError() throws Exception {
		mvc.perform(get("/owners").param("lastName", "KhongTonTai"))
			.andExpect(status().isOk())
			.andExpect(view().name("owners/findOwners"))
			.andExpect(model().attributeHasFieldErrorCode("owner", "lastName", "notFound"));
	}

	// ---------- Feature 2: Them chu nuoi ----------

	@Test
	@DisplayName("B04 Given form hợp lệ, When thêm chủ nuôi, Then lưu và báo 'New Owner Created'")
	void createValidOwner() throws Exception {
		mvc.perform(post("/owners/new").param("firstName", "Nam")
			.param("lastName", "Huy")
			.param("address", "01 Phu Dong Thien Vuong")
			.param("city", "Da Lat")
			.param("telephone", "0263382226"))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("message", "New Owner Created"));
	}

	@Test
	@DisplayName("B05 Given SĐT 9 số, When thêm chủ nuôi, Then form báo lỗi telephone, không lưu")
	void createOwnerWithBadPhone() throws Exception {
		mvc.perform(post("/owners/new").param("firstName", "Nam")
			.param("lastName", "Huy")
			.param("address", "01 Phu Dong Thien Vuong")
			.param("city", "Da Lat")
			.param("telephone", "026338222"))
			.andExpect(status().isOk())
			.andExpect(view().name(OWNER_FORM))
			.andExpect(model().attributeHasFieldErrors("owner", "telephone"));
	}

	// ---------- Feature 3: Them thu cung ----------

	@Test
	@DisplayName("B06 Given George Franklin, When thêm 'Milo' sinh năm ngoái, Then lưu và báo 'New Pet has been Added'")
	void addValidPet() throws Exception {
		mvc.perform(post("/owners/1/pets/new").param("name", "Milo")
			.param("type", "cat")
			.param("birthDate", LocalDate.now().minusYears(1).toString()))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("message", "New Pet has been Added"));
	}

	@Test
	@DisplayName("B07 Given George Franklin, When thêm thú cưng sinh ngày mai, Then form báo lỗi birthDate")
	void addPetWithFutureBirthDate() throws Exception {
		mvc.perform(post("/owners/1/pets/new").param("name", "Milo")
			.param("type", "cat")
			.param("birthDate", LocalDate.now().plusDays(1).toString()))
			.andExpect(status().isOk())
			.andExpect(view().name(PET_FORM))
			.andExpect(model().attributeHasFieldErrors("pet", "birthDate"));
	}

	@Test
	@DisplayName("B08 Given George Franklin đã có 'Leo', When thêm 'leo', Then form báo trùng tên")
	void addDuplicatePetName() throws Exception {
		mvc.perform(post("/owners/1/pets/new").param("name", "leo")
			.param("type", "cat")
			.param("birthDate", "2015-01-01"))
			.andExpect(status().isOk())
			.andExpect(view().name(PET_FORM))
			.andExpect(model().attributeHasFieldErrorCode("pet", "name", "duplicate"));
	}

	// ---------- Feature 4: Dat lich kham ----------

	@Test
	@DisplayName("B09 Given Leo của George Franklin, When đặt lịch ngày mai, Then báo 'Your visit has been booked'")
	void bookVisitTomorrow() throws Exception {
		mvc.perform(post("/owners/1/pets/1/visits/new").param("date", LocalDate.now().plusDays(1).toString())
			.param("description", "Kham dinh ky"))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("message", "Your visit has been booked"));
	}

	@Test
	@DisplayName("B10 Given Leo của George Franklin, When đặt lịch hôm nay, Then form báo lỗi ngày khám")
	void bookVisitTodayIsRejected() throws Exception {
		mvc.perform(post("/owners/1/pets/1/visits/new").param("date", LocalDate.now().toString())
			.param("description", "Kham dinh ky"))
			.andExpect(status().isOk())
			.andExpect(view().name(VISIT_FORM))
			.andExpect(model().attributeHasFieldErrors("visit", "date"));
	}

	// ---------- Kiem chung gia thuyet o muc he thong (CSDL H2 that) ----------

	@Test
	@DisplayName("B11 (H2) Given George Franklin đã có 'Leo', When thêm 'Leo ' (dấu cách cuối), Then phải báo trùng tên")
	void addPetNameWithTrailingSpaceIsDuplicate() throws Exception {
		mvc.perform(post("/owners/1/pets/new").param("name", "Leo ")
			.param("type", "cat")
			.param("birthDate", "2015-01-01"))
			.andExpect(view().name(PET_FORM))
			.andExpect(model().attributeHasFieldErrors("pet", "name"));
	}

	@Test
	@DisplayName("B12 (H1) Given tên chỉ là khoảng trắng không ngắt U+00A0, When thêm chủ nuôi, Then phải báo lỗi firstName")
	void createOwnerWithNbspFirstName() throws Exception {
		mvc.perform(post("/owners/new").param("firstName", " ")
			.param("lastName", "Huy")
			.param("address", "01 Phu Dong Thien Vuong")
			.param("city", "Da Lat")
			.param("telephone", "0263382226"))
			.andExpect(view().name(OWNER_FORM))
			.andExpect(model().attributeHasFieldErrors("owner", "firstName"));
	}

	// ---------- Feature 5: Xem / sua thong tin (bo sung de dat coverage) ----------

	@Test
	@DisplayName("B13 Given chủ nuôi id 1, When mở trang chi tiết, Then hiện George Franklin")
	void showOwnerDetails() throws Exception {
		mvc.perform(get("/owners/1"))
			.andExpect(status().isOk())
			.andExpect(view().name("owners/ownerDetails"))
			.andExpect(model().attributeExists("owner"));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	@DisplayName("B14 Given dữ liệu mẫu, When mở các form tìm, thêm/sửa chủ nuôi, thêm/sửa thú cưng, đặt lịch, Then trả đúng form")
	void openForms() throws Exception {
		// B14 chi gui request GET, khong ghi du lieu, nen chay NGOAI transaction giong ung
		// dung that. Neu chay trong transaction cua lop test, GET /pets/new va
		// GET /visits/new se lam Hibernate flush 1 Pet/Visit rong (ghi nhan OBS-01).
		mvc.perform(get("/owners/find")).andExpect(view().name("owners/findOwners"));
		mvc.perform(get("/owners/new")).andExpect(view().name(OWNER_FORM));
		mvc.perform(get("/owners/1/edit")).andExpect(view().name(OWNER_FORM));
		mvc.perform(get("/owners/1/pets/new")).andExpect(view().name(PET_FORM));
		mvc.perform(get("/owners/1/pets/1/edit")).andExpect(view().name(PET_FORM));
		mvc.perform(get("/owners/1/pets/1/visits/new")).andExpect(view().name(VISIT_FORM));
	}

	@Test
	@DisplayName("B15 Given George Franklin, When sửa SĐT hợp lệ, Then báo 'Owner Values Updated'")
	void updateOwnerValid() throws Exception {
		mvc.perform(post("/owners/1/edit").param("firstName", "George")
			.param("lastName", "Franklin")
			.param("address", "110 W. Liberty St.")
			.param("city", "Madison")
			.param("telephone", "0263382226"))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("message", "Owner Values Updated"));
	}

	@Test
	@DisplayName("B16 Given George Franklin, When sửa SĐT có chữ cái, Then form báo lỗi telephone")
	void updateOwnerBadPhone() throws Exception {
		mvc.perform(post("/owners/1/edit").param("firstName", "George")
			.param("lastName", "Franklin")
			.param("address", "110 W. Liberty St.")
			.param("city", "Madison")
			.param("telephone", "02633ABCDE"))
			.andExpect(status().isOk())
			.andExpect(view().name(OWNER_FORM))
			.andExpect(model().attributeHasFieldErrors("owner", "telephone"));
	}

	@Test
	@DisplayName("B17 Given Leo, When sửa loại và ngày sinh hợp lệ, Then báo 'Pet details has been edited'")
	void updatePetValid() throws Exception {
		mvc.perform(post("/owners/1/pets/1/edit").param("name", "Leo")
			.param("type", "dog")
			.param("birthDate", "2011-09-07"))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attribute("message", "Pet details has been edited"));
	}

	@Test
	@DisplayName("B18 Given Jean Coleman có Samantha và Max, When đổi tên Max thành 'samantha', Then báo trùng tên")
	void updatePetToDuplicateName() throws Exception {
		mvc.perform(post("/owners/6/pets/8/edit").param("name", "samantha")
			.param("type", "cat")
			.param("birthDate", "2012-09-04"))
			.andExpect(status().isOk())
			.andExpect(view().name(PET_FORM))
			.andExpect(model().attributeHasFieldErrorCode("pet", "name", "duplicate"));
	}

	@Test
	@DisplayName("B19 Given Leo, When sửa ngày sinh thành ngày mai, Then form báo lỗi birthDate")
	void updatePetFutureBirthDate() throws Exception {
		mvc.perform(post("/owners/1/pets/1/edit").param("name", "Leo")
			.param("type", "cat")
			.param("birthDate", LocalDate.now().plusDays(1).toString()))
			.andExpect(status().isOk())
			.andExpect(view().name(PET_FORM))
			.andExpect(model().attributeHasFieldErrors("pet", "birthDate"));
	}

	@Test
	@DisplayName("B20 Given 10 chủ nuôi (2 trang), When mở trang 99, Then quay về trang 1")
	void pageOutOfRangeRedirectsToFirstPage() throws Exception {
		mvc.perform(get("/owners").param("page", "99").param("lastName", ""))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners"));
	}

}
