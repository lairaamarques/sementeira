package br.edu.ifam.sementeira.dto;

import java.time.Instant;

public final class AuthDTO {

    public static final String ORIGEM_ECOSEMENTE = "ECOSEMENTE";

    private AuthDTO() {
    }

    public record Login(String email, String senha, String origem) {
    }

    public record Cadastro(String nome, String email, String senha, String origem) {
    }

    public record UsuarioLogado(String nome, String email, String cargo, boolean contaEcoSemente) {
    }

    public record TrocaSenha(String senhaAtual, String novaSenha) {
    }

    public record Sessao(String token, Instant expiraEm, UsuarioLogado usuario) {
    }
}
