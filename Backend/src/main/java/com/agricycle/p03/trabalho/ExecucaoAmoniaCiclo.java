package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.emissoes.CatalogoCalculosEmissao;
import com.agricycle.p03.emissoes.TipoCalculoEmissao;
import com.agricycle.p03.emissoes.amonia.*;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Executa cada recorte e só publica a soma quando toda a tentativa é válida. */
@Component
class ExecucaoAmoniaCiclo {
    private final CatalogoCalculosEmissao catalogo;
    ExecucaoAmoniaCiclo(CatalogoCalculosEmissao catalogo) { this.catalogo = catalogo; }
    record Subexecucao(UUID etapaId, UUID talhaoId, AdaptadorAmoniaCiclo.Adaptacao adaptacao,
                       String situacao, AmoniaResultado resultado, String erro) { }
    record Tentativa(AmoniaResultado resultado, String erro, List<Subexecucao> subexecucoes) { }

    Tentativa executar(AdaptadorAmoniaCiclo.Plano plano) {
        List<Subexecucao> execucoes = new ArrayList<>();
        for (var recorte : plano.recortes()) {
            var adaptacao = recorte.adaptacao();
            AmoniaResultado resultado = null;
            String erro = null;
            try {
                resultado = (AmoniaResultado) catalogo.calcular(TipoCalculoEmissao.AMONIA_BR, adaptacao.entrada(),
                        new CatalogoCalculosEmissao.ContextoCalculo(adaptacao.areaHa(), null, adaptacao.catalogo(), false));
                var alertas = new ArrayList<>(resultado.alertas());
                if (adaptacao.aplicacoes().stream().anyMatch(a -> AdaptadorAmoniaCiclo.ORIGEM_N_TOTAL.equals(a.tipo())))
                    alertas.add("O total de amônia segue as fontes da ICVCalc. A fórmula da planilha não inclui torta de filtro nem chorume bovino neste cálculo.");
                resultado = new AmoniaResultado(resultado.versaoMotor(), resultado.componentes(), resultado.totalKgNh3Ha(), resultado.totalKgNh3Talhao(),
                        adaptacao.producaoTon() == null ? null : dividir(resultado.totalKgNh3Talhao(), adaptacao.producaoTon()), resultado.detalhes(), List.copyOf(alertas));
            } catch (IllegalArgumentException | ArithmeticException e) { erro = MensagemCalculo.de(e); }
            execucoes.add(new Subexecucao(recorte.etapaId(), recorte.talhaoId(), adaptacao, resultado == null ? "COM_ERRO" : "ATUAL", resultado, erro));
        }
        var falha = execucoes.stream().filter(e -> e.resultado() == null).findFirst();
        if (falha.isPresent()) return new Tentativa(null, falha.get().erro(), List.copyOf(execucoes));
        if (execucoes.size() == 1 && execucoes.get(0).talhaoId() == null)
            return new Tentativa(execucoes.get(0).resultado(), null, List.copyOf(execucoes));
        BigDecimal total = BigDecimal.ZERO, mineral = BigDecimal.ZERO, esterco = BigDecimal.ZERO, vinhaca = BigDecimal.ZERO;
        Set<String> alertas = new LinkedHashSet<>();
        for (var execucao : execucoes) {
            var resultado = execucao.resultado();
            if (!MotorAmoniaBr.VERSAO.equals(resultado.versaoMotor())) throw new IllegalStateException("Os resultados das áreas foram gerados com versões diferentes do cálculo. Recalcule o Ciclo para obter resultados compatíveis.");
            var area = execucao.adaptacao().areaHa();
            total = total.add(resultado.totalKgNh3Talhao());
            mineral = mineral.add(resultado.componentes().fertilizantesMineraisKgNh3Ha().multiply(area));
            esterco = esterco.add(resultado.componentes().manureKgNh3Ha().multiply(area));
            vinhaca = vinhaca.add(resultado.componentes().vinhacaKgNh3Ha().multiply(area));
            alertas.addAll(resultado.alertas());
        }
        var area = plano.consolidado().areaHa();
        var resultado = new AmoniaResultado(MotorAmoniaBr.VERSAO,
                new AmoniaComponentes(dividir(mineral, area), dividir(vinhaca, area), dividir(esterco, area)),
                dividir(total, area), total, dividir(total, plano.consolidado().producaoTon()), List.of(), List.copyOf(alertas));
        return new Tentativa(resultado, null, List.copyOf(execucoes));
    }
    private BigDecimal dividir(BigDecimal numerador, BigDecimal denominador) { return numerador.divide(denominador, 6, RoundingMode.HALF_UP); }
}
