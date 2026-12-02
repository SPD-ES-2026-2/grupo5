package br.ufg.inf.canteiro.api;

import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import br.ufg.inf.canteiro.api.documento.AlvaraEmbutido;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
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

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

/**
 * Documentos e DTOs válidos de exemplo para os testes da API (dados de obras em Goiânia).
 */
public final class Exemplos {

    /** Instante "agora" dos testes, com microssegundos para conferir o truncamento em milissegundos. */
    public static final Instant AGORA_BRUTO = Instant.parse("2026-12-02T13:48:00.123456Z");
    /** {@link #AGORA_BRUTO} truncado em milissegundos, como é gravado. */
    public static final Instant AGORA = Instant.parse("2026-12-02T13:48:00.123Z");
    /** Instante de criação dos registros "já gravados". */
    public static final Instant ANTES = Instant.parse("2026-11-01T10:00:00Z");
    /** "Hoje" no fuso de Goiânia. */
    public static final LocalDate HOJE = LocalDate.of(2026, 12, 2);
    /** Relógio fixo dos testes. */
    public static final Clock RELOGIO = Clock.fixed(AGORA_BRUTO, ZoneId.of("America/Sao_Paulo"));

    private Exemplos() {
    }

    public static String id() {
        return UUID.randomUUID().toString();
    }

    public static ObraDocumento obraDoc(StatusObra status) {
        ObraDocumento doc = new ObraDocumento();
        doc.setId(id());
        doc.setCriadoEm(ANTES);
        doc.setAtualizadoEm(ANTES);
        doc.setNome("Residencial Ipê Amarelo");
        doc.setEndereco("Rua T-55, Qd. 120, Lt. 8, Setor Bueno");
        doc.setCidade("Goiânia");
        doc.setUf("GO");
        doc.setResponsavelTecnico("Eng. Ana Souza");
        doc.setDataInicio(LocalDate.of(2026, 1, 10));
        doc.setDataPrevistaFim(LocalDate.of(2027, 6, 30));
        doc.setStatus(status);
        return doc;
    }

    public static ObraDTO obraDTO(String id, StatusObra status) {
        return new ObraDTO(id, null, null, false, "Residencial Ipê Amarelo", "Rua T-55, Qd. 120, Lt. 8, Setor Bueno",
                "Goiânia", "GO", "Eng. Ana Souza", LocalDate.of(2026, 1, 10), LocalDate.of(2027, 6, 30), status);
    }

    public static AlvaraEmbutido alvaraEmbutido(boolean excluido) {
        AlvaraEmbutido alvara = new AlvaraEmbutido();
        alvara.setId(id());
        alvara.setCriadoEm(ANTES);
        alvara.setAtualizadoEm(ANTES);
        alvara.setExcluido(excluido);
        alvara.setNumero("ALV-2026/0042");
        alvara.setOrgaoEmissor("Prefeitura de Goiânia — SEPLANH");
        alvara.setDataEmissao(LocalDate.of(2025, 12, 1));
        alvara.setDataValidade(LocalDate.of(2027, 12, 1));
        return alvara;
    }

    public static AlvaraDTO alvaraDTO(String obraId, String numero) {
        return new AlvaraDTO(null, null, null, false, obraId, numero, "Prefeitura de Goiânia — SEPLANH",
                LocalDate.of(2026, 11, 20), LocalDate.of(2028, 11, 20));
    }

    public static EtapaDocumento etapaDoc(String obraId, int ordem, int percentual) {
        EtapaDocumento doc = new EtapaDocumento();
        doc.setId(id());
        doc.setCriadoEm(ANTES);
        doc.setAtualizadoEm(ANTES);
        doc.setObraId(obraId);
        doc.setNome("Etapa " + ordem);
        doc.setOrdem(ordem);
        doc.setDataInicioPrevista(LocalDate.of(2026, 2, 1));
        doc.setDataFimPrevista(LocalDate.of(2026, 5, 31));
        doc.setPercentualConcluido(percentual);
        doc.setStatus(RegrasEtapa.statusPara(percentual));
        return doc;
    }

    public static EtapaDTO etapaDTO(String obraId, int ordem, int percentual) {
        return new EtapaDTO(null, null, null, false, obraId, "Fundação", ordem, LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 5, 31), percentual, null);
    }

    public static OcorrenciaDocumento ocorrenciaDoc(String etapaId, int impactoDias) {
        OcorrenciaDocumento doc = new OcorrenciaDocumento();
        doc.setId(id());
        doc.setCriadoEm(ANTES);
        doc.setAtualizadoEm(ANTES);
        doc.setEtapaId(etapaId);
        doc.setDataHora(ANTES);
        doc.setTipo(TipoOcorrencia.CHUVA);
        doc.setGravidade(Gravidade.MEDIA);
        doc.setDescricao("Chuva forte interrompeu a concretagem da laje");
        doc.setImpactoDias(impactoDias);
        return doc;
    }

    public static OcorrenciaDTO ocorrenciaDTO(TipoOcorrencia tipo, Gravidade gravidade) {
        return new OcorrenciaDTO(null, null, null, false, null, AGORA.minusSeconds(7200), tipo, gravidade,
                "Chuva forte interrompeu a concretagem da laje", 1);
    }

    public static FuncionarioDocumento funcionarioDoc(boolean ativo) {
        FuncionarioDocumento doc = new FuncionarioDocumento();
        doc.setId(id());
        doc.setCriadoEm(ANTES);
        doc.setAtualizadoEm(ANTES);
        doc.setNome("João da Silva");
        doc.setCpf("52998224725");
        doc.setFuncao(Funcao.PEDREIRO);
        doc.setTelefone("62999998888");
        doc.setAtivo(ativo);
        return doc;
    }

    public static FuncionarioDTO funcionarioDTO(String cpf) {
        return new FuncionarioDTO(null, null, null, false, "João da Silva", cpf, Funcao.PEDREIRO, "62999998888", true);
    }

    public static AlocacaoDocumento alocacaoDoc(String funcionarioId, String obraId, LocalDate inicio,
                                                LocalDate fim) {
        AlocacaoDocumento doc = new AlocacaoDocumento();
        doc.setId(id());
        doc.setCriadoEm(ANTES);
        doc.setAtualizadoEm(ANTES);
        doc.setFuncionarioId(funcionarioId);
        doc.setObraId(obraId);
        doc.setFuncaoNaObra(Funcao.PEDREIRO);
        doc.setDataInicio(inicio);
        doc.setDataFim(fim);
        return doc;
    }

    public static AlocacaoDTO alocacaoDTO(String funcionarioId, LocalDate inicio, LocalDate fim) {
        return new AlocacaoDTO(null, null, null, false, funcionarioId, null, Funcao.PEDREIRO, inicio, fim);
    }

    public static MaterialDocumento materialDoc(String nome, Unidade unidade, String custo) {
        MaterialDocumento doc = new MaterialDocumento();
        doc.setId(id());
        doc.setCriadoEm(ANTES);
        doc.setAtualizadoEm(ANTES);
        doc.setNome(nome);
        doc.setUnidade(unidade);
        doc.setCustoUnitario(new BigDecimal(custo));
        return doc;
    }

    public static MaterialDTO materialDTO(String nome, Unidade unidade, String custo) {
        return new MaterialDTO(null, null, null, false, nome, unidade, new BigDecimal(custo));
    }

    public static ConsumoDocumento consumoDoc(String materialId, String etapaId, String quantidade, String custo) {
        ConsumoDocumento doc = new ConsumoDocumento();
        doc.setId(id());
        doc.setCriadoEm(ANTES);
        doc.setAtualizadoEm(ANTES);
        doc.setMaterialId(materialId);
        doc.setEtapaId(etapaId);
        doc.setData(LocalDate.of(2026, 11, 30));
        doc.setQuantidade(new BigDecimal(quantidade));
        doc.setCustoUnitarioNaData(new BigDecimal(custo));
        return doc;
    }

    public static ConsumoDTO consumoDTO(String materialId, LocalDate data, String quantidade) {
        return new ConsumoDTO(null, null, null, false, materialId, null, data, new BigDecimal(quantidade), null);
    }
}
