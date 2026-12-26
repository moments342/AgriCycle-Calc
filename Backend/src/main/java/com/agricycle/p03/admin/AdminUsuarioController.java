package com.agricycle.p03.admin;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.agricycle.p03.usuarios.PapelUsuario;
import com.agricycle.p03.usuarios.StatusUsuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminUsuarioController {

    private final AdminUsuarioService adminUsuarioService;

    public AdminUsuarioController(AdminUsuarioService adminUsuarioService) {
        this.adminUsuarioService = adminUsuarioService;
    }

    @GetMapping
    public List<AdminUsuarioService.UsuarioResumo> listar() {
        return adminUsuarioService.listar();
    }

    @PostMapping
    public AdminUsuarioService.UsuarioResumo criar(@Valid @RequestBody CriarUsuarioRequest request) {
        return adminUsuarioService.criar(new AdminUsuarioService.CriarUsuarioCommand(
                request.nome(),
                request.email(),
                request.senhaTemporaria(),
                request.papel()
        ));
    }

    @PutMapping("/{id}")
    public AdminUsuarioService.UsuarioResumo atualizar(@AuthenticationPrincipal UsuarioAutenticado administrador,
            @PathVariable UUID id, @Valid @RequestBody AtualizarUsuarioRequest request) {
        return adminUsuarioService.atualizar(administrador, id, new AdminUsuarioService.AtualizarUsuarioCommand(
                request.papel(), request.status(), request.nome(), request.email()));
    }

    @PostMapping("/{id}/senha-temporaria")
    public AdminUsuarioService.UsuarioResumo redefinirSenha(@AuthenticationPrincipal UsuarioAutenticado administrador,
            @PathVariable UUID id, @Valid @RequestBody SenhaTemporariaRequest request) {
        return adminUsuarioService.redefinirSenha(administrador, id, request.senhaTemporaria());
    }

    public record CriarUsuarioRequest(
            @NotBlank @Size(max = 160) String nome,
            @Email @NotBlank @Size(max = 180) String email,
            @NotBlank @Size(min = 8) String senhaTemporaria,
            @NotNull PapelUsuario papel
    ) {
    }

    public record AtualizarUsuarioRequest(
            @NotNull PapelUsuario papel,
            @NotNull StatusUsuario status,
            @Size(min = 1, max = 160) String nome,
            @Email @Size(min = 1, max = 180) String email
    ) {
        public AtualizarUsuarioRequest {
            if (nome != null) nome = nome.strip();
            if (email != null) email = email.strip();
        }
    }

    public record SenhaTemporariaRequest(@NotBlank @Size(min = 8) String senhaTemporaria) {
    }
}
