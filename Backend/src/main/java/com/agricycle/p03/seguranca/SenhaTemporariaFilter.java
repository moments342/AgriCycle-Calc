package com.agricycle.p03.seguranca;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Component
public class SenhaTemporariaFilter extends OncePerRequestFilter {

    private static final Set<String> ROTAS_LIBERADAS = Set.of(
            "/api/autenticacao/sessao",
            "/api/autenticacao/sair",
            "/api/autenticacao/trocar-senha-temporaria"
    );

    private final ObjectMapper objectMapper;

    public SenhaTemporariaFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof UsuarioAutenticado usuario
                && usuario.senhaTemporaria()
                && !ROTAS_LIBERADAS.contains(request.getRequestURI())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getWriter(), Map.of(
                    "timestamp", Instant.now().toString(),
                    "status", 403,
                    "message", "Troque a senha temporária por uma senha sua para continuar usando o sistema.",
                    "path", request.getRequestURI()
            ));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
