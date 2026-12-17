package io.github.ryanbragajr.patrimo;

import org.springframework.boot.SpringApplication;

public class TestPatrimoApplication {

	public static void main(String[] args) {
		SpringApplication.from(PatrimoApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
