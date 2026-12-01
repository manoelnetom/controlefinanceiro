package br.com.controlefinanceiro.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.controlefinanceiro.IntegrationTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/** Edge case: cadastros simultâneos da mesma categoria — apenas um deve ser aceito. */
class CategoriaConcorrenciaIT extends IntegrationTestBase {

    @RepeatedTest(5)
    void cadastrosSimultaneosDaMesmaCategoriaAceitamApenasUm() throws Exception {
        int requisicoes = 2;
        CountDownLatch largada = new CountDownLatch(1);
        Callable<MvcResult> cadastrar = () -> {
            largada.await();
            return mockMvc.perform(post("/api/categorias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\": \"Viagem\", \"tipo\": \"DESPESA\"}"))
                    .andReturn();
        };

        List<Integer> status = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(requisicoes)) {
            List<Future<MvcResult>> futuros = new ArrayList<>();
            for (int i = 0; i < requisicoes; i++) {
                futuros.add(executor.submit(cadastrar));
            }
            largada.countDown();
            for (Future<MvcResult> futuro : futuros) {
                MvcResult resultado = futuro.get();
                status.add(resultado.getResponse().getStatus());
                if (resultado.getResponse().getStatus() == 409) {
                    assertThat(resultado.getResponse().getContentAsString()).contains("CATEGORIA_DUPLICADA");
                }
            }
        }

        assertThat(status).containsExactlyInAnyOrder(201, 409);
        assertThat(categoriaRepository.count()).isEqualTo(1);
    }
}
