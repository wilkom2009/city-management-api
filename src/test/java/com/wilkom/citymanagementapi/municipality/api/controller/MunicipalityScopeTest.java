package com.wilkom.citymanagementapi.municipality.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.yaml.snakeyaml.Yaml;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityTestClockConfiguration.class)
class MunicipalityScopeTest {

	private static final String MUNICIPALITIES_PATH = "/api/v1/municipalities";
	private static final String MUNICIPALITY_ID_PATH = MUNICIPALITIES_PATH
			+ "/123e4567-e89b-12d3-a456-426614174000";
	private static final String FEATURE_001_CONTRACT =
			"specs/001-municipality-registration-retrieval/contracts/openapi.yaml";
	private static final String FEATURE_002_CONTRACT =
			"specs/002-retrieve-municipality-by-code/contracts/openapi.yaml";
	private static final String USER_PATH = "/api/v1/users";
	private static final String USER_ID_PATH = USER_PATH + "/123e4567-e89b-12d3-a456-426614174001";
	private static final Set<Route> FEATURE_001_ROUTES = Set.of(
			new Route(MUNICIPALITIES_PATH, RequestMethod.POST),
			new Route(MUNICIPALITIES_PATH + "/{id}", RequestMethod.GET));
	private static final Set<Route> FEATURE_002_ROUTES = Set.of(
			new Route(MUNICIPALITIES_PATH, RequestMethod.POST),
			new Route(MUNICIPALITIES_PATH + "/{id}", RequestMethod.GET),
			new Route(MUNICIPALITIES_PATH + "/by-code/{code}", RequestMethod.GET));

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	RequestMappingHandlerMapping handlerMapping;

	@DynamicPropertySource
	static void applicationProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.flyway.enabled", () -> true);
		SecurityTestSupport.registerJwtProperties(registry);
	}

	@Test
	void implementedRoutesMatchTheApprovedVersionedOpenApiContract() throws IOException {
		Set<Route> feature001Routes = contractRoutes(FEATURE_001_CONTRACT);
		Set<Route> contractRoutes = contractRoutes(FEATURE_002_CONTRACT);

		assertEquals(FEATURE_001_ROUTES, feature001Routes);
		assertEquals(FEATURE_001_ROUTES, Set.of(
				contractRoutes.stream()
						.filter(feature001Routes::contains)
						.toArray(Route[]::new)));
		assertEquals(FEATURE_002_ROUTES, contractRoutes);
		assertEquals(contractRoutes, municipalityControllerRoutes());
	}

	@Test
	void excludedMunicipalityAndUserOperationsAreNotExposed() throws Exception {
		for (MockHttpServletRequestBuilder request : excludedRequests()) {
			mockMvc.perform(request.header("Authorization", bearer(adminToken())))
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
		}
	}

	private Set<Route> contractRoutes(String contract) throws IOException {
		Path contractPath = Path.of(contract);
		try (var input = Files.newInputStream(contractPath)) {
			Map<?, ?> document = assertInstanceOf(Map.class, new Yaml().load(input));
			Map<?, ?> paths = assertInstanceOf(Map.class, document.get("paths"));
			Set<Route> routes = new HashSet<>();
			for (Map.Entry<?, ?> pathEntry : paths.entrySet()) {
				String path = assertInstanceOf(String.class, pathEntry.getKey());
				Map<?, ?> operations = assertInstanceOf(Map.class, pathEntry.getValue());
				for (Object key : operations.keySet()) {
					if (key instanceof String method && isHttpMethod(method)) {
						routes.add(new Route(path,
								RequestMethod.valueOf(method.toUpperCase(Locale.ROOT))));
					}
				}
			}
			return routes;
		}
	}

	private Set<Route> municipalityControllerRoutes() {
		Set<Route> routes = new HashSet<>();
		for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods()
				.entrySet()) {
			if (entry.getValue().getBeanType() != MunicipalityController.class) {
				continue;
			}
			for (String path : entry.getKey().getPatternValues()) {
				for (RequestMethod method : entry.getKey().getMethodsCondition().getMethods()) {
					routes.add(new Route(path, method));
				}
			}
		}
		return routes;
	}

	private boolean isHttpMethod(String method) {
		return switch (method) {
			case "get", "post", "put", "patch", "delete", "head", "options", "trace" -> true;
			default -> false;
		};
	}

	private List<MockHttpServletRequestBuilder> excludedRequests() {
		return List.of(
				get(MUNICIPALITIES_PATH),
				get(MUNICIPALITIES_PATH).param("page", "0").param("size", "20"),
				put(MUNICIPALITY_ID_PATH).contentType("application/json").content("{}"),
				patch(MUNICIPALITY_ID_PATH).contentType("application/json").content("{}"),
				delete(MUNICIPALITY_ID_PATH),
				get(USER_PATH),
				post(USER_PATH).contentType("application/json").content("{}"),
				get(USER_ID_PATH),
				put(USER_ID_PATH).contentType("application/json").content("{}"),
				patch(USER_ID_PATH).contentType("application/json").content("{}"),
				delete(USER_ID_PATH));
	}

	private String adminToken() {
		Instant expiresAt = SecurityTestSupport.NOW.plusSeconds(60);
		return SecurityTestSupport.token(expiresAt, Map.of("roles", new String[] { "ADMIN" }));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}

	private record Route(String path, RequestMethod method) {
	}
}
