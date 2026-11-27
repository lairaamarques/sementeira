package br.edu.ifam.sementeira.controller;

import br.edu.ifam.sementeira.dto.PedidoDTO;
import br.edu.ifam.sementeira.service.VitrineService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vitrine")
public class VitrineController {

    private final VitrineService service;

    public VitrineController(VitrineService service) {
        this.service = service;
    }

    @GetMapping("/{codigo}")
    public PedidoDTO.Vitrine ver(@PathVariable String codigo) {
        return service.ver(codigo);
    }

    @PostMapping("/{codigo}/pedidos")
    public ResponseEntity<PedidoDTO.Criado> pedir(@PathVariable String codigo, @RequestBody PedidoDTO.Novo dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.fazerPedido(codigo, dto));
    }
}
