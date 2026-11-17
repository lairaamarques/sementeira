package br.edu.ifam.sementeira.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(2)
public class MigracaoDonos implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MigracaoDonos.class);

    private static final List<String> TABELAS_COM_DONO =
            List.of("especie", "estoque", "familia_produtora", "sementes", "sincronizacao");

    private final JdbcTemplate jdbc;

    public MigracaoDonos(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        try {
            removerUnicidadeGlobalDeFamilia();
            atribuirDadosSemDono();
        } catch (Exception e) {
            log.warn("Não foi possível ajustar os donos dos dados antigos: {}", e.getMessage());
        }
    }

    private void removerUnicidadeGlobalDeFamilia() {
        List<String> restricoes = jdbc.queryForList("""
                select c.conname
                from pg_constraint c
                join pg_attribute a on a.attrelid = c.conrelid and a.attnum = any(c.conkey)
                where c.conrelid = 'familia_produtora'::regclass and c.contype = 'u'
                group by c.conname
                having array_agg(a.attname::text) = array['nome']
                """, String.class);
        for (String nome : restricoes) {
            jdbc.execute("alter table familia_produtora drop constraint \"" + nome.replace("\"", "") + "\"");
            log.info("Removida a restrição {}: nomes de família agora são únicos por conta", nome);
        }
    }

    private void atribuirDadosSemDono() {
        Long primeiro = jdbc.queryForObject("select min(id) from usuario", Long.class);
        if (primeiro == null) {
            return;
        }
        for (String tabela : TABELAS_COM_DONO) {
            int linhas = jdbc.update("update " + tabela + " set usuario_id = ? where usuario_id is null", primeiro);
            if (linhas > 0) {
                log.info("{} registro(s) antigos de {} atribuídos ao usuário {}", linhas, tabela, primeiro);
            }
        }
    }
}
