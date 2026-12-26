package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class CiclosService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ComandosTrabalho comandos;
    private final InventariosService inventarios;
    private final OcupacaoCiclos ocupacao;
    private final LoteCalculo lotes;
    public CiclosService(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos, InventariosService inventarios, OcupacaoCiclos ocupacao, LoteCalculo lotes) {
        this.lotes = lotes;
        this.jdbc = jdbc; this.json = json; this.comandos = comandos; this.inventarios = inventarios; this.ocupacao = ocupacao;
    }

    @Transactional
    public Ciclo criar(UsuarioAutenticado usuario, UUID revisaoId, CiclosController.Criar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CRIAR_CICLO/" + revisaoId, comando, Ciclo.class, () -> {
            var revisao = autorizarRevisao(usuario, revisaoId, true);
            conferirVersao(revisao.versao(), comando.versaoEsperada());
            var documento = prepararNovoDocumento(usuario, revisao, comando);
            UUID id = UUID.randomUUID();
            Integer numero = jdbc.queryForObject("select coalesce(max(numero), 0) + 1 from ciclos where revisao_id = ?", Integer.class, revisaoId);
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            jdbc.update("insert into ciclos (id, revisao_id, numero, estado, versao, criado_em, atualizado_em) values (?, ?, ?, 'RASCUNHO', 1, ?, ?)", id, revisaoId, numero, agora, agora);
            registrarDocumento(usuario, id, 1, documento, comando.chaveIdempotente());
            atualizarRevisao(revisaoId);
            Ciclo ciclo = atualizarAposEdicao(usuario, revisao, id, comando.chaveIdempotente(), documento.safra() != null);
            comandos.auditar(id, "CRIAR_CICLO", usuario.id(), 0, 1, ciclo);
            return ciclo;
        });
    }

    private DocumentoAgricola prepararNovoDocumento(UsuarioAutenticado usuario, InventariosService.Revisao revisao, CiclosController.Criar comando) {
        UUID talhaoId = comando.talhaoId();
        var estacao = comando.estacao();
        // Mantém o comando original para consumidores legados e para inventários sem talhões.
        if (talhaoId == null && estacao == null && comando.escolhaSafra() == null) return DocumentoAgricola.vazio();
        if (talhaoId == null || estacao == null || !"COM_TALHOES".equals(revisao.modoTerritorial()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Escolha um Talhão desta Revisão e uma estação para iniciar o Ciclo.");
        for (var talhao : revisao.contexto().path("talhoes")) {
            if (!talhaoId.toString().equals(talhao.path("id").asText())) continue;
            var novo = DocumentoAgricola.iniciarSafra(estacao, talhaoId, talhao.path("nome").asText(), talhao.path("area").asText());
            var preferencia = preferenciasSafra(revisao.id(), usuario.id()).get(estacao);
            var escolha = comando.escolhaSafra() != null ? comando.escolhaSafra() : preferencia;
            var origem = conferirSafra(revisao.id(), talhaoId, estacao, escolha);
            if (origem == null) {
                if (comando.escolhaSafra() == null) return novo;
                throw conflito("O Ciclo de origem não está disponível nesta estação. Recarregue os Ciclos.");
            }
            if (comando.escolhaSafra() != null) {
                if (preferencia == null)
                    jdbc.update("insert into preferencias_safra (revisao_id, assistente_id, estacao, ciclo_id, reutilizar) values (?, ?, ?, ?, ?)",
                            revisao.id(), usuario.id(), estacao.name(), escolha.cicloId(), escolha.reutilizar());
                else
                    jdbc.update("update preferencias_safra set ciclo_id = ?, reutilizar = ? where revisao_id = ? and assistente_id = ? and estacao = ?",
                            escolha.cicloId(), escolha.reutilizar(), revisao.id(), usuario.id(), estacao.name());
            }
            return escolha.reutilizar() ? CopiaSafra.copiar(json, origem, novo) : novo;
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "O Talhão escolhido não faz parte desta Revisão.");
    }

    // A mesma consulta confere a vaga do destino e restringe a origem à Revisão e à estação atuais.
    private DocumentoAgricola conferirSafra(UUID revisao, UUID talhao, DocumentoAgricola.Estacao estacao,
                                           CiclosController.EscolhaSafra escolha) {
        return jdbc.query("""
                select c.id, c.estado, d.documento from ciclos c
                join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao
                where c.revisao_id = ?
                """, rs -> {
            DocumentoAgricola origem = null;
            while (rs.next()) {
                var documento = lerDocumentoOriginal(rs.getString("documento"));
                if (!estacao.name().equals(documento.at("/safra/estacao").asText())) continue;
                if (talhao.toString().equals(documento.at("/talhaoIds/0").asText()))
                    throw conflito("Este Talhão já tem um Ciclo nesta estação. Volte ao card do Talhão para consultá-lo.");
                if (escolha != null && escolha.cicloId().equals(rs.getObject("id", UUID.class)) && !"DESCARTADO".equals(rs.getString("estado")))
                    origem = DocumentoAgricola.ler(json, documento);
            }
            return origem != null && origem.temDadosDeSafra() ? origem : null;
        }, revisao);
    }

    @Transactional
    public Listagem listar(UsuarioAutenticado usuario, UUID revisaoId) {
        var revisao = autorizarRevisao(usuario, revisaoId, false);
        var ids = jdbc.query("select id from ciclos where revisao_id = ? order by numero", (rs, linha) -> rs.getObject(1, UUID.class), revisaoId);
        var ciclos = ids.stream().map(id -> ler(usuario, id, revisao)).toList();
        var modelos = new EnumMap<DocumentoAgricola.Estacao, ModeloSafra>(DocumentoAgricola.Estacao.class);
        if ("COM_TALHOES".equals(revisao.modoTerritorial())) {
            var preferencias = preferenciasSafra(revisaoId, usuario.id());
            for (var ciclo : ciclos) {
                if ("DESCARTADO".equals(ciclo.estado()) || !ciclo.documento().temDadosDeSafra()) continue;
                var estacao = ciclo.documento().safra().estacao();
                var escolha = preferencias.get(estacao);
                if (escolha != null && !escolha.reutilizar()) continue;
                if (escolha != null && escolha.cicloId().equals(ciclo.id()))
                    modelos.put(estacao, new ModeloSafra(ciclo.id(), true));
                else modelos.putIfAbsent(estacao, new ModeloSafra(ciclo.id(), false));
            }
        }
        return new Listagem(revisao.versao(), ciclos, modelos);
    }

    private Map<DocumentoAgricola.Estacao, CiclosController.EscolhaSafra> preferenciasSafra(UUID revisao, UUID assistente) {
        var preferencias = new EnumMap<DocumentoAgricola.Estacao, CiclosController.EscolhaSafra>(DocumentoAgricola.Estacao.class);
        jdbc.query("select estacao, ciclo_id, reutilizar from preferencias_safra where revisao_id = ? and assistente_id = ?",
                rs -> { preferencias.put(DocumentoAgricola.Estacao.valueOf(rs.getString(1)),
                        new CiclosController.EscolhaSafra(rs.getObject(2, UUID.class), rs.getBoolean(3))); }, revisao, assistente);
        return preferencias;
    }

    @Transactional
    public Ciclo obter(UsuarioAutenticado usuario, UUID id) {
        var revisao = revisaoDoCiclo(usuario, id, false);
        Ciclo ciclo = ler(usuario, id, revisao);
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_CICLO", usuario.id(), ciclo.versao(), ciclo.versao(), Map.of());
        return ciclo;
    }

    @Transactional
    public Ciclo salvar(UsuarioAutenticado usuario, UUID id, CiclosController.Salvar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "SALVAR_CICLO/" + id, comando, Ciclo.class, () -> {
            var revisao = revisaoDoCiclo(usuario, id, true);
            Ciclo anterior = ler(usuario, id, revisao);
            conferirEditavel(anterior, comando.versaoEsperada());
            if (anterior.documento().contextoAmbiental() != null && anterior.documento().contextoAmbiental().personalizacaoProducao() != null
                    && !comando.documento().at("/contextoAmbiental/personalizacaoProducao").isObject())
                throw conflito("Este Ciclo já preserva a seleção dos fatores de produção. Recarregue o preenchimento atual antes de salvar.");
            if (anterior.documento().contextoAmbiental() != null && anterior.documento().contextoAmbiental().personalizacaoNitrogenio() != null
                    && !comando.documento().at("/contextoAmbiental/personalizacaoNitrogenio").isObject())
                throw conflito("Este Ciclo já preserva os fatores de nitrogênio. Recarregue antes de salvar.");
            for (var etapa : anterior.documento().etapas()) if (etapa.solo() != null && etapa.solo().phNecessario() != null)
                for (var nova : comando.documento().path("etapas")) if (etapa.id().toString().equals(nova.path("id").asText()) && !nova.path("solo").has("phNecessario"))
                    throw conflito("Este Ciclo preserva o pH necessário separado dos ajustes. Recarregue o preenchimento atual antes de salvar.");
            DocumentoAgricola documento = DocumentoAgricola.ler(json, comando.documento());
            var etapasLegadas = documento.etapasLegadas();
            if (!etapasLegadas.isEmpty() && !anterior.documento().etapasLegadas().entrySet().containsAll(etapasLegadas.entrySet()))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Não é possível adicionar as etapas Colheita ou Transporte interno. Selecione outra etapa.");
            var legados = documento.insumosLegados();
            if (!legados.isEmpty() && !anterior.documento().insumosLegados().entrySet().containsAll(legados.entrySet()))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Não é possível cadastrar energia, embalagens, combustíveis ou operações como insumos. Selecione outro tipo de entrada.");
            if (documento.operacoes() != null && !documento.operacoes().equals(anterior.documento().operacoes()))
                throw new ApiException(HttpStatus.BAD_REQUEST, "O cadastro de operações agrícolas está desativado.");
            var safraAnterior = anterior.documento().safra();
            if (safraAnterior == null ? documento.safra() != null : documento.safra() == null
                    || safraAnterior.estacao() != documento.safra().estacao()
                    || !anterior.documento().talhaoIds().equals(documento.talhaoIds())
                    || !anterior.documento().nome().equals(documento.nome()))
                throw conflito("O Talhão, a estação e o nome automático são definidos ao iniciar o Ciclo.");
            if (FatoresAplicacoes.perdeControle(anterior.documento(), documento))
                throw conflito("Este Ciclo já preserva os fatores personalizados da vinhaça. Recarregue o preenchimento atual antes de salvar.");

            if (anterior.documento().erosao() != null && (anterior.documento().erosao().temPersonalizacao() || anterior.documento().erosao().temDadosNecessarios())
                    && (!comando.documento().has("erosao") || anterior.documento().erosao().perdeControle(documento.erosao())))
                throw conflito("Este Ciclo já preserva fatores personalizados de erosão. Reabra o preenchimento atual para manter a seleção e os ajustes guardados.");
            if (documento.schemaVersao() < anterior.documento().schemaVersao() && (documento.schemaVersao() < 10
                    || anterior.documento().etapas().stream().anyMatch(e -> e.solo() != null && e.solo().personalizacao() != null)
                    || anterior.documento().erosao() != null && (anterior.documento().erosao().temPersonalizacao() || anterior.documento().erosao().temDadosNecessarios())))
                throw conflito("Este Ciclo já usa um formulário mais recente. Abra o preenchimento atual para continuar sem perder os dados novos.");
            if (documento.schemaVersao() != anterior.documento().schemaVersao())
                comandos.auditar(id, "MIGRAR_DOCUMENTO", usuario.id(), anterior.versao(), anterior.versao() + 1,
                        Map.of("schemaAnterior", anterior.documento().schemaVersao(), "schemaPosterior", documento.schemaVersao()));
            persistir(usuario, anterior, documento, comando.sessaoEdicao(), "SALVAR_CICLO");
            return atualizarAposEdicao(usuario, revisao, id, comando.chaveIdempotente(), mudouOcupacao(anterior.documento(), documento));
        });
    }

    @Transactional
    public Ciclo copiar(UsuarioAutenticado usuario, UUID destinoId, CiclosController.Copiar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "COPIAR_ETAPA/" + destinoId, comando, Ciclo.class, () -> {
            var origemRevisao = revisaoDoCiclo(usuario, comando.origemCicloId(), false);
            Ciclo origem = ler(usuario, comando.origemCicloId(), origemRevisao);
            conferirVersao(origem.versao(), comando.origemVersaoEsperada());
            var destinoRevisao = revisaoDoCiclo(usuario, destinoId, true);
            Ciclo destino = ler(usuario, destinoId, destinoRevisao);
            conferirEditavel(destino, comando.versaoEsperada());
            var etapa = migrarDocumento(documentoOriginal(origem.id())).etapas().stream().filter(e -> e.id().equals(comando.etapaId())).findFirst()
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos a etapa que você deseja copiar. Confira as etapas do Ciclo de origem antes de tentar novamente."));
            if (etapa.tipoRetirado())
                throw new ApiException(HttpStatus.BAD_REQUEST, "Não é possível copiar as etapas Colheita ou Transporte interno. Selecione outra etapa.");
            var atual = destino.documento();
            var fonte = etapa.fonte();
            var entradas = DocumentoAgricola.Entrada.copiarInsumos(etapa.entradas());
            var recortes = etapa.recortes() == null ? null : etapa.recortes().stream().map(r -> new DocumentoAgricola.RecorteEtapa(r.talhaoId(), r.declaracao(),
                    DocumentoAgricola.Entrada.copiarInsumos(r.entradas()))).toList();
            if (origem.documento().safra() != null && atual.safra() != null && fonte.modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA
                    && fonte.talhaoIds().equals(origem.documento().talhaoIds()) && recortes != null && recortes.size() == 1
                    && origem.documento().talhaoIds().contains(recortes.getFirst().talhaoId())) {
                var recorte = recortes.getFirst();
                fonte = new DocumentoAgricola.Fonte(fonte.modo(), atual.talhaoIds());
                recortes = List.of(new DocumentoAgricola.RecorteEtapa(atual.talhaoIds().getFirst(), recorte.declaracao(), recorte.entradas()));
            }
            List<DocumentoAgricola.Etapa> etapas = new ArrayList<>(destino.documento().etapas());
            etapas.add(new DocumentoAgricola.Etapa(UUID.randomUUID(), etapa.tipo(), etapa.nome(), etapa.declaracao(), fonte, entradas, recortes, etapa.solo()));
            var documento = new DocumentoAgricola(Math.max(11, atual.schemaVersao()), atual.nome(), atual.culturaCodigo(), atual.dataInicial(), atual.dataFinal(), atual.area(), atual.producao(), atual.talhaoIds(), etapas, atual.areasTalhoes(), atual.producaoTerritorial(), atual.ocupacoes(), atual.contextoAmbiental(), atual.contextoCarbono(), atual.queima(), atual.erosao(), atual.metais(), atual.operacoes(), atual.residuosSolidos(), atual.safra());
            DocumentoAgricola.ler(json, json.valueToTree(documento));
            persistir(usuario, destino, documento, comando.chaveIdempotente(), "COPIAR_ETAPA");
            return atualizarAposEdicao(usuario, destinoRevisao, destinoId, comando.chaveIdempotente(), false);
        });
    }

    @Transactional
    public PontoRetomada retomar(UsuarioAutenticado usuario, UUID id, CiclosController.Retomar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "RETOMAR_CICLO/" + id, comando, PontoRetomada.class, () -> {
            var revisao = revisaoDoCiclo(usuario, id, true);
            Ciclo ciclo = ler(usuario, id, revisao);
            if ("DESCARTADO".equals(ciclo.estado())) throw conflito("Este Ciclo está disponível somente para consulta. Confira sua situação e seu acesso antes de editar.");
            Set<String> secoes = new HashSet<>(List.of("CULTURA", "PRODUCAO", "ETAPAS", "QUEIMA", "OPERACOES", "RESIDUOS", "PARAMETROS", "CONCLUSAO"));
            List.of("PRODUCAO", "AGUA", "PASTEJO", "SOLO", "EROSAO", "METAIS", "LUC")
                    .forEach(grupo -> secoes.add("PARAMETROS:" + grupo));
            ciclo.documento().etapas().forEach(etapa -> secoes.add("ETAPA:" + etapa.id()));
            if (!secoes.contains(comando.subsecao())) throw new ApiException(HttpStatus.BAD_REQUEST, "Esta seção não está disponível neste Ciclo. Escolha uma seção do percurso de preenchimento.");
            PontoRetomada atual = ciclo.pontoRetomada();
            conferirVersao(atual.versao(), comando.versaoEsperada());
            long versao = atual.versao() + 1;
            if (atual.versao() == 0) jdbc.update("insert into pontos_retomada (ciclo_id, assistente_id, subsecao, versao) values (?, ?, ?, ?)", id, usuario.id(), comando.subsecao(), versao);
            else jdbc.update("update pontos_retomada set subsecao = ?, versao = ? where ciclo_id = ? and assistente_id = ?", comando.subsecao(), versao, id, usuario.id());
            var resultado = new PontoRetomada(comando.subsecao(), versao);
            comandos.auditar(id, "PONTO_RETOMADA", usuario.id(), atual.versao(), versao, resultado);
            return resultado;
        });
    }

    InventariosService.Revisao revisaoDoCiclo(UsuarioAutenticado usuario, UUID id, boolean editar) {
        var encontrados = jdbc.query("select revisao_id from ciclos where id = ?", (rs, linha) -> rs.getObject(1, UUID.class), id);
        if (encontrados.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este Ciclo. Volte ao Inventário e confira a lista de Ciclos.");
        return autorizarRevisao(usuario, encontrados.get(0), editar);
    }

    InventariosService.Revisao autorizarRevisao(UsuarioAutenticado usuario, UUID id, boolean editar) {
        var revisao = inventarios.autorizarRevisao(usuario, id);
        if (editar) {
            var inventario = inventarios.obter(usuario, revisao.inventarioId());
            if (inventario.bloqueadoParaEdicao() || !id.equals(inventario.rascunhoAtivoId()) || !"RASCUNHO".equals(revisao.estado()))
                throw conflito("Este Inventário está disponível somente para consulta. Confira se ele está arquivado e se a Revisão permite edição.");
        }
        return revisao;
    }

    List<UUID> invariantesRompidos(UsuarioAutenticado usuario, InventariosService.Revisao revisao) {
        return jdbc.query("select id from ciclos where revisao_id = ? and estado = 'CONCLUIDO'", (rs, n) -> rs.getObject(1, UUID.class), revisao.id())
                .stream().filter(id -> !ler(usuario, id, revisao).pendencias().isEmpty()).toList();
    }
    private Ciclo ler(UsuarioAutenticado usuario, UUID id, InventariosService.Revisao revisao) {
        return jdbc.queryForObject("select c.*, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.id = ?", (rs, linha) -> {
            try {
                DocumentoAgricola documento = json.readValue(rs.getString("documento"), DocumentoAgricola.class);
                var ativo = documento.paraCalculo();
                var pendencias = new ArrayList<>(ativo.pendencias(revisao));
                if (!"DESCARTADO".equals(rs.getString("estado"))) pendencias.addAll(ocupacao.pendencias(id, rs.getInt("numero"), documento, revisao));
                var distribuicao = "SEM_TALHOES".equals(revisao.modoTerritorial())
                        ? new Aplicabilidade("NAO_APLICAVEL", "O Inventário foi preparado sem Talhões.")
                        : new Aplicabilidade("APLICAVEL", "O Inventário foi preparado com Talhões.");
                return new Ciclo(id, revisao.id(), rs.getInt("numero"), rs.getString("estado"), rs.getLong("versao"), documento,
                        pendencias, ponto(usuario, id, documento, pendencias), distribuicao, documento.producaoTotal(),
                        OverviewCiclo.derivar(ativo, pendencias, revisao), rs.getObject("origem_id", UUID.class),
                        IrrigacaoInsumos.resolver(ativo).ciclo());
            } catch (java.io.IOException e) { throw new IllegalStateException("Documento persistido ilegível", e); }
        }, id);
    }

    private PontoRetomada ponto(UsuarioAutenticado usuario, UUID id, DocumentoAgricola documento, List<DocumentoAgricola.Pendencia> pendencias) {
        var pontos = jdbc.query("select subsecao, versao from pontos_retomada where ciclo_id = ? and assistente_id = ?",
                (rs, linha) -> new PontoRetomada(rs.getString(1), rs.getLong(2)), id, usuario.id());
        if (pontos.isEmpty()) {
            String campo = pendencias.isEmpty() ? "etapas" : pendencias.get(0).campo();
            String secao = "producao".equals(campo) ? "PRODUCAO" : campo.startsWith("residuosSolidos") ? "RESIDUOS" : campo.startsWith("queima") ? "QUEIMA" : "etapas".equals(campo) ? "ETAPAS"
                    : campo.startsWith("operacoes") ? "OPERACOES" : campo.startsWith("etapa:") ? "ETAPA:" + campo.substring(6).split("/", 2)[0] : "CULTURA";
            if (campo.startsWith("entrada:")) secao = documento.etapas().stream()
                    .filter(e -> java.util.stream.Stream.concat(e.entradas().stream(), e.recortes() == null ? java.util.stream.Stream.empty()
                            : e.recortes().stream().flatMap(r -> r.entradas().stream())).anyMatch(entrada -> campo.equals("entrada:" + entrada.id()) || campo.startsWith("entrada:" + entrada.id() + "/")))
                    .map(e -> "ETAPA:" + e.id()).findFirst().orElse("ETAPAS");
            return new PontoRetomada(secao, 0);
        }
        PontoRetomada ponto = pontos.get(0);
        if (ponto.subsecao().startsWith("ETAPA:") && documento.etapas().stream().noneMatch(e -> ("ETAPA:" + e.id()).equals(ponto.subsecao())))
            return new PontoRetomada("ETAPAS", ponto.versao());
        return ponto;
    }

    private void persistir(UsuarioAutenticado usuario, Ciclo anterior, DocumentoAgricola documento, UUID sessao, String acao) {
        long versao = anterior.versao() + 1;
        registrarDocumento(usuario, anterior.id(), versao, documento, sessao);
        jdbc.update("update ciclos set versao = ?, documento_versao = ?, atualizado_em = ? where id = ?", versao, versao, OffsetDateTime.now(ZoneOffset.UTC), anterior.id());
        atualizarRevisao(anterior.revisaoId());
        comandos.auditar(anterior.id(), acao, usuario.id(), anterior.versao(), versao, Map.of("sessaoEdicao", sessao, "documento", documento));
    }

    private void registrarDocumento(UsuarioAutenticado usuario, UUID id, long versao, DocumentoAgricola documento, UUID sessao) {
        try {
            jdbc.update("insert into documentos_ciclo (ciclo_id, versao, schema_versao, documento, autor_id, sessao_edicao, criado_em) values (?, ?, ?, ?, ?, ?, ?)",
                    id, versao, documento.schemaVersao(), json.writeValueAsString(documento), usuario.id(), sessao, OffsetDateTime.now(ZoneOffset.UTC));
        } catch (java.io.IOException e) { throw new IllegalStateException("Não foi possível salvar o Documento", e); }
    }
    private void atualizarRevisao(UUID id) { jdbc.update("update revisoes set versao = versao + 1, atualizado_em = ? where id = ?", OffsetDateTime.now(ZoneOffset.UTC), id); }
    // Um documento salvo e seus cálculos compartilham versão, recibo e transação.
    // Mudanças de área/ocupação podem invalidar ou liberar também outro ciclo.
    private static boolean mudouOcupacao(DocumentoAgricola antes, DocumentoAgricola depois) {
        return !Objects.equals(antes.dataInicial(), depois.dataInicial()) || !Objects.equals(antes.dataFinal(), depois.dataFinal())
                || !Objects.equals(antes.area(), depois.area()) || !Objects.equals(antes.areasTalhoes(), depois.areasTalhoes())
                || !Objects.equals(antes.talhaoIds(), depois.talhaoIds()) || !Objects.equals(antes.ocupacoes(), depois.ocupacoes());
    }

    private Ciclo atualizarAposEdicao(UsuarioAutenticado usuario, InventariosService.Revisao revisao, UUID id,
                                      UUID chave, boolean conferirPares) {
        var salvo = ler(usuario, id, revisao);
        boolean mudou = atualizarCalculos(usuario, revisao, salvo, chave, true);
        if (conferirPares) {
            for (var par : ativos(revisao.id())) {
                if (par.equals(id)) continue;
                var outro = ler(usuario, par, revisao);
                if (outro.pendencias().isEmpty() != "CONCLUIDO".equals(outro.estado()))
                    atualizarCalculos(usuario, revisao, outro, chave, false);
            }
        }
        return mudou ? ler(usuario, id, revisao) : salvo;
    }

    private List<UUID> ativos(UUID revisaoId) {
        return jdbc.query("select id from ciclos where revisao_id = ? and estado <> 'DESCARTADO' order by numero",
                (rs, n) -> rs.getObject(1, UUID.class), revisaoId);
    }

    private boolean atualizarCalculos(UsuarioAutenticado usuario, InventariosService.Revisao revisao, Ciclo ciclo,
                                      UUID chave, boolean jaVersionado) {
        if ("DESCARTADO".equals(ciclo.estado()) || ciclo.documento().schemaVersao() < 10) return false;
        long versao = jaVersionado ? ciclo.versao() : ciclo.versao() + 1;
        boolean valido = ciclo.pendencias().isEmpty();
        boolean calculou = valido && lotes.atualizar(usuario, ciclo, revisao, chave, versao);
        String estado = valido ? "CONCLUIDO" : "RASCUNHO";
        if (ciclo.estado().equals(estado) && !calculou) return false;
        jdbc.update("update ciclos set estado = ?, versao = ?, atualizado_em = CURRENT_TIMESTAMP where id = ?",
                estado, versao, ciclo.id());
        if (!calculou && !jaVersionado)
            comandos.auditar(ciclo.id(), "ATUALIZAR_SITUACAO_CICLO", usuario.id(), ciclo.versao(), versao,
                    Map.of("estadoAnterior", ciclo.estado(), "estadoPosterior", estado));
        return true;
    }

    /** Também cobre rascunhos anteriores à automação e versões novas dos motores. */
    @Transactional
    public long sincronizar(UsuarioAutenticado usuario, UUID id) {
        comandos.bloquearResponsavel(usuario);
        var revisao = autorizarRevisao(usuario, id, true);
        if (!atualizarRevisaoEditavel(usuario, revisao, UUID.randomUUID(), false)) return revisao.versao();
        atualizarRevisao(id);
        return revisao.versao() + 1;
    }

    boolean atualizarRevisaoEditavel(UsuarioAutenticado usuario, InventariosService.Revisao revisao,
                                      UUID chave, boolean novaCopia) {
        if (!"RASCUNHO".equals(revisao.estado())) throw conflito("Esta Revisão já está encerrada.");
        boolean mudou = false;
        for (UUID id : ativos(revisao.id()))
            mudou |= atualizarCalculos(usuario, revisao, ler(usuario, id, revisao), chave, novaCopia);
        return mudou;
    }

    @Transactional
    public Ciclo transicionar(UsuarioAutenticado usuario, UUID id, CiclosController.Comando comando, String acao, String destino) {
        return comandos.executar(usuario, comando.chaveIdempotente(), acao + "/" + id, comando, Ciclo.class, () -> {
            var revisao = revisaoDoCiclo(usuario, id, true);
            var ciclo = ler(usuario, id, revisao);
            conferirVersao(ciclo.versao(), comando.versaoEsperada());
            boolean descartado = "DESCARTADO".equals(ciclo.estado());
            if (descartado == "DESCARTADO".equals(destino))
                throw conflito("A situação do Ciclo mudou. Recarregue a lista antes de continuar.");
            jdbc.update("update ciclos set estado = ?, versao = versao + 1, atualizado_em = ? where id = ?", destino, OffsetDateTime.now(ZoneOffset.UTC), id);
            atualizarRevisao(ciclo.revisaoId());
            var atualizado = atualizarAposEdicao(usuario, revisao, id, comando.chaveIdempotente(), true);
            comandos.auditar(id, acao, usuario.id(), ciclo.versao(), atualizado.versao(), Map.of("estadoAnterior", ciclo.estado(), "estadoPosterior", atualizado.estado()));
            return atualizado;
        });
    }
    private void conferirEditavel(Ciclo ciclo, long esperada) {
        if ("DESCARTADO".equals(ciclo.estado())) throw conflito("Este Ciclo está disponível somente para consulta. Confira sua situação e seu acesso antes de editar.");
        conferirVersao(ciclo.versao(), esperada);
        if (ciclo.documento().schemaVersao() < 10) throw conflito("Este Ciclo usa um formulário anterior. Use Atualizar documento para editar os dados; a versão anterior ficará no histórico.");
    }
    @Transactional
    public Ciclo migrar(UsuarioAutenticado usuario, UUID id, CiclosController.Comando comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "MIGRAR_DOCUMENTO/" + id, comando, Ciclo.class, () -> {
            var revisao = revisaoDoCiclo(usuario, id, true);
            var ciclo = ler(usuario, id, revisao);
            conferirVersao(ciclo.versao(), comando.versaoEsperada());
            if ("DESCARTADO".equals(ciclo.estado()))
                throw conflito("Restaure o Ciclo antes de atualizar o formulário.");
            var migrado = migrarDocumento(documentoOriginal(ciclo.id()));
            if (json.valueToTree(migrado).equals(json.valueToTree(ciclo.documento()))) return ciclo;
            persistir(usuario, ciclo, migrado, comando.chaveIdempotente(), "MIGRAR_DOCUMENTO");
            return atualizarAposEdicao(usuario, revisao, id, comando.chaveIdempotente(), true);
        });
    }
    DocumentoAgricola migrarDocumento(com.fasterxml.jackson.databind.JsonNode original) {
        com.fasterxml.jackson.databind.node.ObjectNode documento = original.deepCopy();
        if (documento.path("schemaVersao").asInt() < 10) {
            documento.put("schemaVersao", 10);
            migrarQueimaLegada(documento);
        }
        if (documento.path("schemaVersao").asInt() < 11) {
            for (var etapa : documento.path("etapas")) if (etapa.path("solo").isObject())
                PersonalizacaoFatores.migrar((com.fasterxml.jackson.databind.node.ObjectNode) etapa.path("solo"), "ph", FatoresEfetivos.phEtapaIniciado(etapa.path("solo")));
            documento.put("schemaVersao", 11);
        }
        ErosaoAgricola.migrar(documento.path("erosao"));
        FatoresProducao.migrar(documento);
        FatoresAplicacoes.migrar(documento);
        FatoresSoloNitrogenio.migrarDocumento(documento);
        return DocumentoAgricola.ler(json, documento);
    }
    private com.fasterxml.jackson.databind.JsonNode documentoOriginal(UUID id) {
        String documento = jdbc.queryForObject("select d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.id = ?", String.class, id);
        return lerDocumentoOriginal(documento);
    }
    private com.fasterxml.jackson.databind.JsonNode lerDocumentoOriginal(String documento) {
        try { return json.readTree(documento); }
        catch (java.io.IOException e) { throw new IllegalStateException("Documento de origem ilegível", e); }
    }
    private void migrarQueimaLegada(com.fasterxml.jackson.databind.node.ObjectNode documento) {
        if (documento.hasNonNull("queima") || !documento.hasNonNull("contextoAmbiental")) return;
        var ambiente = (com.fasterxml.jackson.databind.node.ObjectNode) documento.path("contextoAmbiental");
        if (!ambiente.hasNonNull("areaQueimadaHa") && !ambiente.hasNonNull("tipoResiduoQueimado")) return;
        var origens = ambiente.withObject("/origens");
        String fonte = java.util.stream.Stream.of(origens.path("areaQueimadaHa").asText(""), origens.path("tipoResiduoQueimado").asText(""))
                .filter(s -> !s.isBlank()).distinct().collect(java.util.stream.Collectors.joining("; "));
        String area = ambiente.path("areaQueimadaHa").path("valor").asText("");
        boolean ausencia = false;
        try { ausencia = !area.isBlank() && new java.math.BigDecimal(area).signum() == 0 && !fonte.isBlank(); }
        catch (NumberFormatException incompleto) { /* Rascunhos incompletos continuam editáveis com pendência. */ }
        var queima = documento.putObject("queima").put("modo", "CONSOLIDADA");
        queima.putArray("recortes");
        var ocorrencia = queima.putObject("consolidada").put("id", UUID.randomUUID().toString())
                .put("declaracao", ausencia ? "NAO_OCORREU" : "INFORMADO").put("fonte", fonte);
        if (!ausencia) {
            if (ambiente.hasNonNull("areaQueimadaHa")) ocorrencia.set("areaQueimadaHa", ambiente.path("areaQueimadaHa"));
            String legado = ambiente.path("tipoResiduoQueimado").asText("");
            for (var tipo : com.agricycle.p03.emissoes.biomassaqueimada.TipoResiduoBiomassa.values())
                if (tipo.name().equalsIgnoreCase(legado) || tipo.rotulo().equalsIgnoreCase(legado)) ocorrencia.put("tipoResiduo", tipo.name());
            // Texto sem correspondência segura permanece no documento anterior e na auditoria;
            // o novo tipo fica pendente, sem inventar uma categoria.
            // Massa e categoria exigem decisão humana e permanecem nas pendências normais da ocorrência.
        }
        ambiente.remove(List.of("areaQueimadaHa", "tipoResiduoQueimado"));
        origens.remove(List.of("areaQueimadaHa", "tipoResiduoQueimado"));
    }
    private static void conferirVersao(long atual, long esperada) {
        if (atual != esperada) throw conflito("Há alterações no servidor. Compare as versões antes de continuar.");
    }
    private static ApiException conflito(String mensagem) { return new ApiException(HttpStatus.CONFLICT, mensagem); }
    public record PontoRetomada(String subsecao, long versao) { }
    public record Aplicabilidade(String situacao, String motivo) { }
    public record Ciclo(UUID id, UUID revisaoId, int numero, String estado, long versao, DocumentoAgricola documento,
                         List<DocumentoAgricola.Pendencia> pendencias, PontoRetomada pontoRetomada, Aplicabilidade distribuicaoTerritorial,
                         DocumentoAgricola.Medida producaoTotal, List<OverviewCiclo.Etapa> overviewEtapas, UUID origemId,
                         FatoresSoloNitrogenio.Decisao irrigacaoInsumos) { }
    public record ModeloSafra(UUID cicloId, boolean automatico) { }
    public record Listagem(long revisaoVersao, List<Ciclo> ciclos, Map<DocumentoAgricola.Estacao, ModeloSafra> modelosSafra) { }
}
