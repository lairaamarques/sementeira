package br.edu.ifam.sementeira.controller;

import br.edu.ifam.sementeira.dto.PedidoDTO;
import br.edu.ifam.sementeira.dto.VendaDTO;
import br.edu.ifam.sementeira.model.Venda;
import br.edu.ifam.sementeira.service.VendaService;
import br.edu.ifam.sementeira.service.VitrineService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vendas")
public class VendaController {

    private final VendaService service;
    private final VitrineService vitrineService;

    public VendaController(VendaService service, VitrineService vitrineService) {
        this.service = service;
        this.vitrineService = vitrineService;
    }

    @GetMapping
    public List<Venda> listar() {
        return service.listar();
    }

    @PostMapping
    public ResponseEntity<Venda> registrar(@RequestBody VendaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(dto));
    }

    @PatchMapping("/{id}/cancelar")
    public Venda cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }

    @PatchMapping("/{id}/aprovar")
    public Venda aprovar(@PathVariable Long id, @RequestBody(required = false) PedidoDTO.Aprovacao dto) {
        return service.aprovar(id, dto);
    }

    @PatchMapping("/{id}/recusar")
    public Venda recusar(@PathVariable Long id) {
        return service.recusar(id);
    }

    @GetMapping("/vitrine")
    public PedidoDTO.LinkVitrine linkVitrine() {
        return vitrineService.meuLink();
    }
}
