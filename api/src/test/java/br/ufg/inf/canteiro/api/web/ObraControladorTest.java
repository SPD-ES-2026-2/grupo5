package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.servico.ObraServico;
import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ObraControlador.class)
class ObraControladorTest {

    private static final String CORPO = """
            {
              "nome": "Residencial Ipê Amarelo",
              "endereco": "Rua T-55, Qd. 120, Lt. 8, Setor Bueno",
              "cidade": "Goiânia",
              "uf": "GO",
              "responsavelTecnico": "Eng. Ana Souza",
              "dataInicio": "2026-01-10",
              "dataPrevistaFim": "2027-06-30",
              "criadoEm": "2000-01-01T00:00:00Z",
              "excluido": true
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ObraServico servico;

    private static ObraDTO gravada(String id) {
        ObraDTO o = Exemplos.obraDTO(id, StatusObra.PLANEJADA);
        return new ObraDTO(id, Exemplos.AGORA, Exemplos.AGORA, false, o.nome(), o.endereco(), o.cidade(), o.uf(),
                o.responsavelTecnico(), o.dataInicio(), o.dataPrevistaFim(), o.status());
    }

    @Test
    @DisplayName("POST /api/obras: 201 com Location e corpo; criadoEm/excluido do cliente são ignorados")
    void deveResponder201ComLocationQuandoCriaObra() throws Exception {
        String id = Exemplos.id();
        when(servico.criar(any())).thenReturn(gravada(id));

        mvc.perform(post("/api/obras").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/obras/" + id)))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.criadoEm").value("2026-12-02T13:48:00.123Z"))
                .andExpect(jsonPath("$.dataInicio").value("2026-01-10"))
                .andExpect(jsonPath("$.status").value("PLANEJADA"));

        ArgumentCaptor<ObraDTO> enviado = ArgumentCaptor.forClass(ObraDTO.class);
        verify(servico).criar(enviado.capture());
        assertThat(enviado.getValue().criadoEm()).isNull();
        assertThat(enviado.getValue().excluido()).isFalse();
        assertThat(enviado.getValue().status()).isNull();
    }

    @Test
    @DisplayName("POST /api/obras: Bean Validation devolve 400 ProblemDetail com erros por campo")
    void deveResponder400ComErrosQuandoCamposInvalidos() throws Exception {
        String corpo = """
                {"id": "123", "nome": "", "endereco": "Rua 1", "cidade": "Goiânia", "uf": "go",
                 "dataInicio": "2026-01-10", "dataPrevistaFim": "2027-06-30"}
                """;

        mvc.perform(post("/api/obras").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.instance").value("/api/obras"))
                .andExpect(jsonPath("$.erros.id").value("deve ser um UUID"))
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.uf").value("deve ter duas letras maiúsculas (ex.: GO)"));
        verifyNoInteractions(servico);
    }

    @Test
    @DisplayName("POST /api/obras: ValidacaoException do serviço vira 400 com erros")
    void deveResponder400QuandoServicoLancaValidacao() throws Exception {
        when(servico.criar(any())).thenThrow(new ValidacaoException(
                Map.of("dataPrevistaFim", "não pode ser anterior à data de início")));

        mvc.perform(post("/api/obras").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.dataPrevistaFim").value("não pode ser anterior à data de início"));
    }

    @Test
    @DisplayName("POST /api/obras: data em formato inválido devolve 400 indicando o campo")
    void deveResponder400QuandoDataMalformada() throws Exception {
        String corpo = CORPO.replace("\"2026-01-10\"", "\"10/01/2026\"");

        mvc.perform(post("/api/obras").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Corpo da requisição inválido"))
                .andExpect(jsonPath("$.erros.dataInicio").value("valor em formato inválido"));
    }

    @Test
    @DisplayName("POST /api/obras: id duplicado (DuplicateKeyException) devolve 409")
    void deveResponder409QuandoChaveDuplicada() throws Exception {
        when(servico.criar(any())).thenThrow(new DuplicateKeyException("E11000 duplicate key"));

        mvc.perform(post("/api/obras").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Conflito"));
    }

    @Test
    @DisplayName("GET /api/obras/{id}: inexistente devolve 404 ProblemDetail")
    void deveResponder404QuandoObraInexistente() throws Exception {
        when(servico.buscar("abc")).thenThrow(new EntidadeNaoEncontradaException("Obra", "abc"));

        mvc.perform(get("/api/obras/abc"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("Obra não encontrado(a): abc"))
                .andExpect(jsonPath("$.entidade").value("Obra"));
    }

    @Test
    @DisplayName("PUT /api/obras/{id}: transição inválida devolve 422")
    void deveResponder422QuandoTransicaoInvalida() throws Exception {
        when(servico.atualizar(eq("abc"), any())).thenThrow(
                new RegraDeNegocioException("Não é permitido mudar a obra de \"Planejada\" para \"Concluída\"."));

        mvc.perform(put("/api/obras/abc").contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO.replace("\"excluido\": true", "\"status\": \"CONCLUIDA\"")))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"))
                .andExpect(jsonPath("$.detail").value(
                        "Não é permitido mudar a obra de \"Planejada\" para \"Concluída\"."));
    }

    @Test
    @DisplayName("PUT /api/obras/{id}: 200 com a obra atualizada")
    void deveResponder200QuandoAtualiza() throws Exception {
        when(servico.atualizar(eq("abc"), any())).thenReturn(gravada("abc"));

        mvc.perform(put("/api/obras/abc").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("abc"));
    }

    @Test
    @DisplayName("DELETE /api/obras/{id}: 204 sem corpo")
    void deveResponder204QuandoExclui() throws Exception {
        mvc.perform(delete("/api/obras/abc")).andExpect(status().isNoContent());

        verify(servico).excluir("abc");
    }

    @Test
    @DisplayName("GET /api/obras?status=&nome=: repassa os filtros ao serviço")
    void deveRepassarFiltrosQuandoListaObras() throws Exception {
        when(servico.listar(StatusObra.EM_ANDAMENTO, "Ipê")).thenReturn(List.of(gravada(Exemplos.id())));

        mvc.perform(get("/api/obras").param("status", "EM_ANDAMENTO").param("nome", "Ipê"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("GET /api/obras?status=XYZ: status desconhecido devolve 400")
    void deveResponder400QuandoStatusDesconhecido() throws Exception {
        mvc.perform(get("/api/obras").param("status", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.status").value("valor inválido"));
    }

    @Test
    @DisplayName("GET /api/obras/{id}/resumo: BigDecimal sai como número JSON e datas em ISO")
    void deveSerializarResumoQuandoConsultado() throws Exception {
        when(servico.resumo("abc")).thenReturn(new ResumoObraDTO("abc", 70,
                Map.of(StatusEtapa.CONCLUIDA, 1, StatusEtapa.EM_ANDAMENTO, 1, StatusEtapa.NAO_INICIADA, 0), 5,
                LocalDate.of(2027, 7, 5), new BigDecimal("448.75"), 3, SituacaoAlvara.VIGENTE));

        mvc.perform(get("/api/obras/abc/resumo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentualGeral").value(70))
                .andExpect(jsonPath("$.custoMateriais").value(448.75))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"custoMateriais\":448.75")))
                .andExpect(jsonPath("$.dataPrevistaAjustada").value("2027-07-05"))
                .andExpect(jsonPath("$.etapasPorStatus.CONCLUIDA").value(1))
                .andExpect(jsonPath("$.situacaoAlvara").value("VIGENTE"));
    }

    @Test
    @DisplayName("GET /api/obras: MongoDB fora do ar devolve 503")
    void deveResponder503QuandoMongoIndisponivel() throws Exception {
        when(servico.listar(null, null)).thenThrow(new DataAccessResourceFailureException("timeout"));

        mvc.perform(get("/api/obras"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Banco de dados indisponível"));
    }

    @Test
    @DisplayName("DELETE /api/obras/{id}: obra inexistente devolve 404")
    void deveResponder404QuandoExcluiInexistente() throws Exception {
        doThrow(new EntidadeNaoEncontradaException("Obra", "x")).when(servico).excluir("x");

        mvc.perform(delete("/api/obras/x")).andExpect(status().isNotFound());
    }
}
