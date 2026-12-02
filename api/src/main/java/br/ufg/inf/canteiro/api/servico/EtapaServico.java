package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.EtapaMapper;
import br.ufg.inf.canteiro.api.mapper.ObraMapper;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.comum.dominio.RegrasEtapa;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Casos de uso de Etapa (1:N com Obra). O status da etapa é sempre derivado do percentual concluído.
 */
@Service
public class EtapaServico extends ServicoBase {

    private final EtapaRepositorio etapas;
    private final ObraRepositorio obras;
    private final ExclusaoEmCascata cascata;

    /**
     * Cria o serviço.
     *
     * @param etapas     repositório de etapas
     * @param obras      repositório de obras
     * @param cascata    exclusão lógica em cascata
     * @param publicador publicador de eventos de sincronização
     * @param relogio    relógio da aplicação
     */
    public EtapaServico(EtapaRepositorio etapas, ObraRepositorio obras, ExclusaoEmCascata cascata,
                        PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.etapas = etapas;
        this.obras = obras;
        this.cascata = cascata;
    }

    /**
     * Lista as etapas não excluídas da obra, pela ordem.
     *
     * @param obraId identificador da obra
     * @return etapas da obra
     * @throws EntidadeNaoEncontradaException se a obra não existir
     */
    public List<EtapaDTO> listarPorObra(String obraId) {
        obraAtiva(obraId);
        return etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obraId).stream().map(EtapaMapper::paraDTO).toList();
    }

    /**
     * Busca uma etapa não excluída.
     *
     * @param id identificador da etapa
     * @return a etapa
     * @throws EntidadeNaoEncontradaException se não existir
     */
    public EtapaDTO buscar(String id) {
        return EtapaMapper.paraDTO(etapaAtiva(id));
    }

    /**
     * Cadastra uma etapa na obra. O status é calculado a partir do percentual.
     *
     * @param obraId identificador da obra (da rota; o {@code obraId} do corpo é ignorado)
     * @param dados  dados da etapa ({@code id} opcional)
     * @return a etapa gravada
     * @throws EntidadeNaoEncontradaException se a obra não existir
     * @throws ValidacaoException             se algum campo for inválido ou as datas saírem do período da obra
     * @throws RegraDeNegocioException        se outra etapa ativa da obra já usar a ordem
     */
    public EtapaDTO criar(String obraId, EtapaDTO dados) {
        ObraDocumento obra = obraAtiva(obraId);
        Instant agora = agora();
        EtapaDTO etapa = validar(new EtapaDTO(idOuNovo(dados.id()), agora, agora, false, obraId, dados.nome(),
                dados.ordem(), dados.dataInicioPrevista(), dados.dataFimPrevista(), dados.percentualConcluido(), null),
                obra);
        etapas.insert(EtapaMapper.paraDocumento(etapa));
        publicador.publicar(TipoOperacao.CREATE, etapa);
        return etapa;
    }

    /**
     * Atualiza uma etapa (a obra a que pertence não muda). O status é recalculado a partir do percentual.
     *
     * @param id    identificador da etapa
     * @param dados novos dados
     * @return a etapa atualizada
     * @throws EntidadeNaoEncontradaException se a etapa ou a obra não existirem
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se outra etapa ativa da obra já usar a ordem
     */
    public EtapaDTO atualizar(String id, EtapaDTO dados) {
        EtapaDocumento atual = etapaAtiva(id);
        ObraDocumento obra = obraAtiva(atual.getObraId());
        EtapaDTO etapa = validar(new EtapaDTO(id, atual.getCriadoEm(), agora(), false, atual.getObraId(),
                dados.nome(), dados.ordem(), dados.dataInicioPrevista(), dados.dataFimPrevista(),
                dados.percentualConcluido(), null), obra);
        etapas.save(EtapaMapper.paraDocumento(etapa));
        publicador.publicar(TipoOperacao.UPDATE, etapa);
        return etapa;
    }

    /**
     * Exclui logicamente a etapa e, em cascata, suas ocorrências e consumos.
     *
     * @param id identificador da etapa
     * @throws EntidadeNaoEncontradaException se a etapa não existir
     */
    public void excluir(String id) {
        cascata.excluirEtapa(etapaAtiva(id), agora());
    }

    /**
     * Valida campos e datas (em relação à obra), exige ordem livre e devolve a etapa com o status derivado.
     */
    private EtapaDTO validar(EtapaDTO etapa, ObraDocumento obra) {
        RegrasEtapa.validar(etapa, ObraMapper.paraDTO(obra));
        List<EtapaDTO> etapasDaObra = etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId()).stream()
                .map(EtapaMapper::paraDTO).toList();
        RegrasEtapa.validarOrdem(etapa, etapasDaObra);
        return new EtapaDTO(etapa.id(), etapa.criadoEm(), etapa.atualizadoEm(), etapa.excluido(), etapa.obraId(),
                etapa.nome(), etapa.ordem(), etapa.dataInicioPrevista(), etapa.dataFimPrevista(),
                etapa.percentualConcluido(), RegrasEtapa.statusPara(etapa.percentualConcluido()));
    }

    private EtapaDocumento etapaAtiva(String id) {
        return etapas.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.ETAPA, id));
    }

    private ObraDocumento obraAtiva(String id) {
        return obras.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.OBRA, id));
    }
}
