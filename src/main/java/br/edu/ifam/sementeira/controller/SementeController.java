package br.edu.ifam.sementeira.controller;

import br.edu.ifam.sementeira.exception.RegraNegocioException;
import br.edu.ifam.sementeira.model.Semente;
import br.edu.ifam.sementeira.model.Usuario;
import br.edu.ifam.sementeira.repository.EstoqueRepository;
import br.edu.ifam.sementeira.repository.NomeCientificoRepository;
import br.edu.ifam.sementeira.repository.SementeRepository;
import br.edu.ifam.sementeira.service.UsuarioAtual;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/semente")
public class SementeController {

    private final SementeRepository repository;
    private final EstoqueRepository estoqueRepository;
    private final NomeCientificoRepository nomeCientificoRepository;
    private final UsuarioAtual usuarioAtual;

    public SementeController(SementeRepository repository, EstoqueRepository estoqueRepository,
                             NomeCientificoRepository nomeCientificoRepository, UsuarioAtual usuarioAtual) {
        this.repository = repository;
        this.estoqueRepository = estoqueRepository;
        this.nomeCientificoRepository = nomeCientificoRepository;
        this.usuarioAtual = usuarioAtual;
    }

    private void validarNomeCientifico(Semente semente) {
        Long ncId = semente.getNomeCientificoId();
        if (ncId != null && !nomeCientificoRepository.existsById(ncId)) {
            throw new RegraNegocioException("Nome científico " + ncId + " não existe no servidor");
        }
    }

    @GetMapping
    public List<Semente> listarTodas() {
        return repository.findByDonoIdOrderByNomeAsc(usuarioAtual.id());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Semente> buscarPorId(@PathVariable Long id) {
        return repository.findByIdAndDonoId(id, usuarioAtual.id())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Semente> cadastrarSemente(@RequestBody Semente semente) {
        Usuario dono = usuarioAtual.exigirContaEcoSemente();
        semente.setId(null);
        semente.setDono(dono);
        validarNomeCientifico(semente);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(semente));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Semente> atualizarSemente(@PathVariable Long id, @RequestBody Semente sementeAtualizada) {
        Usuario dono = usuarioAtual.exigirContaEcoSemente();
        Semente existente = repository.findByIdAndDonoId(id, dono.getId()).orElse(null);
        if (existente == null) {
            return ResponseEntity.notFound().build();
        }
        sementeAtualizada.setId(id);
        sementeAtualizada.setDono(dono);
        validarNomeCientifico(sementeAtualizada);
        if (existente.getUuid() != null) {
            sementeAtualizada.setUuid(existente.getUuid());
        }
        sementeAtualizada.setSincronizadoEm(existente.getSincronizadoEm());
        if (sementeAtualizada.getAtualizadoEm() == null) {
            sementeAtualizada.setAtualizadoEm(existente.getAtualizadoEm());
        }
        return ResponseEntity.ok(repository.save(sementeAtualizada));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletarSemente(@PathVariable Long id) {
        Usuario dono = usuarioAtual.exigirContaEcoSemente();
        if (repository.findByIdAndDonoId(id, dono.getId()).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (estoqueRepository.existsBySementeId(id)) {
            throw new RegraNegocioException("Esta matriz é origem de lotes no estoque e não pode ser apagada");
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
