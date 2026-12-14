package com.wilkom.citymanagementapi.municipality.infrastructure.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.wilkom.citymanagementapi.support.PostgresTestSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class MunicipalityMigrationTest {

	@Container
	static final PostgreSQLContainer postgres = PostgresTestSupport.newPostgresContainer();

	@Test
	void migratesExistingV1DataAndSupportsCodesFromSixThroughTenCharacters() throws Exception {
		Flyway v1 = Flyway.configure()
				.dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
				.target("1")
				.load();
		v1.migrate();

		UUID existingId = UUID.randomUUID();
		try (Connection connection = DriverManager.getConnection(
						postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
				PreparedStatement insert = connection.prepareStatement(
						"INSERT INTO municipalities (id, code, name) VALUES (?, ?, ?)")) {
			insert.setObject(1, existingId);
			insert.setString(2, "ABC123");
			insert.setString(3, "Existing municipality");
			insert.executeUpdate();
		}

		Flyway v2 = Flyway.configure()
				.dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
				.load();
		v2.migrate();

		try (Connection connection = DriverManager.getConnection(
						postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
				PreparedStatement select = connection.prepareStatement(
						"SELECT code, name FROM municipalities WHERE id = ?");
				Statement insert = connection.createStatement()) {
			select.setObject(1, existingId);
			try (ResultSet result = select.executeQuery()) {
				assertTrue(result.next());
				assertEquals("ABC123", result.getString("code"));
				assertEquals("Existing municipality", result.getString("name"));
			}

			for (int length = 6; length <= 10; length++) {
				insert.executeUpdate(
						"INSERT INTO municipalities (id, code, name) VALUES ("
								+ "'" + UUID.randomUUID() + "', "
								+ "'" + "A".repeat(length) + "', "
								+ "'Valid municipality')");
			}
		}

		try (Connection connection = DriverManager.getConnection(
						postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
				PreparedStatement insert = connection.prepareStatement(
						"INSERT INTO municipalities (id, code, name) VALUES (?, ?, ?)")) {
			insert.setObject(1, UUID.randomUUID());
			insert.setString(2, "ABC12");
			insert.setString(3, "Short municipality");
			assertThrowsWithSqlState(insert, "23514");

			insert.setObject(1, UUID.randomUUID());
			insert.setString(2, "ABC12345678");
			insert.setString(3, "Long municipality");
			assertThrowsWithSqlState(insert, "22001");
		}
	}

	private void assertThrowsWithSqlState(PreparedStatement statement, String sqlState) throws SQLException {
		SQLException exception = assertThrows(SQLException.class, statement::executeUpdate);
		assertEquals(sqlState, exception.getSQLState());
	}
}
