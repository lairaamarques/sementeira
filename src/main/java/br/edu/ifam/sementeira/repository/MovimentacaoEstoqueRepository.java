package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.MovimentacaoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {

    List<MovimentacaoEstoque> findByEstoqueDonoIdOrderByDataDesc(Long donoId);

    Optional<MovimentacaoEstoque> findByIdAndEstoqueDonoId(Long id, Long donoId);

    boolean existsByEstoqueId(Long estoqueId);
}
