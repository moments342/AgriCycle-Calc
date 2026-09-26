package com.agricycle.p03.autenticacao;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.agricycle.p03.usuarios.StatusUsuario;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class AutenticacaoService {

    private final UsuarioRepository usuarioRepository;
    private final SessaoUsuarioRepository sessaoUsuarioRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final Duration tokenTtl;

    public AutenticacaoService(
            UsuarioRepository usuarioRepository,
            SessaoUsuarioRepository sessaoUsuarioRepository,
            TokenService tokenService,
            PasswordEncoder passwordEncoder,
            @Value("${app.seguranca.token-ttl:PT12H}") Duration tokenTtl
    ) {
        this.usuarioRepository = usuarioRepository;
        this.sessaoUsuarioRepository = sessaoUsuarioRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.tokenTtl = tokenTtl;
    }

    @Transactional
    public EntradaResponse entrar(String email, String senha) {
        Usuario usuario = usuarioRepository.findByEmail(Usuario.normalizarEmail(email))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos. Confira os dados e tente novamente."));
        if (usuario.getStatus() != StatusUsuario.ATIVO || !passwordEncoder.matches(senha, usuario.getSenhaHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos. Confira os dados e tente novamente.");
        }
        String token = tokenService.novoToken();
        LocalDateTime expiraEm = LocalDateTime.now().plus(tokenTtl);
        sessaoUsuarioRepository.save(new SessaoUsuario(usuario, tokenService.hash(token), expiraEm));
        return new EntradaResponse(token, expiraEm, UsuarioResponse.from(usuario), usuario.isSenhaTemporaria());
    }

    @Transactional
    public void sair(String token) {
        sessaoUsuarioRepository.findByTokenHash(tokenService.hash(token)).ifPresent(sessao -> {
            sessao.revogar();
            sessaoUsuarioRepository.save(sessao);
        });
    }

    @Transactional
    public UsuarioResponse trocarSenhaTemporaria(UsuarioAutenticado autenticado, String senhaAtual, String novaSenha) {
        Usuario usuario = usuarioRepository.findById(autenticado.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sua sessão não está mais ativa. Entre novamente para continuar."));
        if (!usuario.isSenhaTemporaria()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sua senha já foi atualizada. Entre novamente com a senha que você definiu.");
        }
        if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A senha atual não confere. Digite a senha usada para entrar e tente novamente.");
        }
        usuario.trocarSenha(passwordEncoder.encode(novaSenha), false);
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    public UsuarioResponse sessao(UsuarioAutenticado autenticado) {
        Usuario usuario = usuarioRepository.findById(autenticado.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sua sessão não está mais ativa. Entre novamente para continuar."));
        return UsuarioResponse.from(usuario);
    }

    public record EntradaResponse(String token, LocalDateTime expiraEm, UsuarioResponse usuario, boolean exigeTrocaSenha) {
    }

    public record UsuarioResponse(String id, String nome, String email, String papel, String status, boolean senhaTemporaria) {
        static UsuarioResponse from(Usuario usuario) {
            return new UsuarioResponse(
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
