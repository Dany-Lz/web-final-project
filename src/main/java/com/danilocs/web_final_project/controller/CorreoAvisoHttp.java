package com.danilocs.web_final_project.controller;

import com.danilocs.web_final_project.service.ResultadoCorreo;
import jakarta.servlet.http.HttpServletResponse;

public final class CorreoAvisoHttp {

    public static final String HEADER = "X-Aviso-Correo";
    public static final String NO_CONFIRMADO = "no-confirmado";

    private CorreoAvisoHttp() {
    }

    public static void aplicar(HttpServletResponse response, ResultadoCorreo resultado) {
        if (response != null && resultado == ResultadoCorreo.NO_CONFIRMADO) {
            response.setHeader(HEADER, NO_CONFIRMADO);
        }
    }
}
