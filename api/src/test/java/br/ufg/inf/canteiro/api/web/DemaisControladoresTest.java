package br.ufg.inf.canteiro.api.web;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.servico.AlocacaoServico;
import br.ufg.inf.canteiro.api.servico.AlvaraServico;
import br.ufg.inf.canteiro.api.servico.ConsumoServico;
import br.ufg.inf.canteiro.api.servico.EtapaServico;
import br.ufg.inf.canteiro.api.servico.FuncionarioServico;
import br.ufg.inf.canteiro.api.servico.MaterialServico;
import br.ufg.inf.canteiro.api.servico.OcorrenciaServico;
import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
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

/**
 * Fatia MVC dos controllers de alvará, etapa, ocorrência, consumo, funcionário, alocação e material.
 */
@WebMvcTest({AlvaraControlador.class, EtapaControlador.class, OcorrenciaControlador.class, ConsumoControlador.class,
        FuncionarioControlador.class, AlocacaoControlador.class, MaterialControlador.class})
class DemaisControladoresTest {

    private static final String OBRA = "0b1a5e5c-6f1c-4e9a-9d2b-1a2b3c4d5e6f";
    private static final String ETAPA = "e7a9a1b2-3c4d-4e5f-8a9b-0c1d2e3f4a5b";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AlvaraServico alvaras;
    @MockitoBean
    private EtapaServico etapas;
    @MockitoBean
    private OcorrenciaServico ocorrencias;
    @MockitoBean
    private ConsumoServico consumos;
    @MockitoBean
    private FuncionarioServico funcionarios;
    @MockitoBean
    private AlocacaoServico alocacoes;
    @MockitoBean
    private MaterialServico materiais;

    @Test
    @DisplayName("PUT /api/obras/{id}/alvara: 200 com o alvará; o obraId vem da rota")
    void deveResponder200QuandoSalvaAlvara() throws Exception {
        AlvaraDTO salvo = new AlvaraDTO(Exemplos.id(), Exemplos.AGORA, Exemplos.AGORA, false, OBRA, "ALV-2026/0107",
                "Prefeitura de Goiânia — SEPLANH", LocalDate.of(2026, 11, 20), LocalDate.of(2028, 11, 20));
        when(alvaras.salvar(eq(OBRA), any())).thenReturn(salvo);

        mvc.perform(put("/api/obras/{id}/alvara", OBRA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"numero": "ALV-2026/0107", "orgaoEmissor": "Prefeitura de Goiânia — SEPLANH",
                         "dataEmissao": "2026-11-20", "dataValidade": "2028-11-20"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("ALV-2026/0107"))
                .andExpect(jsonPath("$.obraId").value(OBRA));
        ArgumentCaptor<AlvaraDTO> enviado = ArgumentCaptor.forClass(AlvaraDTO.class);
        verify(alvaras).salvar(eq(OBRA), enviado.capture());
        assertThat(enviado.getValue().obraId()).isEqualTo(OBRA);
    }

    @Test
    @DisplayName("GET /api/obras/{id}/alvara: sem alvará ativo devolve 404; DELETE devolve 204")
    void deveResponder404SemAlvaraE204AoExcluir() throws Exception {
        when(alvaras.buscar(OBRA)).thenThrow(new EntidadeNaoEncontradaException("Alvara", OBRA));

        mvc.perform(get("/api/obras/{id}/alvara", OBRA)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/obras/{id}/alvara", OBRA)).andExpect(status().isNoContent());
        verify(alvaras).excluir(OBRA);
    }

    @Test
    @DisplayName("POST /api/obras/{obraId}/etapas: 201 com Location em /api/etapas/{id}")
    void deveResponder201QuandoCriaEtapa() throws Exception {
        String id = Exemplos.id();
        when(etapas.criar(eq(OBRA), any())).thenReturn(new EtapaDTO(id, Exemplos.AGORA, Exemplos.AGORA, false, OBRA,
                "Fundação", 1, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 3, 31), 0, StatusEtapa.NAO_INICIADA));

        mvc.perform(post("/api/obras/{id}/etapas", OBRA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "Fundação", "ordem": 1, "dataInicioPrevista": "2026-02-01",
                         "dataFimPrevista": "2026-03-31", "status": "CONCLUIDA"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/etapas/" + id)))
                .andExpect(jsonPath("$.status").value("NAO_INICIADA"));
        ArgumentCaptor<EtapaDTO> enviado = ArgumentCaptor.forClass(EtapaDTO.class);
        verify(etapas).criar(eq(OBRA), enviado.capture());
        assertThat(enviado.getValue().percentualConcluido()).isZero();
        assertThat(enviado.getValue().status()).isNull();
    }

    @Test
    @DisplayName("POST /api/obras/{obraId}/etapas: sem ordem e percentual acima de 100 devolvem 400")
    void deveResponder400QuandoEtapaSemOrdem() throws Exception {
        mvc.perform(post("/api/obras/{id}/etapas", OBRA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "Fundação", "dataInicioPrevista": "2026-02-01", "dataFimPrevista": "2026-03-31",
                         "percentualConcluido": 120}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.ordem").value("é obrigatório"))
                .andExpect(jsonPath("$.erros.percentualConcluido").value("deve estar entre 0 e 100"));
        verifyNoInteractions(etapas);
    }

    @Test
    @DisplayName("PUT/GET/DELETE /api/etapas/{id}: 422 de ordem duplicada, 200 e 204")
    void deveTratarRotasDeEtapa() throws Exception {
        when(etapas.atualizar(eq(ETAPA), any())).thenThrow(
                new RegraDeNegocioException("Já existe uma etapa com a ordem 2 nesta obra."));
        when(etapas.buscar(ETAPA)).thenReturn(new EtapaDTO(ETAPA, Exemplos.AGORA, Exemplos.AGORA, false, OBRA,
                "Alvenaria", 2, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 6, 30), 35, StatusEtapa.EM_ANDAMENTO));

        mvc.perform(put("/api/etapas/{id}", ETAPA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "Alvenaria", "ordem": 2, "dataInicioPrevista": "2026-04-01",
                         "dataFimPrevista": "2026-06-30", "percentualConcluido": 35}
                        """))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Já existe uma etapa com a ordem 2 nesta obra."));
        mvc.perform(get("/api/etapas/{id}", ETAPA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.percentualConcluido").value(35));
        mvc.perform(delete("/api/etapas/{id}", ETAPA)).andExpect(status().isNoContent());
        verify(etapas).excluir(ETAPA);
    }

    @Test
    @DisplayName("POST /api/etapas/{id}/ocorrencias: 201 com Location; tipo desconhecido devolve 400")
    void deveTratarOcorrencias() throws Exception {
        String id = Exemplos.id();
        when(ocorrencias.criar(eq(ETAPA), any())).thenReturn(new OcorrenciaDTO(id, Exemplos.AGORA, Exemplos.AGORA,
                false, ETAPA, Instant.parse("2026-12-01T17:30:00Z"), TipoOcorrencia.CHUVA, Gravidade.MEDIA,
                "Chuva forte interrompeu a concretagem", 1));

        mvc.perform(post("/api/etapas/{id}/ocorrencias", ETAPA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"dataHora": "2026-12-01T17:30:00Z", "tipo": "CHUVA", "gravidade": "MEDIA",
                         "descricao": "Chuva forte interrompeu a concretagem", "impactoDias": 1}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/ocorrencias/" + id)))
                .andExpect(jsonPath("$.dataHora").value("2026-12-01T17:30:00Z"));
        mvc.perform(post("/api/etapas/{id}/ocorrencias", ETAPA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"dataHora": "2026-12-01T17:30:00Z", "tipo": "TEMPESTADE", "gravidade": "MEDIA",
                         "descricao": "Chuva forte"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.tipo").exists());
        mvc.perform(get("/api/etapas/{id}/ocorrencias", ETAPA)).andExpect(status().isOk());
        mvc.perform(delete("/api/ocorrencias/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/etapas/{id}/consumos: 201; decimais como número JSON; quantidade negativa devolve 400")
    void deveTratarConsumos() throws Exception {
        String id = Exemplos.id();
        String material = Exemplos.id();
        when(consumos.criar(eq(ETAPA), any())).thenReturn(new ConsumoDTO(id, Exemplos.AGORA, Exemplos.AGORA, false,
                material, ETAPA, LocalDate.of(2026, 12, 1), new BigDecimal("12.500"), new BigDecimal("35.90")));

        mvc.perform(post("/api/etapas/{id}/consumos", ETAPA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"materialId": "%s", "data": "2026-12-01", "quantidade": 12.5}
                        """.formatted(material)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/consumos/" + id)))
                .andExpect(content().string(containsString("\"custoUnitarioNaData\":35.90")))
                .andExpect(content().string(containsString("\"quantidade\":12.500")));
        mvc.perform(post("/api/etapas/{id}/consumos", ETAPA).contentType(MediaType.APPLICATION_JSON).content("""
                        {"materialId": "%s", "data": "2026-12-01", "quantidade": -1}
                        """.formatted(material)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.quantidade").value("deve ser maior que zero"));
        mvc.perform(get("/api/consumos/{id}", id)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /api/funcionarios: 201; CPF com máscara devolve 400; alocações do funcionário 200")
    void deveTratarFuncionarios() throws Exception {
        String id = Exemplos.id();
        when(funcionarios.criar(any())).thenReturn(new FuncionarioDTO(id, Exemplos.AGORA, Exemplos.AGORA, false,
                "João da Silva", "52998224725", Funcao.PEDREIRO, "62999998888", true));
        when(alocacoes.listarPorFuncionario(id)).thenReturn(List.of(new AlocacaoDTO(Exemplos.id(), Exemplos.AGORA,
                Exemplos.AGORA, false, id, OBRA, Funcao.PEDREIRO, LocalDate.of(2026, 2, 1), null)));

        mvc.perform(post("/api/funcionarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "João da Silva", "cpf": "52998224725", "funcao": "PEDREIRO",
                         "telefone": "62999998888"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/funcionarios/" + id)));
        ArgumentCaptor<FuncionarioDTO> enviado = ArgumentCaptor.forClass(FuncionarioDTO.class);
        verify(funcionarios).criar(enviado.capture());
        assertThat(enviado.getValue().ativo()).isTrue();

        mvc.perform(post("/api/funcionarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "João da Silva", "cpf": "529.982.247-25", "funcao": "PEDREIRO"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.cpf").value("deve ter 11 dígitos, sem pontos nem traço"));
        mvc.perform(get("/api/funcionarios/{id}/alocacoes", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].obraId").value(OBRA))
                .andExpect(jsonPath("$[0].dataFim").doesNotExist());
        mvc.perform(get("/api/funcionarios").param("ativo", "true")).andExpect(status().isOk());
        verify(funcionarios).listar(true);
    }

    @Test
    @DisplayName("DELETE /api/funcionarios/{id}: com alocações devolve 422")
    void deveResponder422QuandoExcluiFuncionarioAlocado() throws Exception {
        doThrow(new RegraDeNegocioException("O funcionário João da Silva tem alocações e não pode ser excluído; "
                + "inative-o em vez de excluir.")).when(funcionarios).excluir("f1");

        mvc.perform(delete("/api/funcionarios/f1"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value(containsString("inative-o")));
    }

    @Test
    @DisplayName("POST /api/obras/{obraId}/alocacoes: 201 com Location; sobreposição devolve 422")
    void deveTratarAlocacoes() throws Exception {
        String id = Exemplos.id();
        String funcionario = Exemplos.id();
        String corpo = """
                {"funcionarioId": "%s", "funcaoNaObra": "MESTRE_DE_OBRAS", "dataInicio": "2026-02-01"}
                """.formatted(funcionario);
        when(alocacoes.criar(eq(OBRA), any()))
                .thenReturn(new AlocacaoDTO(id, Exemplos.AGORA, Exemplos.AGORA, false, funcionario, OBRA,
                        Funcao.MESTRE_DE_OBRAS, LocalDate.of(2026, 2, 1), null))
                .thenThrow(new RegraDeNegocioException(
                        "O funcionário já tem uma alocação nesta obra que se sobrepõe a este período."));

        mvc.perform(post("/api/obras/{id}/alocacoes", OBRA).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/alocacoes/" + id)));
        mvc.perform(post("/api/obras/{id}/alocacoes", OBRA).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().is(422));
        mvc.perform(get("/api/obras/{id}/alocacoes", OBRA)).andExpect(status().isOk());
        mvc.perform(delete("/api/alocacoes/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/materiais: 201 com Location; GET lista; PUT 200")
    void deveTratarMateriais() throws Exception {
        String id = Exemplos.id();
        MaterialDTO cimento = new MaterialDTO(id, Exemplos.AGORA, Exemplos.AGORA, false, "Cimento CP-II 50 kg",
                Unidade.SACO, new BigDecimal("35.90"));
        when(materiais.criar(any())).thenReturn(cimento);
        when(materiais.atualizar(eq(id), any())).thenReturn(cimento);
        when(materiais.listar()).thenReturn(List.of(cimento));
        String corpo = """
                {"nome": "Cimento CP-II 50 kg", "unidade": "SACO", "custoUnitario": 35.90}
                """;

        mvc.perform(post("/api/materiais").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/materiais/" + id)));
        mvc.perform(put("/api/materiais/{id}", id).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk());
        mvc.perform(get("/api/materiais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].unidade").value("SACO"));
        ArgumentCaptor<MaterialDTO> enviado = ArgumentCaptor.forClass(MaterialDTO.class);
        verify(materiais).criar(enviado.capture());
        assertThat(enviado.getValue().custoUnitario()).isEqualByComparingTo("35.90");
    }
}
