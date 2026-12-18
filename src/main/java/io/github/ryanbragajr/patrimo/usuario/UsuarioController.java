package io.github.ryanbragajr.patrimo.usuario;

import jakarta.servlet.http.HttpSession;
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
    private final Sessoes sessoes;

    UsuarioController(UsuarioService servico, Sessoes sessoes) {
        this.servico = servico;
        this.sessoes = sessoes;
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
        UsuarioResponse usuario = servico.atualizar(pessoaId, dados);
        sessoes.derrubar(pessoaId); // a sessão guarda o papel da hora do login: para valer agora, a pessoa entra de novo
        return usuario;
    }

    @PostMapping("/{pessoaId}/senha")
    SenhaTemporariaResponse novaSenha(@PathVariable Long pessoaId, HttpSession sessao) {
        SenhaTemporariaResponse nova = servico.novaSenha(pessoaId);
        // O gestor que gera uma senha para si continua dentro: ela só aparece uma vez, e ele ainda precisa copiá-la
        sessoes.derrubarOutras(pessoaId, sessao.getId());
        return nova;
    }
}
