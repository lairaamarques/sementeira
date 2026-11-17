package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Estoque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EstoqueRepository extends JpaRepository<Estoque, Long> {

    List<Estoque> findByDonoIdOrderByDataEntradaDesc(Long donoId);

    Optional<Estoque> findByIdAndDonoId(Long id, Long donoId);

    boolean existsBySementeId(Long sementeId);
}
