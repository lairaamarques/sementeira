package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Semente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SementeRepository extends JpaRepository<Semente, Long> {

    Optional<Semente> findByUuid(String uuid);

    List<Semente> findByDonoIdOrderByNomeAsc(Long donoId);

    Optional<Semente> findByIdAndDonoId(Long id, Long donoId);

    long countByDonoId(Long donoId);

    @Query("select s.uuid from Semente s where s.dono.id = :donoId and s.uuid is not null")
    List<String> uuidsDoDono(@Param("donoId") Long donoId);

    @Query("select count(s) from Semente s where s.dono.id = :donoId and (s.nomeCientificoId = :nomeCientificoId or lower(trim(s.nome)) = lower(:nome))")
    long contarDaEspecie(@Param("donoId") Long donoId, @Param("nomeCientificoId") Long nomeCientificoId, @Param("nome") String nome);

    List<Semente> findByDonoIdIsNotNull();

    List<Semente> findByDonoIdAndLatitudeIsNotNullAndLongitudeIsNotNull(Long donoId);

    long countByDonoIdAndNomeCientificoId(Long donoId, Long nomeCientificoId);
}
