package io.github.ryanbragajr.patrimo.reserva;

import io.github.ryanbragajr.patrimo.Texto;
import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.AtivoResponse;
import io.github.ryanbragajr.patrimo.ativo.StatusAtivo;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.ProibidoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import io.github.ryanbragajr.patrimo.usuario.Conta;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReservaService {

    private final ReservaRepository reservas;
    private final AtivoRepository ativos;
    private final PessoaRepository pessoas;
    private final Clock relogio;
    // As mensagens mostram o horário de São Paulo (o fuso do relógio), não o UTC do servidor
    private final DateTimeFormatter dataHora;

    public ReservaService(ReservaRepository reservas, AtivoRepository ativos, PessoaRepository pessoas, Clock relogio) {
        this.reservas = reservas;
        this.ativos = ativos;
        this.pessoas = pessoas;
        this.relogio = relogio;
        this.dataHora = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm").withZone(relogio.getZone());
    }

    public Page<ReservaResponse> listar(boolean soAtivas, Long ativoId, Pageable pagina) {
        // Ordem fixa (o ?sort= é ignorado): as ativas da mais próxima para a mais distante; todas, das mais recentes.
        // O id desempata as que começam na mesma hora: sem ele, uma delas pode se repetir ou sumir entre as páginas
        Sort ordem = soAtivas ? Sort.by("inicio", "id") : Sort.by(Sort.Direction.DESC, "inicio", "id");
        Pageable fixa = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), ordem);
        Instant agora = Instant.now(relogio);
        return reservas.listar(soAtivas, ativoId, fixa).map(reserva -> ReservaResponse.de(reserva, agora));
    }

    /** As reservas de uma pessoa, das mais recentes, para GET /api/eu/reservas. */
    public Page<ReservaResponse> daPessoa(Long pessoaId, Pageable pagina) {
        Pageable recentes = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(),
                Sort.by(Sort.Direction.DESC, "inicio", "id"));
        Instant agora = Instant.now(relogio);
        return reservas.findByPessoaId(pessoaId, recentes).map(reserva -> ReservaResponse.de(reserva, agora));
    }

    public ReservaResponse buscar(Long id) {
        return ReservaResponse.de(obter(id), Instant.now(relogio));
    }

    @Transactional
    public ReservaResponse reservar(ReservaRequest dados, Conta quem) {
        if (!quem.gestor() && !dados.pessoaId().equals(quem.pessoaId())) {
            throw new ProibidoException("Você só pode reservar para você.");
        }
        Ativo ativo = ativos.findById(dados.ativoId())
                .orElseThrow(() -> new RegraVioladaException("O ativo " + dados.ativoId() + " não existe."));
        if (!ativo.isReservavel()) {
            throw new RegraVioladaException("O " + ativo.getCodigo() + " não é reservável: ele sai por empréstimo.");
        }
        if (ativo.getStatus() == StatusAtivo.BAIXADO) {
            throw new ConflitoException("Não dá para reservar: o " + ativo.getCodigo() + " está baixado.");
        }
        Pessoa pessoa = pessoas.findById(dados.pessoaId())
                .orElseThrow(() -> new RegraVioladaException("A pessoa " + dados.pessoaId() + " não existe."));
        Instant inicio = dados.inicio().toInstant();
        Instant fim = dados.fim().toInstant();
        Instant agora = Instant.now(relogio);
        PoliticaDeReserva.validar(inicio, fim, agora);

        // Checa antes de gravar só para devolver a reserva que ocupa o horário; quem garante de verdade é a constraint
        List<Reserva> conflitos = reservas.conflitantes(ativo.getId(), inicio, fim.plus(PoliticaDeReserva.FOLGA));
        if (!conflitos.isEmpty()) {
            Reserva ocupante = conflitos.getFirst();
            throw new ConflitoException("O " + ativo.getCodigo() + " já está reservado de "
                    + dataHora.format(ocupante.getInicio()) + " a " + dataHora.format(ocupante.getFim())
                    + ", e cada reserva prende o item por mais " + PoliticaDeReserva.FOLGA.toMinutes()
                    + " min depois do fim.", ReservaResponse.de(ocupante, agora).vistaPor(quem));
        }
        Reserva nova = new Reserva(ativo, pessoa, inicio, fim, PoliticaDeReserva.FOLGA,
                Texto.limpoOuNulo(dados.observacao()));
        try {
            return ReservaResponse.de(reservas.save(nova), agora); // IDENTITY: o INSERT sai aqui, e a constraint responde aqui
        } catch (DataIntegrityViolationException | PessimisticLockingFailureException erro) {
            // Dois pedidos passaram juntos pela checagem acima. A exclusion constraint grava no índice antes de procurar
            // conflito: quem chega depois de um INSERT já confirmado recebe 23P01, mas dois INSERTs ao mesmo tempo
            // esperam um pelo outro, e o Postgres desfaz um deles com 40P01 (deadlock). Nos dois casos, o horário é do outro.
            throw new ConflitoException("Esse horário do " + ativo.getCodigo()
                    + " acabou de ser reservado por outra pessoa. Veja a agenda do item e escolha outro.");
        }
    }

    @Transactional
    public ReservaResponse retirar(Long id) {
        Reserva reserva = obterAtiva(id);
        if (reserva.retirada()) {
            throw new ConflitoException("A reserva " + id + " já foi retirada.");
        }
        Instant agora = Instant.now(relogio);
        if (agora.isBefore(reserva.getInicio())) {
            throw new ConflitoException("A reserva " + id + " começa em " + dataHora.format(reserva.getInicio())
                    + ": a retirada só pode ser feita a partir daí.");
        }
        if (!agora.isBefore(reserva.getFim())) {
            throw new ConflitoException("A reserva " + id + " terminou sem retirada. Faça uma nova reserva.");
        }
        // Pela tabela da fase 2: carro em manutenção ou ainda com quem atrasou a devolução dá 409 aqui
        reserva.getAtivo().mudarStatus(StatusAtivo.EM_USO, "retirar");
        reserva.retirar(agora);
        return ReservaResponse.de(reserva, agora);
    }

    @Transactional
    public ReservaResponse devolver(Long id, String observacao) {
        Reserva reserva = obterAtiva(id);
        if (!reserva.retirada()) {
            throw new ConflitoException("A reserva " + id + " ainda não foi retirada. Para desistir dela, cancele.");
        }
        Instant agora = Instant.now(relogio);
        reserva.getAtivo().mudarStatus(StatusAtivo.DISPONIVEL, "devolver");
        reserva.concluir(agora, Texto.limpoOuNulo(observacao)); // concluída, ela para de prender o resto do horário
        return ReservaResponse.de(reserva, agora);
    }

    @Transactional
    public ReservaResponse cancelar(Long id, String observacao, Conta quem) {
        // Escolha 2 do Ryan: 403, e não 404. A agenda do item já mostra quem reservou, então esconder não protege nada.
        // O dono é conferido antes do estado: quem não é dono não fica sabendo se a reserva já foi cancelada.
        if (!quem.gestor() && !obter(id).getPessoa().getId().equals(quem.pessoaId())) {
            throw new ProibidoException("Só quem fez a reserva ou um gestor pode cancelar.");
        }
        Reserva reserva = obterAtiva(id);
        if (reserva.retirada()) {
            throw new ConflitoException("A reserva " + id + " já foi retirada: registre a devolução.");
        }
        Instant agora = Instant.now(relogio);
        reserva.cancelar(agora, Texto.limpoOuNulo(observacao));
        return ReservaResponse.de(reserva, agora);
    }

    public List<AtivoResponse> disponiveis(Long categoriaId, OffsetDateTime inicio, OffsetDateTime fim) {
        if (!fim.isAfter(inicio)) {
            throw new RegraVioladaException("O fim precisa ser depois do início.");
        }
        // shortcut: sem paginação, porque os reserváveis são poucos (frota, salas); se passarem de algumas centenas, paginar
        return reservas.disponiveis(categoriaId, inicio.toInstant(), fim.toInstant().plus(PoliticaDeReserva.FOLGA))
                .stream().map(AtivoResponse::de).toList();
    }

    public List<ReservaResponse> agenda(Long ativoId, LocalDate de, Conta quem) {
        if (!ativos.existsById(ativoId)) {
            throw new NaoEncontradoException("Ativo " + ativoId + " não encontrado.");
        }
        LocalDate dia = de == null ? LocalDate.now(relogio) : de;
        // Os 7 dias começam à meia-noite de São Paulo (o fuso do relógio), não à meia-noite UTC
        Instant inicio = dia.atStartOfDay(relogio.getZone()).toInstant();
        Instant fim = dia.plusDays(7).atStartOfDay(relogio.getZone()).toInstant();
        Instant agora = Instant.now(relogio);
        return reservas.agenda(ativoId, inicio, fim).stream()
                .map(reserva -> ReservaResponse.de(reserva, agora).vistaPor(quem)).toList();
    }

    /** O conserto e a baixa chamam: a reserva retirada fecha sozinha, como o empréstimo (escolhas 1 e 2 do Ryan). */
    @Transactional
    public void encerrarRetirada(Ativo ativo, String observacao, Instant em) {
        reservas.findByAtivoIdAndStatusAndRetiradaEmIsNotNull(ativo.getId(), StatusReserva.ATIVA)
                .ifPresent(reserva -> reserva.concluir(em, observacao));
    }

    /** A baixa chama: item baixado não volta, então as reservas que ainda não foram retiradas caem. */
    @Transactional
    public void cancelarPendentes(Ativo ativo, String observacao, Instant em) {
        reservas.findByAtivoIdAndStatusAndRetiradaEmIsNull(ativo.getId(), StatusReserva.ATIVA)
                .forEach(reserva -> reserva.cancelar(em, observacao));
    }

    private Reserva obterAtiva(Long id) {
        Reserva reserva = obter(id);
        if (reserva.getStatus() != StatusReserva.ATIVA) {
            String como = reserva.getStatus() == StatusReserva.CONCLUIDA ? "concluída" : "cancelada";
            throw new ConflitoException("A reserva " + id + " já foi " + como + ".");
        }
        return reserva;
    }

    private Reserva obter(Long id) {
        return reservas.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Reserva " + id + " não encontrada."));
    }
}
