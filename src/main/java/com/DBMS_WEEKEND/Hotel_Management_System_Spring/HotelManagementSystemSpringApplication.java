package com.DBMS_WEEKEND.Hotel_Management_System_Spring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URI;

@SpringBootApplication
public class HotelManagementSystemSpringApplication {

	public static void main(String[] args) {
		configureCloudDatabaseUrl();
		SpringApplication.run(HotelManagementSystemSpringApplication.class, args);
	}

	private static void configureCloudDatabaseUrl() {
		String rawUrl = System.getenv("SPRING_DATASOURCE_URL");
		if (isBlank(rawUrl)) {
			rawUrl = System.getenv("DATABASE_URL");
		}
		if (rawUrl != null && (rawUrl.startsWith("postgres://") || rawUrl.startsWith("postgresql://"))) {
			try {
				URI uri = URI.create(rawUrl);
				String host = uri.getHost();
				int port = uri.getPort() > 0 ? uri.getPort() : 5432;
				String path = uri.getPath();
				String query = uri.getQuery() != null ? "?" + uri.getQuery() : "";
				String jdbcUrl = "jdbc:postgresql://" + host + ":" + port + path + query;
				System.setProperty("JDBC_DATABASE_URL", jdbcUrl);

				String userInfo = uri.getUserInfo();
				if (userInfo != null && userInfo.contains(":")) {
					String[] parts = userInfo.split(":", 2);
					if (isBlank(System.getenv("SPRING_DATASOURCE_USERNAME"))) {
						System.setProperty("JDBC_DATABASE_USERNAME", parts[0]);
					}
					if (isBlank(System.getenv("SPRING_DATASOURCE_PASSWORD"))) {
						System.setProperty("JDBC_DATABASE_PASSWORD", parts[1]);
					}
				}
			} catch (Exception ignored) {
				// Fall back to explicit SPRING_DATASOURCE_* env vars
			}
		}
	}

	private static boolean isBlank(String val) {
		return val == null || val.isBlank();
	}
}
