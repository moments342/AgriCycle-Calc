package com.agricycle.p03.culturas;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CulturaSeed implements ApplicationRunner {

    private final CulturaRepository culturaRepository;

    public CulturaSeed(CulturaRepository culturaRepository) {
        this.culturaRepository = culturaRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        culturaRepository.findByCodigo("cana-de-acucar")
                .orElseGet(() -> culturaRepository.save(new Cultura("cana-de-acucar", "Cana-de-acucar")));
        for (PerfilFcrCultura perfilFcr : PerfilFcrCultura.values()) {
            Cultura cultura = culturaRepository.findByCodigo(perfilFcr.getCodigoCultura())
                    .orElseGet(() -> new Cultura(perfilFcr));
            cultura.sincronizar(perfilFcr);
            culturaRepository.save(cultura);
        }
    }
}
