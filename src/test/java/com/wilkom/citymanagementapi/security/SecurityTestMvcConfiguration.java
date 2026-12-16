package com.wilkom.citymanagementapi.security;

import java.time.Clock;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@TestConfiguration
class SecurityTestMvcConfiguration {

	@Bean
	@Primary
	Clock testClock() {
		return Clock.fixed(SecurityTestSupport.NOW, Clock.systemUTC().getZone());
	}

	@RestController
	static class SecurityTestController {

		@GetMapping(value = "/api/v1/municipalities/{id}", produces = MediaType.TEXT_PLAIN_VALUE)
		String getMunicipality(@PathVariable String id) {
			return "municipality";
		}

		@PostMapping(value = "/api/v1/municipalities", produces = MediaType.TEXT_PLAIN_VALUE)
		String createMunicipality() {
			return "created";
		}

		@GetMapping(value = "/unlisted", produces = MediaType.TEXT_PLAIN_VALUE)
		String unlistedRoute() {
			return "unlisted";
		}
	}
}
