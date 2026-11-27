package br.edu.ifam.sementeira.model;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "venda")
public class Venda {

    public static final String CONCLUIDO = "Concluído";
    public static final String CANCELADO = "Cancelado";
    public static final String PENDENTE = "Pendente";
    public static final String RECUSADO = "Recusado";
    public static final String ORIGEM_BALCAO = "BALCAO";
    public static final String ORIGEM_ONLINE = "ONLINE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estoque_id")
    private Estoque estoque;

    @Column(nullable = false)
    private BigDecimal quantidade;

    @Column(nullable = false)
    private BigDecimal valorTotal;

    @Column(nullable = false)
    private String comprador;

    @Column(length = 120)
    private String contato;

    @Column(nullable = false, length = 20)
    @ColumnDefault("'BALCAO'")
    private String origem = ORIGEM_BALCAO;

    @Column(length = 12)
    private String pedido;

    @Column(nullable = false)
    private String status = CONCLUIDO;

    @Column(nullable = false)
    private LocalDateTime dataVenda = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Estoque getEstoque() { return estoque; }
    public void setEstoque(Estoque estoque) { this.estoque = estoque; }

    public BigDecimal getQuantidade() { return quantidade; }
    public void setQuantidade(BigDecimal quantidade) { this.quantidade = quantidade; }

    public BigDecimal getValorTotal() { return valorTotal; }
    public void setValorTotal(BigDecimal valorTotal) { this.valorTotal = valorTotal; }

    public String getComprador() { return comprador; }
    public void setComprador(String comprador) { this.comprador = comprador; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getContato() { return contato; }
    public void setContato(String contato) { this.contato = contato; }

    public String getOrigem() { return origem; }
    public void setOrigem(String origem) { this.origem = origem; }

    public String getPedido() { return pedido; }
    public void setPedido(String pedido) { this.pedido = pedido; }

    public LocalDateTime getDataVenda() { return dataVenda; }
    public void setDataVenda(LocalDateTime dataVenda) { this.dataVenda = dataVenda; }
}
