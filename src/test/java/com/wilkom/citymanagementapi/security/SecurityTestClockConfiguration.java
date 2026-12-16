package com.wilkom.citymanagementapi.security;

import java.time.Clock;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class SecurityTestClockConfiguration {

	@Bean
	@Primary
	Clock registrationTestClock() {
		return Clock.fixed(SecurityTestSupport.NOW, Clock.systemUTC().getZone());
	}
}
