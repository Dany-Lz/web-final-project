package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.TipoPruebaDTO;
import com.danilocs.web_final_project.repository.TipoPruebaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TipoPruebaService {

    private final TipoPruebaRepository tipoPruebaRepository;

    public TipoPruebaService(TipoPruebaRepository tipoPruebaRepository) {
        this.tipoPruebaRepository = tipoPruebaRepository;
    }

    @Transactional(readOnly = true)
    public List<TipoPruebaDTO> listar() {
        return tipoPruebaRepository.findAllByOrderByNombreAscIdTipoPruebaAsc().stream()
                .map(tipo -> new TipoPruebaDTO(
                        tipo.getIdTipoPrueba(),
                        tipo.getNombre(),
                        tipo.getUnidadMedida()))
                .toList();
    }
}
