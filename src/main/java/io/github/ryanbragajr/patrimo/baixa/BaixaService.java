package io.github.ryanbragajr.patrimo.baixa;

import io.github.ryanbragajr.patrimo.Texto;
import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.AtivoResponse;
import io.github.ryanbragajr.patrimo.ativo.MotivoBaixa;
import io.github.ryanbragajr.patrimo.ativo.StatusAtivo;
import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoRepository;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tira o item do patrimônio. Fica num pacote só dele porque usa o ativo e o empréstimo, e um não depende do outro. */
@Service
public class BaixaService {

    private final AtivoRepository ativos;
    private final EmprestimoRepository emprestimos;
    private final Clock relogio;

    public BaixaService(AtivoRepository ativos, EmprestimoRepository emprestimos, Clock relogio) {
        this.ativos = ativos;
        this.emprestimos = emprestimos;
        this.relogio = relogio;
    }

    @Transactional
    public AtivoResponse darBaixa(Long ativoId, BaixaRequest dados) {
        if (dados.motivo() == MotivoBaixa.SEM_CONSERTO) {
            throw new RegraVioladaException("A baixa sem conserto é registrada ao fechar o conserto do item.");
        }
        Ativo ativo = ativos.findById(ativoId)
                .orElseThrow(() -> new NaoEncontradoException("Ativo " + ativoId + " não encontrado."));
        // A tabela deixa ir de EM_MANUTENCAO para BAIXADO, mas só pelo fechamento: assim o conserto não fica aberto para sempre
        if (ativo.getStatus() == StatusAtivo.EM_MANUTENCAO) {
            throw new ConflitoException("O " + ativo.getCodigo()
                    + " está em manutenção: para dar baixa, feche o conserto com o resultado SEM_CONSERTO.");
        }
        Instant agora = Instant.now(relogio);
        ativo.darBaixa(dados.motivo(), Texto.limpoOuNulo(dados.observacao()), agora);
        // Escolha 2 do Ryan: perdido ou roubado com a pessoa, a baixa sai direto e o empréstimo fecha sozinho
        emprestimos.findByAtivoIdAndDevolvidoEmIsNull(ativo.getId())
                .ifPresent(emprestimo -> emprestimo.encerrar(agora,
                        "não voltou (baixa por " + dados.motivo().rotulo() + ")"));
        return AtivoResponse.de(ativo);
    }
}
