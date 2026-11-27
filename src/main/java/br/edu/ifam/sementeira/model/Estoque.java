package br.edu.ifam.sementeira.model;

import br.edu.ifam.sementeira.exception.RegraNegocioException;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "estoque")
public class Estoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    @JsonIgnore
    private Usuario dono;

    @ManyToOne(optional = false)
    @JoinColumn(name = "especie_id", nullable = false)
    private Especie especie;

    @ManyToOne
    @JoinColumn(name = "semente_id")
    private Semente semente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "familia_produtora_id")
    private FamiliaProdutora familiaProdutora;

    @Column(nullable = false)
    private String unidade;

    @Column(nullable = false)
    private BigDecimal quantidadeInicial;

    @Column(nullable = false)
    private BigDecimal saldo;

    @Column(nullable = false, columnDefinition = "numeric(38,2) default 0")
    private BigDecimal reservado = BigDecimal.ZERO;

    @Column(nullable = false)
    private String status = "Disponível";

    @Column(nullable = false)
    private LocalDateTime dataEntrada = LocalDateTime.now();

    public BigDecimal getDisponivel() {
        return saldo.subtract(getReservado());
    }

    public boolean possuiSaldo(BigDecimal quantidade) {
        return getDisponivel().compareTo(quantidade) >= 0;
    }

    public void incrementarSaldo(BigDecimal quantidade) {
        this.saldo = this.saldo.add(quantidade);
        atualizarStatus();
    }

    public void decrementarSaldo(BigDecimal quantidade) {
        if (!possuiSaldo(quantidade)) {
            throw new RegraNegocioException("Saldo indisponível para esta operação");
        }
        this.saldo = this.saldo.subtract(quantidade);
        atualizarStatus();
    }

    public void reservar(BigDecimal quantidade) {
        if (!possuiSaldo(quantidade)) {
            throw new RegraNegocioException(HttpStatus.CONFLICT, "Quantidade indisponível para "
                    + especie.getNomePopular() + ": restam " + getDisponivel().stripTrailingZeros().toPlainString()
                    + " " + unidade.toLowerCase());
        }
        this.reservado = getReservado().add(quantidade);
        atualizarStatus();
    }

    public void liberarReserva(BigDecimal quantidade) {
        this.reservado = getReservado().subtract(quantidade).max(BigDecimal.ZERO);
        atualizarStatus();
    }

    public void confirmarReserva(BigDecimal quantidade) {
        liberarReserva(quantidade);
        decrementarSaldo(quantidade);
    }

    private void atualizarStatus() {
        boolean tudoReservado = getReservado().signum() > 0 && getDisponivel().signum() <= 0;
        this.status = tudoReservado ? "Reservado" : "Disponível";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public FamiliaProdutora getFamiliaProdutora() {
        return familiaProdutora;
    }

    public void setFamiliaProdutora(FamiliaProdutora familiaProdutora) {
        this.familiaProdutora = familiaProdutora;
    }

    public Especie getEspecie() {
        return especie;
    }

    public void setEspecie(Especie especie) {
        this.especie = especie;
    }

    public Semente getSemente() {
        return semente;
    }

    public void setSemente(Semente semente) {
        this.semente = semente;
    }

    public String getUnidade() {
        return unidade;
    }

    public void setUnidade(String unidade) {
        this.unidade = unidade;
    }

    public BigDecimal getQuantidadeInicial() {
        return quantidadeInicial;
    }

    public void setQuantidadeInicial(BigDecimal quantidadeInicial) {
        this.quantidadeInicial = quantidadeInicial;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public void setSaldo(BigDecimal saldo) {
        this.saldo = saldo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getDataEntrada() {
        return dataEntrada;
    }

    public void setDataEntrada(LocalDateTime dataEntrada) {
        this.dataEntrada = dataEntrada;
    }

    public BigDecimal getReservado() { return reservado == null ? BigDecimal.ZERO : reservado; }
    public void setReservado(BigDecimal reservado) { this.reservado = reservado; }

    public Usuario getDono() { return dono; }
    public void setDono(Usuario dono) { this.dono = dono; }
}
