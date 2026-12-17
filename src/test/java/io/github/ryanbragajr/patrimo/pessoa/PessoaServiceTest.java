package io.github.ryanbragajr.patrimo.pessoa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PessoaServiceTest {

    @Mock
    PessoaRepository pessoas;

    @InjectMocks
    PessoaService servico;

    private static Pessoa pessoaComId(long id) {
        Pessoa pessoa = new Pessoa();
        ReflectionTestUtils.setField(pessoa, "id", id);
        return pessoa;
    }

    @Test
    void emailEntraEmMinusculasEOsTextosLimpos() {
        when(pessoas.findByEmail("ana@empresa.com")).thenReturn(Optional.empty());
        when(pessoas.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        PessoaResponse criada = servico.criar(new PessoaRequest(" Ana Souza ", " Ana@Empresa.com ", "   "));

        assertThat(criada.email()).isEqualTo("ana@empresa.com");
        assertThat(criada.nome()).isEqualTo("Ana Souza");
        assertThat(criada.setor()).isNull();
    }

    @Test
    void emailDeOutraPessoaDaConflito() {
        when(pessoas.findByEmail("ana@empresa.com")).thenReturn(Optional.of(pessoaComId(3L)));

        assertThatThrownBy(() -> servico.criar(new PessoaRequest("Ana", "ANA@empresa.com", null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe uma pessoa com o e-mail ana@empresa.com.");
        verify(pessoas, never()).save(any());
    }

    @Test
    void editarMantendoOProprioEmailPassa() {
        Pessoa ana = pessoaComId(3L);
        when(pessoas.findById(3L)).thenReturn(Optional.of(ana));
        when(pessoas.findByEmail("ana@empresa.com")).thenReturn(Optional.of(ana));

        assertThat(servico.atualizar(3L, new PessoaRequest("Ana S.", "ana@empresa.com", "TI")).setor()).isEqualTo("TI");
    }
}
