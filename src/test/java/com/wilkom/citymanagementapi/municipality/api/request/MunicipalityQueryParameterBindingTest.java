package com.wilkom.citymanagementapi.municipality.api.request;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class MunicipalityQueryParameterBindingTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new BindingProbeController()).build();
	}

	@Test
	void individualListBindingDropsAnExplicitlyEmptyValue() throws Exception {
		mockMvc.perform(get("/binding-probe").param("value", ""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void individualListBindingTrimsSurroundingWhitespace() throws Exception {
		mockMvc.perform(get("/binding-probe").param("value", " 0 "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0]").value("0"));
	}

	@Test
	void individualListBindingSplitsCommaSeparatedText() throws Exception {
		mockMvc.perform(get("/binding-probe").param("value", "0,1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0]").value("0"))
				.andExpect(jsonPath("$[1]").value("1"));
	}

	@Test
	void individualListBindingPreservesRepeatedOccurrences() throws Exception {
		mockMvc.perform(get("/binding-probe").param("value", "0", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0]").value("0"))
				.andExpect(jsonPath("$[1]").value("1"));
	}

	@RestController
	static class BindingProbeController {

		@GetMapping("/binding-probe")
		List<String> bind(@RequestParam(required = false) List<String> value) {
			return value;
		}
	}
}
