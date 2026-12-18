package io.github.ryanbragajr.patrimo.usuario;

import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoResponse;
import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoService;
import io.github.ryanbragajr.patrimo.reserva.ReservaResponse;
import io.github.ryanbragajr.patrimo.reserva.ReservaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** O que é de quem está logado. A pessoa vem da sessão, nunca da URL: ninguém pede "as reservas da pessoa 7". */
@RestController
@RequestMapping("/api/eu")
class EuController {

    private final UsuarioService usuarios;
    private final ReservaService reservas;
    private final EmprestimoService emprestimos;

    EuController(UsuarioService usuarios, ReservaService reservas, EmprestimoService emprestimos) {
        this.usuarios = usuarios;
        this.reservas = reservas;
        this.emprestimos = emprestimos;
    }

    @GetMapping
    UsuarioResponse eu(@AuthenticationPrincipal Conta eu) {
        return usuarios.buscar(eu.pessoaId());
    }

    @PutMapping("/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void trocarSenha(@AuthenticationPrincipal Conta eu, @Valid @RequestBody TrocaDeSenhaRequest dados) {
        usuarios.trocarSenha(eu.pessoaId(), dados);
    }

    @GetMapping("/reservas")
    Page<ReservaResponse> minhasReservas(@AuthenticationPrincipal Conta eu, Pageable pagina) {
        return reservas.daPessoa(eu.pessoaId(), pagina);
    }

    @GetMapping("/emprestimos")
    Page<EmprestimoResponse> meusEmprestimos(@AuthenticationPrincipal Conta eu, Pageable pagina) {
        return emprestimos.daPessoa(eu.pessoaId(), pagina);
    }
}
