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
    public CiclosService(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos, InventariosService inventarios, OcupacaoCiclos ocupacao) {
        this.jdbc = jdbc; this.json = json; this.comandos = comandos; this.inventarios = inventarios; this.ocupacao = ocupacao;
    }

    @Transactional
    public Ciclo criar(UsuarioAutenticado usuario, UUID revisaoId, CiclosController.Comando comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CRIAR_CICLO/" + revisaoId, comando, Ciclo.class, () -> {
            var revisao = autorizarRevisao(usuario, revisaoId, true);
            conferirVersao(revisao.versao(), comando.versaoEsperada());
            UUID id = UUID.randomUUID();
            Integer numero = jdbc.queryForObject("select coalesce(max(numero), 0) + 1 from ciclos where revisao_id = ?", Integer.class, revisaoId);
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            jdbc.update("insert into ciclos (id, revisao_id, numero, estado, versao, criado_em, atualizado_em) values (?, ?, ?, 'RASCUNHO', 1, ?, ?)", id, revisaoId, numero, agora, agora);
            registrarDocumento(usuario, id, 1, DocumentoAgricola.vazio(), comando.chaveIdempotente());
            atualizarRevisao(revisaoId);
            Ciclo ciclo = ler(usuario, id, revisao);
            comandos.auditar(id, "CRIAR_CICLO", usuario.id(), 0, 1, ciclo);
            return ciclo;
        });
    }

    @Transactional
    public Listagem listar(UsuarioAutenticado usuario, UUID revisaoId) {
        var revisao = autorizarRevisao(usuario, revisaoId, false);
        var ids = jdbc.query("select id from ciclos where revisao_id = ? order by numero", (rs, linha) -> rs.getObject(1, UUID.class), revisaoId);
        return new Listagem(revisao.versao(), ids.stream().map(id -> ler(usuario, id, revisao)).toList());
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
            DocumentoAgricola documento = DocumentoAgricola.ler(json, comando.documento());
            if (documento.schemaVersao() < anterior.documento().schemaVersao()) throw conflito("Não é permitido retroceder o schema do Documento.");
            if (documento.schemaVersao() != anterior.documento().schemaVersao())
                comandos.auditar(id, "MIGRAR_DOCUMENTO", usuario.id(), anterior.versao(), anterior.versao() + 1,
                        Map.of("schemaAnterior", anterior.documento().schemaVersao(), "schemaPosterior", documento.schemaVersao()));
            persistir(usuario, anterior, documento, comando.sessaoEdicao(), "SALVAR_CICLO");
            return ler(usuario, id, revisao);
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
            var etapa = origem.documento().etapas().stream().filter(e -> e.id().equals(comando.etapaId())).findFirst()
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Etapa de origem não encontrada."));
            var entradas = etapa.entradas().stream().map(CiclosService::copiarEntrada).toList();
            var recortes = etapa.recortes() == null ? null : etapa.recortes().stream().map(r -> new DocumentoAgricola.RecorteEtapa(r.talhaoId(), r.declaracao(),
                    r.entradas().stream().map(CiclosService::copiarEntrada).toList())).toList();
            List<DocumentoAgricola.Etapa> etapas = new ArrayList<>(destino.documento().etapas());
            etapas.add(new DocumentoAgricola.Etapa(UUID.randomUUID(), etapa.tipo(), etapa.nome(), etapa.declaracao(), etapa.fonte(), entradas, recortes, etapa.solo()));
            var atual = destino.documento();
            var documento = new DocumentoAgricola(Math.max(atual.schemaVersao(), origem.documento().schemaVersao()), atual.nome(), atual.culturaCodigo(), atual.dataInicial(), atual.dataFinal(), atual.area(), atual.producao(), atual.talhaoIds(), etapas, atual.areasTalhoes(), atual.producaoTerritorial(), atual.ocupacoes(), atual.contextoAmbiental(), atual.contextoCarbono(), atual.queima(), atual.erosao(), atual.metais(), atual.operacoes(), atual.residuosSolidos());
            DocumentoAgricola.ler(json, json.valueToTree(documento));
            persistir(usuario, destino, documento, comando.chaveIdempotente(), "COPIAR_ETAPA");
            return ler(usuario, destinoId, destinoRevisao);
        });
    }

    @Transactional
    public PontoRetomada retomar(UsuarioAutenticado usuario, UUID id, CiclosController.Retomar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "RETOMAR_CICLO/" + id, comando, PontoRetomada.class, () -> {
            var revisao = revisaoDoCiclo(usuario, id, true);
            Ciclo ciclo = ler(usuario, id, revisao);
            if (!"RASCUNHO".equals(ciclo.estado())) throw conflito("O Ciclo é somente leitura.");
            Set<String> secoes = new HashSet<>(List.of("CULTURA", "PRODUCAO", "ETAPAS", "QUEIMA", "OPERACOES", "RESIDUOS"));
            ciclo.documento().etapas().forEach(etapa -> secoes.add("ETAPA:" + etapa.id()));
            if (!secoes.contains(comando.subsecao())) throw new ApiException(HttpStatus.BAD_REQUEST, "Subseção não pertence ao Ciclo.");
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
        if (encontrados.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Ciclo não encontrado.");
        return autorizarRevisao(usuario, encontrados.get(0), editar);
    }

    InventariosService.Revisao autorizarRevisao(UsuarioAutenticado usuario, UUID id, boolean editar) {
        var encontrados = jdbc.query("select inventario_id from revisoes where id = ?", (rs, linha) -> rs.getObject(1, UUID.class), id);
        if (encontrados.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Revisão não encontrada.");
        var inventario = inventarios.obter(usuario, encontrados.get(0));
        if (!inventario.revisao().id().equals(id)) throw new ApiException(HttpStatus.NOT_FOUND, "Revisão não está disponível nesta avaliação.");
        if (editar) {
            Boolean fazendaOuProjetoArquivados = jdbc.queryForObject("select (f.arquivado or p.arquivado) from fazendas_trabalho f join projetos p on p.id = f.projeto_id where f.id = ?", Boolean.class, inventario.fazendaId());
            if (inventario.arquivado() || Boolean.TRUE.equals(fazendaOuProjetoArquivados) || !id.equals(inventario.rascunhoAtivoId()) || !"RASCUNHO".equals(inventario.revisao().estado()))
                throw conflito("Este Inventário é somente leitura.");
        }
        return inventario.revisao();
    }

    private Ciclo ler(UsuarioAutenticado usuario, UUID id, InventariosService.Revisao revisao) {
        return jdbc.queryForObject("select c.*, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.id = ?", (rs, linha) -> {
            try {
                DocumentoAgricola documento = json.readValue(rs.getString("documento"), DocumentoAgricola.class);
                var pendencias = new ArrayList<>(documento.pendencias(revisao));
                if (!"DESCARTADO".equals(rs.getString("estado"))) pendencias.addAll(ocupacao.pendencias(id, rs.getInt("numero"), documento, revisao));
                var distribuicao = "SEM_TALHOES".equals(revisao.modoTerritorial())
                        ? new Aplicabilidade("NAO_APLICAVEL", "O Inventário foi preparado sem Talhões.")
                        : new Aplicabilidade("APLICAVEL", "O Inventário foi preparado com Talhões.");
                return new Ciclo(id, revisao.id(), rs.getInt("numero"), rs.getString("estado"), rs.getLong("versao"), documento,
                        pendencias, ponto(usuario, id, documento, pendencias), distribuicao, documento.producaoTotal(), OverviewCiclo.derivar(documento, pendencias, revisao));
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

    private static DocumentoAgricola.Entrada copiarEntrada(DocumentoAgricola.Entrada entrada) {
        return new DocumentoAgricola.Entrada(UUID.randomUUID(), entrada.produto(), entrada.tipo(), entrada.quantidade(), entrada.declaracao(), entrada.mineral(), entrada.esterco(), entrada.vinhaca(), entrada.co2Fossil(), entrada.metais(),
                entrada.pestLci() == null ? null : entrada.pestLci().stream().map(PestLciAgricola::copiar).toList());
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
    Ciclo concluir(UsuarioAutenticado usuario, Ciclo ciclo, InventariosService.Revisao revisao) {
        jdbc.update("update ciclos set estado = 'CONCLUIDO', versao = versao + 1, atualizado_em = ? where id = ?", OffsetDateTime.now(ZoneOffset.UTC), ciclo.id());
        atualizarRevisao(ciclo.revisaoId());
        return ler(usuario, ciclo.id(), revisao);
    }
    private void conferirEditavel(Ciclo ciclo, long esperada) {
        if (!"RASCUNHO".equals(ciclo.estado())) throw conflito("O Ciclo é somente leitura.");
        conferirVersao(ciclo.versao(), esperada);
    }
    private static void conferirVersao(long atual, long esperada) {
        if (atual != esperada) throw conflito("Há alterações no servidor. Compare as versões antes de continuar.");
    }
    private static ApiException conflito(String mensagem) { return new ApiException(HttpStatus.CONFLICT, mensagem); }
    public record PontoRetomada(String subsecao, long versao) { }
    public record Aplicabilidade(String situacao, String motivo) { }
    public record Ciclo(UUID id, UUID revisaoId, int numero, String estado, long versao, DocumentoAgricola documento,
                         List<DocumentoAgricola.Pendencia> pendencias, PontoRetomada pontoRetomada, Aplicabilidade distribuicaoTerritorial,
                         DocumentoAgricola.Medida producaoTotal, List<OverviewCiclo.Etapa> overviewEtapas) { }
    public record Listagem(long revisaoVersao, List<Ciclo> ciclos) { }
}
