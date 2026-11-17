package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Semente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SementeRepository extends JpaRepository<Semente, Long> {

    Optional<Semente> findByUuid(String uuid);

    List<Semente> findByDonoIdOrderByNomeAsc(Long donoId);

    Optional<Semente> findByIdAndDonoId(Long id, Long donoId);

    long countByDonoId(Long donoId);

    long countByDonoIdAndNomeCientificoId(Long donoId, Long nomeCientificoId);
}
