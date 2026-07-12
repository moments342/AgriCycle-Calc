package com.agricycle.p03.emissoes.amonia;

import com.agricycle.p03.fertilizantes.NormalizadorNutrientesFertilizante;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Component
public class MotorAmoniaBr {

    public static final String VERSAO = "amonia-br-v1";

    private final FertilizanteMineralAmoniaCalculator fertilizanteCalculator;
    private final ManureAmoniaCalculator manureCalculator = new ManureAmoniaCalculator();
    private final VinhacaAmoniaCalculator vinhacaCalculator = new VinhacaAmoniaCalculator();

    public MotorAmoniaBr(NormalizadorNutrientesFertilizante normalizador) {
        this.fertilizanteCalculator = new FertilizanteMineralAmoniaCalculator(normalizador);
    }

    public AmoniaResultado calcular(EntradaAmoniaRequest entrada, BigDecimal hectaresTalhao, BigDecimal produtividadeTonHa) {
        if (entrada == null) {
            throw new IllegalArgumentException("Entrada de amonia nao foi informada.");
        }
        BigDecimal hectares = AmoniaMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = AmoniaMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");

        ResultadoParcialAmonia fertilizantes = fertilizanteCalculator.calcular(entrada.contexto(), entrada.fertilizantesMinerais());
        ResultadoParcialAmonia vinhacas = vinhacaCalculator.calcular(entrada.vinhacas());
        ResultadoParcialAmonia manures = manureCalculator.calcular(entrada.manures());

        BigDecimal totalHa = fertilizantes.emissaoKgNh3Ha()
                .add(vinhacas.emissaoKgNh3Ha())
                .add(manures.emissaoKgNh3Ha());
        BigDecimal totalTalhao = totalHa.multiply(hectares);
        BigDecimal toneladasProduzidas = hectares.multiply(produtividade);
        BigDecimal porTonelada = totalTalhao.divide(toneladasProduzidas, AmoniaMath.SCALE, RoundingMode.HALF_UP);

        List<DetalheCalculoAmonia> detalhes = new ArrayList<>();
        detalhes.addAll(fertilizantes.detalhes());
        detalhes.addAll(vinhacas.detalhes());
        detalhes.addAll(manures.detalhes());

        List<String> alertas = new ArrayList<>();
        alertas.addAll(fertilizantes.alertas());
        alertas.addAll(vinhacas.alertas());
        alertas.addAll(manures.alertas());

        return new AmoniaResultado(
                VERSAO,
                new AmoniaComponentes(
                        AmoniaMath.escala(fertilizantes.emissaoKgNh3Ha()),
                        AmoniaMath.escala(vinhacas.emissaoKgNh3Ha()),
                        AmoniaMath.escala(manures.emissaoKgNh3Ha())
                ),
                AmoniaMath.escala(totalHa),
                AmoniaMath.escala(totalTalhao),
                AmoniaMath.escala(porTonelada),
                List.copyOf(detalhes),
                List.copyOf(alertas)
        );
    }
}
