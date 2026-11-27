package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Venda;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    List<Venda> findByEstoqueDonoIdOrderByDataVendaDesc(Long donoId);

    Optional<Venda> findByIdAndEstoqueDonoId(Long id, Long donoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venda v where v.id = :id and v.estoque.dono.id = :donoId")
    Optional<Venda> travar(@Param("id") Long id, @Param("donoId") Long donoId);

    long countByEstoqueDonoIdAndStatus(Long donoId, String status);

    boolean existsByEstoqueId(Long estoqueId);
}
