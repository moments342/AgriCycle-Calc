package com.agricycle.p03.autenticacao;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {

    private final AutenticacaoService autenticacaoService;

    public AutenticacaoController(AutenticacaoService autenticacaoService) {
        this.autenticacaoService = autenticacaoService;
    }

    @PostMapping("/entrar")
    public AutenticacaoService.EntradaResponse entrar(@Valid @RequestBody EntrarRequest request) {
        return autenticacaoService.entrar(request.email(), request.senha());
    }

    @PostMapping("/sair")
    public void sair(@RequestHeader("Authorization") String authorization) {
        autenticacaoService.sair(authorization.substring("Bearer ".length()));
    }

    @GetMapping("/sessao")
    public AutenticacaoService.UsuarioResponse sessao(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return autenticacaoService.sessao(usuario);
    }

    @PostMapping("/trocar-senha-temporaria")
    public AutenticacaoService.UsuarioResponse trocarSenhaTemporaria(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody TrocarSenhaRequest request
    ) {
        return autenticacaoService.trocarSenhaTemporaria(usuario, request.senhaAtual(), request.novaSenha());
    }

    public record EntrarRequest(@Email @NotBlank String email, @NotBlank String senha) {
    }

    public record TrocarSenhaRequest(
            @NotBlank String senhaAtual,
            @NotBlank @Size(min = 8) String novaSenha
    ) {
    }
}
