package br.edu.ifam.sementeira.controller;

import br.edu.ifam.sementeira.dto.SyncDTO;
import br.edu.ifam.sementeira.service.SyncService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncService service;

    public SyncController(SyncService service) {
        this.service = service;
    }

    @PostMapping("/matrizes")
    public SyncDTO.Resposta receberMatrizes(@RequestBody SyncDTO.Requisicao requisicao) {
        return service.receberMatrizes(requisicao);
    }

    @GetMapping("/matrizes/uuids")
    public java.util.List<String> uuidsNoServidor() {
        return service.uuidsNoServidor();
    }

    @GetMapping("/status")
    public SyncDTO.Status status() {
        return service.status();
    }
}
