package com.agricycle.p03;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
/** Seams públicas: HTTP real/H2; oráculos issue27 e ADR0030. */
class Issue55SoloNitrogenioIntegrationTest extends IntegrationTestSupport {
    @org.springframework.beans.factory.annotation.Autowired private org.springframework.jdbc.core.JdbcTemplate banco;
    @Test
    void manejoSemCitacaoPreservaOraculosNitratoEN2o() throws Exception {
        String token = tokenUsuario("solo55-" + UUID.randomUUID() + "@agricycle.local");
        var inventario = inventario(token, true);
        var ciclo = ciclo(token, inventario);
        String path = "/api/trabalho/ciclos/" + ciclo.path("id").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        ((ObjectNode) documento.path("contextoAmbiental")).putObject("origens");
        var salvo = putOk(path + "/documento", token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        var calculos = getOk(path + "/requisitos-calculo", token).path("calculos");
        assertThat(resultadoDoMotor(calculos, "NITRATE_LEACHING").path("requisitos")).noneMatch(r -> r.path("codigo").asText().startsWith("FONTE_"));
        assertThat(getOk(path + "/resultados", token)).isEmpty();
        var rev = getOk("/api/trabalho/revisoes/" + inventario.at("/revisao/id").asText(), token);
        postOk(path + "/conclusao", token, Map.of("versaoEsperada", salvo.path("versao").asLong(), "revisaoVersaoEsperada", rev.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID()));
        var snapshots = getOk(path + "/resultados", token).get(0).path("snapshots");
        assertThat(resultadoDoMotor(snapshots, "NITRATE_LEACHING").at("/resultado/nitratoTotalTecnicoKgNo3TalhaoAno").decimalValue()).isEqualByComparingTo("304.103985");
        assertThat(resultadoDoMotor(snapshots, "N2O_AR").at("/resultado/n2oTotalKg").decimalValue()).isEqualByComparingTo("5.367597");
        var ambientais=resultadoDoMotor(snapshots,"NITRATE_LEACHING").at("/adaptacao/origensAmbientais");
        assertThat(ambientais).anySatisfy(r->{assertThat(r.path("campo").asText()).isEqualTo("teorArgilaPercentual");assertThat(r.path("origem").asText()).isEqualTo("AJUSTE_REVISAO");});
        assertThat(ambientais).anySatisfy(r->{assertThat(r.path("campo").asText()).isEqualTo("irrigacaoMmAno");assertThat(r.path("origem").asText()).isEqualTo("MANUAL");assertThat(r.path("fonte").asText()).isEmpty();});
    }
    @Test
    void soloEChuvaAutomaticosIgnoramBackupsEPersonalizamSoCampoSelecionado() throws Exception {
        String token = tokenUsuario("fatores55-" + UUID.randomUUID() + "@agricycle.local");
        var inv = inventario(token, true); var c = ciclo(token, inv);
        var rev = getOk("/api/trabalho/revisoes/" + inv.at("/revisao/id").asText(), token);
        String endpoint = "/api/trabalho/revisoes/" + rev.path("id").asText() + "/personalizacao";
        var salvo = putOk(endpoint, token, Map.of("schemaVersao", 2, "versaoEsperada", rev.path("versao").asLong(), "chaveIdempotente", UUID.randomUUID(),
            "solo", Map.of("personalizacao", Map.of("ativo", false, "campos", List.of("ph")), "personalizacaoNitrogenio", Map.of("ativo", false, "campos", List.of("teorArgilaPercentual", "carbonoOrganicoSolo")),
                 "teorArgilaPercentual", Map.of("valor", "99", "unidade", "%"), "carbonoOrganicoSolo", Map.of("valor", "999", "unidade", "t C/ha")),
            "personalizacaoPrecipitacao", Map.of("ativo", false, "campos", List.of("precipitacao")), "precipitacao", Map.of("valor", "99", "unidade", "mm/ano")));
        assertThat(salvo.at("/contexto/solo/ph").asText()).isEqualTo("6.5");
        var requisitos = resultadoDoMotor(getOk("/api/trabalho/ciclos/" + c.path("id").asText() + "/requisitos-calculo", token).path("calculos"), "NITRATE_LEACHING").path("requisitos");
        assertThat(requisitos).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("teorArgilaPercentual"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO"); });
        assertThat(requisitos).anySatisfy(r -> { assertThat(r.path("codigo").asText()).isEqualTo("precipitacaoMmAno"); assertThat(r.at("/origem/tipo").asText()).isEqualTo("REGIONAL_CONGELADO"); });
    }
    @Test
    void backupInativoNaoInvalidaMasAjusteEfetivoDesatualizaNitratoEDependente() throws Exception {
        String token = tokenUsuario("assinatura55-" + UUID.randomUUID() + "@agricycle.local");
        var inv = inventario(token, true); var c = ciclo(token, inv);
        String path="/api/trabalho/ciclos/"+c.path("id").asText(), revPath="/api/trabalho/revisoes/"+inv.at("/revisao/id").asText();
        ObjectNode doc=c.path("documento").deepCopy();doc.put("schemaVersao",11);
        doc.withObject("/contextoAmbiental").putObject("personalizacaoNitrogenio").put("ativo",false).putArray("campos").add("fracaoAreaRenovadaAnualmente");
        var salvo=putOk(path+"/documento",token,Map.of("documento",doc,"sessaoEdicao",UUID.randomUUID(),"versaoEsperada",2,"chaveIdempotente",UUID.randomUUID()));
        var rev=getOk(revPath,token);
        postOk(path+"/conclusao",token,Map.of("versaoEsperada",salvo.path("versao").asLong(),"revisaoVersaoEsperada",rev.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        var historico=getOk(path+"/resultados",token);
        postOk(path+"/reabertura",token,Map.of("versaoEsperada",4,"chaveIdempotente",UUID.randomUUID()));
        doc.withObject("/contextoAmbiental").set("fracaoAreaRenovadaAnualmente",medida("", "%"));
        var atual=getOk(path,token);
        putOk(path+"/documento",token,Map.of("documento",doc,"sessaoEdicao",UUID.randomUUID(),"versaoEsperada",atual.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        var calculos=getOk(path+"/requisitos-calculo",token).path("calculos");
        assertThat(resultadoDoMotor(calculos,"NITRATE_LEACHING").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        assertThat(resultadoDoMotor(calculos,"N2O_AR").path("situacaoResultado").asText()).isEqualTo("ATUAL");
        doc.withObject("/contextoAmbiental/personalizacaoNitrogenio").put("ativo",true);
        atual=getOk(path,token);
        putOk(path+"/documento",token,Map.of("documento",doc,"sessaoEdicao",UUID.randomUUID(),"versaoEsperada",atual.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        calculos=getOk(path+"/requisitos-calculo",token).path("calculos");
        assertThat(resultadoDoMotor(calculos,"NITRATE_LEACHING").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(resultadoDoMotor(calculos,"N2O_AR").path("situacaoResultado").asText()).isEqualTo("DESATUALIZADO");
        assertThat(resultadoDoMotor(calculos,"NITRATE_LEACHING").path("requisitos")).anySatisfy(r->{assertThat(r.path("codigo").asText()).isEqualTo("fracaoAreaRenovadaAnualmente");assertThat(r.path("situacao").asText()).isEqualTo("AUSENTE");});
        assertThat(getOk(path+"/resultados",token)).isEqualTo(historico);
    }
    @Test
    void migracaoIncrementalPreservaPhDesligadoEIncompletosNoContexto2EProtegeClienteAntigo() throws Exception {
        String token=tokenUsuario("migracao55-"+UUID.randomUUID()+"@agricycle.local"); var inv=inventario(token,true);
        String revPath="/api/trabalho/revisoes/"+inv.at("/revisao/id").asText();
        ObjectNode legado=inv.at("/revisao/contexto").deepCopy();
        legado.remove("personalizacaoPrecipitacao"); legado.withObject("/solo").remove("personalizacaoNitrogenio");
        legado.withObject("/solo/personalizacao").put("ativo",false);
        legado.withObject("/solo/teorArgilaPercentual").put("valor","");
        banco.update("update revisoes set contexto=? where id=?",legado.toString(),UUID.fromString(inv.at("/revisao/id").asText()));
        var cmd=Map.of("versaoEsperada",1,"chaveIdempotente",UUID.randomUUID());
        var migrated=postOk(revPath+"/migracao-personalizacao",token,cmd);
        assertThat(migrated.at("/contexto/solo/personalizacao/ativo").asBoolean()).isFalse();
        assertThat(migrated.at("/contexto/solo/personalizacaoNitrogenio/ativo").asBoolean()).isTrue();
        assertThat(migrated.at("/contexto/solo/teorArgilaPercentual/valor").asText()).isEmpty();
        assertThat(migrated.at("/contexto/solo/teorArgilaPercentual/fonte").asText()).isEqualTo("Laudo de solo");
        assertThat(postOk(revPath+"/migracao-personalizacao",token,cmd)).isEqualTo(migrated);
        assertThat(postOk(revPath+"/migracao-personalizacao",token,Map.of("versaoEsperada",2,"chaveIdempotente",UUID.randomUUID()))).isEqualTo(migrated);
        var antigo=putOk(revPath+"/personalizacao",token,Map.of("schemaVersao",2,"solo",Map.of("ph","6","personalizacao",Map.of("ativo",false,"campos",List.of("ph"))),"versaoEsperada",2,"chaveIdempotente",UUID.randomUUID()));
        assertThat(antigo.at("/contexto/solo/personalizacaoNitrogenio")).isEqualTo(migrated.at("/contexto/solo/personalizacaoNitrogenio"));
        assertThat(antigo.at("/contexto/personalizacaoPrecipitacao")).isEqualTo(migrated.at("/contexto/personalizacaoPrecipitacao"));
    }
    @Test
    void semReferenciasDadosNecessariosNaoPromovemBackupEReferenciaInvalidaNaoPublicaParcial() throws Exception {
        String token=tokenUsuario("semref55-"+UUID.randomUUID()+"@agricycle.local"); var inv=inventario(token,true,true); var c=ciclo(token,inv);
        String path="/api/trabalho/ciclos/"+c.path("id").asText(), revPath="/api/trabalho/revisoes/"+inv.at("/revisao/id").asText();
        ObjectNode contexto=getOk(revPath,token).path("contexto").deepCopy();
        contexto.withObject("/solo/personalizacaoNitrogenio").put("ativo",false);
        contexto.withObject("/personalizacaoPrecipitacao").put("ativo",false);
        contexto.withObject("/fatoresRegionais").put("clayContent","invalida").remove(List.of("corg","precipitationFactor"));
        contexto.withObject("/solo/carbonoOrganicoSolo").put("valor","999");
        contexto.withObject("/precipitacao").put("valor","999");
        banco.update("update revisoes set contexto=? where id=?",contexto.toString(),UUID.fromString(inv.at("/revisao/id").asText()));
        var rev=getOk(revPath,token);
        postOk(path+"/conclusao",token,Map.of("versaoEsperada",2,"revisaoVersaoEsperada",rev.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        var lote=getOk(path+"/resultados",token).get(0);
        assertThat(lote.path("snapshots")).noneMatch(n->Set.of("NITRATE_LEACHING","N2O_AR").contains(n.path("motor").asText())&&n.hasNonNull("resultado"));
        assertThat(getOk(revPath+"/previa",token).path("contribuicoes")).noneMatch(n->Set.of("NITRATE_LEACHING","N2O_AR").contains(n.path("motor").asText()));
        postOk(path+"/reabertura",token,Map.of("versaoEsperada",3,"chaveIdempotente",UUID.randomUUID()));
        rev=getOk(revPath,token);
        var salvo=putOk(revPath+"/personalizacao",token,Map.of("schemaVersao",2,"precipitacaoNecessaria",Map.of("valor","1000","unidade","mm/ano"),"solo",Map.of("dadosNecessarios",Map.of("teorArgilaPercentual",Map.of("valor","30","unidade","%"),"carbonoOrganicoSolo",Map.of("valor","30","unidade","t C/ha"))),"versaoEsperada",rev.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        assertThat(salvo.at("/contexto/solo/personalizacaoNitrogenio/ativo").asBoolean()).isFalse();
        assertThat(salvo.at("/contexto/solo/carbonoOrganicoSolo/valor").asText()).isEqualTo("999");
        assertThat(salvo.at("/contexto/precipitacao/valor").asText()).isEqualTo("999");
        var req=resultadoDoMotor(getOk(path+"/requisitos-calculo",token).path("calculos"),"NITRATE_LEACHING").path("requisitos");
        assertThat(req).filteredOn(r->"teorArgilaPercentual".equals(r.path("codigo").asText())).hasSize(2).allSatisfy(r->{assertThat(r.at("/origem/tipo").asText()).isEqualTo("DADO_REVISAO");assertThat(r.at("/origem/valor").asText()).isEqualTo("30");});
        assertThat(getOk(path+"/resultados",token)).hasSize(1);
    }
    @Test
    void talhaoDesligadoHerdaRevisaoEConsolidadoIgnoraTalhao() throws Exception {
        String token=tokenUsuario("heranca55-"+UUID.randomUUID()+"@agricycle.local"); var inv=inventario(token,true,true); var c=ciclo(token,inv);
        String revPath="/api/trabalho/revisoes/"+inv.at("/revisao/id").asText(), path="/api/trabalho/ciclos/"+c.path("id").asText();
        String id=inv.at("/revisao/contexto/talhoes/0/id").asText(); var rev=getOk(revPath,token);
        var salvo=putOk(revPath+"/personalizacao",token,Map.of("schemaVersao",2,"solosTalhoes",List.of(Map.of("talhaoId",id,"solo",Map.of("personalizacaoNitrogenio",Map.of("ativo",true,"campos",List.of("teorArgilaPercentual")),"teorArgilaPercentual",Map.of("valor","0","unidade","%")))),"versaoEsperada",rev.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        var req=resultadoDoMotor(getOk(path+"/requisitos-calculo",token).path("calculos"),"NITRATE_LEACHING").path("requisitos");
        assertThat(req).anySatisfy(r->{assertThat(r.path("codigo").asText()).isEqualTo("teorArgilaPercentual");assertThat(r.at("/origem/tipo").asText()).isEqualTo("AJUSTE_TALHAO");assertThat(r.at("/origem/valor").asText()).isEqualTo("0");});
        putOk(revPath+"/personalizacao",token,Map.of("schemaVersao",2,"solosTalhoes",List.of(Map.of("talhaoId",id,"solo",Map.of("personalizacaoNitrogenio",Map.of("ativo",false,"campos",List.of("teorArgilaPercentual")),"teorArgilaPercentual",Map.of("valor","","unidade","%")))),"versaoEsperada",salvo.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        req=resultadoDoMotor(getOk(path+"/requisitos-calculo",token).path("calculos"),"NITRATE_LEACHING").path("requisitos");
        assertThat(req).filteredOn(r->"teorArgilaPercentual".equals(r.path("codigo").asText())).hasSize(2).allSatisfy(r->{assertThat(r.at("/origem/tipo").asText()).isEqualTo("AJUSTE_REVISAO");assertThat(r.at("/origem/valor").asText()).isEqualTo("30");});
        ObjectNode doc=c.path("documento").deepCopy();var etapa=(ObjectNode)doc.at("/etapas/0");
        var entradas=etapa.at("/recortes/0/entradas").deepCopy(); etapa.set("entradas",entradas);etapa.putArray("recortes");etapa.withObject("/fonte").put("modo","CONSOLIDADA").putArray("talhaoIds");
        putOk(path+"/documento",token,Map.of("documento",doc,"sessaoEdicao",UUID.randomUUID(),"versaoEsperada",2,"chaveIdempotente",UUID.randomUUID()));
        req=resultadoDoMotor(getOk(path+"/requisitos-calculo",token).path("calculos"),"NITRATE_LEACHING").path("requisitos");
        assertThat(req).filteredOn(r->"teorArgilaPercentual".equals(r.path("codigo").asText())).hasSize(1).allSatisfy(r->assertThat(r.at("/origem/tipo").asText()).isEqualTo("AJUSTE_REVISAO"));
    }
    @Test
    void migracaoDocumento11PreservaProducaoERejeitaClienteAnteriorMesmoSchema() throws Exception {
        String token=tokenUsuario("doc55-"+UUID.randomUUID()+"@agricycle.local");var inv=inventario(token,true);var c=ciclo(token,inv);String path="/api/trabalho/ciclos/"+c.path("id").asText();
        ObjectNode d=c.path("documento").deepCopy();d.put("schemaVersao",11);
        d.withObject("/contextoAmbiental").putObject("personalizacaoProducao").put("ativo",false).putArray("campos").add("fracaoMateriaSecaManual");
        d.withObject("/contextoAmbiental").set("fracaoMateriaSecaManual",medida("","%")); d.withObject("/contextoAmbiental").set("fracaoMateriaSecaNecessaria",medida("0.5","fracao"));
        var saved=putOk(path+"/documento",token,Map.of("documento",d,"sessaoEdicao",UUID.randomUUID(),"versaoEsperada",2,"chaveIdempotente",UUID.randomUUID()));
        var migrado=postOk(path+"/migracao",token,Map.of("versaoEsperada",saved.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoNitrogenio/ativo").asBoolean()).isTrue();
        assertThat(migrado.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isFalse();
        assertThat(migrado.at("/documento/contextoAmbiental/fracaoMateriaSecaNecessaria")).isEqualTo(d.at("/contextoAmbiental/fracaoMateriaSecaNecessaria"));
        assertThat(postOk(path+"/migracao",token,Map.of("versaoEsperada",migrado.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()))).isEqualTo(migrado);
        ObjectNode old=migrado.path("documento").deepCopy();old.withObject("/contextoAmbiental").remove("personalizacaoNitrogenio");
        assertThat(putResponse(path+"/documento",token,Map.of("documento",old,"sessaoEdicao",UUID.randomUUID(),"versaoEsperada",migrado.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }
    @Test
    void copiaRevisaoHistoricaPreservaTodasFamiliasEFontesSemResultados() throws Exception {
        String token=tokenUsuario("copia55-"+UUID.randomUUID()+"@agricycle.local");var inv=inventario(token,true);var c=ciclo(token,inv);
        String path="/api/trabalho/ciclos/"+c.path("id").asText(), revPath="/api/trabalho/revisoes/"+inv.at("/revisao/id").asText();
        ObjectNode d=c.path("documento").deepCopy(); d.put("schemaVersao",11);
        var a=d.withObject("/contextoAmbiental");a.putObject("personalizacaoProducao").put("ativo",false).putArray("campos").add("fracaoMateriaSecaManual");
        a.putObject("personalizacaoNitrogenio").put("ativo",false).putArray("campos");
        a.set("fracaoMateriaSecaManual",medida("","%"));a.set("fracaoMateriaSecaNecessaria",medida("0.5","fracao"));a.set("fracaoAreaRenovadaAnualmente",medida("","fracao"));
        var saved=putOk(path+"/documento",token,Map.of("documento",d,"sessaoEdicao",UUID.randomUUID(),"versaoEsperada",2,"chaveIdempotente",UUID.randomUUID()));
        var rev=getOk(revPath,token);ObjectNode contexto=rev.path("contexto").deepCopy();contexto.withObject("/solo/personalizacao").put("ativo",false);contexto.withObject("/solo/personalizacaoNitrogenio").put("ativo",false);
        // Fixture de Revisão oficial histórica; a cópia e todas as observações usam HTTP.
        banco.update("update revisoes set contexto=?, estado='FINALIZADA', rascunho_do_inventario=null where id=?",contexto.toString(),UUID.fromString(inv.at("/revisao/id").asText()));
        banco.update("update inventarios set revisao_oficial_id=?,rascunho_ativo_id=null where id=?",UUID.fromString(inv.at("/revisao/id").asText()),UUID.fromString(inv.path("id").asText()));
        var atual=getOk("/api/trabalho/inventarios/"+inv.path("id").asText(),token);
        var copy=postOk("/api/trabalho/inventarios/"+inv.path("id").asText()+"/revisoes",token,Map.of("origemRevisaoId",rev.path("id").asText(),"versaoEsperada",atual.path("versao").asLong(),"chaveIdempotente",UUID.randomUUID()));
        assertThat(copy.at("/revisao/contexto")).isEqualTo(contexto);
        var copied=getOk("/api/trabalho/revisoes/"+copy.at("/revisao/id").asText()+"/ciclos",token).path("ciclos").get(0);
        for(String campo:List.of("fracaoMateriaSecaManual","fracaoMateriaSecaNecessaria","fracaoAreaRenovadaAnualmente","origens"))assertThat(copied.at("/documento/contextoAmbiental/"+campo)).isEqualTo(saved.at("/documento/contextoAmbiental/"+campo));
        assertThat(copied.at("/documento/contextoAmbiental/personalizacaoNitrogenio/ativo").asBoolean()).isFalse();
        assertThat(copied.at("/documento/contextoAmbiental/personalizacaoNitrogenio/campos")).isEmpty();
        assertThat(copied.at("/documento/contextoAmbiental/personalizacaoProducao/ativo").asBoolean()).isFalse();
        assertThat(getOk("/api/trabalho/ciclos/"+copied.path("id").asText()+"/resultados",token)).isEmpty();
        assertThat(getOk(revPath,token).path("contexto")).isEqualTo(contexto);
    }
    private JsonNode ciclo(String token, JsonNode inventario) throws Exception {
        String revisao = inventario.path("revisao").path("id").asText();
        var ciclo = postOk("/api/trabalho/revisoes/" + revisao + "/ciclos", token, Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var culturas = inventario.path("revisao").path("contexto").path("catalogos").path("culturas").path("dados");
        String cultura = java.util.stream.StreamSupport.stream(culturas.spliterator(), false)
                .filter(c -> "MAIZE".equals(c.path("perfil_fcr").asText())).findFirst().orElseThrow().path("codigo").asText();
        ObjectNode documento = ciclo.path("documento").deepCopy();
        documento.put("schemaVersao", 10).put("nome", "Milho").put("culturaCodigo", cultura).put("dataInicial", "2026-01-01").put("dataFinal", "2026-06-30");
        documento.set("area", medida("2", "ha")); documento.set("producao", medida("6", "t"));
        var ambiente = documento.putObject("contextoAmbiental").put("baseProducao", "MASSA_FRESCA").put("tipoResiduoQueimado", "MAIZE_RESIDUES").put("tipoSoloOrganico", "SELECT");
        var origens = ambiente.putObject("origens").put("baseProducao", "Pesagem da produção fresca").put("tipoResiduoQueimado", "Registro da operação de queima").put("tipoSoloOrganico", "Laudo: solo mineral");
        dado(ambiente, origens, "irrigacaoMmAno", "0", "mm/ano"); dado(ambiente, origens, "profundidadeRaizM", "1", "m");
        dado(ambiente, origens, "nitrogenioAbsorvidoCulturaKgNHa", "60", "kg N/ha");
        dado(ambiente, origens, "nitrogenioPastejoCppKgN", "0", "kg N"); dado(ambiente, origens, "nitrogenioPastejoSoKgN", "0", "kg N");
        dado(ambiente, origens, "fracaoResiduosRemovida", "0", "fracao"); dado(ambiente, origens, "areaQueimadaHa", "0.5", "ha");
        dado(ambiente, origens, "fracaoAreaRenovadaAnualmente", "1", "fracao"); dado(ambiente, origens, "perdaCarbonoSoloTC", "0", "t C");
        dado(ambiente, origens, "relacaoCnMateriaOrganicaSolo", "15", "C/N"); dado(ambiente, origens, "areaSoloOrganicoHa", "0", "ha");
        var etapa = documento.putArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "FERTILIZACAO_BASE").put("nome", "Adubação").put("declaracao", "INFORMADO");
        etapa.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
        var entradas = etapa.putArray("entradas");
        var mineral = entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Urea").put("tipo", "FERTILIZANTE_MINERAL").put("declaracao", "INFORMADO");
        mineral.set("quantidade", medida("100", "kg/ha")); mineral.putObject("mineral").put("grupo", "UREA");
        var vinhaca = entradas.addObject().put("id", UUID.randomUUID().toString()).put("produto", "Vinhaça").put("tipo", "VINHACA").put("declaracao", "INFORMADO");
        vinhaca.set("quantidade", medida("120", "m3/ha")); vinhaca.putObject("vinhaca").put("origemTeorN", "PADRAO_BR");
        var talhoes = inventario.path("revisao").path("contexto").path("talhoes");
        if (!talhoes.isEmpty()) {
            var ids = documento.putArray("talhaoIds");
            var areas = documento.putArray("areasTalhoes");
            var parcelas = documento.putObject("producaoTerritorial").put("modo", "DISTRIBUIDA").putArray("parcelas");
            documento.set("producao", medida("", "t"));
            ambiente.set("areaQueimadaHa", medida("0", "ha"));
            var recortes = etapa.putArray("recortes");
            for (var talhao : talhoes) {
                String id = talhao.path("id").asText();
                ids.add(id);
                areas.addObject().put("talhaoId", id).set("area", medida("1", "ha"));
                parcelas.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("quantidade", medida("3", "t"));
                var copia = entradas.deepCopy();
                copia.forEach(e -> ((ObjectNode) e).put("id", UUID.randomUUID().toString()));
                recortes.addObject().put("talhaoId", id).put("declaracao", "INFORMADO").set("entradas", copia);
            }
            etapa.putObject("fonte").put("modo", "DISTRIBUIDA").set("talhaoIds", ids.deepCopy());
            etapa.putArray("entradas");
            // Esta etapa não emite N e não pode duplicar o solo/FCR dos recortes.
            var plantio = documento.withArray("etapas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "PLANTIO").put("nome", "Sementes").put("declaracao", "INFORMADO");
            plantio.putObject("fonte").put("modo", "CONSOLIDADA").putArray("talhaoIds");
            plantio.putArray("entradas").addObject().put("id", UUID.randomUUID().toString()).put("tipo", "SEMENTE").put("produto", "Milho").put("declaracao", "INFORMADO").set("quantidade", medida("20", "kg/ha"));
        }
        return putOk("/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento", token,
                Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }

    private JsonNode inventario(String token, boolean clima) throws Exception {
        return inventario(token, clima, false);
    }
    private JsonNode inventario(String token, boolean clima, boolean territorial) throws Exception {
        var projeto = postOk("/api/trabalho/projetos", token, Map.of("nome", "Oráculos", "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
        var fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token,
                Map.of("nome", "Oráculos", "areaTotal", "10", "areaProdutiva", "10", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", territorial ? List.of(Map.of("nome", "Norte", "area", "5"), Map.of("nome", "Sul", "area", "5")) : List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var comando = new HashMap<String, Object>(Map.of("nome", "Safra", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", territorial ? "COM_TALHOES" : "SEM_TALHOES", "talhaoIds", fazenda.path("talhoes").findValuesAsText("id"), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        if (clima) comando.put("condicaoClimatica", "WARM");
        comando.put("precipitacao", Map.of("valor", "1000", "unidade", "mm/ano", "fonte", "Estação da fazenda"));
        comando.put("solo", Map.of("ph", "6.5", "fonte", "Laudo de solo", "teorArgilaPercentual", Map.of("valor", "30", "unidade", "%", "fonte", "Laudo de solo"),
                "carbonoOrganicoSolo", Map.of("valor", "30", "unidade", "t C/ha", "fonte", "Laudo de solo 0–30 cm")));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, comando);
    }
    private JsonNode medida(String valor, String unidade) { return objectMapper.valueToTree(Map.of("valor", valor, "unidade", unidade, "escala", 6)); }
    private void dado(ObjectNode ambiente, ObjectNode origens, String campo, String valor, String unidade) {
        ambiente.set(campo, medida(valor, unidade)); origens.put(campo, "Registro agrícola da safra");
    }
}
