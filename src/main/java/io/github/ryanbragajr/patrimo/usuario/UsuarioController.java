package io.github.ryanbragajr.patrimo.usuario;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Só o gestor chega aqui (seguranca/Permissoes). Sem DELETE: quem tem histórico é desativado, não apagado.
@RestController
@RequestMapping("/api/usuarios")
class UsuarioController {

    private final UsuarioService servico;

    UsuarioController(UsuarioService servico) {
        this.servico = servico;
    }

    @GetMapping
    Page<UsuarioResponse> listar(Pageable pagina) {
        return servico.listar(pagina);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SenhaTemporariaResponse criar(@Valid @RequestBody UsuarioRequest dados) {
        return servico.criar(dados);
    }

    @PutMapping("/{pessoaId}")
    UsuarioResponse atualizar(@PathVariable Long pessoaId, @Valid @RequestBody AtualizacaoDeUsuarioRequest dados) {
        return servico.atualizar(pessoaId, dados);
    }

    @PostMapping("/{pessoaId}/senha")
    SenhaTemporariaResponse novaSenha(@PathVariable Long pessoaId) {
        return servico.novaSenha(pessoaId);
    }
}
