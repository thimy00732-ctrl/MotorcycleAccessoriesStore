package phukienxemay.sale;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

import org.h2.tools.RunScript;
import org.junit.jupiter.api.Test;

class SampleDatabaseSqlIntegrationTests {

	@Test
	void sqlSnapshotCreatesSchemaAndLoadsCompleteSampleData() throws Exception {
		try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:sample-database-sql", "sa", "");
				var stream = Objects.requireNonNull(getClass().getResourceAsStream("/sample-database.sql"));
				var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			RunScript.execute(connection, reader);

			assertThat(count(connection, "PRODUCT")).isEqualTo(19);
			assertThat(count(connection, "VEHICLE_TYPE")).isEqualTo(4);
			assertThat(count(connection, "USER_ACCOUNT")).isEqualTo(3);
			assertThat(count(connection, "STOCK_IMPORT")).isEqualTo(19);
			assertThat(count(connection, "ORDERS")).isEqualTo(11);
			assertThat(count(connection, "SALE_ORDER")).isEqualTo(11);
			assertThat(count(connection, "SALE_ORDER_LINE")).isEqualTo(23);
			assertThat(tableExists(connection, "WARRANTY_RECORD")).isFalse();
		}
	}

	private long count(Connection connection, String table) throws SQLException {
		try (var statement = connection.createStatement();
				var result = statement.executeQuery("SELECT COUNT(*) FROM \"PUBLIC\".\"" + table + "\"")) {
			assertThat(result.next()).isTrue();
			return result.getLong(1);
		}
	}

	private boolean tableExists(Connection connection, String table) throws SQLException {
		try (var statement = connection.prepareStatement("SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
				+ "WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = ?")) {
			statement.setString(1, table);
			try (var result = statement.executeQuery()) {
				assertThat(result.next()).isTrue();
				return result.getLong(1) > 0;
			}
		}
	}
}
