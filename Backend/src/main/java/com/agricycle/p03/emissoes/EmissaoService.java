package com.agricycle.p03.emissoes;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.operacoesagricolas.EntradaOperacoesAgricolasRequest;
import com.agricycle.p03.emissoes.pesticidaspestlci.EntradaPesticidasPestLciRequest;
import com.agricycle.p03.emissoes.residuossolidos.EntradaResiduosSolidosRequest;
import com.agricycle.p03.fazendas.Fazenda;
import com.agricycle.p03.talhoes.Talhao;
import com.agricycle.p03.talhoes.TalhaoService;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class EmissaoService {

    private final CadastroEmissaoRepository cadastroRepository;
    private final UsuarioRepository usuarioRepository;
    private final TalhaoService talhaoService;
    private final EmissaoWorkflow workflow;

    public EmissaoService(
            CadastroEmissaoRepository cadastroRepository,
            UsuarioRepository usuarioRepository,
            TalhaoService talhaoService,
            EmissaoWorkflow workflow
    ) {
        this.cadastroRepository = cadastroRepository;
        this.usuarioRepository = usuarioRepository;
        this.talhaoService = talhaoService;
        this.workflow = workflow;
    }

    @Transactional(readOnly = true)
    public List<CadastroEmissaoResponse> listar(UUID usuarioId) {
        return cadastroRepository.findAllByUsuarioIdAndStatusOrderByDataReferenciaDesc(usuarioId, StatusRegistro.ATIVO)
                .stream()
                .map(workflow::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CadastroEmissaoResponse buscar(UUID usuarioId, UUID cadastroId) {
        return workflow.toResponse(buscarCadastro(usuarioId, cadastroId));
    }

    @Transactional
    public CadastroEmissaoResponse criar(UUID usuarioId, UUID talhaoId, LocalDate dataReferencia) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Não encontramos esta conta. Volte à lista de usuários e confira o cadastro."));
        Talhao talhao = talhaoService.buscarDoUsuario(usuarioId, talhaoId);
        Fazenda fazenda = talhao.getFazenda();
        if (talhao.getStatus() != StatusRegistro.ATIVO || fazenda.getStatus() != StatusRegistro.ATIVO) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecione uma Fazenda e um Talhão ativos para iniciar o cálculo.");
        }
        CadastroEmissao cadastro = cadastroRepository.save(new CadastroEmissao(usuario, fazenda, talhao, dataReferencia));
        return workflow.toResponse(cadastro);
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaAmonia(UUID usuarioId, UUID cadastroId, EntradaAmoniaRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaAmonia(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaCarbonUptake(UUID usuarioId, UUID cadastroId, EntradaCarbonUptakeRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaCarbonUptake(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaCo2Fossil(UUID usuarioId, UUID cadastroId, EntradaCo2FossilRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaCo2Fossil(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaBiomassaQueimada(UUID usuarioId, UUID cadastroId, EntradaBiomassaQueimadaRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaBiomassaQueimada(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaFosforoAgua(UUID usuarioId, UUID cadastroId, EntradaFosforoAguaRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaFosforoAgua(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaLucBrluc(UUID usuarioId, UUID cadastroId, EntradaLucBrlucRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaLucBrluc(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaMetaisPesados(UUID usuarioId, UUID cadastroId, EntradaMetaisPesadosRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaMetaisPesados(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaN2OAr(UUID usuarioId, UUID cadastroId, EntradaN2OArRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaN2OAr(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaNitrateLeaching(UUID usuarioId, UUID cadastroId, EntradaNitrateLeachingRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaNitrateLeaching(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaNo2(UUID usuarioId, UUID cadastroId, EntradaNo2Request entrada) {
        return workflow.toResponse(workflow.salvarEntradaNo2(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaPesticidasPestLci(UUID usuarioId, UUID cadastroId, EntradaPesticidasPestLciRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaPesticidasPestLci(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaOperacoesAgricolas(UUID usuarioId, UUID cadastroId, EntradaOperacoesAgricolasRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaOperacoesAgricolas(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntradaResiduosSolidos(UUID usuarioId, UUID cadastroId, EntradaResiduosSolidosRequest entrada) {
        return workflow.toResponse(workflow.salvarEntradaResiduosSolidos(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarEntrada(UUID usuarioId, UUID cadastroId, TipoCalculoEmissao tipoCalculo, JsonNode entrada) {
        return workflow.toResponse(workflow.salvarEntrada(buscarCadastro(usuarioId, cadastroId), tipoCalculo, entrada));
    }

    @Transactional
    public CadastroEmissaoResponse calcular(UUID usuarioId, UUID cadastroId) {
        return workflow.toResponse(workflow.calcular(buscarCadastro(usuarioId, cadastroId)));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularAmonia(UUID usuarioId, UUID cadastroId, EntradaAmoniaRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularAmonia(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularCarbonUptake(UUID usuarioId, UUID cadastroId, EntradaCarbonUptakeRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularCarbonUptake(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularCo2Fossil(UUID usuarioId, UUID cadastroId, EntradaCo2FossilRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularCo2Fossil(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularBiomassaQueimada(UUID usuarioId, UUID cadastroId, EntradaBiomassaQueimadaRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularBiomassaQueimada(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularFosforoAgua(UUID usuarioId, UUID cadastroId, EntradaFosforoAguaRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularFosforoAgua(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularLucBrluc(UUID usuarioId, UUID cadastroId, EntradaLucBrlucRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularLucBrluc(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularMetaisPesados(UUID usuarioId, UUID cadastroId, EntradaMetaisPesadosRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularMetaisPesados(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularN2OAr(UUID usuarioId, UUID cadastroId, EntradaN2OArRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularN2OAr(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularNitrateLeaching(UUID usuarioId, UUID cadastroId, EntradaNitrateLeachingRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularNitrateLeaching(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularNo2(UUID usuarioId, UUID cadastroId, EntradaNo2Request entrada) {
        return workflow.toResponse(workflow.salvarECalcularNo2(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularPesticidasPestLci(UUID usuarioId, UUID cadastroId, EntradaPesticidasPestLciRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularPesticidasPestLci(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcularOperacoesAgricolas(UUID usuarioId, UUID cadastroId, EntradaOperacoesAgricolasRequest entrada) {
        return workflow.toResponse(workflow.salvarECalcularOperacoesAgricolas(buscarCadastro(usuarioId, cadastroId), entrada));
    }

    @Transactional
    public CadastroEmissaoResponse salvarECalcular(UUID usuarioId, UUID cadastroId, TipoCalculoEmissao tipoCalculo, JsonNode entrada) {
        return workflow.toResponse(workflow.salvarECalcular(buscarCadastro(usuarioId, cadastroId), tipoCalculo, entrada));
    }

    @Transactional
    public CadastroEmissaoResponse arquivar(UUID usuarioId, UUID cadastroId) {
        CadastroEmissao cadastro = buscarCadastro(usuarioId, cadastroId);
        cadastro.arquivar();
        return workflow.toResponse(cadastroRepository.save(cadastro));
    }

    private CadastroEmissao buscarCadastro(UUID usuarioId, UUID cadastroId) {
        return cadastroRepository.findByIdAndUsuarioId(cadastroId, usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este cadastro de cálculo. Volte à lista e confira o registro."));
    }
}
