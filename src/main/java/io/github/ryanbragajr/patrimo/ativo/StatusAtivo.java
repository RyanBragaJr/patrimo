package io.github.ryanbragajr.patrimo.ativo;

/** Onde o item está agora. Na fase 1 todo item nasce DISPONIVEL; as mudanças chegam na fase 2. */
public enum StatusAtivo {
    /** Na empresa, livre para empréstimo ou reserva. */
    DISPONIVEL,
    /** Com alguém: emprestado ou retirado numa reserva. */
    EM_USO,
    /** No conserto. */
    EM_MANUTENCAO,
    /** Saiu do patrimônio (venda, descarte, perda ou roubo). Continua no banco por causa do histórico. */
    BAIXADO
}
