package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

@Testcontainers
class MunicipalitySeedScriptIntegrationTest {

	private static final Path SEED_SCRIPT = Path.of("scripts/seed-municipalities.sql");
	private static final AtomicInteger DATABASE_SEQUENCE = new AtomicInteger();
	private static final Pattern DOMAIN_NAME =
			Pattern.compile("[\\p{L} '-]{2,150}");

	@org.testcontainers.junit.jupiter.Container
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Test
	void preservesDataSkipsCollisionsAndIsIdempotentForSameAndSmallerCounts()
			throws Exception {
		String database = isolatedDatabase();
		UUID unrelatedId = UUID.randomUUID();
		UUID codeCollisionId = UUID.randomUUID();
		UUID uuidCollisionId = deterministicUuid("CM00000001");

		sql(database, """
				insert into municipality(id, code, name) values
				('%s', 'UNREL1', 'Unrelated Town'),
				('%s', 'CM00000000', 'Existing Haven'),
				('%s', 'ZZ1001', 'Other Municipality')
				""".formatted(unrelatedId, codeCollisionId, uuidCollisionId));
		List<String> beforeUnrelated = rows(database);

		Container.ExecResult first = seed(database, "-v", "seed_count=4");
		assertSucceeded(first);
		List<String> afterFirst = rows(database);
		assertEquals(7, afterFirst.size());
		assertTrue(beforeUnrelated.stream().allMatch(afterFirst::contains));
		assertExactSeedRows(database, 4, 2);

		Container.ExecResult second = seed(database, "-v", "seed_count=4");
		assertSucceeded(second);
		assertEquals(afterFirst, rows(database));

		Container.ExecResult smaller = seed(database, "-v", "seed_count=2");
		assertSucceeded(smaller);
		assertEquals(afterFirst, rows(database));

		Container.ExecResult zero = seed(database, "-v", "seed_count=0");
		assertSucceeded(zero);
		assertEquals(afterFirst, rows(database));
	}

	@Test
	void generatesVariedDomainNamesFromTheNormalFullNamespace() throws Exception {
		String database = isolatedDatabase();

		Container.ExecResult result = seed(database, "-v", "seed_count=45");

		assertSucceeded(result);
		List<String> rows = queryLines(database, """
				select code || '|' || name
				from municipality
				where code like 'CM%'
				order by code
				""");
		assertEquals(45, rows.size());
		assertEquals("CM00000000", rows.getFirst().substring(0, 10));
		assertEquals("CM00000044", rows.getLast().substring(0, 10));
		assertTrue(rows.stream()
				.map(row -> row.substring(11))
				.distinct()
				.count() >= 12);
		assertTrue(rows.stream()
				.map(row -> row.substring(11))
				.allMatch(name -> DOMAIN_NAME.matcher(name).matches()));
		assertTrue(result.getStdout().contains("99999999"));
	}

	@Test
	void rejectsInvalidCountsAndNamespaceBoundsWithoutWriting() throws Exception {
		String database = isolatedDatabase();
		List<String> invalidInvocations = List.of(
				"-1",
				"not-a-count",
				"100000001");

		for (String count : invalidInvocations) {
			Container.ExecResult result = seed(database, "-v", "seed_count=" + count);
			assertFailed(result);
			assertTrue(rows(database).isEmpty());
		}

		Container.ExecResult negativeNamespace = seed(
				database,
				"-v", "seed_count=1",
				"-v", "seed_namespace_last_ordinal=-1");
		assertFailed(negativeNamespace);

		Container.ExecResult oversizedNamespace = seed(
				database,
				"-v", "seed_count=1",
				"-v", "seed_namespace_last_ordinal=100000000");
		assertFailed(oversizedNamespace);

		Container.ExecResult malformedNamespace = seed(
				database,
				"-v", "seed_count=1",
				"-v", "seed_namespace_last_ordinal=not-an-ordinal");
		assertFailed(malformedNamespace);
		assertTrue(rows(database).isEmpty());
	}

	@Test
	void failsExplicitlyAtBoundedNamespaceExhaustionAndRejectsMissingCount()
			throws Exception {
		String database = isolatedDatabase();
		Container.ExecResult missingCount = seed(database);
		assertFailed(missingCount);

		Container.ExecResult exhausted = seed(
				database,
				"-v", "seed_count=3",
				"-v", "seed_namespace_last_ordinal=1");
		assertFailed(exhausted);
		assertTrue(exhausted.getStderr().contains("namespace exhausted")
				|| exhausted.getStdout().contains("namespace exhausted"));
		assertTrue(rows(database).isEmpty());
	}

	@Test
	void remainsOutsideFlywayAndApplicationStartupResources() throws Exception {
		assertTrue(Files.exists(SEED_SCRIPT));
		assertFalse(SEED_SCRIPT.startsWith(Path.of("src/main/resources/db/migration")));
		assertTrue(Files.walk(Path.of("src/main/resources"))
				.noneMatch(path -> path.equals(SEED_SCRIPT)));
	}

	private String isolatedDatabase() throws Exception {
		String database = "seed_" + DATABASE_SEQUENCE.incrementAndGet();
		Container.ExecResult result = psql(
				postgres.getDatabaseName(),
				"-c", "create database " + database);
		assertSucceeded(result);
		sql(database, """
				create table municipality (
				    id uuid primary key,
				    code varchar(10) not null unique,
				    name varchar(150) not null
				)
				""");
		return database;
	}

	private void assertExactSeedRows(String database, int count, int firstOrdinal)
			throws Exception {
		List<String> exactRows = queryLines(database, """
				select code || '|' || name || '|' || id
				from municipality
				where code between '%s' and '%s'
				order by code
				""".formatted(code(firstOrdinal), code(firstOrdinal + count - 1)));
		assertEquals(count, exactRows.size());
		for (int index = 0; index < count; index++) {
			int ordinal = firstOrdinal + index;
			String code = code(ordinal);
			assertEquals(
					code + "|" + name(ordinal) + "|" + deterministicUuid(code),
					exactRows.get(index));
		}
	}

	private Container.ExecResult seed(String database, String... variables)
			throws Exception {
		assertTrue(Files.exists(SEED_SCRIPT), () -> "Missing seed script: " + SEED_SCRIPT);
		postgres.copyFileToContainer(
				MountableFile.forHostPath(SEED_SCRIPT),
				"/tmp/seed-municipalities.sql");
		List<String> command = new ArrayList<>(List.of(
				"psql",
				"-v", "ON_ERROR_STOP=1",
				"-v", "QUIET=1",
				"-U", postgres.getUsername(),
				"-d", database));
		command.addAll(List.of(variables));
		command.addAll(List.of("-f", "/tmp/seed-municipalities.sql"));
		return postgres.execInContainer(command.toArray(String[]::new));
	}

	private void sql(String database, String statement) throws Exception {
		Container.ExecResult result = psql(database, "-c", statement);
		assertSucceeded(result);
	}

	private List<String> rows(String database) throws Exception {
		return queryLines(database, """
				select id || '|' || code || '|' || name
				from municipality
				order by code
				""");
	}

	private List<String> queryLines(String database, String query) throws Exception {
		Container.ExecResult result = psql(
				database,
				"-A", "-t",
				"-c", query);
		assertSucceeded(result);
		return result.getStdout().lines()
				.filter(line -> !line.isBlank())
				.toList();
	}

	private Container.ExecResult psql(String database, String... arguments)
			throws Exception {
		List<String> command = new ArrayList<>(List.of(
				"psql",
				"-v", "ON_ERROR_STOP=1",
				"-U", postgres.getUsername(),
				"-d", database));
		command.addAll(List.of(arguments));
		return postgres.execInContainer(command.toArray(String[]::new));
	}

	private void assertSucceeded(Container.ExecResult result) {
		assertEquals(
				0,
				result.getExitCode(),
				() -> "stdout:\n" + result.getStdout() + "\nstderr:\n" + result.getStderr());
	}

	private void assertFailed(Container.ExecResult result) {
		assertNotEquals(
				0,
				result.getExitCode(),
				() -> "Expected psql failure\nstdout:\n" + result.getStdout()
						+ "\nstderr:\n" + result.getStderr());
	}

	private static String code(int ordinal) {
		return "CM" + String.format("%08d", ordinal);
	}

	private static String name(int ordinal) {
		String[] first = {
			"Aurora", "Cedar", "Copper", "Harbor", "Juniper",
			"Maple", "Silver", "Willow"
		};
		String[] second = {
			"Haven", "Valley", "Grove", "Crossing", "Heights",
			"Springs", "Reach", "Terrace"
		};
		return "Fictional " + first[Math.floorMod(ordinal, first.length)] + " "
				+ second[Math.floorMod(ordinal / first.length, second.length)];
	}

	private static UUID deterministicUuid(String code) throws Exception {
		byte[] digest = MessageDigest.getInstance("MD5").digest(
				("city-management-api:municipality-seed:" + code)
						.getBytes(java.nio.charset.StandardCharsets.UTF_8));
		String raw = HexFormat.of().formatHex(digest);
		return UUID.fromString(raw.substring(0, 8) + "-"
				+ raw.substring(8, 12) + "-"
				+ raw.substring(12, 16) + "-"
				+ raw.substring(16, 20) + "-"
				+ raw.substring(20));
	}
}
