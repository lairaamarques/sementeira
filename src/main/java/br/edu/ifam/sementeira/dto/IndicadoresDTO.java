package br.edu.ifam.sementeira.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record IndicadoresDTO(
        long matrizesMapeadas,
        BigDecimal sacasEmEstoque,
        BigDecimal mudasNoViveiro,
        BigDecimal faturamentoEstimado,
        BigDecimal faturamentoRealizado,
        LocalDate periodoInicio,
        LocalDate periodoFim,
        BigDecimal faturamentoPeriodo,
        long vendasPeriodo,
        long pedidosPendentes,
        List<PontoFaturamento> faturamentoNoPeriodo,
        List<EstoqueEspecie> estoquePorEspecie,
        List<MatrizesEspecie> matrizesPorEspecie,
        List<Alerta> alertas
) {

    public record EstoqueEspecie(String especie, String tipoRecurso, String unidade, BigDecimal saldo) {}

    public record MatrizesEspecie(String especie, long quantidade) {}

    public record PontoFaturamento(String rotulo, BigDecimal valor) {}

    public record Alerta(String tipo, String titulo, String mensagem) {}
}
