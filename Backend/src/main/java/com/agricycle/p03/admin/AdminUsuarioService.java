package com.agricycle.p03.admin;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.usuarios.PapelUsuario;
import com.agricycle.p03.usuarios.StatusUsuario;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AdminUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResumo> listar() {
        return usuarioRepository.findAllByOrderByNomeAsc().stream().map(UsuarioResumo::from).toList();
    }

    @Transactional
    public UsuarioResumo criar(CriarUsuarioCommand command) {
        String email = Usuario.normalizarEmail(command.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail. Confira o cadastro existente ou informe outro endereço.");
        }
        Usuario usuario = new Usuario(
                command.nome(),
                email,
                passwordEncoder.encode(command.senhaTemporaria()),
                command.papel(),
                true
        );
        return UsuarioResumo.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResumo atualizar(UUID id, AtualizarUsuarioCommand command) {
        Usuario usuario = buscar(id);
        usuario.atualizarPerfil(command.papel(), command.status());
        return UsuarioResumo.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResumo redefinirSenha(UUID id, String senhaTemporaria) {
        Usuario usuario = buscar(id);
        usuario.trocarSenha(passwordEncoder.encode(senhaTemporaria), true);
        return UsuarioResumo.from(usuarioRepository.save(usuario));
    }

    private Usuario buscar(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos esta conta. Volte à lista de usuários e confira o cadastro."));
    }

    public record CriarUsuarioCommand(String nome, String email, String senhaTemporaria, PapelUsuario papel) {
    }

    public record AtualizarUsuarioCommand(PapelUsuario papel, StatusUsuario status) {
    }

    public record UsuarioResumo(String id, String nome, String email, String papel, String status, boolean senhaTemporaria) {
        static UsuarioResumo from(Usuario usuario) {
            return new UsuarioResumo(
                    usuario.getId().toString(),
                    usuario.getNome(),
                    usuario.getEmail(),
                    usuario.getPapel().name(),
                    usuario.getStatus().name(),
                    usuario.isSenhaTemporaria()
            );
        }
    }
}
