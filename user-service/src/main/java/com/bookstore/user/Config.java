package com.bookstore.user;

/**
 * Settings read from environment variables.
 * The defaults are for running the service directly on your machine (e.g. from the IDE)
 * against the Docker MySQL; docker-compose overrides them when the service runs in a container.
 */
public record Config(int port, String dbUrl, String dbUser, String dbPassword) {

    public static Config fromEnv() {
        return new Config(
                Integer.parseInt(env("PORT", "8081")),
                env("DB_URL", "jdbc:mysql://localhost:3308/bookstore_users"),
                env("DB_USER", "user_svc"),
                env("DB_PASSWORD", "user_svc_pass"));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
