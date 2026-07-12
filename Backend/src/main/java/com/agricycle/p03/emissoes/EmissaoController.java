package com.agricycle.p03.emissoes;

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
import com.agricycle.p03.seguranca.AcessoProduto;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/emissoes")
public class EmissaoController {

    private final EmissaoService emissaoService;
    private final AcessoProduto acessoProduto;

    public EmissaoController(EmissaoService emissaoService, AcessoProduto acessoProduto) {
        this.emissaoService = emissaoService;
        this.acessoProduto = acessoProduto;
    }

    @GetMapping("/cadastros")
    public List<CadastroEmissaoResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.listar(usuario.id());
    }

    @PostMapping("/cadastros")
    public CadastroEmissaoResponse criar(@AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody CriarCadastroRequest request) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.criar(usuario.id(), request.talhaoId(), request.dataReferencia());
    }

    @PutMapping("/cadastros/{id}/entrada-amonia")
    public CadastroEmissaoResponse salvarEntradaAmonia(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaAmoniaRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaAmonia(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-carbon-uptake")
    public CadastroEmissaoResponse salvarEntradaCarbonUptake(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaCarbonUptakeRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaCarbonUptake(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-co2-fossil")
    public CadastroEmissaoResponse salvarEntradaCo2Fossil(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaCo2FossilRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaCo2Fossil(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-biomassa-queimada")
    public CadastroEmissaoResponse salvarEntradaBiomassaQueimada(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaBiomassaQueimadaRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaBiomassaQueimada(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-fosforo-agua")
    public CadastroEmissaoResponse salvarEntradaFosforoAgua(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaFosforoAguaRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaFosforoAgua(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-luc-brluc")
    public CadastroEmissaoResponse salvarEntradaLucBrluc(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaLucBrlucRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaLucBrluc(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-metais-pesados")
    public CadastroEmissaoResponse salvarEntradaMetaisPesados(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaMetaisPesadosRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaMetaisPesados(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-n2o-ar")
    public CadastroEmissaoResponse salvarEntradaN2OAr(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaN2OArRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaN2OAr(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-nitrate-leaching")
    public CadastroEmissaoResponse salvarEntradaNitrateLeaching(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaNitrateLeachingRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaNitrateLeaching(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-no2")
    public CadastroEmissaoResponse salvarEntradaNo2(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaNo2Request request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaNo2(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-pesticidas-pestlci")
    public CadastroEmissaoResponse salvarEntradaPesticidasPestLci(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaPesticidasPestLciRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaPesticidasPestLci(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-residuos-solidos")
    public CadastroEmissaoResponse salvarEntradaResiduosSolidos(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaResiduosSolidosRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaResiduosSolidos(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entrada-operacoes-agricolas")
    public CadastroEmissaoResponse salvarEntradaOperacoesAgricolas(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaOperacoesAgricolasRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntradaOperacoesAgricolas(usuario.id(), id, request);
    }

    @PutMapping("/cadastros/{id}/entradas/{tipoCalculo}")
    public CadastroEmissaoResponse salvarEntrada(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @PathVariable TipoCalculoEmissao tipoCalculo,
            @RequestBody JsonNode request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarEntrada(usuario.id(), id, tipoCalculo, request);
    }

    @PostMapping("/cadastros/{id}/calcular")
    public CadastroEmissaoResponse calcular(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.calcular(usuario.id(), id);
    }

    @PostMapping("/cadastros/{id}/calcular-amonia")
    public CadastroEmissaoResponse salvarECalcularAmonia(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaAmoniaRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularAmonia(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-carbon-uptake")
    public CadastroEmissaoResponse salvarECalcularCarbonUptake(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaCarbonUptakeRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularCarbonUptake(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-co2-fossil")
    public CadastroEmissaoResponse salvarECalcularCo2Fossil(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaCo2FossilRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularCo2Fossil(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-biomassa-queimada")
    public CadastroEmissaoResponse salvarECalcularBiomassaQueimada(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaBiomassaQueimadaRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularBiomassaQueimada(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-fosforo-agua")
    public CadastroEmissaoResponse salvarECalcularFosforoAgua(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaFosforoAguaRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularFosforoAgua(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-luc-brluc")
    public CadastroEmissaoResponse salvarECalcularLucBrluc(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaLucBrlucRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularLucBrluc(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-metais-pesados")
    public CadastroEmissaoResponse salvarECalcularMetaisPesados(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaMetaisPesadosRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularMetaisPesados(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-n2o-ar")
    public CadastroEmissaoResponse salvarECalcularN2OAr(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaN2OArRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularN2OAr(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-nitrate-leaching")
    public CadastroEmissaoResponse salvarECalcularNitrateLeaching(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaNitrateLeachingRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularNitrateLeaching(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-no2")
    public CadastroEmissaoResponse salvarECalcularNo2(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaNo2Request request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularNo2(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calcular-pesticidas-pestlci")
    public CadastroEmissaoResponse salvarECalcularPesticidasPestLci(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaPesticidasPestLciRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularPesticidasPestLci(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/calculos/{tipoCalculo}")
    public CadastroEmissaoResponse salvarECalcular(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @PathVariable TipoCalculoEmissao tipoCalculo,
            @RequestBody JsonNode request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcular(usuario.id(), id, tipoCalculo, request);
    }

    @PostMapping("/cadastros/{id}/calcular-operacoes-agricolas")
    public CadastroEmissaoResponse salvarECalcularOperacoesAgricolas(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EntradaOperacoesAgricolasRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarECalcularOperacoesAgricolas(usuario.id(), id, request);
    }

    @PostMapping("/cadastros/{id}/arquivar")
    public CadastroEmissaoResponse arquivar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.arquivar(usuario.id(), id);
    }

    @GetMapping("/cadastros/{id}")
    public CadastroEmissaoResponse buscar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.buscar(usuario.id(), id);
    }

    public record CriarCadastroRequest(@NotNull UUID talhaoId, @NotNull LocalDate dataReferencia) {
    }

}
