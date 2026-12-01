package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Estoque;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EstoqueRepository extends JpaRepository<Estoque, Long> {

    List<Estoque> findByDonoIdOrderByDataEntradaDesc(Long donoId);

    Optional<Estoque> findByIdAndDonoId(Long id, Long donoId);

    boolean existsBySementeId(Long sementeId);

    @Modifying
    @Query("update Estoque e set e.semente = null where e.semente.id = :sementeId")
    int desvincularMatriz(@Param("sementeId") Long sementeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estoque e where e.id = :id and e.dono.id = :donoId")
    Optional<Estoque> travar(@Param("id") Long id, @Param("donoId") Long donoId);
}
