package io.github.ryanbragajr.patrimo.reserva;

/** Só a ATIVA segura o horário; a retirada não muda o status (a reserva continua ativa até a devolução). */
public enum StatusReserva {
    ATIVA, CONCLUIDA, CANCELADA
}
