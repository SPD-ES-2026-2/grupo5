package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.mapper.ConsumoMapper;
import br.ufg.inf.canteiro.api.repositorio.ConsumoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.MaterialRepositorio;
import br.ufg.inf.canteiro.comum.dominio.RegrasConsumo;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Casos de uso de Consumo, a entidade associativa da relação N:M Material–Etapa.
 *
 * <p>O custo unitário é copiado do material no lançamento ({@code custoUnitarioNaData}); numa atualização a
 * cópia só é refeita se o material mudar. Assim, reajustar o preço do material não altera custos já lançados.</p>
 */
@Service
public class ConsumoServico extends ServicoBase {

    private final ConsumoRepositorio consumos;
    private final EtapaRepositorio etapas;
    private final MaterialRepositorio materiais;

    /**
     * Cria o serviço.
     *
     * @param consumos   repositório de consumos
     * @param etapas     repositório de etapas
     * @param materiais  repositório de materiais
     * @param publicador publicador de eventos de sincronização
     * @param relogio    relógio da aplicação
     */
    public ConsumoServico(ConsumoRepositorio consumos, EtapaRepositorio etapas, MaterialRepositorio materiais,
                          PublicadorEventos publicador, Clock relogio) {
        super(publicador, relogio);
        this.consumos = consumos;
        this.etapas = etapas;
        this.materiais = materiais;
    }

    /**
     * Lista os consumos não excluídos da etapa, dos mais recentes para os mais antigos.
     *
     * @param etapaId identificador da etapa
     * @return consumos da etapa
     * @throws EntidadeNaoEncontradaException se a etapa não existir
     */
    public List<ConsumoDTO> listarPorEtapa(String etapaId) {
        exigirEtapa(etapaId);
        return consumos.findByEtapaIdAndExcluidoFalseOrderByDataDesc(etapaId).stream()
                .map(ConsumoMapper::paraDTO).toList();
    }

    /**
     * Busca um consumo não excluído.
     *
     * @param id identificador do consumo
     * @return o consumo
     * @throws EntidadeNaoEncontradaException se não existir
     */
    public ConsumoDTO buscar(String id) {
        return ConsumoMapper.paraDTO(consumoAtivo(id));
    }

    /**
     * Registra o consumo de um material na etapa, copiando o custo unitário vigente do material.
     *
     * @param etapaId identificador da etapa (da rota)
     * @param dados   consumo a registrar; {@code id} pode ser nulo e {@code custoUnitarioNaData} é ignorado
     * @return o consumo persistido, com {@code id}, carimbos de tempo e custo preenchidos
     * @throws ValidacaoException             se quantidade ou data forem inválidas
     * @throws EntidadeNaoEncontradaException se o material ou a etapa não existirem
     */
    public ConsumoDTO criar(String etapaId, ConsumoDTO dados) {
        exigirEtapa(etapaId);
        MaterialDocumento material = materialAtivo(dados.materialId());
        Instant agora = agora();
        ConsumoDTO consumo = new ConsumoDTO(idOuNovo(dados.id()), agora, agora, false, dados.materialId(), etapaId,
                dados.data(), dados.quantidade(), material.getCustoUnitario());
        RegrasConsumo.validar(consumo, hoje());
        consumos.insert(ConsumoMapper.paraDocumento(consumo));
        publicador.publicar(TipoOperacao.CREATE, consumo);
        return consumo;
    }

    /**
     * Atualiza um consumo (a etapa não muda). Se o material mudar, o custo unitário é copiado do novo material;
     * senão, a cópia original é mantida.
     *
     * @param id    identificador do consumo
     * @param dados novos dados ({@code custoUnitarioNaData} é ignorado)
     * @return o consumo atualizado
     * @throws EntidadeNaoEncontradaException se o consumo ou o novo material não existirem
     * @throws ValidacaoException             se quantidade ou data forem inválidas
     */
    public ConsumoDTO atualizar(String id, ConsumoDTO dados) {
        ConsumoDocumento atual = consumoAtivo(id);
        BigDecimal custo = Objects.equals(atual.getMaterialId(), dados.materialId())
                ? atual.getCustoUnitarioNaData()
                : materialAtivo(dados.materialId()).getCustoUnitario();
        ConsumoDTO consumo = new ConsumoDTO(id, atual.getCriadoEm(), agora(), false, dados.materialId(),
                atual.getEtapaId(), dados.data(), dados.quantidade(), custo);
        RegrasConsumo.validar(consumo, hoje());
        consumos.save(ConsumoMapper.paraDocumento(consumo));
        publicador.publicar(TipoOperacao.UPDATE, consumo);
        return consumo;
    }

    /**
     * Exclui logicamente o consumo.
     *
     * @param id identificador do consumo
     * @throws EntidadeNaoEncontradaException se o consumo não existir
     */
    public void excluir(String id) {
        ConsumoDocumento consumo = consumoAtivo(id);
        consumo.marcarExcluido(agora());
        consumos.save(consumo);
        publicador.publicar(TipoOperacao.DELETE, ConsumoMapper.paraDTO(consumo));
    }

    private MaterialDocumento materialAtivo(String materialId) {
        if (materialId == null || materialId.isBlank()) {
            throw new ValidacaoException("materialId", "é obrigatório");
        }
        return materiais.findByIdAndExcluidoFalse(materialId)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.MATERIAL, materialId));
    }

    private ConsumoDocumento consumoAtivo(String id) {
        return consumos.findByIdAndExcluidoFalse(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.CONSUMO, id));
    }

    private void exigirEtapa(String etapaId) {
        if (etapas.findByIdAndExcluidoFalse(etapaId).isEmpty()) {
            throw new EntidadeNaoEncontradaException(NomesEntidade.ETAPA, etapaId);
        }
    }
}
