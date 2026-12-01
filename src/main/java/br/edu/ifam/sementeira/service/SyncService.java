package br.edu.ifam.sementeira.service;

import br.edu.ifam.sementeira.dto.SyncDTO;
import br.edu.ifam.sementeira.dto.SyncDTO.Matriz;
import br.edu.ifam.sementeira.dto.SyncDTO.Resultado;
import br.edu.ifam.sementeira.exception.RegraNegocioException;
import br.edu.ifam.sementeira.model.NomeCientifico;
import br.edu.ifam.sementeira.model.Semente;
import br.edu.ifam.sementeira.model.Sincronizacao;
import br.edu.ifam.sementeira.model.Usuario;
import br.edu.ifam.sementeira.repository.EstoqueRepository;
import br.edu.ifam.sementeira.repository.NomeCientificoRepository;
import br.edu.ifam.sementeira.repository.SementeRepository;
import br.edu.ifam.sementeira.repository.SincronizacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SyncService {

    public static final int MAX_POR_ENVIO = 500;

    private final SementeRepository sementeRepository;
    private final NomeCientificoRepository nomeCientificoRepository;
    private final SincronizacaoRepository sincronizacaoRepository;
    private final UsuarioAtual usuarioAtual;
    private final CatalogoMatrizes catalogoMatrizes;
    private final EstoqueRepository estoqueRepository;

    public SyncService(SementeRepository sementeRepository,
                       NomeCientificoRepository nomeCientificoRepository,
                       SincronizacaoRepository sincronizacaoRepository,
                       UsuarioAtual usuarioAtual,
                       CatalogoMatrizes catalogoMatrizes,
                       EstoqueRepository estoqueRepository) {
        this.sementeRepository = sementeRepository;
        this.nomeCientificoRepository = nomeCientificoRepository;
        this.sincronizacaoRepository = sincronizacaoRepository;
        this.usuarioAtual = usuarioAtual;
        this.catalogoMatrizes = catalogoMatrizes;
        this.estoqueRepository = estoqueRepository;
    }

    @Transactional
    public SyncDTO.Resposta receberMatrizes(SyncDTO.Requisicao req) {
        Usuario dono = usuarioAtual.exigirContaEcoSemente();
        List<Matriz> matrizes = req == null || req.matrizes() == null ? List.of() : req.matrizes();
        List<String> excluidas = req == null || req.excluidas() == null ? List.of() : req.excluidas();
        if (matrizes.size() > MAX_POR_ENVIO || excluidas.size() > MAX_POR_ENVIO) {
            throw new RegraNegocioException("Envie no máximo " + MAX_POR_ENVIO + " matrizes e " + MAX_POR_ENVIO + " exclusões por vez");
        }

        LocalDateTime agora = LocalDateTime.now();
        List<Resultado> resultados = new ArrayList<>();
        int criadas = 0, atualizadas = 0, ignoradas = 0, erros = 0;

        for (Matriz m : matrizes) {
            String problema = validar(m);
            if (problema != null) {
                resultados.add(new Resultado(m == null ? null : m.uuid(), null, "ERRO", problema));
                erros++;
                continue;
            }

            Semente existente = sementeRepository.findByUuid(m.uuid().trim()).orElse(null);
            if (existente != null && (existente.getDono() == null || !existente.getDono().getId().equals(dono.getId()))) {
                resultados.add(new Resultado(m.uuid(), null, "ERRO", "Esta matriz pertence a outra conta"));
                erros++;
                continue;
            }
            if (existente != null && versaoNaoEMaisNova(m, existente)) {
                resultados.add(new Resultado(m.uuid(), existente.getId(), "IGNORADA",
                        "O servidor já tem esta versão ou uma mais nova"));
                ignoradas++;
                continue;
            }

            if (existente == null) {
                Semente igual = mesmaArvore(dono.getId(), m);
                if (igual != null) {
                    resultados.add(new Resultado(m.uuid(), igual.getId(), "ERRO",
                            "Já existe a matriz \"" + igual.getNome() + "\" neste local (menos de 10 metros)"));
                    erros++;
                    continue;
                }
            }

            Semente s = existente != null ? existente : new Semente();
            copiar(m, s);
            s.setDono(dono);
            s.setSincronizadoEm(agora);
            s = sementeRepository.save(s);
            catalogoMatrizes.garantirEspecie(dono, s);

            if (existente == null) {
                resultados.add(new Resultado(m.uuid(), s.getId(), "CRIADA", null));
                criadas++;
            } else {
                resultados.add(new Resultado(m.uuid(), s.getId(), "ATUALIZADA", null));
                atualizadas++;
            }
        }

        List<String> exclusoesConfirmadas = new ArrayList<>();
        int removidas = 0;
        for (String uuid : excluidas) {
            if (uuid == null || uuid.isBlank() || uuid.trim().length() > 36) {
                continue;
            }
            Semente alvo = sementeRepository.findByUuid(uuid.trim()).orElse(null);
            if (alvo != null && alvo.getDono() != null && alvo.getDono().getId().equals(dono.getId())) {
                estoqueRepository.desvincularMatriz(alvo.getId());
                sementeRepository.delete(alvo);
                removidas++;
            }
            if (alvo == null || (alvo.getDono() != null && alvo.getDono().getId().equals(dono.getId()))) {
                exclusoesConfirmadas.add(uuid);
            }
        }

        Sincronizacao log = new Sincronizacao();
        log.setDono(dono);
        log.setDispositivo(req == null ? null : req.dispositivo());
        log.setDataHora(agora);
        log.setRecebidas(matrizes.size());
        log.setCriadas(criadas);
        log.setAtualizadas(atualizadas);
        log.setIgnoradas(ignoradas);
        log.setErros(erros);
        sincronizacaoRepository.save(log);

        return new SyncDTO.Resposta(matrizes.size(), criadas, atualizadas, ignoradas, erros, removidas, agora, resultados, exclusoesConfirmadas);
    }

    public List<String> uuidsNoServidor() {
        return sementeRepository.uuidsDoDono(usuarioAtual.exigirContaEcoSemente().getId());
    }

    public SyncDTO.Status status() {
        Usuario usuario = usuarioAtual.obter();
        var ultima = sincronizacaoRepository.findFirstByDonoIdOrderByDataHoraDesc(usuario.getId());
        return new SyncDTO.Status(
                ultima.map(Sincronizacao::getDataHora).orElse(null),
                ultima.map(Sincronizacao::getDispositivo).orElse(null),
                sementeRepository.countByDonoId(usuario.getId()),
                usuario.isContaEcoSemente());
    }

    private static String validar(Matriz m) {
        if (m == null) return "Matriz vazia";
        if (m.uuid() == null || m.uuid().isBlank()) return "uuid é obrigatório";
        if (m.uuid().trim().length() > 36) return "uuid deve ter no máximo 36 caracteres";
        if (m.nome() == null || m.nome().isBlank()) return "nome é obrigatório";
        if (m.latitude() != null && (m.latitude() < -90 || m.latitude() > 90)) return "latitude inválida";
        if (m.longitude() != null && (m.longitude() < -180 || m.longitude() > 180)) return "longitude inválida";
        return null;
    }

    private Semente mesmaArvore(Long donoId, Matriz m) {
        if (m.latitude() == null || m.longitude() == null) {
            return null;
        }
        String nome = MesmaArvore.normalizar(m.nome());
        Long nomeCientificoId = m.nomeCientifico() == null || m.nomeCientifico().isBlank() ? null
                : nomeCientificoRepository.findFirstByNomeIgnoreCase(m.nomeCientifico().trim()).map(NomeCientifico::getId).orElse(null);
        return sementeRepository.findByDonoIdAndLatitudeIsNotNullAndLongitudeIsNotNull(donoId).stream()
                .filter(s -> nome.equals(MesmaArvore.normalizar(s.getNome()))
                        || (nomeCientificoId != null && nomeCientificoId.equals(s.getNomeCientificoId())))
                .filter(s -> MesmaArvore.distanciaEmMetros(m.latitude(), m.longitude(), s.getLatitude(), s.getLongitude()) <= MesmaArvore.RAIO_METROS)
                .findFirst()
                .orElse(null);
    }

    private static boolean versaoNaoEMaisNova(Matriz m, Semente existente) {
        return m.atualizadoEm() != null && existente.getAtualizadoEm() != null
                && !m.atualizadoEm().isAfter(existente.getAtualizadoEm());
    }

    private void copiar(Matriz m, Semente s) {
        s.setUuid(m.uuid().trim());
        s.setNome(m.nome().trim());
        s.setNomeCientificoId(resolverNomeCientifico(m));
        s.setTempoMedioColheita(m.tempoMedioColheita());
        s.setEpocaInicio(m.epocaInicio());
        s.setEpocaFim(m.epocaFim());
        s.setTipoCultivo(m.tipoCultivo());
        s.setTamanhoPorte(m.tamanhoPorte());
        s.setLatitude(m.latitude());
        s.setLongitude(m.longitude());
        s.setAtualizadoEm(m.atualizadoEm());
    }

    private Long resolverNomeCientifico(Matriz m) {
        if (m.nomeCientifico() == null || m.nomeCientifico().isBlank()) {
            return null;
        }
        String nome = m.nomeCientifico().trim();
        NomeCientifico nc = nomeCientificoRepository.findFirstByNomeIgnoreCase(nome).orElseGet(() -> {
            NomeCientifico novo = new NomeCientifico();
            novo.setNome(nome);
            novo.setNomePopular(m.nome().trim());
            return nomeCientificoRepository.save(novo);
        });
        return nc.getId();
    }
}
