package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.AlvaraEmbutido;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.AlocacaoMapper;
import br.ufg.inf.canteiro.api.mapper.AlvaraMapper;
import br.ufg.inf.canteiro.api.mapper.ConsumoMapper;
import br.ufg.inf.canteiro.api.mapper.EtapaMapper;
import br.ufg.inf.canteiro.api.mapper.ObraMapper;
import br.ufg.inf.canteiro.api.mapper.OcorrenciaMapper;
import br.ufg.inf.canteiro.api.repositorio.AlocacaoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ConsumoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.api.repositorio.OcorrenciaRepositorio;
import br.ufg.inf.canteiro.comum.dominio.CalculadoraResumoObra;
import br.ufg.inf.canteiro.comum.dominio.RegrasObra;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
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
 * Casos de uso de Obra: CRUD com exclusão lógica em cascata, transições de status e resumo.
 */
@Service
public class ObraServico extends ServicoBase {

    private final ObraRepositorio obras;
    private final EtapaRepositorio etapas;
    private final OcorrenciaRepositorio ocorrencias;
    private final ConsumoRepositorio consumos;
    private final AlocacaoRepositorio alocacoes;
    private final ExclusaoEmCascata cascata;

    /**
     * Cria o serviço.
     *
     * @param obras       repositório de obras
     * @param etapas      repositório de etapas
     * @param ocorrencias repositório de ocorrências
     * @param consumos    repositório de consumos
     * @param alocacoes   repositório de alocações
     * @param cascata     exclusão lógica em cascata
     * @param publicador  publicador de eventos de sincronização
     * @param relogio     relógio da aplicação
     */
    public ObraServico(ObraRepositorio obras, EtapaRepositorio etapas, OcorrenciaRepositorio ocorrencias,
                       ConsumoRepositorio consumos, AlocacaoRepositorio alocacoes, ExclusaoEmCascata cascata,
                       PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.obras = obras;
        this.etapas = etapas;
        this.ocorrencias = ocorrencias;
        this.consumos = consumos;
        this.alocacoes = alocacoes;
        this.cascata = cascata;
    }

    /**
     * Lista as obras não excluídas, com filtros opcionais, ordenadas por nome.
     *
     * @param status filtra pelo status ({@code null} = todos)
     * @param nome   filtra pelo trecho do nome, sem diferenciar maiúsculas ({@code null} ou vazio = todos)
     * @return obras encontradas
     */
    public List<ObraDTO> listar(StatusObra status, String nome) {
        boolean filtraNome = nome != null && !nome.isBlank();
        List<ObraDocumento> encontradas;
        if (status != null && filtraNome) {
            encontradas = obras.findByExcluidoFalseAndStatusAndNomeContainingIgnoreCaseOrderByNomeAsc(status,
                    nome.strip());
        } else if (status != null) {
            encontradas = obras.findByExcluidoFalseAndStatusOrderByNomeAsc(status);
        } else if (filtraNome) {
            encontradas = obras.findByExcluidoFalseAndNomeContainingIgnoreCaseOrderByNomeAsc(nome.strip());
        } else {
            encontradas = obras.findByExcluidoFalseOrderByNomeAsc();
        }
        return encontradas.stream().map(ObraMapper::paraDTO).toList();
    }

    /**
     * Busca uma obra não excluída.
     *
     * @param id identificador da obra
     * @return a obra
     * @throws EntidadeNaoEncontradaException se não existir ou estiver excluída
     */
    public ObraDTO buscar(String id) {
        return ObraMapper.paraDTO(obraAtiva(id));
    }

    /**
     * Cadastra uma obra. O {@code id} do cliente é aceito se for um UUID; senão, é gerado. Carimbos de tempo e
     * {@code excluido} enviados pelo cliente são ignorados; sem status, a obra nasce {@code PLANEJADA}.
     *
     * @param dados dados da obra
     * @return a obra gravada
     * @throws ValidacaoException se algum campo for inválido
     */
    public ObraDTO criar(ObraDTO dados) {
        Instant agora = agora();
        ObraDTO obra = new ObraDTO(idOuNovo(dados.id()), agora, agora, false, dados.nome(), dados.endereco(),
                dados.cidade(), dados.uf(), dados.responsavelTecnico(), dados.dataInicio(), dados.dataPrevistaFim(),
                dados.status() != null ? dados.status() : StatusObra.PLANEJADA);
        RegrasObra.validar(obra);
        obras.insert(ObraMapper.paraDocumento(obra));
        publicador.publicar(TipoOperacao.CREATE, obra);
        return obra;
    }

    /**
     * Atualiza uma obra, inclusive o status. A mudança de status segue as transições permitidas e só chega a
     * {@code CONCLUIDA} se todas as etapas não excluídas estiverem concluídas. O alvará embutido é preservado.
     *
     * @param id    identificador da obra
     * @param dados novos dados (sem status = mantém o atual)
     * @return a obra atualizada
     * @throws EntidadeNaoEncontradaException se a obra não existir
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se a transição de status não for permitida
     */
    public ObraDTO atualizar(String id, ObraDTO dados) {
        ObraDocumento atual = obraAtiva(id);
        StatusObra novoStatus = dados.status() != null ? dados.status() : atual.getStatus();
        ObraDTO obra = new ObraDTO(id, atual.getCriadoEm(), agora(), false, dados.nome(), dados.endereco(),
                dados.cidade(), dados.uf(), dados.responsavelTecnico(), dados.dataInicio(), dados.dataPrevistaFim(),
                novoStatus);
        RegrasObra.validar(obra);
        if (novoStatus != atual.getStatus()) {
            List<EtapaDTO> etapasDaObra = etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(id).stream()
                    .map(EtapaMapper::paraDTO).toList();
            RegrasObra.validarMudancaDeStatus(atual.getStatus(), novoStatus, etapasDaObra);
        }
        ObraDocumento documento = ObraMapper.paraDocumento(obra);
        documento.setAlvara(atual.getAlvara());
        obras.save(documento);
        publicador.publicar(TipoOperacao.UPDATE, obra);
        return obra;
    }

    /**
     * Exclui logicamente a obra e, em cascata, seu alvará, suas etapas (com ocorrências e consumos) e suas
     * alocações. Cada registro excluído gera um evento {@code DELETE}.
     *
     * @param id identificador da obra
     * @throws EntidadeNaoEncontradaException se a obra não existir
     */
    public void excluir(String id) {
        cascata.excluirObra(obraAtiva(id), agora());
    }

    /**
     * Calcula o resumo da obra com {@link CalculadoraResumoObra} (mesmo código usado pelo desktop).
     *
     * @param id identificador da obra
     * @return resumo calculado na data de hoje
     * @throws EntidadeNaoEncontradaException se a obra não existir
     */
    public ResumoObraDTO resumo(String id) {
        ObraDocumento obra = obraAtiva(id);
        List<EtapaDocumento> etapasDaObra = etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(id);
        List<String> idsEtapas = etapasDaObra.stream().map(EtapaDocumento::getId).toList();
        AlvaraEmbutido alvara = obra.getAlvara();
        AlvaraDTO alvaraDTO = alvara != null && !alvara.isExcluido() ? AlvaraMapper.paraDTO(alvara, id) : null;
        return CalculadoraResumoObra.calcular(ObraMapper.paraDTO(obra), alvaraDTO,
                etapasDaObra.stream().map(EtapaMapper::paraDTO).toList(),
                ocorrencias.findByEtapaIdInAndExcluidoFalse(idsEtapas).stream()
                        .map(OcorrenciaMapper::paraDTO).toList(),
                consumos.findByEtapaIdInAndExcluidoFalse(idsEtapas).stream().map(ConsumoMapper::paraDTO).toList(),
                alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(id).stream()
                        .map(AlocacaoMapper::paraDTO).toList(),
                hoje());
    }

    private ObraDocumento obraAtiva(String id) {
        return obras.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.OBRA, id));
    }
}
