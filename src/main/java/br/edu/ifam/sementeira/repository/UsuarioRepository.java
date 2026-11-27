package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    Optional<Usuario> findByCodigoVitrineAndAtivoTrue(String codigoVitrine);

    boolean existsByCodigoVitrine(String codigoVitrine);
}
