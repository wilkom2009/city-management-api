package com.wilkom.citymanagementapi.municipality.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wilkom.citymanagementapi.security.SecurityTestClockConfiguration;
import com.wilkom.citymanagementapi.security.SecurityTestSupport;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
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
	private static final String FEATURE_003_CONTRACT =
			"specs/003-paginated-municipality-listing/contracts/openapi.yaml";
	private static final String FEATURE_004_CONTRACT =
			"specs/004-delete-municipality/contracts/openapi.yaml";
	private static final String USER_PATH = "/api/v1/users";
	private static final String USER_ID_PATH = USER_PATH + "/123e4567-e89b-12d3-a456-426614174001";
	private static final Set<Route> FEATURE_001_ROUTES = Set.of(
			new Route(MUNICIPALITIES_PATH, RequestMethod.POST),
			new Route(MUNICIPALITIES_PATH + "/{id}", RequestMethod.GET));
	private static final Set<Route> FEATURE_002_ROUTES = Set.of(
			new Route(MUNICIPALITIES_PATH, RequestMethod.POST),
			new Route(MUNICIPALITIES_PATH + "/{id}", RequestMethod.GET),
			new Route(MUNICIPALITIES_PATH + "/by-code/{code}", RequestMethod.GET));
	private static final Set<Route> FEATURE_003_ROUTES = Set.of(
			new Route(MUNICIPALITIES_PATH, RequestMethod.GET),
			new Route(MUNICIPALITIES_PATH, RequestMethod.POST),
			new Route(MUNICIPALITIES_PATH + "/{id}", RequestMethod.GET),
			new Route(MUNICIPALITIES_PATH + "/by-code/{code}", RequestMethod.GET));
	private static final Set<Route> FEATURE_004_ROUTES = Set.of(
			new Route(MUNICIPALITIES_PATH, RequestMethod.GET),
			new Route(MUNICIPALITIES_PATH, RequestMethod.POST),
			new Route(MUNICIPALITIES_PATH + "/{id}", RequestMethod.GET),
			new Route(MUNICIPALITIES_PATH + "/by-code/{code}", RequestMethod.GET),
			new Route(MUNICIPALITIES_PATH + "/by-code/{code}", RequestMethod.DELETE));

	@Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	RequestMappingHandlerMapping handlerMapping;

	@Autowired
	JdbcTemplate jdbcTemplate;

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
		Set<Route> feature002Routes = contractRoutes(FEATURE_002_CONTRACT);
		Set<Route> feature003Routes = contractRoutes(FEATURE_003_CONTRACT);
		Set<Route> feature004Routes = contractRoutes(FEATURE_004_CONTRACT);

		assertEquals(FEATURE_001_ROUTES, feature001Routes);
		assertEquals(FEATURE_001_ROUTES, Set.of(
				feature002Routes.stream()
						.filter(feature001Routes::contains)
						.toArray(Route[]::new)));
		assertEquals(FEATURE_002_ROUTES, feature002Routes);
		assertEquals(FEATURE_002_ROUTES, Set.of(
				feature003Routes.stream()
						.filter(feature002Routes::contains)
						.toArray(Route[]::new)));
		assertEquals(FEATURE_003_ROUTES, feature003Routes);
		assertEquals(FEATURE_003_ROUTES, Set.of(
				feature004Routes.stream()
						.filter(feature003Routes::contains)
						.toArray(Route[]::new)));
		assertEquals(FEATURE_004_ROUTES, feature004Routes);
		assertEquals(feature004Routes, municipalityControllerRoutes());
	}

	@Test
	void deletionContractDefinesTheApprovedRequestAndErrorSurface() throws IOException {
		Map<?, ?> contract = contractDocument(FEATURE_004_CONTRACT);
		Map<?, ?> deletion = contractOperation(
				contract, MUNICIPALITIES_PATH + "/by-code/{code}", "delete");

		assertFalse(deletion.containsKey("requestBody"));
		assertEquals(
				Set.of("204", "400", "401", "403", "404", "409", "412", "428", "503", "500"),
				responseCodes(deletion));

		Map<?, ?> schemas = nestedMap(contract, "components", "schemas");
		Map<?, ?> problem = assertInstanceOf(Map.class, schemas.get("Problem"));
		Map<?, ?> properties = assertInstanceOf(Map.class, problem.get("properties"));
		Map<?, ?> errorCode = assertInstanceOf(Map.class, properties.get("errorCode"));
		List<?> errorCodeValues = assertInstanceOf(List.class, errorCode.get("enum"));
		Set<?> errorCodes = new HashSet<>(errorCodeValues);
		assertTrue(errorCodes.containsAll(Set.of(
				"INVALID_MUNICIPALITY_CODE",
				"INVALID_DELETION_REASON",
				"INVALID_IF_MATCH",
				"UNAUTHENTICATED",
				"FORBIDDEN",
				"MUNICIPALITY_NOT_FOUND",
				"MUNICIPALITY_IN_USE",
				"MUNICIPALITY_VERSION_MISMATCH",
				"PRECONDITION_REQUIRED",
				"DEPENDENCY_CHECK_UNAVAILABLE",
				"INTERNAL_ERROR")));
	}

	@Test
	void individualRetrievalsExposeEquivalentStrongEtagsButCreationAndListingDoNot()
			throws Exception {
		MvcResult created = mockMvc.perform(post(MUNICIPALITIES_PATH)
				.header("Authorization", bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"code":"T05600","name":"Contract Check Municipality"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(header().doesNotExist(HttpHeaders.ETAG))
				.andReturn();
		String location = created.getResponse().getHeader(HttpHeaders.LOCATION);
		assertNotNull(location);
		String locationPath = URI.create(location).getPath();
		String id = locationPath.substring(locationPath.lastIndexOf('/') + 1);

		MvcResult byId = mockMvc.perform(get(MUNICIPALITIES_PATH + "/{id}", id)
				.header("Authorization", bearer(adminToken())))
				.andExpect(status().isOk())
				.andReturn();
		MvcResult byCode = mockMvc.perform(get(MUNICIPALITIES_PATH + "/by-code/T05600")
				.header("Authorization", bearer(adminToken())))
				.andExpect(status().isOk())
				.andReturn();
		MvcResult listing = mockMvc.perform(get(MUNICIPALITIES_PATH)
				.header("Authorization", bearer(adminToken())))
				.andExpect(status().isOk())
				.andExpect(header().doesNotExist(HttpHeaders.ETAG))
				.andReturn();

		String byIdEtag = byId.getResponse().getHeader(HttpHeaders.ETAG);
		String byCodeEtag = byCode.getResponse().getHeader(HttpHeaders.ETAG);
		assertNotNull(byIdEtag);
		assertTrue(byIdEtag.startsWith("\"") && byIdEtag.endsWith("\""));
		assertFalse(byIdEtag.startsWith("W/"));
		assertEquals(byIdEtag, byCodeEtag);
		assertEquals(byId.getResponse().getContentAsString(),
				byCode.getResponse().getContentAsString());
	}

	@Test
	void onlyTheApprovedDeletionReasonAndOperationsAreExposed() throws Exception {
		Map<?, ?> contract = contractDocument(FEATURE_004_CONTRACT);
		Map<?, ?> parameters = nestedMap(contract, "components", "parameters");
		Map<?, ?> deletionReason = assertInstanceOf(Map.class, parameters.get("DeletionReason"));
		Map<?, ?> reasonSchema = assertInstanceOf(Map.class, deletionReason.get("schema"));
		assertEquals("REGISTERED_BY_MISTAKE", reasonSchema.get("const"));

		Set<String> implementedRoutes = municipalityControllerRoutes().stream()
				.map(route -> route.path() + ":" + route.method())
				.collect(Collectors.toSet());
		assertEquals(
				FEATURE_004_ROUTES.stream()
						.map(route -> route.path() + ":" + route.method())
						.collect(Collectors.toSet()),
				implementedRoutes);
		assertFalse(implementedRoutes.stream().anyMatch(route ->
				route.toLowerCase(Locale.ROOT).matches(".*(audit|archive|purge|retention|restore).*")));

		for (String reason : new String[] { null, "", "ADDITIONAL_REASON" }) {
			MockHttpServletRequestBuilder request = delete(
					MUNICIPALITIES_PATH + "/by-code/AB1234")
					.header("Authorization", bearer(deletionAdminToken()));
			if (reason != null) {
				request.header("Deletion-Reason", reason);
			}
			mockMvc.perform(request)
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.errorCode").value("INVALID_DELETION_REASON"));
		}
	}

	@Test
	void deletionStorageHasNoSoftDeleteStateOrCascadeRetentionTables() {
		List<String> municipalityColumns = jdbcTemplate.queryForList("""
				SELECT column_name
				FROM information_schema.columns
				WHERE table_schema = current_schema()
				  AND table_name = 'municipality'
				""", String.class);
		assertTrue(municipalityColumns.containsAll(Set.of("id", "code", "name", "version")),
				"Expected municipality columns from the approved migrations");
		assertFalse(municipalityColumns.contains("deleted"));
		assertFalse(municipalityColumns.contains("deleted_at"));

		List<String> deletionTables = jdbcTemplate.queryForList("""
				SELECT table_name
				FROM information_schema.tables
				WHERE table_schema = current_schema()
				  AND table_type = 'BASE TABLE'
				  AND table_name LIKE 'municipality_deletion_%'
				""", String.class);
		assertEquals(List.of("municipality_deletion_audit"), deletionTables);

		Integer cascadingMunicipalityForeignKeys = jdbcTemplate.queryForObject("""
				SELECT COUNT(*)
				FROM pg_constraint constraint_definition
				JOIN pg_class referenced_table
				  ON referenced_table.oid = constraint_definition.confrelid
				JOIN pg_namespace table_schema
				  ON table_schema.oid = referenced_table.relnamespace
				WHERE constraint_definition.contype = 'f'
				  AND constraint_definition.confdeltype = 'c'
				  AND table_schema.nspname = current_schema()
				  AND referenced_table.relname = 'municipality'
				""", Integer.class);
		assertEquals(0, cascadingMunicipalityForeignKeys);
	}

	@Test
	void excludedMunicipalityAndUserOperationsAreNotExposed() throws Exception {
		for (MockHttpServletRequestBuilder request : excludedRequests()) {
			mockMvc.perform(request.header("Authorization", bearer(adminToken())))
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
		}
	}

	@Test
	void historicalFeatureArtifactsRemainByteForByteUnchanged() throws Exception {
		Map<String, String> approvedChecksums = Map.ofEntries(
				Map.entry("specs/001-municipality-registration-retrieval/checklists/requirements.md",
						"a394c04ff197d4f45301f7558921446fd7bbc8bc1ecbb4333d915af4eeb990b8"),
				Map.entry("specs/001-municipality-registration-retrieval/contracts/openapi.yaml",
						"4b712080f2d1a54eba03806f7fcf1c094146ebd2af9c25e30f99c8e25b73d445"),
				Map.entry("specs/001-municipality-registration-retrieval/data-model.md",
						"d8125e797841ef258abf74307b208d1f5918cbc0b7951167d9386c95d96d107d"),
				Map.entry("specs/001-municipality-registration-retrieval/plan.md",
						"c4bf053879270f3d7dffb1d2adcffc9c025654f64cf9d91962e7b16f43cce1e1"),
				Map.entry("specs/001-municipality-registration-retrieval/quickstart.md",
						"fae3bc418394f33942b15e7c1b83dcf2c4fe6a1334589248d8f198a5a3be276e"),
				Map.entry("specs/001-municipality-registration-retrieval/research.md",
						"2aa4f4b511767b4d2ad96d25ca636fa02081ef0f7609deec3e77fe5ce7cfec17"),
				Map.entry("specs/001-municipality-registration-retrieval/spec.md",
						"d1e0089d4e0799809acfd684a1cc1a4d054b4a88e6f84f51c661799768bc429f"),
				Map.entry("specs/001-municipality-registration-retrieval/tasks.md",
						"86ae99987cdd0d81ab882c527eb9258514ed43071c4420ea75c78829d2110861"),
				Map.entry("specs/002-retrieve-municipality-by-code/checklists/requirements.md",
						"e29317558faf610521362f9a46da09b2accbcfa1a0a0827515958fb7982dd959"),
				Map.entry("specs/002-retrieve-municipality-by-code/contracts/openapi.yaml",
						"ee17cc1d4f7c990a3805a5a904b20c1b3a2b3456e8869fa6da129b9b1e3b145a"),
				Map.entry("specs/002-retrieve-municipality-by-code/data-model.md",
						"67cd6fb72b0eacbcc428ecc1e3da982aec22bdd0aee5a78962b88ee65ddfc59c"),
				Map.entry("specs/002-retrieve-municipality-by-code/plan.md",
						"5f983737e0cf9a4a76fb1f2aad232bd0f819ecb7ea1217bade6c4edc4feb0e88"),
				Map.entry("specs/002-retrieve-municipality-by-code/quickstart.md",
						"bf42d9a6492d421708fc8c7078eec33fc8b3c3ad4bc27f011c8e60fbea2e93d8"),
				Map.entry("specs/002-retrieve-municipality-by-code/research.md",
						"b28fcee37044d2d33c4abec16e70f515073034a4c92c160ecbd7d4493d5bbcdf"),
				Map.entry("specs/002-retrieve-municipality-by-code/spec.md",
						"2e0a7603c118210796328a9e3291f4183af7969d160ea8bfb317283da6624e34"),
				Map.entry("specs/002-retrieve-municipality-by-code/tasks.md",
						"d5f413f2c4bfcf6e367ba897c31d5c6946165139f393627745fa5da60ca8dbc2"));

		for (var entry : approvedChecksums.entrySet()) {
			assertEquals(
					entry.getValue(),
					HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
							.digest(Files.readAllBytes(Path.of(entry.getKey())))),
					entry.getKey());
		}
	}

	private Set<Route> contractRoutes(String contract) throws IOException {
		Map<?, ?> document = contractDocument(contract);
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

	private Map<?, ?> contractDocument(String contract) throws IOException {
		try (var input = Files.newInputStream(Path.of(contract))) {
			return assertInstanceOf(Map.class, new Yaml().load(input));
		}
	}

	private Map<?, ?> contractOperation(Map<?, ?> contract, String path, String method) {
		Map<?, ?> paths = assertInstanceOf(Map.class, contract.get("paths"));
		Map<?, ?> pathItem = assertInstanceOf(Map.class, paths.get(path));
		return assertInstanceOf(Map.class, pathItem.get(method));
	}

	private Set<String> responseCodes(Map<?, ?> operation) {
		Map<?, ?> responses = assertInstanceOf(Map.class, operation.get("responses"));
		return responses.keySet().stream()
				.map(Object::toString)
				.collect(Collectors.toSet());
	}

	private Map<?, ?> nestedMap(Map<?, ?> source, String... keys) {
		Map<?, ?> current = source;
		for (String key : keys) {
			current = assertInstanceOf(Map.class, current.get(key));
		}
		return current;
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

	private String deletionAdminToken() {
		Instant expiresAt = SecurityTestSupport.NOW.plusSeconds(60);
		return SecurityTestSupport.token(expiresAt, Map.of(
				"roles", new String[] { "ADMIN" },
				"sub", "administrator-123"));
	}

	private String bearer(String token) {
		return "Bearer " + token;
	}

	private record Route(String path, RequestMethod method) {
	}
}
