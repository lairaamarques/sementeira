package br.edu.ifam.sementeira.model;

import jakarta.persistence.*;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    private String cargo;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "conta_ecosemente", nullable = false, columnDefinition = "boolean default false")
    private boolean contaEcoSemente = false;

    @Column(name = "codigo_vitrine", unique = true, length = 16)
    private String codigoVitrine;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getSenhaHash() { return senhaHash; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }

    public String getCodigoVitrine() { return codigoVitrine; }
    public void setCodigoVitrine(String codigoVitrine) { this.codigoVitrine = codigoVitrine; }

    public boolean isContaEcoSemente() { return contaEcoSemente; }
    public void setContaEcoSemente(boolean contaEcoSemente) { this.contaEcoSemente = contaEcoSemente; }
}
