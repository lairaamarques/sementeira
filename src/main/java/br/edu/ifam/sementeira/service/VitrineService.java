package br.edu.ifam.sementeira.service;

import br.edu.ifam.sementeira.dto.PedidoDTO;
import br.edu.ifam.sementeira.exception.RegraNegocioException;
import br.edu.ifam.sementeira.model.Estoque;
import br.edu.ifam.sementeira.model.Usuario;
import br.edu.ifam.sementeira.model.Venda;
import br.edu.ifam.sementeira.repository.EstoqueRepository;
import br.edu.ifam.sementeira.repository.UsuarioRepository;
import br.edu.ifam.sementeira.repository.VendaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class VitrineService {

    private static final String LETRAS_VITRINE = "abcdefghijkmnpqrstuvwxyz23456789";
    private static final String LETRAS_PEDIDO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int MAX_ITENS = 20;
    private static final SecureRandom SORTEIO = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final EstoqueRepository estoqueRepository;
    private final VendaRepository vendaRepository;
    private final UsuarioAtual usuarioAtual;

    public VitrineService(UsuarioRepository usuarioRepository,
                          EstoqueRepository estoqueRepository,
                          VendaRepository vendaRepository,
                          UsuarioAtual usuarioAtual) {
        this.usuarioRepository = usuarioRepository;
        this.estoqueRepository = estoqueRepository;
        this.vendaRepository = vendaRepository;
        this.usuarioAtual = usuarioAtual;
    }

    @Transactional
    public PedidoDTO.LinkVitrine meuLink() {
        Usuario usuario = usuarioAtual.obter();
        if (usuario.getCodigoVitrine() == null) {
            String codigo;
            do {
                codigo = sortear(LETRAS_VITRINE, 10);
            } while (usuarioRepository.existsByCodigoVitrine(codigo));
            usuario.setCodigoVitrine(codigo);
            usuarioRepository.save(usuario);
        }
        return new PedidoDTO.LinkVitrine(usuario.getCodigoVitrine());
    }

    @Transactional(readOnly = true)
    public PedidoDTO.Vitrine ver(String codigo) {
        Usuario vendedor = vendedor(codigo);
        List<PedidoDTO.ItemVitrine> itens = estoqueRepository.findByDonoIdOrderByDataEntradaDesc(vendedor.getId()).stream()
                .filter(l -> l.getEspecie().isAtivo() && l.getDisponivel().signum() > 0)
                .sorted(Comparator.comparing((Estoque l) -> l.getEspecie().getNomePopular(), String.CASE_INSENSITIVE_ORDER))
                .map(l -> new PedidoDTO.ItemVitrine(l.getId(), l.getEspecie().getNomePopular(),
                        l.getEspecie().getNomeCientifico(), l.getEspecie().getTipoRecurso(),
                        l.getFamiliaProdutora().getNome(), l.getUnidade(), l.getDisponivel(),
                        l.getEspecie().getValorMercado()))
                .toList();
        return new PedidoDTO.Vitrine(vendedor.getNome(), itens);
    }

    @Transactional
    public PedidoDTO.Criado fazerPedido(String codigo, PedidoDTO.Novo dto) {
        Usuario vendedor = vendedor(codigo);
        String nome = texto(dto.nome(), "Informe seu nome", 2, 120);
        String contato = texto(dto.contato(), "Informe um telefone ou e-mail para contato", 5, 120);
        List<PedidoDTO.Item> itens = validarItens(dto.itens());

        String numeroPedido = sortear(LETRAS_PEDIDO, 8);
        BigDecimal total = BigDecimal.ZERO;
        for (PedidoDTO.Item item : itens) {
            Estoque lote = estoqueRepository.travar(item.estoqueId(), vendedor.getId())
                    .filter(l -> l.getEspecie().isAtivo())
                    .orElseThrow(() -> new RegraNegocioException(HttpStatus.NOT_FOUND,
                            "Um dos produtos do carrinho não está mais disponível"));
            lote.reservar(item.quantidade());
            estoqueRepository.save(lote);

            BigDecimal preco = lote.getEspecie().getValorMercado();
            BigDecimal valor = preco == null ? BigDecimal.ZERO : preco.multiply(item.quantidade());
            total = total.add(valor);

            Venda venda = new Venda();
            venda.setEstoque(lote);
            venda.setQuantidade(item.quantidade());
            venda.setValorTotal(valor);
            venda.setComprador(nome);
            venda.setContato(contato);
            venda.setOrigem(Venda.ORIGEM_ONLINE);
            venda.setPedido(numeroPedido);
            venda.setStatus(Venda.PENDENTE);
            vendaRepository.save(venda);
        }
        return new PedidoDTO.Criado(numeroPedido, itens.size(), total);
    }

    private Usuario vendedor(String codigo) {
        if (codigo == null || codigo.length() > 16) {
            throw RegraNegocioException.naoEncontrado("Vitrine");
        }
        return usuarioRepository.findByCodigoVitrineAndAtivoTrue(codigo)
                .orElseThrow(() -> RegraNegocioException.naoEncontrado("Vitrine"));
    }

    private static List<PedidoDTO.Item> validarItens(List<PedidoDTO.Item> itens) {
        if (itens == null || itens.isEmpty()) {
            throw new RegraNegocioException("Adicione pelo menos um produto ao carrinho");
        }
        if (itens.size() > MAX_ITENS) {
            throw new RegraNegocioException("O carrinho aceita no máximo " + MAX_ITENS + " produtos");
        }
        Set<Long> vistos = new HashSet<>();
        for (PedidoDTO.Item item : itens) {
            if (item == null || item.estoqueId() == null) {
                throw new RegraNegocioException("Produto inválido no carrinho");
            }
            if (item.quantidade() == null || item.quantidade().signum() <= 0) {
                throw new RegraNegocioException("Informe quantidades maiores que zero");
            }
            if (!vistos.add(item.estoqueId())) {
                throw new RegraNegocioException("O mesmo produto aparece duas vezes no carrinho");
            }
        }
        return itens.stream().sorted(Comparator.comparing(PedidoDTO.Item::estoqueId)).toList();
    }

    private static String texto(String valor, String mensagem, int minimo, int maximo) {
        String limpo = valor == null ? "" : valor.trim();
        if (limpo.length() < minimo) {
            throw new RegraNegocioException(mensagem);
        }
        if (limpo.length() > maximo) {
            throw new RegraNegocioException("Use no máximo " + maximo + " caracteres");
        }
        return limpo;
    }

    private static String sortear(String letras, int tamanho) {
        StringBuilder sb = new StringBuilder(tamanho);
        for (int i = 0; i < tamanho; i++) {
            sb.append(letras.charAt(SORTEIO.nextInt(letras.length())));
        }
        return sb.toString();
    }
}
