package br.ufg.inf.canteiro.comum;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.RegrasEtapa;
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
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * DTOs válidos de exemplo para os testes.
 */
public final class Exemplos {

    public static final Instant AGORA = Instant.parse("2026-12-02T13:48:00Z");
    public static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    private Exemplos() {
    }

    public static String id() {
        return UUID.randomUUID().toString();
    }

    public static ObraDTO obra() {
        return new ObraDTO(id(), AGORA, AGORA, false, "Residencial Ipê", "Rua 10, Qd. 5, Lt. 3", "Goiânia", "GO",
                "Eng. Ana Souza", LocalDate.of(2026, 1, 10), LocalDate.of(2027, 6, 30), StatusObra.EM_ANDAMENTO);
    }

    public static ObraDTO obraComStatus(StatusObra status) {
        ObraDTO o = obra();
        return new ObraDTO(o.id(), o.criadoEm(), o.atualizadoEm(), false, o.nome(), o.endereco(), o.cidade(), o.uf(),
                o.responsavelTecnico(), o.dataInicio(), o.dataPrevistaFim(), status);
    }

    public static AlvaraDTO alvara(String obraId, LocalDate validade) {
        return new AlvaraDTO(id(), AGORA, AGORA, false, obraId, "ALV-2026/0042", "Prefeitura de Goiânia — SEPLANH",
                LocalDate.of(2025, 12, 1), validade);
    }

    public static EtapaDTO etapa(String obraId, int ordem, int percentual) {
        return etapa(id(), obraId, ordem, percentual, false);
    }

    public static EtapaDTO etapa(String id, String obraId, int ordem, int percentual, boolean excluido) {
        return new EtapaDTO(id, AGORA, AGORA, excluido, obraId, "Etapa " + ordem, ordem,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 5, 31), percentual, RegrasEtapa.statusPara(percentual));
    }

    public static OcorrenciaDTO ocorrencia(String etapaId, int impactoDias) {
        return new OcorrenciaDTO(id(), AGORA, AGORA, false, etapaId, AGORA.minusSeconds(3600), TipoOcorrencia.CHUVA,
                Gravidade.MEDIA, "Chuva forte interrompeu a concretagem", impactoDias);
    }

    public static FuncionarioDTO funcionario(boolean ativo) {
        return new FuncionarioDTO(id(), AGORA, AGORA, false, "João da Silva", "52998224725", Funcao.PEDREIRO,
                "62999998888", ativo);
    }

    public static AlocacaoDTO alocacao(String funcionarioId, String obraId, LocalDate inicio, LocalDate fim) {
        return new AlocacaoDTO(id(), AGORA, AGORA, false, funcionarioId, obraId, Funcao.PEDREIRO, inicio, fim);
    }

    public static MaterialDTO material(String nome, Unidade unidade, String custo) {
        return new MaterialDTO(id(), AGORA, AGORA, false, nome, unidade, new BigDecimal(custo));
    }

    public static ConsumoDTO consumo(String materialId, String etapaId, String quantidade, String custo) {
        return new ConsumoDTO(id(), AGORA, AGORA, false, materialId, etapaId, HOJE, new BigDecimal(quantidade),
                new BigDecimal(custo));
    }

    /** Um DTO válido de cada uma das 8 entidades. */
    public static Stream<RegistroSincronizavel> umDeCadaEntidade() {
        String obraId = id();
        String etapaId = id();
        return Stream.of(obra(), alvara(obraId, LocalDate.of(2027, 1, 1)), etapa(obraId, 1, 40),
                ocorrencia(etapaId, 2), funcionario(true), alocacao(id(), obraId, LocalDate.of(2026, 1, 1), null),
                material("Cimento", Unidade.SACO, "35.90"), consumo(id(), etapaId, "12.500", "35.90"));
    }
}
