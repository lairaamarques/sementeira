package br.edu.ifam.sementeira.service;

import br.edu.ifam.sementeira.dto.AuthDTO;
import br.edu.ifam.sementeira.exception.RegraNegocioException;
import br.edu.ifam.sementeira.model.Usuario;
import br.edu.ifam.sementeira.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class AuthService {

    public static final String CREDENCIAIS_INVALIDAS = "Credenciais inválidas";
    public static final int TAMANHO_MINIMO_SENHA = 8;
    public static final int TAMANHO_MAXIMO_SENHA = 72;

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration validadeWeb;
    private final Duration validadeApp;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                       @Value("${sementeira.jwt.validade-horas:8}") long validadeHoras,
                       @Value("${sementeira.jwt.validade-horas-app:720}") long validadeHorasApp) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.validadeWeb = Duration.ofHours(validadeHoras);
        this.validadeApp = Duration.ofHours(validadeHorasApp);
    }

    @Transactional
    public AuthDTO.Sessao entrar(AuthDTO.Login login) {
        if (login == null || login.email() == null || login.senha() == null
                || login.email().isBlank() || login.senha().isEmpty()) {
            throw new RegraNegocioException(HttpStatus.UNAUTHORIZED, CREDENCIAIS_INVALIDAS);
        }
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(login.email().trim())
                .filter(Usuario::isAtivo)
                .filter(u -> passwordEncoder.matches(login.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.UNAUTHORIZED, CREDENCIAIS_INVALIDAS));

        boolean peloApp = veioDoApp(login.origem());
        if (peloApp && !usuario.isContaEcoSemente()) {
            usuario.setContaEcoSemente(true);
            usuario = usuarioRepository.save(usuario);
        }
        return emitirSessao(usuario, peloApp);
    }

    @Transactional
    public AuthDTO.Sessao cadastrar(AuthDTO.Cadastro dados) {
        if (dados == null) {
            throw new RegraNegocioException("Preencha nome, e-mail e senha");
        }
        String nome = dados.nome() == null ? "" : dados.nome().trim();
        String email = dados.email() == null ? "" : dados.email().trim().toLowerCase(Locale.ROOT);
        String senha = dados.senha();

        if (nome.isEmpty() || email.isEmpty() || senha == null || senha.isEmpty()) {
            throw new RegraNegocioException("Preencha nome, e-mail e senha");
        }
        if (nome.length() > 120) {
            throw new RegraNegocioException("O nome deve ter no máximo 120 caracteres");
        }
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
            throw new RegraNegocioException("Informe um e-mail válido");
        }
        validarSenha(senha);
        if (usuarioRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new RegraNegocioException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado. Faça login");
        }

        boolean peloApp = veioDoApp(dados.origem());
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setContaEcoSemente(peloApp);
        try {
            usuario = usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw new RegraNegocioException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado. Faça login");
        }
        return emitirSessao(usuario, peloApp);
    }

    public AuthDTO.UsuarioLogado usuarioAtual(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .filter(Usuario::isAtivo)
                .map(this::paraDTO)
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.UNAUTHORIZED, "Sessão inválida. Faça login novamente"));
    }

    @Transactional
    public void trocarSenha(String email, AuthDTO.TrocaSenha troca) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> new RegraNegocioException(HttpStatus.UNAUTHORIZED, "Sessão inválida. Faça login novamente"));
        if (troca == null || troca.senhaAtual() == null
                || !passwordEncoder.matches(troca.senhaAtual(), usuario.getSenhaHash())) {
            throw new RegraNegocioException("Senha atual incorreta");
        }
        String nova = troca.novaSenha();
        validarSenha(nova);
        if (passwordEncoder.matches(nova, usuario.getSenhaHash())) {
            throw new RegraNegocioException("A nova senha deve ser diferente da atual");
        }
        usuario.setSenhaHash(passwordEncoder.encode(nova));
        usuarioRepository.save(usuario);
    }

    private static void validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new RegraNegocioException("A senha deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres");
        }
        if (senha.length() > TAMANHO_MAXIMO_SENHA) {
            throw new RegraNegocioException("A senha deve ter no máximo " + TAMANHO_MAXIMO_SENHA + " caracteres");
        }
    }

    private static boolean veioDoApp(String origem) {
        return AuthDTO.ORIGEM_ECOSEMENTE.equalsIgnoreCase(origem == null ? "" : origem.trim());
    }

    private AuthDTO.Sessao emitirSessao(Usuario usuario, boolean peloApp) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(peloApp ? validadeApp : validadeWeb);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("sementeira")
                .subject(usuario.getEmail())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .claim("nome", usuario.getNome())
                .claim("origem", peloApp ? AuthDTO.ORIGEM_ECOSEMENTE : "WEB")
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AuthDTO.Sessao(token, expiraEm, paraDTO(usuario));
    }

    private AuthDTO.UsuarioLogado paraDTO(Usuario u) {
        return new AuthDTO.UsuarioLogado(u.getNome(), u.getEmail(), u.getCargo(), u.isContaEcoSemente());
    }
}
