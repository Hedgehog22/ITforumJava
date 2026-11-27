package utils;

/**
 * Database connection settings, read from environment variables.
 *
 *   DB_URL       JDBC address of the database
 *   DB_USER      database user
 *   DB_PASSWORD  password of that user
 *
 * The defaults fit a local MariaDB install for development.
 * See .env.example in the project root.
 */
public final class DbConfig {

	public static final String URL = env("DB_URL", "jdbc:mariadb://127.0.0.1:3306/projectdb");
	public static final String USER = env("DB_USER", "root");
	public static final String PASSWORD = env("DB_PASSWORD", "");

	private DbConfig() {
	}

	private static String env(String name, String fallback) {
		String value = System.getenv(name);
		return (value == null || value.isEmpty()) ? fallback : value;
	}
}
