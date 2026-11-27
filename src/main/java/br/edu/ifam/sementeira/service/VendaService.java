package br.edu.ifam.sementeira.service;

import br.edu.ifam.sementeira.dto.PedidoDTO;
import br.edu.ifam.sementeira.dto.VendaDTO;
import br.edu.ifam.sementeira.exception.RegraNegocioException;
import br.edu.ifam.sementeira.model.Estoque;
import br.edu.ifam.sementeira.model.Venda;
import br.edu.ifam.sementeira.repository.EstoqueRepository;
import br.edu.ifam.sementeira.repository.VendaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class VendaService {

    private final VendaRepository vendaRepository;
    private final EstoqueRepository estoqueRepository;
    private final EstoqueService estoqueService;
    private final UsuarioAtual usuarioAtual;

    public VendaService(VendaRepository vendaRepository,
                        EstoqueRepository estoqueRepository,
                        EstoqueService estoqueService,
                        UsuarioAtual usuarioAtual) {
        this.vendaRepository = vendaRepository;
        this.estoqueRepository = estoqueRepository;
        this.estoqueService = estoqueService;
        this.usuarioAtual = usuarioAtual;
    }

    public List<Venda> listar() {
        return vendaRepository.findByEstoqueDonoIdOrderByDataVendaDesc(usuarioAtual.id());
    }

    @Transactional
    public Venda registrar(VendaDTO dto) {
        if (dto.estoqueId() == null) {
            throw new RegraNegocioException("Selecione o produto em estoque");
        }
        if (dto.quantidade() == null || dto.quantidade().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("Informe a quantidade (maior que zero)");
        }
        validarValor(dto.valorTotal());
        if (dto.comprador() == null || dto.comprador().isBlank()) {
            throw new RegraNegocioException("Informe o comprador");
        }

        Estoque lote = estoqueService.travar(dto.estoqueId());
        lote.decrementarSaldo(dto.quantidade());
        estoqueRepository.save(lote);

        Venda venda = new Venda();
        venda.setEstoque(lote);
        venda.setQuantidade(dto.quantidade());
        venda.setValorTotal(dto.valorTotal());
        venda.setComprador(dto.comprador().trim());
        return vendaRepository.save(venda);
    }

    @Transactional
    public Venda aprovar(Long id, PedidoDTO.Aprovacao dto) {
        Venda venda = buscarPendente(id);
        if (dto != null && dto.valorTotal() != null) {
            validarValor(dto.valorTotal());
            venda.setValorTotal(dto.valorTotal());
        }
        Estoque lote = estoqueService.travar(venda.getEstoque().getId());
        lote.confirmarReserva(venda.getQuantidade());
        estoqueRepository.save(lote);
        venda.setStatus(Venda.CONCLUIDO);
        venda.setDataVenda(LocalDateTime.now());
        return vendaRepository.save(venda);
    }

    @Transactional
    public Venda recusar(Long id) {
        Venda venda = buscarPendente(id);
        Estoque lote = estoqueService.travar(venda.getEstoque().getId());
        lote.liberarReserva(venda.getQuantidade());
        estoqueRepository.save(lote);
        venda.setStatus(Venda.RECUSADO);
        return vendaRepository.save(venda);
    }

    @Transactional
    public Venda cancelar(Long id) {
        Venda venda = buscar(id);
        if (Venda.PENDENTE.equals(venda.getStatus())) {
            throw new RegraNegocioException("Pedidos pendentes devem ser aprovados ou recusados");
        }
        if (!Venda.CONCLUIDO.equals(venda.getStatus())) {
            throw new RegraNegocioException("Esta venda já foi " + venda.getStatus().toLowerCase());
        }
        Estoque lote = estoqueService.travar(venda.getEstoque().getId());
        lote.incrementarSaldo(venda.getQuantidade());
        estoqueRepository.save(lote);
        venda.setStatus(Venda.CANCELADO);
        return vendaRepository.save(venda);
    }

    private Venda buscar(Long id) {
        return vendaRepository.travar(id, usuarioAtual.id())
                .orElseThrow(() -> RegraNegocioException.naoEncontrado("Venda"));
    }

    private Venda buscarPendente(Long id) {
        Venda venda = buscar(id);
        if (!Venda.PENDENTE.equals(venda.getStatus())) {
            throw new RegraNegocioException("Este pedido não está mais pendente (situação: " + venda.getStatus() + ")");
        }
        return venda;
    }

    private static void validarValor(BigDecimal valor) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new RegraNegocioException("Informe o valor total da venda");
        }
    }
}
