package br.edu.ifam.sementeira.service;

import br.edu.ifam.sementeira.model.Especie;
import br.edu.ifam.sementeira.model.NomeCientifico;
import br.edu.ifam.sementeira.model.Semente;
import br.edu.ifam.sementeira.model.Usuario;
import br.edu.ifam.sementeira.repository.EspecieRepository;
import br.edu.ifam.sementeira.repository.NomeCientificoRepository;
import br.edu.ifam.sementeira.repository.SementeRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class CatalogoMatrizes {

    public static final String NOME_CIENTIFICO_PENDENTE = "A identificar";
    public static final String ORIGEM_APP = "APP";
    private static final String TIPO_RECURSO_PADRAO = "Sementes";

    private final EspecieRepository especieRepository;
    private final NomeCientificoRepository nomeCientificoRepository;
    private final SementeRepository sementeRepository;

    public CatalogoMatrizes(EspecieRepository especieRepository,
                            NomeCientificoRepository nomeCientificoRepository,
                            SementeRepository sementeRepository) {
        this.especieRepository = especieRepository;
        this.nomeCientificoRepository = nomeCientificoRepository;
        this.sementeRepository = sementeRepository;
    }

    public boolean garantirEspecie(Usuario dono, Semente matriz) {
        if (dono == null || matriz.getNome() == null || matriz.getNome().isBlank()) {
            return false;
        }
        String nomePopular = matriz.getNome().trim();
        String nomeCientifico = nomeCientificoDe(matriz);

        if (nomeCientifico != null) {
            Optional<Especie> porCientifico = especieRepository
                    .findFirstByDonoIdAndNomeCientificoIgnoreCaseOrderByAtivoDesc(dono.getId(), nomeCientifico);
            if (porCientifico.isPresent()) {
                return false;
            }
        }

        Optional<Especie> porPopular = especieRepository
                .findFirstByDonoIdAndNomePopularIgnoreCaseOrderByAtivoDesc(dono.getId(), nomePopular);
        if (porPopular.isPresent()) {
            Especie existente = porPopular.get();
            if (nomeCientifico != null && NOME_CIENTIFICO_PENDENTE.equalsIgnoreCase(existente.getNomeCientifico())) {
                existente.setNomeCientifico(nomeCientifico);
                especieRepository.save(existente);
            }
            return false;
        }

        Especie nova = new Especie();
        nova.setDono(dono);
        nova.setNomePopular(nomePopular);
        nova.setNomeCientifico(nomeCientifico != null ? nomeCientifico : NOME_CIENTIFICO_PENDENTE);
        nova.setTipoRecurso(TIPO_RECURSO_PADRAO);
        nova.setTempoMaturacao(tempoMaturacao(matriz.getTempoMedioColheita()));
        nova.setOrigem(ORIGEM_APP);
        especieRepository.save(nova);
        return true;
    }

    public long contarMatrizes(Long donoId, Especie especie) {
        String nomeCientifico = especie.getNomeCientifico();
        long nomeCientificoId = -1L;
        if (nomeCientifico != null && !NOME_CIENTIFICO_PENDENTE.equalsIgnoreCase(nomeCientifico.trim())) {
            nomeCientificoId = nomeCientificoRepository.findFirstByNomeIgnoreCase(nomeCientifico.trim())
                    .map(NomeCientifico::getId)
                    .orElse(-1L);
        }
        return sementeRepository.contarDaEspecie(donoId, nomeCientificoId, especie.getNomePopular().trim());
    }

    public java.util.function.Predicate<Semente> filtroDaEspecie(Especie especie) {
        String nomeCientifico = especie.getNomeCientifico();
        Long nomeCientificoId = nomeCientifico == null || NOME_CIENTIFICO_PENDENTE.equalsIgnoreCase(nomeCientifico.trim()) ? null
                : nomeCientificoRepository.findFirstByNomeIgnoreCase(nomeCientifico.trim()).map(NomeCientifico::getId).orElse(null);
        String nomePopular = MesmaArvore.normalizar(especie.getNomePopular());
        return s -> (nomeCientificoId != null && nomeCientificoId.equals(s.getNomeCientificoId()))
                || nomePopular.equals(MesmaArvore.normalizar(s.getNome()));
    }

    private String nomeCientificoDe(Semente matriz) {
        if (matriz.getNomeCientificoId() == null) {
            return null;
        }
        return nomeCientificoRepository.findById(matriz.getNomeCientificoId())
                .map(NomeCientifico::getNome)
                .filter(n -> !n.isBlank())
                .map(String::trim)
                .orElse(null);
    }

    private static String tempoMaturacao(Integer meses) {
        if (meses == null || meses <= 0) {
            return "A definir";
        }
        return meses == 1 ? "1 mês" : meses + " meses";
    }
}
