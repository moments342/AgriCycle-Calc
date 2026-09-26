package com.agricycle.p03.seguranca;

import com.agricycle.p03.comum.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class AcessoProduto {

    public void exigirUsuario(UsuarioAutenticado usuario) {
        if (usuario == null || !usuario.usuarioProduto()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Esta ação está disponível para o Assistente técnico responsável pelo trabalho. O acesso de administrador permite apenas a consulta desses dados.");
        }
    }
}
