package br.edu.ifam.sementeira.controller;

import br.edu.ifam.sementeira.dto.AuthDTO;
import br.edu.ifam.sementeira.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public AuthDTO.Sessao login(@RequestBody AuthDTO.Login login) {
        return service.entrar(login);
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDTO.Sessao cadastrar(@RequestBody AuthDTO.Cadastro cadastro) {
        return service.cadastrar(cadastro);
    }

    @GetMapping("/me")
    public AuthDTO.UsuarioLogado me(@AuthenticationPrincipal Jwt jwt) {
        return service.usuarioAtual(jwt.getSubject());
    }

    @PutMapping("/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void trocarSenha(@AuthenticationPrincipal Jwt jwt, @RequestBody AuthDTO.TrocaSenha troca) {
        service.trocarSenha(jwt.getSubject(), troca);
    }
}
