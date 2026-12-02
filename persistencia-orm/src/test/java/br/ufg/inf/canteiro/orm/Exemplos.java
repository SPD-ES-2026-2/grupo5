package br.ufg.inf.canteiro.orm;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * DTOs válidos de exemplo para os testes (sem id nem carimbos: o repositório preenche).
 */
public final class Exemplos {

    public static final Instant AGORA = Instant.parse("2026-12-02T13:48:00Z");
    public static final LocalDate HOJE = LocalDate.of(2026, 12, 2);
    public static final String CPF_1 = "52998224725";
    public static final String CPF_2 = "11144477735";

    private Exemplos() {
    }

    public static String id() {
        return UUID.randomUUID().toString();
    }

    public static ObraDTO obra(String nome) {
        return new ObraDTO(null, null, null, false, nome, "Rua 10, Qd. 5, Lt. 3", "Goiânia", "GO", "Eng. Ana Souza",
                LocalDate.of(2026, 1, 10), LocalDate.of(2027, 6, 30), StatusObra.EM_ANDAMENTO);
    }

    public static ObraDTO obra() {
        return obra("Residencial Ipê");
    }

    public static ObraDTO comStatus(ObraDTO o, StatusObra status) {
        return new ObraDTO(o.id(), o.criadoEm(), o.atualizadoEm(), o.excluido(), o.nome(), o.endereco(), o.cidade(),
                o.uf(), o.responsavelTecnico(), o.dataInicio(), o.dataPrevistaFim(), status);
    }

    public static AlvaraDTO alvara(String obraId, String numero) {
        return new AlvaraDTO(null, null, null, false, obraId, numero, "Prefeitura de Goiânia — SEPLANH",
                LocalDate.of(2025, 12, 1), LocalDate.of(2027, 12, 1));
    }

    public static EtapaDTO etapa(String obraId, int ordem, int percentual) {
        return new EtapaDTO(null, null, null, false, obraId, "Etapa " + ordem, ordem, LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 5, 31), percentual, null);
    }

    public static EtapaDTO comPercentual(EtapaDTO e, int percentual) {
        return new EtapaDTO(e.id(), e.criadoEm(), e.atualizadoEm(), e.excluido(), e.obraId(), e.nome(), e.ordem(),
                e.dataInicioPrevista(), e.dataFimPrevista(), percentual, e.status());
    }

    public static OcorrenciaDTO ocorrencia(String etapaId, Instant dataHora) {
        return new OcorrenciaDTO(null, null, null, false, etapaId, dataHora, TipoOcorrencia.CHUVA, Gravidade.MEDIA,
                "Chuva forte interrompeu a concretagem", 2);
    }

    public static OcorrenciaDTO ocorrencia(String etapaId) {
        return ocorrencia(etapaId, AGORA.minusSeconds(3600));
    }

    public static FuncionarioDTO funcionario(String cpf) {
        return new FuncionarioDTO(null, null, null, false, "João da Silva", cpf, Funcao.PEDREIRO, "62999998888", true);
    }

    public static FuncionarioDTO comAtivo(FuncionarioDTO f, boolean ativo) {
        return new FuncionarioDTO(f.id(), f.criadoEm(), f.atualizadoEm(), f.excluido(), f.nome(), f.cpf(), f.funcao(),
                f.telefone(), ativo);
    }

    public static AlocacaoDTO alocacao(String funcionarioId, String obraId, LocalDate inicio, LocalDate fim) {
        return new AlocacaoDTO(null, null, null, false, funcionarioId, obraId, Funcao.PEDREIRO, inicio, fim);
    }

    public static MaterialDTO material(String nome, Unidade unidade, String custo) {
        return new MaterialDTO(null, null, null, false, nome, unidade, new BigDecimal(custo));
    }

    public static MaterialDTO comCusto(MaterialDTO m, String custo) {
        return new MaterialDTO(m.id(), m.criadoEm(), m.atualizadoEm(), m.excluido(), m.nome(), m.unidade(),
                new BigDecimal(custo));
    }

    public static ConsumoDTO consumo(String materialId, String etapaId, String quantidade) {
        return new ConsumoDTO(null, null, null, false, materialId, etapaId, HOJE, new BigDecimal(quantidade), null);
    }
}
