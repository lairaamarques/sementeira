package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Venda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    List<Venda> findByEstoqueDonoIdOrderByDataVendaDesc(Long donoId);

    Optional<Venda> findByIdAndEstoqueDonoId(Long id, Long donoId);

    boolean existsByEstoqueId(Long estoqueId);
}
