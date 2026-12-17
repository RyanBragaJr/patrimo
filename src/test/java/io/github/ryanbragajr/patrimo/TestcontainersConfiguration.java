package io.github.ryanbragajr.patrimo;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		// A mesma imagem do compose.yaml: o teste roda contra o banco de verdade, não um H2 parecido
		return new PostgreSQLContainer(DockerImageName.parse("postgres:19-alpine"));
	}

}
