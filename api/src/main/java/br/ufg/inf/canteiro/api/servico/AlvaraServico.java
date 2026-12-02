package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.AlvaraEmbutido;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.AlvaraMapper;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.comum.dominio.RegrasAlvara;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/**
 * Casos de uso do Alvará, embutido no documento da obra (relação 1:1).
 *
 * <p>Um alvará com {@code excluido = true} é tratado como inexistente. Substituir o alvará ativo mantém o
 * mesmo {@code id}; um id novo só é gerado quando a obra não tem alvará ativo (ver {@code docs/07-decisoes.md},
 * D10).</p>
 */
@Service
public class AlvaraServico extends ServicoBase {

    private final ObraRepositorio obras;

    /**
     * Cria o serviço.
     *
     * @param obras      repositório de obras (o alvará vive dentro da obra)
     * @param publicador publicador de eventos de sincronização
     * @param relogio    relógio da aplicação
     */
    public AlvaraServico(ObraRepositorio obras, PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.obras = obras;
    }

    /**
     * Busca o alvará ativo da obra.
     *
     * @param obraId identificador da obra
     * @return o alvará
     * @throws EntidadeNaoEncontradaException se a obra não existir ou não tiver alvará ativo
     */
    public AlvaraDTO buscar(String obraId) {
        ObraDocumento obra = obraAtiva(obraId);
        return AlvaraMapper.paraDTO(alvaraAtivo(obra), obraId);
    }

    /**
     * Cria o alvará da obra ou substitui o alvará ativo (mesmo {@code id}, mesmo {@code criadoEm}).
     *
     * @param obraId identificador da obra
     * @param dados  dados do alvará ({@code id} opcional, usado só quando um alvará novo é criado)
     * @return o alvará gravado
     * @throws EntidadeNaoEncontradaException se a obra não existir
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se outra obra já tiver um alvará ativo com o mesmo número
     */
    public AlvaraDTO salvar(String obraId, AlvaraDTO dados) {
        ObraDocumento obra = obraAtiva(obraId);
        AlvaraEmbutido atual = obra.getAlvara() != null && !obra.getAlvara().isExcluido() ? obra.getAlvara() : null;
        boolean novo = atual == null;
        Instant agora = agora();
        AlvaraDTO alvara = new AlvaraDTO(novo ? idOuNovo(dados.id()) : atual.getId(),
                novo ? agora : atual.getCriadoEm(), agora, false, obraId, dados.numero(), dados.orgaoEmissor(),
                dados.dataEmissao(), dados.dataValidade());
        RegrasAlvara.validar(alvara);
        if (obras.existsByAlvaraNumeroAndAlvaraExcluidoFalseAndIdNot(alvara.numero(), obraId)) {
            throw new RegraDeNegocioException("Já existe um alvará ativo com o número " + alvara.numero() + ".");
        }
        obra.setAlvara(AlvaraMapper.paraEmbutido(alvara));
        obras.save(obra);
        publicador.publicar(novo ? TipoOperacao.CREATE : TipoOperacao.UPDATE, alvara);
        return alvara;
    }

    /**
     * Exclui logicamente o alvará: o subdocumento permanece, com {@code excluido = true}.
     *
     * @param obraId identificador da obra
     * @throws EntidadeNaoEncontradaException se a obra não existir ou não tiver alvará ativo
     */
    public void excluir(String obraId) {
        ObraDocumento obra = obraAtiva(obraId);
        AlvaraEmbutido alvara = alvaraAtivo(obra);
        alvara.setExcluido(true);
        alvara.setAtualizadoEm(agora());
        obras.save(obra);
        publicador.publicar(TipoOperacao.DELETE, AlvaraMapper.paraDTO(alvara, obraId));
    }

    private ObraDocumento obraAtiva(String id) {
        return obras.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.OBRA, id));
    }

    private static AlvaraEmbutido alvaraAtivo(ObraDocumento obra) {
        AlvaraEmbutido alvara = obra.getAlvara();
        if (alvara == null || alvara.isExcluido()) {
            throw new EntidadeNaoEncontradaException(NomesEntidade.ALVARA, obra.getId());
        }
        return alvara;
    }
}
