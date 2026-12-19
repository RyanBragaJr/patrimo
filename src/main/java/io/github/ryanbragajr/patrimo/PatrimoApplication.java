package io.github.ryanbragajr.patrimo;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.validation.autoconfigure.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Patrimo", version = "fase 7",
		description = "Acervo patrimonial: os bens da empresa, de notebooks a carros, com empréstimos, reservas sem conflito, consertos, histórico, depreciação, etiquetas com QR code e login por sessão. Para testar aqui, entre antes em POST /api/login (no Docker, a primeira senha do admin@patrimo.local está no log)."))
public class PatrimoApplication {

	public static void main(String[] args) {
		SpringApplication.run(PatrimoApplication.class, args);
	}

	// Um relógio só para o app: "hoje" (empréstimo atrasado) é o dia de São Paulo, não o do servidor (UTC no Docker).
	// Os testes de unidade usam um relógio parado no lugar dele.
	// shortcut: fuso fixo; se a empresa tiver filiais em outros fusos, vira configuração.
	@Bean
	Clock relogio() {
		return Clock.system(ZoneId.of("America/Sao_Paulo"));
	}

	// O @FutureOrPresent e o @PastOrPresent usam o mesmo relógio. Sem isto, depois das 21h de São Paulo o servidor (UTC) já
	// estava no dia seguinte: recusava uma devolução marcada para hoje e aceitava uma compra com a data de amanhã.
	@Bean
	ValidationConfigurationCustomizer relogioDaValidacao(Clock relogio) {
		return configuracao -> configuracao.clockProvider(() -> relogio);
	}

}
