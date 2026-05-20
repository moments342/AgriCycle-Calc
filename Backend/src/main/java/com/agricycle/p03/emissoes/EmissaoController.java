package com.agricycle.p03.emissoes;

import com.agricycle.p03.seguranca.AcessoProduto;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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

    @GetMapping("/questionario")
    public EmissaoService.QuestionarioResponse questionario(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam UUID talhaoId
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.questionario(usuario.id(), talhaoId);
    }

    @GetMapping("/cadastros")
    public List<EmissaoService.CadastroResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.listar(usuario.id());
    }

    @PostMapping("/cadastros")
    public EmissaoService.CadastroResponse criar(@AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody CriarCadastroRequest request) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.criar(usuario.id(), request.talhaoId(), request.dataReferencia());
    }

    @PutMapping("/cadastros/{id}/respostas")
    public EmissaoService.CadastroResponse salvarRespostas(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody RespostasRequest request
    ) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.salvarRespostas(usuario.id(), id, request.respostas());
    }

    @PostMapping("/cadastros/{id}/calcular")
    public EmissaoService.CadastroResponse calcular(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.calcular(usuario.id(), id);
    }

    @PostMapping("/cadastros/{id}/arquivar")
    public EmissaoService.CadastroResponse arquivar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.arquivar(usuario.id(), id);
    }

    @GetMapping("/cadastros/{id}")
    public EmissaoService.CadastroResponse buscar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        acessoProduto.exigirUsuario(usuario);
        return emissaoService.buscar(usuario.id(), id);
    }

    public record CriarCadastroRequest(@NotNull UUID talhaoId, @NotNull LocalDate dataReferencia) {
    }

    public record RespostasRequest(@NotNull Map<String, BigDecimal> respostas) {
    }
}
