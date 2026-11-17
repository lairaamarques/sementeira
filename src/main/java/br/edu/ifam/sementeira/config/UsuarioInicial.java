package br.edu.ifam.sementeira.config;

import br.edu.ifam.sementeira.model.Usuario;
import br.edu.ifam.sementeira.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class UsuarioInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UsuarioInicial.class);

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String nome;
    private final String email;
    private final String senha;
    private final String cargo;

    public UsuarioInicial(UsuarioRepository repository, PasswordEncoder passwordEncoder,
                          @Value("${sementeira.usuario-inicial.nome:}") String nome,
                          @Value("${sementeira.usuario-inicial.email:}") String email,
                          @Value("${sementeira.usuario-inicial.senha:}") String senha,
                          @Value("${sementeira.usuario-inicial.cargo:Gestor(a) de Operações}") String cargo) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
        this.cargo = cargo;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        if (nome.isBlank() || email.isBlank() || senha.isBlank()) {
            log.warn("Nenhum usuário cadastrado. Configure sementeira.usuario-inicial.nome/email/senha para criar o primeiro acesso.");
            return;
        }
        if (senha.length() < 8) {
            throw new IllegalStateException("sementeira.usuario-inicial.senha precisa ter pelo menos 8 caracteres");
        }
        Usuario usuario = new Usuario();
        usuario.setNome(nome.trim());
        usuario.setEmail(email.trim().toLowerCase());
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setCargo(cargo);
        repository.save(usuario);
        log.info("Usuário inicial criado: {}", usuario.getEmail());
    }
}
