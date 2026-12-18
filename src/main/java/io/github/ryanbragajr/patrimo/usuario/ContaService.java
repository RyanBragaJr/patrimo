package io.github.ryanbragajr.patrimo.usuario;

import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** O login do Spring Security procura a conta por aqui, pelo e-mail digitado. */
@Service
class ContaService implements UserDetailsService {

    private final UsuarioRepository usuarios;

    ContaService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    // E-mail desconhecido e conta inativa dão a mesma resposta, e o Spring ainda confere uma senha falsa no caminho:
    // pelo texto ou pelo tempo de resposta, ninguém descobre quem tem login
    @Override
    public UserDetails loadUserByUsername(String email) {
        return usuarios.ativoPorEmail(email.strip().toLowerCase(Locale.ROOT))
                .map(Conta::de)
                .orElseThrow(() -> new UsernameNotFoundException("Conta não encontrada."));
    }
}
