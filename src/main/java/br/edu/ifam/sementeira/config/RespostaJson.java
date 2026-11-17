package br.edu.ifam.sementeira.config;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class RespostaJson {

    private RespostaJson() {
    }

    static void escrever(HttpServletResponse res, int status, String mensagem) throws IOException {
        res.setStatus(status);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.setContentType("application/json");
        String texto = mensagem.replace("\\", "\\\\").replace("\"", "\\\"");
        res.getWriter().write("{\"mensagem\":\"" + texto + "\"}");
    }
}
