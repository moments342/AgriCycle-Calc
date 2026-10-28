package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class ReferenciaMetaisProdutosTest {
    private final ObjectMapper json = new ObjectMapper();
    private DocumentoAgricola.Entrada entrada(String dados) throws Exception {
        return json.readValue(dados, DocumentoAgricola.Entrada.class);
    }

    @Test void calcarioUsaTipoEscolhidoSemExigirNomePadronizadoENaoInventaZeros() throws Exception {
        var e = entrada("""
                {"tipo":"CORRETIVO","produto":"Marca da fazenda","co2Fossil":{"tipo":"CALCARIO_DOLOMITICO"}}
                """);
        var composicao = ReferenciaMetaisProdutos.efetiva(e);
        assertThat(composicao.teores().unidade()).isEqualTo("mg/kg produto");
        assertThat(composicao.teores().valores().cu()).isEqualTo("6.0");
        assertThat(composicao.teores().valores().cr()).isEqualTo("9.9");
        assertThat(composicao.teores().valores().cd()).isNull();
        assertThat(composicao.teores().valores().hg()).isNull();
        assertThat(composicao.teores().fonte()).contains("B911:J911");
    }

    @Test void reconheceAliasEProdutoDeReferenciaSomenteNoTipoCorreto() throws Exception {
        assertThat(ReferenciaMetaisProdutos.buscar(entrada("""
                {"tipo":"FERTILIZANTE_MINERAL","produto":"Ureia"}
                """)).orElseThrow().valores().cd()).isEqualTo("0.03");
        assertThat(ReferenciaMetaisProdutos.buscar(entrada("""
                {"tipo":"CORRETIVO","produto":"Urea"}
                """))).isEmpty();
        assertThat(ReferenciaMetaisProdutos.buscar(entrada("""
                {"tipo":"FERTILIZANTE_ORGANICO","produto":"Marca","metais":{"produtoReferencia":"icv-919"}}
                """)).orElseThrow().unidade()).isEqualTo("mg/kg MS");
        assertThat(ReferenciaMetaisProdutos.buscar(entrada("""
                {"tipo":"CORRETIVO","produto":"Gesso","metais":{"produtoReferencia":"icv-898"}}
                """))).isEmpty();
    }

    @Test void legadoManualPrevaleceInclusiveZeroELacunasSemMisturarUnidades() throws Exception {
        var e = entrada("""
                {"tipo":"FERTILIZANTE_MINERAL","produto":"Urea","metais":{"teores":{"unidade":"mg/L","valores":{"cd":"0"}}}}
                """);
        var efetiva = ReferenciaMetaisProdutos.efetiva(e);
        assertThat(ReferenciaMetaisProdutos.manual(e)).isTrue();
        assertThat(efetiva.teores().unidade()).isEqualTo("mg/L");
        assertThat(efetiva.teores().valores().cd()).isEqualTo("0");
        assertThat(efetiva.teores().valores().cu()).isNull();
    }

    @Test void referenciaIgnoraBackupManualEPreservaConversoesDeMassaSeca() throws Exception {
        var e = entrada("""
                {"tipo":"FERTILIZANTE_ORGANICO","produto":"Esterco bovino sólido","metais":{"usarReferencia":true,
                "fracaoMateriaSeca":{"valor":"20","unidade":"%","escala":6},
                "teores":{"unidade":"mg/L","valores":{"cd":"999"}}}}
                """);
        var efetiva = ReferenciaMetaisProdutos.efetiva(e);
        assertThat(efetiva.teores().valores().cd()).isEqualTo("0.17");
        assertThat(efetiva.teores().unidade()).isEqualTo("mg/kg MS");
        assertThat(efetiva.fracaoMateriaSeca().valor()).isEqualTo("20");
        assertThat(e.metais().teores().valores().cd()).isEqualTo("999");
        var desconhecida = entrada("""
                {"tipo":"CORRETIVO","produto":"Produto sem referência","metais":{"usarReferencia":true,
                "teores":{"unidade":"mg/kg produto","valores":{"cd":"999"}}}}
                """);
        assertThat(ReferenciaMetaisProdutos.efetiva(desconhecida).teores()).isNull();
    }
}
