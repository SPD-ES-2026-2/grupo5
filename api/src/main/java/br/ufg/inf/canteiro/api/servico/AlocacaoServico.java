package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.AlocacaoMapper;
import br.ufg.inf.canteiro.api.mapper.FuncionarioMapper;
import br.ufg.inf.canteiro.api.mapper.ObraMapper;
import br.ufg.inf.canteiro.api.repositorio.AlocacaoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.FuncionarioRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.comum.dominio.RegrasAlocacao;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Casos de uso de Alocação, a entidade associativa da relação N:M Funcionário–Obra.
 *
 * <p>Regras: o funcionário precisa estar ativo, a obra não pode estar concluída e o funcionário não pode ter
 * dois períodos sobrepostos na mesma obra. Numa atualização, a exigência de funcionário ativo e obra não
 * concluída só é reavaliada quando o funcionário muda — assim é possível, por exemplo, encerrar o período
 * de uma alocação de obra já concluída.</p>
 */
@Service
public class AlocacaoServico extends ServicoBase {

    private final AlocacaoRepositorio alocacoes;
    private final ObraRepositorio obras;
    private final FuncionarioRepositorio funcionarios;

    /**
     * Cria o serviço.
     *
     * @param alocacoes    repositório de alocações
     * @param obras        repositório de obras
     * @param funcionarios repositório de funcionários
     * @param publicador   publicador de eventos de sincronização
     * @param relogio      relógio da aplicação
     */
    public AlocacaoServico(AlocacaoRepositorio alocacoes, ObraRepositorio obras, FuncionarioRepositorio funcionarios,
                           PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.alocacoes = alocacoes;
        this.obras = obras;
        this.funcionarios = funcionarios;
    }

    /**
     * Lista a equipe da obra (lado obra da relação N:M).
     *
     * @param obraId identificador da obra
     * @return alocações não excluídas da obra
     * @throws EntidadeNaoEncontradaException se a obra não existir
     */
    public List<AlocacaoDTO> listarPorObra(String obraId) {
        obraAtiva(obraId);
        return alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obraId).stream()
                .map(AlocacaoMapper::paraDTO).toList();
    }

    /**
     * Lista as obras em que o funcionário está alocado (lado funcionário da relação N:M).
     *
     * @param funcionarioId identificador do funcionário
     * @return alocações não excluídas do funcionário
     * @throws EntidadeNaoEncontradaException se o funcionário não existir
     */
    public List<AlocacaoDTO> listarPorFuncionario(String funcionarioId) {
        funcionarioAtivo(funcionarioId);
        return alocacoes.findByFuncionarioIdAndExcluidoFalseOrderByDataInicioAsc(funcionarioId).stream()
                .map(AlocacaoMapper::paraDTO).toList();
    }

    /**
     * Busca uma alocação não excluída.
     *
     * @param id identificador da alocação
     * @return a alocação
     * @throws EntidadeNaoEncontradaException se não existir
     */
    public AlocacaoDTO buscar(String id) {
        return AlocacaoMapper.paraDTO(alocacaoAtiva(id));
    }

    /**
     * Aloca um funcionário na obra.
     *
     * @param obraId identificador da obra (da rota)
     * @param dados  dados da alocação ({@code id} opcional)
     * @return a alocação gravada
     * @throws EntidadeNaoEncontradaException se a obra ou o funcionário não existirem
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se o funcionário estiver inativo, a obra concluída ou houver
     *                                        sobreposição de períodos
     */
    public AlocacaoDTO criar(String obraId, AlocacaoDTO dados) {
        ObraDocumento obra = obraAtiva(obraId);
        Instant agora = agora();
        AlocacaoDTO alocacao = new AlocacaoDTO(idOuNovo(dados.id()), agora, agora, false, dados.funcionarioId(),
                obraId, dados.funcaoNaObra(), dados.dataInicio(), dados.dataFim());
        RegrasAlocacao.validar(alocacao);
        FuncionarioDocumento funcionario = funcionarioAtivo(alocacao.funcionarioId());
        RegrasAlocacao.validarVinculos(FuncionarioMapper.paraDTO(funcionario), ObraMapper.paraDTO(obra));
        validarSobreposicao(alocacao);
        alocacoes.insert(AlocacaoMapper.paraDocumento(alocacao));
        publicador.publicar(TipoOperacao.CREATE, alocacao);
        return alocacao;
    }

    /**
     * Atualiza uma alocação (a obra não muda; o funcionário pode mudar).
     *
     * @param id    identificador da alocação
     * @param dados novos dados
     * @return a alocação atualizada
     * @throws EntidadeNaoEncontradaException se a alocação, a obra ou o funcionário não existirem
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se houver sobreposição ou, trocando o funcionário, se o novo
     *                                        estiver inativo ou a obra concluída
     */
    public AlocacaoDTO atualizar(String id, AlocacaoDTO dados) {
        AlocacaoDocumento atual = alocacaoAtiva(id);
        ObraDocumento obra = obraAtiva(atual.getObraId());
        AlocacaoDTO alocacao = new AlocacaoDTO(id, atual.getCriadoEm(), agora(), false, dados.funcionarioId(),
                atual.getObraId(), dados.funcaoNaObra(), dados.dataInicio(), dados.dataFim());
        RegrasAlocacao.validar(alocacao);
        FuncionarioDocumento funcionario = funcionarioAtivo(alocacao.funcionarioId());
        if (!Objects.equals(atual.getFuncionarioId(), alocacao.funcionarioId())) {
            RegrasAlocacao.validarVinculos(FuncionarioMapper.paraDTO(funcionario), ObraMapper.paraDTO(obra));
        }
        validarSobreposicao(alocacao);
        alocacoes.save(AlocacaoMapper.paraDocumento(alocacao));
        publicador.publicar(TipoOperacao.UPDATE, alocacao);
        return alocacao;
    }

    /**
     * Exclui logicamente a alocação.
     *
     * @param id identificador da alocação
     * @throws EntidadeNaoEncontradaException se a alocação não existir
     */
    public void excluir(String id) {
        AlocacaoDocumento alocacao = alocacaoAtiva(id);
        alocacao.marcarExcluido(agora());
        alocacoes.save(alocacao);
        publicador.publicar(TipoOperacao.DELETE, AlocacaoMapper.paraDTO(alocacao));
    }

    private void validarSobreposicao(AlocacaoDTO alocacao) {
        List<AlocacaoDTO> existentes = alocacoes
                .findByFuncionarioIdAndObraIdAndExcluidoFalse(alocacao.funcionarioId(), alocacao.obraId()).stream()
                .map(AlocacaoMapper::paraDTO).toList();
        RegrasAlocacao.validarSobreposicao(alocacao, existentes);
    }

    private AlocacaoDocumento alocacaoAtiva(String id) {
        return alocacoes.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.ALOCACAO, id));
    }

    private ObraDocumento obraAtiva(String id) {
        return obras.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.OBRA, id));
    }

    private FuncionarioDocumento funcionarioAtivo(String id) {
        return funcionarios.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.FUNCIONARIO, id));
    }
}
