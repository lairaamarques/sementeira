package br.edu.ifam.sementeira.dto;

import java.math.BigDecimal;
import java.util.List;

public final class PedidoDTO {

    private PedidoDTO() {}

    public record Novo(String nome, String contato, List<Item> itens) {}

    public record Item(Long estoqueId, BigDecimal quantidade) {}

    public record Criado(String codigo, int itens, BigDecimal totalEstimado) {}

    public record Aprovacao(BigDecimal valorTotal) {}

    public record Vitrine(String vendedor, List<ItemVitrine> itens) {}

    public record ItemVitrine(Long estoqueId, String especie, String nomeCientifico, String tipoRecurso,
                              String familia, String unidade, BigDecimal disponivel, BigDecimal precoUnitario) {}

    public record LinkVitrine(String codigo) {}
}
