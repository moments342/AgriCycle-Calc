package com.agricycle.p03.seguranca;

import com.agricycle.p03.autenticacao.SessaoUsuario;
import com.agricycle.p03.autenticacao.SessaoUsuarioRepository;
import com.agricycle.p03.autenticacao.TokenService;
import com.agricycle.p03.usuarios.StatusUsuario;
import com.agricycle.p03.usuarios.Usuario;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class TokenAuthenticationFilter extends OncePerRequestFilter {

    private final SessaoUsuarioRepository sessaoUsuarioRepository;
    private final TokenService tokenService;

    public TokenAuthenticationFilter(SessaoUsuarioRepository sessaoUsuarioRepository, TokenService tokenService) {
        this.sessaoUsuarioRepository = sessaoUsuarioRepository;
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring("Bearer ".length());
            sessaoUsuarioRepository.findByTokenHash(tokenService.hash(token))
                    .filter(sessao -> !sessao.isRevogada())
                    .filter(sessao -> sessao.getExpiraEm().isAfter(LocalDateTime.now()))
                    .map(SessaoUsuario::getUsuario)
                    .filter(usuario -> usuario.getStatus() == StatusUsuario.ATIVO)
                    .ifPresent(this::autenticar);
        }
        filterChain.doFilter(request, response);
    }

    private void autenticar(Usuario usuario) {
        UsuarioAutenticado principal = new UsuarioAutenticado(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNome(),
                usuario.getPapel(),
                usuario.isSenhaTemporaria()
        );
        var authority = new SimpleGrantedAuthority("ROLE_" + usuario.getPapel().name());
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
