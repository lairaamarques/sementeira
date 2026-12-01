package br.edu.ifam.sementeira.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "especie")
public class Especie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    @JsonIgnore
    private Usuario dono;

    @Column(nullable = false)
    private String nomePopular;

    @Column(nullable = false)
    private String nomeCientifico;

    @Column(nullable = false)
    private String tipoRecurso;

    private String tempoMaturacao;

    private BigDecimal valorMercado;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(length = 20)
    private String origem;

    @Transient
    private long matrizes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNomePopular() { return nomePopular; }
    public void setNomePopular(String nomePopular) { this.nomePopular = nomePopular; }

    public String getNomeCientifico() { return nomeCientifico; }
    public void setNomeCientifico(String nomeCientifico) { this.nomeCientifico = nomeCientifico; }

    public String getTipoRecurso() { return tipoRecurso; }
    public void setTipoRecurso(String tipoRecurso) { this.tipoRecurso = tipoRecurso; }

    public String getTempoMaturacao() { return tempoMaturacao; }
    public void setTempoMaturacao(String tempoMaturacao) { this.tempoMaturacao = tempoMaturacao; }

    public BigDecimal getValorMercado() { return valorMercado; }
    public void setValorMercado(BigDecimal valorMercado) { this.valorMercado = valorMercado; }

    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }

    public String getOrigem() { return origem; }
    public void setOrigem(String origem) { this.origem = origem; }

    public long getMatrizes() { return matrizes; }
    public void setMatrizes(long matrizes) { this.matrizes = matrizes; }

    public Usuario getDono() { return dono; }
    public void setDono(Usuario dono) { this.dono = dono; }
}
