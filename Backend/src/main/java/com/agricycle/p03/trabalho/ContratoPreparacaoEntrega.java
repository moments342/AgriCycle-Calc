package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.*;

/** Preparação manual retirada; os campos anteriores permanecem compatíveis. */
final class ContratoPreparacaoEntrega {
    record Campo(String grupo, String codigo, String rotulo, String tipo) { }
    private static final List<Campo> CAMPOS_ACEITOS = new ArrayList<>();
    static final List<Campo> CAMPOS_ATIVOS;
    static final List<Campo> METADADOS_REGISTRADOS;
    static {
        campos("metadados", "texto", "identificacao", "Identificação do conjunto de dados", "idioma", "Idioma", "administracao", "Administração dos dados",
                "fonte", "Fonte dos dados", "referencias", "Referências", "primarioOuReferencia", "Dados primários ou de referência",
                "coberturaTemporal", "Cobertura temporal", "coberturaTecnologica", "Cobertura tecnológica", "coberturaGeografica", "Cobertura geográfica",
                "representatividade", "Representatividade", "validade", "Validade", "aplicacaoPretendida", "Aplicação pretendida",
                "abordagemIcv", "Abordagem do ICV", "cutoff", "Critérios de corte", "agregacao", "Agregação", "fronteiraSistema", "Fronteira do sistema",
                "conexoesIntermediarias", "Conexões intermediárias", "multifuncionalidadeAlocacao", "Multifuncionalidade e alocação",
                "tratamentoMudancaUsoTerra", "Tratamento da mudança de uso da terra", "validacao", "Validação", "metodoQualidadeDados", "Método de qualidade dos dados",
                "bensCapital", "Bens de capital", "revisaoCritica", "Revisão crítica");
        campos("fluxoReferencia", "texto", "codigo", "Código de referência", "nome", "Nome do fluxo de referência", "produto", "Produto de referência",
                "unidadeSi", "Unidade de referência (SI)", "regraAlocacao", "Regra de alocação");
        campos("fluxoReferencia", "decimal", "quantidade", "Quantidade de referência");
        campos("qualidade", "nota", "confiabilidade", "Confiabilidade", "completude", "Completude", "diferencaTemporal", "Diferença temporal",
                "diferencaGeografica", "Diferença geográfica", "diferencaTecnologica", "Diferença tecnológica");
        campos("qualidade", "texto", "comentario", "Comentário de qualidade", "fonte", "Fonte do fluxo", "tipoDado", "Tipo de dado",
                "incertezaTipo", "Tipo de incerteza", "incertezaParametros", "Parâmetros ou justificativa da incerteza");
        CAMPOS_ATIVOS = CAMPOS_ACEITOS.stream().filter(c -> !historico(c)).toList();
        METADADOS_REGISTRADOS = CAMPOS_ACEITOS.stream().filter(c -> c.grupo.equals("metadados")).toList();
    }
    private static boolean historico(Campo campo) {
        // Referências vêm dos Ciclos; preparação manual e qualidade (#67) são históricas.
        return Set.of("qualidade", "metadados", "fluxoReferencia").contains(campo.grupo);
    }
    private static void campos(String grupo, String tipo, String... pares) {
        for (int i = 0; i < pares.length; i += 2) CAMPOS_ACEITOS.add(new Campo(grupo, pares[i], pares[i + 1], tipo));
    }
    static ObjectNode preservarHistoricos(JsonNode enviados, JsonNode anteriores, boolean qualidade) {
        ObjectNode dados = enviados.deepCopy();
        for (var campo : CAMPOS_ACEITOS) if (historico(campo) && campo.grupo.equals("qualidade") == qualidade) {
            JsonNode antes = qualidade ? anteriores : anteriores.path(campo.grupo);
            JsonNode agora = qualidade ? dados : dados.path(campo.grupo);
            if (antes.has(campo.codigo) && !agora.has(campo.codigo)) {
                ObjectNode grupo = qualidade ? dados : dados.withObject("/" + campo.grupo);
                grupo.set(campo.codigo, antes.path(campo.codigo).deepCopy());
            }
        }
        return dados;
    }
    static void validar(JsonNode dados, boolean qualidade) {
        if (dados == null || !dados.isObject()) throw invalido("Não conseguimos ler os campos enviados. Confira os dados no formulário atual antes de salvar.");
        if (qualidade) validarGrupo(dados, "qualidade");
        else {
            dados.fieldNames().forEachRemaining(k -> { if (!Set.of("metadados", "fluxoReferencia").contains(k)) throw invalido("Alguns campos não fazem parte deste formulário. Confira os dados na versão atual antes de salvar."); });
            for (String grupo : List.of("metadados", "fluxoReferencia")) if (dados.has(grupo)) validarGrupo(dados.path(grupo), grupo);
        }
    }
    private static void validarGrupo(JsonNode dados, String grupo) {
        if (!dados.isObject()) throw invalido("Não conseguimos ler esta seção da preparação da entrega. Confira os campos antes de salvar.");
        dados.fields().forEachRemaining(e -> {
            Campo campo = CAMPOS_ACEITOS.stream().filter(c -> c.grupo.equals(grupo) && c.codigo.equals(e.getKey())).findFirst()
                    .orElseThrow(() -> invalido("Alguns campos não fazem parte desta seção. Confira os dados na versão atual do formulário antes de salvar."));
            JsonNode valor = e.getValue();
            if (valor.isNull()) return;
            if (campo.tipo.equals("nota")) {
                if (!valor.isIntegralNumber() || !valor.canConvertToInt() || valor.asInt() < 1 || valor.asInt() > 5) throw invalido(campo.rotulo + ": escolha uma nota inteira de 1 a 5.");
            } else if (!valor.isTextual() || valor.asText().length() > 8000) throw invalido(campo.rotulo + ": informe texto de até 8000 caracteres.");
        });
    }
    static boolean completo(Campo campo, JsonNode valor) {
        if (valor.isMissingNode() || valor.isNull()) return false;
        if (campo.tipo.equals("nota")) return valor.isIntegralNumber() && valor.canConvertToInt() && valor.asInt() >= 1 && valor.asInt() <= 5;
        String texto = valor.asText().strip();
        if (texto.isEmpty() || texto.matches("(?is).*(#DIV/0!|#N/A|#REF!|#VALUE!|#NUM!|#NAME\\?|#NULL!|\\[Select[^]]*]|\\bNaN\\b|\\bInfinity\\b|∞).*")) return false;
        if (campo.tipo.equals("decimal")) {
            try { return new BigDecimal(texto).signum() > 0; } catch (NumberFormatException e) { return false; }
        }
        return true;
    }
    private static ApiException invalido(String mensagem) { return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, mensagem); }
}
