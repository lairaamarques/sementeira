package br.edu.ifam.sementeira.service;

import br.edu.ifam.sementeira.dto.IndicadoresDTO;
import br.edu.ifam.sementeira.dto.IndicadoresDTO.Alerta;
import br.edu.ifam.sementeira.dto.IndicadoresDTO.EstoqueEspecie;
import br.edu.ifam.sementeira.dto.IndicadoresDTO.PontoFaturamento;
import br.edu.ifam.sementeira.exception.RegraNegocioException;
import br.edu.ifam.sementeira.model.Estoque;
import br.edu.ifam.sementeira.model.Venda;
import br.edu.ifam.sementeira.repository.EspecieRepository;
import br.edu.ifam.sementeira.repository.EstoqueRepository;
import br.edu.ifam.sementeira.repository.NomeCientificoRepository;
import br.edu.ifam.sementeira.repository.SementeRepository;
import br.edu.ifam.sementeira.repository.VendaRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class IndicadoresService {

    private static final BigDecimal LIMITE_ESTOQUE_BAIXO = new BigDecimal("0.2");

    private final EstoqueRepository estoqueRepository;
    private final VendaRepository vendaRepository;
    private final SementeRepository sementeRepository;
    private final EspecieRepository especieRepository;
    private final NomeCientificoRepository nomeCientificoRepository;
    private final UsuarioAtual usuarioAtual;
    private final CatalogoMatrizes catalogoMatrizes;

    public IndicadoresService(EstoqueRepository estoqueRepository,
                              VendaRepository vendaRepository,
                              SementeRepository sementeRepository,
                              EspecieRepository especieRepository,
                              NomeCientificoRepository nomeCientificoRepository,
                              UsuarioAtual usuarioAtual,
                              CatalogoMatrizes catalogoMatrizes) {
        this.estoqueRepository = estoqueRepository;
        this.vendaRepository = vendaRepository;
        this.sementeRepository = sementeRepository;
        this.especieRepository = especieRepository;
        this.nomeCientificoRepository = nomeCientificoRepository;
        this.usuarioAtual = usuarioAtual;
        this.catalogoMatrizes = catalogoMatrizes;
    }

    private long contarMatrizes(Long donoId, Long especieId) {
        if (especieId == null) {
            return sementeRepository.countByDonoId(donoId);
        }
        return especieRepository.findByIdAndDonoId(especieId, donoId)
                .map(e -> catalogoMatrizes.contarMatrizes(donoId, e))
                .orElse(0L);
    }

    public IndicadoresDTO calcular(Long especieId, LocalDate inicio, LocalDate fim) {
        LocalDate hoje = LocalDate.now();
        if (inicio == null && fim == null) {
            inicio = hoje.withDayOfMonth(1);
            fim = hoje;
        } else if (inicio == null) {
            inicio = fim.withDayOfMonth(1);
        } else if (fim == null) {
            fim = hoje.isBefore(inicio) ? inicio : hoje;
        }
        if (inicio.isAfter(fim)) {
            throw new RegraNegocioException("A data inicial deve ser anterior ou igual à data final");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) > 3660) {
            throw new RegraNegocioException("Escolha um período de até 10 anos");
        }
        Long donoId = usuarioAtual.id();
        List<Estoque> lotes = estoqueRepository.findByDonoIdOrderByDataEntradaDesc(donoId).stream()
                .filter(l -> especieId == null || l.getEspecie().getId().equals(especieId))
                .toList();
        List<Venda> vendas = vendaRepository.findByEstoqueDonoIdOrderByDataVendaDesc(donoId).stream()
                .filter(v -> Venda.CONCLUIDO.equals(v.getStatus()))
                .filter(v -> especieId == null || v.getEstoque().getEspecie().getId().equals(especieId))
                .toList();

        BigDecimal sacas = somaSaldo(lotes, "Sacas");
        BigDecimal mudas = somaSaldo(lotes, "Unidades");

        BigDecimal faturamentoEstimado = lotes.stream()
                .filter(l -> l.getEspecie().getValorMercado() != null)
                .map(l -> l.getSaldo().multiply(l.getEspecie().getValorMercado()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal faturamentoRealizado = vendas.stream()
                .map(Venda::getValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate de = inicio;
        LocalDate ate = fim;
        List<Venda> vendasDoPeriodo = vendas.stream()
                .filter(v -> !v.getDataVenda().toLocalDate().isBefore(de) && !v.getDataVenda().toLocalDate().isAfter(ate))
                .toList();
        BigDecimal faturamentoPeriodo = vendasDoPeriodo.stream()
                .map(Venda::getValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long pendentes = vendaRepository.countByEstoqueDonoIdAndStatus(donoId, Venda.PENDENTE);

        return new IndicadoresDTO(
                contarMatrizes(donoId, especieId),
                sacas,
                mudas,
                faturamentoEstimado,
                faturamentoRealizado,
                inicio,
                fim,
                faturamentoPeriodo,
                vendasDoPeriodo.size(),
                pendentes,
                serie(vendasDoPeriodo, inicio, fim),
                estoquePorEspecie(lotes),
                matrizesPorEspecie(donoId, especieId),
                alertas(lotes, vendas, pendentes)
        );
    }

    private static List<PontoFaturamento> serie(List<Venda> vendas, LocalDate inicio, LocalDate fim) {
        boolean porDia = ChronoUnit.DAYS.between(inicio, fim) <= 62;
        DateTimeFormatter rotuloDia = DateTimeFormatter.ofPattern("dd/MM");
        DateTimeFormatter rotuloMes = DateTimeFormatter.ofPattern("MMM/yy", new Locale("pt", "BR"));
        Map<String, BigDecimal> pontos = new LinkedHashMap<>();
        if (porDia) {
            for (LocalDate d = inicio; !d.isAfter(fim); d = d.plusDays(1)) {
                pontos.put(d.format(rotuloDia), BigDecimal.ZERO);
            }
        } else {
            for (YearMonth m = YearMonth.from(inicio); !m.isAfter(YearMonth.from(fim)); m = m.plusMonths(1)) {
                pontos.put(m.format(rotuloMes), BigDecimal.ZERO);
            }
        }
        for (Venda v : vendas) {
            String chave = porDia ? v.getDataVenda().format(rotuloDia) : YearMonth.from(v.getDataVenda()).format(rotuloMes);
            pontos.merge(chave, v.getValorTotal(), BigDecimal::add);
        }
        return pontos.entrySet().stream().map(e -> new PontoFaturamento(e.getKey(), e.getValue())).toList();
    }

    private List<IndicadoresDTO.MatrizesEspecie> matrizesPorEspecie(Long donoId, Long especieId) {
        java.util.function.Predicate<br.edu.ifam.sementeira.model.Semente> filtro = especieId == null ? s -> true
                : especieRepository.findByIdAndDonoId(especieId, donoId).map(catalogoMatrizes::filtroDaEspecie).orElse(s -> false);
        Map<String, Long> contagem = new LinkedHashMap<>();
        Map<String, String> rotulos = new HashMap<>();
        for (br.edu.ifam.sementeira.model.Semente s : sementeRepository.findByDonoIdOrderByNomeAsc(donoId)) {
            if (s.getNome() == null || !filtro.test(s)) {
                continue;
            }
            String chave = MesmaArvore.normalizar(s.getNome());
            rotulos.putIfAbsent(chave, s.getNome().trim());
            contagem.merge(chave, 1L, Long::sum);
        }
        return contagem.entrySet().stream()
                .map(e -> new IndicadoresDTO.MatrizesEspecie(rotulos.get(e.getKey()), e.getValue()))
                .sorted(Comparator.comparingLong(IndicadoresDTO.MatrizesEspecie::quantidade).reversed())
                .toList();
    }

    private static BigDecimal somaSaldo(List<Estoque> lotes, String unidade) {
        return lotes.stream()
                .filter(l -> unidade.equals(l.getUnidade()))
                .map(Estoque::getSaldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<EstoqueEspecie> estoquePorEspecie(List<Estoque> lotes) {
        Map<String, EstoqueEspecie> grupos = new LinkedHashMap<>();
        for (Estoque l : lotes) {
            String chave = l.getEspecie().getId() + "|" + l.getUnidade();
            grupos.merge(chave,
                    new EstoqueEspecie(l.getEspecie().getNomePopular(), l.getEspecie().getTipoRecurso(),
                            l.getUnidade(), l.getSaldo()),
                    (a, b) -> new EstoqueEspecie(a.especie(), a.tipoRecurso(), a.unidade(), a.saldo().add(b.saldo())));
        }
        return grupos.values().stream()
                .sorted(Comparator.comparing(EstoqueEspecie::saldo).reversed())
                .toList();
    }

    private static List<Alerta> alertas(List<Estoque> lotes, List<Venda> vendas, long pendentes) {
        List<Alerta> alertas = new ArrayList<>();
        if (pendentes > 0) {
            alertas.add(new Alerta("warn", pendentes == 1 ? "1 pedido online aguardando" : pendentes + " pedidos online aguardando",
                    "Aprove ou recuse no Livro de Vendas. Os lotes ficam reservados até lá."));
        }

        LocalDateTime trintaDias = LocalDateTime.now().minusDays(30);
        vendas.stream()
                .filter(v -> v.getDataVenda().isAfter(trintaDias))
                .collect(Collectors.groupingBy(v -> v.getEstoque().getEspecie().getNomePopular(),
                        Collectors.reducing(BigDecimal.ZERO, Venda::getValorTotal, BigDecimal::add)))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .ifPresent(e -> alertas.add(new Alerta("warn", "Alta Demanda: " + e.getKey(),
                        "Espécie com maior faturamento nos últimos 30 dias ("
                                + NumberFormat.getCurrencyInstance(new Locale("pt", "BR")).format(e.getValue()) + ").")));

        for (Estoque l : lotes) {
            String nome = l.getEspecie().getNomePopular() + " (" + l.getFamiliaProdutora().getNome() + ")";
            if (l.getSaldo().signum() == 0) {
                alertas.add(new Alerta("warn", "Estoque Esgotado: " + nome,
                        "Não há mais " + l.getUnidade().toLowerCase() + " disponíveis neste lote."));
            } else if (l.getSaldo().compareTo(l.getQuantidadeInicial().multiply(LIMITE_ESTOQUE_BAIXO)) < 0) {
                alertas.add(new Alerta("warn", "Estoque Baixo: " + nome,
                        "Restam " + l.getSaldo().stripTrailingZeros().toPlainString() + " "
                                + l.getUnidade().toLowerCase() + "."));
            }
        }

        if (alertas.isEmpty() && !lotes.isEmpty()) {
            alertas.add(new Alerta("ok", "Estoque Saudável", "Nenhum lote está esgotado ou com saldo baixo."));
        }
        return alertas;
    }
}
