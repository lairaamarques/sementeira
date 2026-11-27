package br.edu.ifam.sementeira.controller;

import br.edu.ifam.sementeira.dto.IndicadoresDTO;
import br.edu.ifam.sementeira.service.IndicadoresService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/indicadores")
public class IndicadoresController {

    private final IndicadoresService service;

    public IndicadoresController(IndicadoresService service) {
        this.service = service;
    }

    @GetMapping
    public IndicadoresDTO calcular(@RequestParam(required = false) Long especieId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return service.calcular(especieId, inicio, fim);
    }
}
