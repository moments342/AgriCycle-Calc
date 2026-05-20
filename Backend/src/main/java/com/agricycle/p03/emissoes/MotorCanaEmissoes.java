package com.agricycle.p03.emissoes;

import com.agricycle.p03.fazendas.Fazenda;
import com.agricycle.p03.talhoes.Talhao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class MotorCanaEmissoes {

    public static final String VERSAO = "cana-emissoes-v1";
    private static final int SCALE = 6;

    private final ObjectMapper objectMapper;

    public MotorCanaEmissoes(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ResultadoGerado calcular(CadastroEmissao cadastro, List<RespostaEmissao> respostas) {
        Map<String, BigDecimal> valores = normalizar(respostas);
        Talhao talhao = cadastro.getTalhao();
        Fazenda fazenda = cadastro.getFazenda();
        BigDecimal hectares = talhao.getHectares();
        BigDecimal produtividade = fazenda.getProdutividadeTonHa();

        BigDecimal fertilizante = valor(valores, "fertilizanteNitrogenadoKgHa");
        BigDecimal vinhaca = valor(valores, "vinhacaM3Ha");
        BigDecimal diesel = valor(valores, "dieselLitros");
        BigDecimal defensivo = valor(valores, "defensivoKgHa");
        BigDecimal biomassa = valor(valores, "residuoBiomassaKgHa");

        BigDecimal emissaoFertilizante = fertilizante.multiply(hectares).multiply(new BigDecimal("4.68"));
        BigDecimal emissaoVinhaca = vinhaca.multiply(hectares).multiply(new BigDecimal("0.42"));
        BigDecimal emissaoDiesel = diesel.multiply(new BigDecimal("2.68"));
        BigDecimal emissaoDefensivo = defensivo.multiply(hectares).multiply(new BigDecimal("8.10"));
        BigDecimal emissaoBiomassa = biomassa.multiply(hectares).multiply(new BigDecimal("0.018"));
        BigDecimal total = escala(emissaoFertilizante.add(emissaoVinhaca).add(emissaoDiesel).add(emissaoDefensivo).add(emissaoBiomassa));
        BigDecimal porHectare = escala(total.divide(hectares, SCALE, RoundingMode.HALF_UP));
        BigDecimal toneladasProduzidas = hectares.multiply(produtividade);
        BigDecimal porTonelada = escala(total.divide(toneladasProduzidas, SCALE, RoundingMode.HALF_UP));

        return new ResultadoGerado(
                VERSAO,
                cadastro.getDataReferencia(),
                fazenda.getId(),
                fazenda.getNome(),
                talhao.getId(),
                talhao.getNome(),
                talhao.getCultura().getId(),
                talhao.getCultura().getNome(),
                hectares,
                produtividade,
                snapshot(respostas),
                total,
                porHectare,
                porTonelada,
                "CALCULADO",
                "",
                valoresPadraoUsados(respostas)
        );
    }

    public List<String> obrigatoriosAusentes(Map<String, BigDecimal> respostas) {
        return PerguntaEmissao.canaEssencial().stream()
                .filter(PerguntaEmissao::obrigatoria)
                .filter(pergunta -> respostas.get(pergunta.chave()) == null)
                .map(PerguntaEmissao::rotulo)
                .toList();
    }

    public Map<String, BigDecimal> normalizar(List<RespostaEmissao> respostas) {
        Map<String, BigDecimal> valores = new LinkedHashMap<>();
        PerguntaEmissao.canaEssencial().forEach(pergunta -> {
            if (pergunta.valorPadrao() != null) {
                valores.put(pergunta.chave(), pergunta.valorPadrao());
            }
        });
        respostas.forEach(resposta -> valores.put(resposta.getChave(), resposta.getValor()));
        return valores;
    }

    private BigDecimal valor(Map<String, BigDecimal> valores, String chave) {
        return valores.getOrDefault(chave, BigDecimal.ZERO);
    }

    private BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private String snapshot(List<RespostaEmissao> respostas) {
        List<Map<String, String>> dados = respostas.stream()
                .sorted(Comparator.comparing(RespostaEmissao::getChave))
                .map(resposta -> {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("chave", resposta.getChave());
                    item.put("valor", resposta.getValor().toPlainString());
                    item.put("unidade", resposta.getUnidade());
                    return item;
                })
                .toList();
        try {
            return objectMapper.writeValueAsString(dados);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel registrar os dados usados no calculo.", exception);
        }
    }

    private String valoresPadraoUsados(List<RespostaEmissao> respostas) {
        List<String> preenchidas = respostas.stream().map(RespostaEmissao::getChave).toList();
        List<String> padroes = new ArrayList<>();
        PerguntaEmissao.canaEssencial().stream()
                .filter(pergunta -> pergunta.valorPadrao() != null)
                .filter(pergunta -> !preenchidas.contains(pergunta.chave()))
                .map(PerguntaEmissao::rotulo)
                .forEach(padroes::add);
        return String.join(", ", padroes);
    }
}
