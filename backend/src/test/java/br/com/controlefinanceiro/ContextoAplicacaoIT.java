package br.com.controlefinanceiro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Verifica que o contexto sobe e que o Flyway aplicou V1 e V2. */
class ContextoAplicacaoIT extends IntegrationTestBase {

    @Test
    void flywayCriaAsTabelas() {
        Integer versoes = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE success AND version IN ('1', '2')", Integer.class);
        assertThat(versoes).isEqualTo(2);
    }
}
