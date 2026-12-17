package io.github.ryanbragajr.patrimo.reserva;

import jakarta.validation.constraints.Size;

/** Corpo opcional da devolução e do cancelamento. */
public record EncerramentoRequest(@Size(max = 500) String observacao) {
}
