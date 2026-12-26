package com.agricycle.p03.admin;

import com.agricycle.p03.autenticacao.SessaoUsuarioRepository;
import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.agricycle.p03.usuarios.PapelUsuario;
import com.agricycle.p03.usuarios.StatusUsuario;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

@Service
public class AdminUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SessaoUsuarioRepository sessoes;
    private final PasswordEncoder passwordEncoder;

    public AdminUsuarioService(UsuarioRepository usuarioRepository, SessaoUsuarioRepository sessoes, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.sessoes = sessoes;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResumo> listar() {
        return usuarioRepository.findAllByOrderByNomeAsc().stream().map(UsuarioResumo::from).toList();
    }

    @Transactional
    public UsuarioResumo criar(CriarUsuarioCommand command) {
        String email = Usuario.normalizarEmail(command.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw emailEmUso();
        }
        Usuario usuario = new Usuario(
                command.nome(),
                email,
                passwordEncoder.encode(command.senhaTemporaria()),
                command.papel(),
                true
        );
        return salvarCadastro(usuario);
    }

    @Transactional
    public UsuarioResumo atualizar(UsuarioAutenticado administrador, UUID id, AtualizarUsuarioCommand command) {
        Usuario usuario = buscarOutraConta(administrador, id);
        String email = command.email() == null ? usuario.getEmail() : Usuario.normalizarEmail(command.email());
        if (!email.equals(usuario.getEmail()) && usuarioRepository.existsByEmail(email)) {
            throw emailEmUso();
        }
        usuario.corrigirCadastro(command.nome() == null ? usuario.getNome() : command.nome(), email);
        usuario.atualizarPerfil(command.papel(), command.status());
        return salvarCadastro(usuario);
    }

    @Transactional
    public UsuarioResumo redefinirSenha(UsuarioAutenticado administrador, UUID id, String senhaTemporaria) {
        Usuario usuario = buscarOutraConta(administrador, id);
        usuario.trocarSenha(passwordEncoder.encode(senhaTemporaria), true);
        sessoes.revogarSessoes(id);
        return UsuarioResumo.from(usuario);
    }

    private UsuarioResumo salvarCadastro(Usuario usuario) {
        try {
            return UsuarioResumo.from(usuarioRepository.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException erro) {
            // O índice único também protege duas gravações simultâneas do mesmo endereço.
            if (erro.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw emailEmUso();
            }
            throw erro;
        }
    }

    private ApiException emailEmUso() {
        return new ApiException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail. Confira o cadastro existente ou informe outro endereço.");
    }

    private Usuario buscarOutraConta(UsuarioAutenticado administrador, UUID id) {
        if (administrador.id().equals(id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Peça a outro administrador para alterar sua própria conta.");
        }
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos esta conta. Volte à lista de usuários e confira o cadastro."));
    }

    public record CriarUsuarioCommand(String nome, String email, String senhaTemporaria, PapelUsuario papel) {
    }

    public record AtualizarUsuarioCommand(PapelUsuario papel, StatusUsuario status, String nome, String email) {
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
