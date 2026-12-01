package br.edu.ifam.sementeira.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class SyncDTO {

    private SyncDTO() {}

    public record Requisicao(String dispositivo, List<Matriz> matrizes, List<String> excluidas) {}

    public record Matriz(
            String uuid,
            String nome,
            String nomeCientifico,
            Integer tempoMedioColheita,
            String epocaInicio,
            String epocaFim,
            String tipoCultivo,
            String tamanhoPorte,
            Double latitude,
            Double longitude,
            LocalDateTime atualizadoEm
    ) {}

    public record Resposta(
            int recebidas,
            int criadas,
            int atualizadas,
            int ignoradas,
            int erros,
            int excluidas,
            LocalDateTime sincronizadoEm,
            List<Resultado> resultados,
            List<String> exclusoesConfirmadas
    ) {}

    public record Resultado(String uuid, Long id, String situacao, String mensagem) {}

    public record Status(LocalDateTime ultimaSincronizacao, String dispositivo, long totalMatrizes, boolean contaEcoSemente) {}
}
