package br.edu.ifam.sementeira.service;

import br.edu.ifam.sementeira.exception.RegraNegocioException;
import br.edu.ifam.sementeira.model.Usuario;
import br.edu.ifam.sementeira.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class UsuarioAtual {

    private final UsuarioRepository repository;

    public UsuarioAtual(UsuarioRepository repository) {
        this.repository = repository;
    }

    public Usuario obter() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw sessaoInvalida();
        }
        return repository.findByEmailIgnoreCase(jwt.getSubject())
                .filter(Usuario::isAtivo)
                .orElseThrow(UsuarioAtual::sessaoInvalida);
    }

    public Long id() {
        return obter().getId();
    }

    public Usuario exigirContaEcoSemente() {
        Usuario usuario = obter();
        if (!usuario.isContaEcoSemente()) {
            throw new RegraNegocioException(HttpStatus.FORBIDDEN,
                    "Matrizes estão disponíveis apenas para contas vinculadas ao EcoSemente");
        }
        return usuario;
    }

    private static RegraNegocioException sessaoInvalida() {
        return new RegraNegocioException(HttpStatus.UNAUTHORIZED, "Sessão inválida. Faça login novamente");
    }
}
