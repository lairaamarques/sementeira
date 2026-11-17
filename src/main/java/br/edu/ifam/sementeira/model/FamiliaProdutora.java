package br.edu.ifam.sementeira.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "familia_produtora", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "nome"}))
public class FamiliaProdutora {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    @JsonIgnore
    private Usuario dono;

    @Column(nullable = false)
    private String nome;

    public FamiliaProdutora() {}

    public FamiliaProdutora(String nome, Usuario dono) {
        this.nome = nome;
        this.dono = dono;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public Usuario getDono() { return dono; }
    public void setDono(Usuario dono) { this.dono = dono; }
}
