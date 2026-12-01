package com.danilocs.web_final_project.service;

import java.text.Normalizer;
import java.util.Locale;

public final class BusquedaNormalizada {

    private BusquedaNormalizada() {
    }

    public static String construirPatron(String busqueda) {
        if (busqueda == null || busqueda.isBlank()) {
            return null;
        }
        String sinAcentos = Normalizer.normalize(busqueda.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return "%" + sinAcentos.toLowerCase(Locale.ROOT) + "%";
    }
}
