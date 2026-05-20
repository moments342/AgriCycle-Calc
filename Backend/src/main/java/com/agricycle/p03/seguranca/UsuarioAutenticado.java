package com.agricycle.p03.seguranca;

import com.agricycle.p03.usuarios.PapelUsuario;

import java.util.UUID;

public record UsuarioAutenticado(
        UUID id,
        String email,
        String nome,
        PapelUsuario papel,
        boolean senhaTemporaria
) {
    public boolean administrador() {
        return papel == PapelUsuario.ADMINISTRADOR;
    }

    public boolean usuarioProduto() {
        return papel == PapelUsuario.USUARIO;
    }
}
