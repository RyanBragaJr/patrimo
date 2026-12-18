package io.github.ryanbragajr.patrimo.usuario;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Inativo conta como "não existe": o login de quem foi desativado cai no mesmo caminho do e-mail desconhecido
    @Query("select u from Usuario u join fetch u.pessoa p where p.email = :email and u.ativo = true")
    Optional<Usuario> ativoPorEmail(String email);

    long countByPapelAndAtivoTrue(Papel papel);

    @Query(value = "select u from Usuario u join fetch u.pessoa p order by p.nome, p.id",
            countQuery = "select count(u) from Usuario u")
    Page<Usuario> listar(Pageable pagina);
}
