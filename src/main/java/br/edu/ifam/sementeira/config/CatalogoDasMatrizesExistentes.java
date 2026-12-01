package br.edu.ifam.sementeira.config;

import br.edu.ifam.sementeira.model.Semente;
import br.edu.ifam.sementeira.repository.SementeRepository;
import br.edu.ifam.sementeira.service.CatalogoMatrizes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(3)
public class CatalogoDasMatrizesExistentes implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoDasMatrizesExistentes.class);

    private final SementeRepository sementeRepository;
    private final CatalogoMatrizes catalogoMatrizes;

    public CatalogoDasMatrizesExistentes(SementeRepository sementeRepository, CatalogoMatrizes catalogoMatrizes) {
        this.sementeRepository = sementeRepository;
        this.catalogoMatrizes = catalogoMatrizes;
    }

    @Override
    @Transactional
    public void run(String... args) {
        int criadas = 0;
        for (Semente matriz : sementeRepository.findByDonoIdIsNotNull()) {
            if (catalogoMatrizes.garantirEspecie(matriz.getDono(), matriz)) {
                criadas++;
            }
        }
        if (criadas > 0) {
            log.info("{} espécie(s) adicionada(s) ao catálogo a partir de matrizes já sincronizadas", criadas);
        }
    }
}
