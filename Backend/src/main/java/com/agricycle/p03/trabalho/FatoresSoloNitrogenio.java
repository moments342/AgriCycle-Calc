package com.agricycle.p03.trabalho;
import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.*;
/** Decisão única de solo, chuva e renovação: armazenamento não autoriza uso. */
final class FatoresSoloNitrogenio {
    static final Set<String> SOLO = Set.of("teorArgilaPercentual", "carbonoOrganicoSolo");
    record Decisao(String valor, String unidade, String origem, String fonte, String disponibilidade, String motivo) {
        DadosNitrogenioCiclo.Campo exigir() {
            if (!"DISPONIVEL".equals(disponibilidade)) throw new ApiException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY, motivo);
            return new DadosNitrogenioCiclo.Campo(new BigDecimal(valor), unidade, fonte, origem);
        }
        String canonico() { return "DISPONIVEL".equals(disponibilidade) ? new BigDecimal(valor).stripTrailingZeros().toPlainString() : valor; }
    }
    static Decisao solo(JsonNode talhao, JsonNode contexto, String campo, String fator, String unidade) {
        for (var s : List.of(talhao == null ? com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.missingNode() : talhao, contexto.path("solo"))) {
            if (usa(s, "personalizacaoNitrogenio", campo)) return medida(s.path(campo), campo, unidade, s == talhao ? "AJUSTE_TALHAO" : "AJUSTE_REVISAO");
            // Dados necessários ficam fora dos backups: sem referência no nível superior.
            if (s.path("dadosNecessarios").has(campo)) {
                var herdada = s == talhao ? solo(null, contexto, campo, fator, unidade) : regional(contexto, fator, campo, unidade);
                if (!"DISPONIVEL".equals(herdada.disponibilidade())) return medida(s.path("dadosNecessarios").path(campo), campo, unidade, s == talhao ? "DADO_TALHAO" : "DADO_REVISAO");
            }
        }
        // Compatibilidade com contexto anterior ao marcador da família.
        if (!contexto.path("solo").hasNonNull("personalizacaoNitrogenio") && contexto.has(campo)) return medida(contexto.path(campo), campo, unidade, "AJUSTE_REVISAO");
        return regional(contexto, fator, campo, unidade);
    }
    static Decisao chuva(JsonNode contexto) {
        if (usa(contexto, "personalizacaoPrecipitacao", "precipitacao")) return medida(DadosNitrogenioCiclo.primeiro(contexto.path("precipitacao"), contexto.path("precipitacaoMmAno")), "precipitação anual", "mm/ano", "AJUSTE_REVISAO");
        var r = regional(contexto, "precipitationFactor", "precipitação anual", "mm/ano");
        return !"DISPONIVEL".equals(r.disponibilidade()) && contexto.has("precipitacaoNecessaria") ? medida(contexto.path("precipitacaoNecessaria"), "precipitação anual", "mm/ano", "DADO_REVISAO") : r;
    }
    static Decisao renovacao(JsonNode ambiente) {
        if (usa(ambiente, "personalizacaoNitrogenio", "fracaoAreaRenovadaAnualmente")) {
            var d = medida(ambiente.path("fracaoAreaRenovadaAnualmente"), "renovação anual", ambiente.path("fracaoAreaRenovadaAnualmente").path("unidade").asText("fracao"), "AJUSTE_CICLO");
            if (!Set.of("fracao", "%").contains(d.unidade())) return new Decisao(d.valor(), d.unidade(), d.origem(), d.fonte(), "INVALIDO", "Use fração ou percentual na renovação anual.");
            return d;
        }
        return new Decisao("1", "fracao", "PADRAO_MODELO", "PADRAO_MODELO:N2O_AR_E133=1", "DISPONIVEL", "Renovação anual padrão: 1 fração.");
    }
    static Decisao medida(JsonNode m, String campo, String unidade, String origem) {
        String v=m.path("valor").asText(""), u=m.path("unidade").asText(m.has("valor") ? "" : unidade), f=m.path("fonte").asText("");
        if (v.isBlank()) return new Decisao(v,u,origem,f,"AUSENTE","Informe " + campo + " com valor e unidade ou escolha Voltar ao valor default.");
        try {
            var n=new BigDecimal(v); BigDecimal max="%".equals(unidade)?new BigDecimal("100"):"fracao".equals(unidade)?BigDecimal.ONE:null;
            if (!u.equals(unidade) || !v.matches("\\d{1,18}(\\.\\d{1,6})?") || n.signum()<0 || max!=null&&n.compareTo(max)>0) throw new NumberFormatException();
            return new Decisao(v,u,origem,f,"DISPONIVEL","Valor e unidade informados.");
        } catch(RuntimeException e) { return new Decisao(v,u,origem,f,"INVALIDO","Confira " + campo + ": valor, unidade e limites."); }
    }
    private static Decisao regional(JsonNode c,String fator,String campo,String unidade) {
        String v=DadosNitrogenioCiclo.fatorRegional(c,fator);
        if(v==null) return new Decisao("",unidade,"REGIONAL_CONGELADO","","AUSENTE","Não há referência válida de " + campo + ". Informe o dado necessário em Escopo e contexto.");
        try {
            var n=DadosNitrogenioCiclo.decimalRegional(v,fator);
            if ("%".equals(unidade)&&n.compareTo(new BigDecimal("100"))>0) throw new IllegalArgumentException();
            return new Decisao(v,unidade,"REGIONAL_CONGELADO","REGIONAL_FATOR_CONGELADO:"+fator,"DISPONIVEL","Referência regional congelada.");
        } catch(RuntimeException e) { return new Decisao(v,unidade,"REGIONAL_CONGELADO","","INVALIDO","Referência inválida de " + campo + ". Informe o dado necessário em Escopo e contexto."); }
    }
    static boolean usa(JsonNode b,String controle,String campo) {
        if(b==null||!b.isObject())return false;
        if(!b.hasNonNull(controle))return b.has(campo)||"precipitacao".equals(campo)&&b.has("precipitacaoMmAno");
        var m=b.path(controle); return m.path("ativo").asBoolean()&&contem(m.path("campos"),campo);
    }
    static void migrarContexto(ObjectNode c) {
        var s=c.withObject("/solo");
        for(String campo:List.of("teorArgilaPercentual","carbonoOrganicoSolo"))if(!s.has(campo)&&c.has(campo))s.set(campo,c.path(campo));
        migrar(s,"personalizacaoNitrogenio",List.of("teorArgilaPercentual","carbonoOrganicoSolo"));
        if(!c.has("precipitacao")&&c.has("precipitacaoMmAno"))c.set("precipitacao",c.path("precipitacaoMmAno"));
        migrar(c,"personalizacaoPrecipitacao",List.of("precipitacao"));
        for(var t:c.path("talhoes")) migrar(((ObjectNode)t).withObject("/solo"),"personalizacaoNitrogenio",List.of("teorArgilaPercentual","carbonoOrganicoSolo"));
    }
    static void migrarDocumento(ObjectNode d) { if(d.path("contextoAmbiental").isObject()) migrar(d.withObject("/contextoAmbiental"),"personalizacaoNitrogenio",List.of("fracaoAreaRenovadaAnualmente")); }
    private static void migrar(ObjectNode b,String controle,List<String> familia) {
        boolean anterior=b.path(controle).isObject(); var m=b.withObject("/"+controle);
        if (anterior && !m.hasNonNull("camposConvertidos")) {
            var convertidos = m.putArray("camposConvertidos"); familia.forEach(convertidos::add); return;
        }
        if(!m.has("ativo"))m.put("ativo",false);
        var campos=m.withArray("campos"); var convertidos=m.withArray("camposConvertidos");
        for(String campo:familia)if(!contem(convertidos,campo)){ if(b.has(campo)&&!contem(campos,campo)){campos.add(campo);if(!anterior)m.put("ativo",true);} convertidos.add(campo); }
    }
    private static boolean contem(JsonNode ns,String c){for(var n:ns)if(c.equals(n.asText()))return true;return false;}
}
