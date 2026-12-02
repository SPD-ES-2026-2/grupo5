package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.MaterialMapper;
import br.ufg.inf.canteiro.api.repositorio.ConsumoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.MaterialRepositorio;
import br.ufg.inf.canteiro.comum.dominio.RegrasMaterial;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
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
 * Casos de uso de Material. O par (nome normalizado, unidade) é único entre os materiais não excluídos.
 * Reajustar o custo não altera consumos já lançados (eles guardam uma cópia do custo).
 */
@Service
public class MaterialServico extends ServicoBase {

    private final MaterialRepositorio materiais;
    private final ConsumoRepositorio consumos;

    /**
     * Cria o serviço.
     *
     * @param materiais  repositório de materiais
     * @param consumos   repositório de consumos (para bloquear exclusão de material em uso)
     * @param publicador publicador de eventos de sincronização
     * @param relogio    relógio da aplicação
     */
    public MaterialServico(MaterialRepositorio materiais, ConsumoRepositorio consumos,
                           PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.materiais = materiais;
        this.consumos = consumos;
    }

    /**
     * Lista os materiais não excluídos, por nome.
     *
     * @return materiais
     */
    public List<MaterialDTO> listar() {
        return materiais.findByExcluidoFalseOrderByNomeAsc().stream().map(MaterialMapper::paraDTO).toList();
    }

    /**
     * Busca um material não excluído.
     *
     * @param id identificador do material
     * @return o material
     * @throws EntidadeNaoEncontradaException se não existir
     */
    public MaterialDTO buscar(String id) {
        return MaterialMapper.paraDTO(materialAtivo(id));
    }

    /**
     * Cadastra um material.
     *
     * @param dados dados do material ({@code id} opcional)
     * @return o material gravado
     * @throws ValidacaoException      se algum campo for inválido
     * @throws RegraDeNegocioException se já existir material ativo com o mesmo nome e unidade
     */
    public MaterialDTO criar(MaterialDTO dados) {
        Instant agora = agora();
        MaterialDTO material = new MaterialDTO(idOuNovo(dados.id()), agora, agora, false, dados.nome(),
                dados.unidade(), dados.custoUnitario());
        validar(material);
        materiais.insert(MaterialMapper.paraDocumento(material));
        publicador.publicar(TipoOperacao.CREATE, material);
        return material;
    }

    /**
     * Atualiza um material (inclusive reajuste de custo).
     *
     * @param id    identificador do material
     * @param dados novos dados
     * @return o material atualizado
     * @throws EntidadeNaoEncontradaException se o material não existir
     * @throws ValidacaoException             se algum campo for inválido
     * @throws RegraDeNegocioException        se já existir outro material ativo com o mesmo nome e unidade
     */
    public MaterialDTO atualizar(String id, MaterialDTO dados) {
        MaterialDocumento atual = materialAtivo(id);
        MaterialDTO material = new MaterialDTO(id, atual.getCriadoEm(), agora(), false, dados.nome(),
                dados.unidade(), dados.custoUnitario());
        validar(material);
        materiais.save(MaterialMapper.paraDocumento(material));
        publicador.publicar(TipoOperacao.UPDATE, material);
        return material;
    }

    /**
     * Exclui logicamente um material sem consumos ativos.
     *
     * @param id identificador do material
     * @throws EntidadeNaoEncontradaException se o material não existir
     * @throws RegraDeNegocioException        se houver consumos não excluídos do material
     */
    public void excluir(String id) {
        MaterialDocumento material = materialAtivo(id);
        if (consumos.existsByMaterialIdAndExcluidoFalse(id)) {
            throw new RegraDeNegocioException("O material " + material.getNome()
                    + " tem consumos lançados e não pode ser excluído.");
        }
        material.marcarExcluido(agora());
        materiais.save(material);
        publicador.publicar(TipoOperacao.DELETE, MaterialMapper.paraDTO(material));
    }

    private void validar(MaterialDTO material) {
        RegrasMaterial.validar(material);
        RegrasMaterial.validarUnicidade(material,
                materiais.findByExcluidoFalseOrderByNomeAsc().stream().map(MaterialMapper::paraDTO).toList());
    }

    private MaterialDocumento materialAtivo(String id) {
        return materiais.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.MATERIAL, id));
    }
}
