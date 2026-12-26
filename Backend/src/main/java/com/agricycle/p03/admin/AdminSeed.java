package com.agricycle.p03.admin;

import com.agricycle.p03.usuarios.PapelUsuario;
import com.agricycle.p03.usuarios.Usuario;
import com.agricycle.p03.usuarios.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminSeed implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String senha;
    private final String nome;

    public AdminSeed(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.admin-email}") String email,
            @Value("${app.seed.admin-senha}") String senha,
            @Value("${app.seed.admin-nome}") String nome
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.senha = senha;
        this.nome = nome;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String normalizado = Usuario.normalizarEmail(email);
        if (!usuarioRepository.existsByPapel(PapelUsuario.ADMINISTRADOR) && !usuarioRepository.existsByEmail(normalizado)) {
            usuarioRepository.save(new Usuario(nome, normalizado, passwordEncoder.encode(senha), PapelUsuario.ADMINISTRADOR, false));
        }
    }
}
