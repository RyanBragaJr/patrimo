package io.github.ryanbragajr.patrimo.reserva;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

/** Horários com fuso (2026-12-18T09:00-03:00): sem o fuso, 09:00 seria ambíguo para o servidor, que roda em UTC. */
public record ReservaRequest(
        @NotNull Long ativoId,
        @NotNull Long pessoaId,
        @NotNull OffsetDateTime inicio,
        @NotNull OffsetDateTime fim,
        @Size(max = 500) String observacao) {
}
