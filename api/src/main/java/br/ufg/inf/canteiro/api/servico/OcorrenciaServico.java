package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.OcorrenciaMapper;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.OcorrenciaRepositorio;
import br.ufg.inf.canteiro.comum.dominio.RegrasOcorrencia;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Casos de uso de Ocorrência (1:N com Etapa): os fatos do diário de obra.
 */
@Service
public class OcorrenciaServico extends ServicoBase {

    private final OcorrenciaRepositorio ocorrencias;
    private final EtapaRepositorio etapas;

    /**
     * Cria o serviço.
     *
     * @param ocorrencias repositório de ocorrências
     * @param etapas      repositório de etapas
     * @param publicador  publicador de eventos de sincronização
     * @param relogio     relógio da aplicação
     */
    public OcorrenciaServico(OcorrenciaRepositorio ocorrencias, EtapaRepositorio etapas,
                             PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.ocorrencias = ocorrencias;
        this.etapas = etapas;
    }

    /**
     * Lista as ocorrências não excluídas da etapa, das mais recentes para as mais antigas.
     *
     * @param etapaId identificador da etapa
     * @return ocorrências da etapa
     * @throws EntidadeNaoEncontradaException se a etapa não existir
     */
    public List<OcorrenciaDTO> listarPorEtapa(String etapaId) {
        exigirEtapa(etapaId);
        return ocorrencias.findByEtapaIdAndExcluidoFalseOrderByDataHoraDesc(etapaId).stream()
                .map(OcorrenciaMapper::paraDTO).toList();
    }

    /**
     * Busca uma ocorrência não excluída.
     *
     * @param id identificador da ocorrência
     * @return a ocorrência
     * @throws EntidadeNaoEncontradaException se não existir
     */
    public OcorrenciaDTO buscar(String id) {
        return OcorrenciaMapper.paraDTO(ocorrenciaAtiva(id));
    }

    /**
     * Registra uma ocorrência na etapa.
     *
     * @param etapaId identificador da etapa (da rota)
     * @param dados   dados da ocorrência ({@code id} opcional)
     * @return a ocorrência gravada
     * @throws EntidadeNaoEncontradaException se a etapa não existir
     * @throws ValidacaoException             se algum campo for inválido (ex.: data futura, acidente de
     *                                        gravidade baixa)
     */
    public OcorrenciaDTO criar(String etapaId, OcorrenciaDTO dados) {
        exigirEtapa(etapaId);
        Instant agora = agora();
        OcorrenciaDTO ocorrencia = new OcorrenciaDTO(idOuNovo(dados.id()), agora, agora, false, etapaId,
                dados.dataHora(), dados.tipo(), dados.gravidade(), dados.descricao(), dados.impactoDias());
        RegrasOcorrencia.validar(ocorrencia, relogio.instant());
        ocorrencias.insert(OcorrenciaMapper.paraDocumento(ocorrencia));
        publicador.publicar(TipoOperacao.CREATE, ocorrencia);
        return ocorrencia;
    }

    /**
     * Atualiza uma ocorrência (a etapa a que pertence não muda).
     *
     * @param id    identificador da ocorrência
     * @param dados novos dados
     * @return a ocorrência atualizada
     * @throws EntidadeNaoEncontradaException se a ocorrência não existir
     * @throws ValidacaoException             se algum campo for inválido
     */
    public OcorrenciaDTO atualizar(String id, OcorrenciaDTO dados) {
        OcorrenciaDocumento atual = ocorrenciaAtiva(id);
        OcorrenciaDTO ocorrencia = new OcorrenciaDTO(id, atual.getCriadoEm(), agora(), false, atual.getEtapaId(),
                dados.dataHora(), dados.tipo(), dados.gravidade(), dados.descricao(), dados.impactoDias());
        RegrasOcorrencia.validar(ocorrencia, relogio.instant());
        ocorrencias.save(OcorrenciaMapper.paraDocumento(ocorrencia));
        publicador.publicar(TipoOperacao.UPDATE, ocorrencia);
        return ocorrencia;
    }

    /**
     * Exclui logicamente a ocorrência.
     *
     * @param id identificador da ocorrência
     * @throws EntidadeNaoEncontradaException se a ocorrência não existir
     */
    public void excluir(String id) {
        OcorrenciaDocumento ocorrencia = ocorrenciaAtiva(id);
        ocorrencia.marcarExcluido(agora());
        ocorrencias.save(ocorrencia);
        publicador.publicar(TipoOperacao.DELETE, OcorrenciaMapper.paraDTO(ocorrencia));
    }

    private OcorrenciaDocumento ocorrenciaAtiva(String id) {
        return ocorrencias.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.OCORRENCIA, id));
    }

    private void exigirEtapa(String etapaId) {
        if (etapas.findByIdAndExcluidoFalse(etapaId).isEmpty()) {
            throw new EntidadeNaoEncontradaException(NomesEntidade.ETAPA, etapaId);
        }
    }
}
