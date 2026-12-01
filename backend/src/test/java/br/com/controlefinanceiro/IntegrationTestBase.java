package br.com.controlefinanceiro;

import br.com.controlefinanceiro.model.Categoria;
import br.com.controlefinanceiro.model.Movimentacao;
import br.com.controlefinanceiro.model.TipoMovimentacao;
import br.com.controlefinanceiro.repository.CategoriaRepository;
import br.com.controlefinanceiro.repository.MovimentacaoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Base dos testes de integração: contexto completo, MockMvc e banco limpo a cada teste. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
public abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected CategoriaRepository categoriaRepository;

    @Autowired
    protected MovimentacaoRepository movimentacaoRepository;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limparBanco() {
        jdbcTemplate.execute("DELETE FROM movimentacao");
        jdbcTemplate.execute("DELETE FROM categoria");
    }

    protected Categoria salvarCategoria(String nome, TipoMovimentacao tipo, String descricao) {
        return categoriaRepository.save(new Categoria(nome, tipo, descricao));
    }

    protected Movimentacao salvarMovimentacao(Categoria categoria) {
        return movimentacaoRepository.save(new Movimentacao("Feira", new BigDecimal("50.00"),
                LocalDate.now(), categoria.getTipo(), categoria));
    }

    protected Movimentacao salvarMovimentacao(String descricao, String valor, LocalDate data, Categoria categoria) {
        return movimentacaoRepository.save(new Movimentacao(descricao, new BigDecimal(valor), data,
                categoria.getTipo(), categoria));
    }
}
