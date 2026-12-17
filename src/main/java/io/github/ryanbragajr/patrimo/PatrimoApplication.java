package io.github.ryanbragajr.patrimo;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Patrimo", version = "fase 1",
		description = "Acervo patrimonial: o cadastro dos bens da empresa, de notebooks a carros."))
public class PatrimoApplication {

	public static void main(String[] args) {
		SpringApplication.run(PatrimoApplication.class, args);
	}

}
