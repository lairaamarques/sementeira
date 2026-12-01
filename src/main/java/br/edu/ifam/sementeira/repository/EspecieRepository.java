package br.edu.ifam.sementeira.repository;

import br.edu.ifam.sementeira.model.Especie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EspecieRepository extends JpaRepository<Especie, Long> {

    List<Especie> findByDonoIdAndAtivoTrueOrderByNomePopularAsc(Long donoId);

    Optional<Especie> findByIdAndDonoId(Long id, Long donoId);

    Optional<Especie> findFirstByDonoIdAndNomeCientificoIgnoreCaseOrderByAtivoDesc(Long donoId, String nomeCientifico);

    Optional<Especie> findFirstByDonoIdAndNomePopularIgnoreCaseOrderByAtivoDesc(Long donoId, String nomePopular);

    @Query("""
            select count(e) > 0 from Especie e
            where e.dono.id = :donoId
              and e.ativo = true
              and (:id is null or e.id <> :id)
              and (lower(e.nomePopular) = lower(:nomePopular)
                   or (lower(e.nomeCientifico) = lower(:nomeCientifico) and lower(:nomeCientifico) <> 'a identificar'))
            """)
    boolean existeDuplicadaAtiva(@Param("donoId") Long donoId,
                                 @Param("id") Long id,
                                 @Param("nomePopular") String nomePopular,
                                 @Param("nomeCientifico") String nomeCientifico);
}
