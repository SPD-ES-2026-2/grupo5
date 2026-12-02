package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasAlvara;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.AlvaraMapper;
import br.ufg.inf.canteiro.orm.modelo.Alvara;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Repositório de alvarás (relação 1:1 com a obra).
 *
 * <p>Antes de gravar exige: campos válidos ({@link RegrasAlvara#validar}), obra existente e não excluída, nenhum
 * outro alvará ativo na mesma obra e nenhum outro alvará ativo com o mesmo número. Os índices únicos parciais
 * {@code ux_alvara_obra} e {@code ux_alvara_numero} são a garantia final no banco.</p>
 */
public class RepositorioAlvara extends RepositorioBase<Alvara, AlvaraDTO> {

    RepositorioAlvara(Repositorios repositorios) {
        super(repositorios, Alvara.class, AlvaraDTO.class, NomesEntidade.ALVARA, AlvaraMapper::paraDTO,
                AlvaraMapper::paraEntidade);
    }

    /**
     * Busca o alvará ativo (não excluído) da obra.
     *
     * @param obraId id da obra
     * @return o alvará ativo, se houver
     */
    public Optional<AlvaraDTO> buscarPorObra(String obraId) {
        if (obraId == null) {
            return Optional.empty();
        }
        return consultarPrimeiro(qb -> qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false)
                .and().eq(Alvara.COLUNA_OBRA, arg(obraId)));
    }

    /**
     * Busca o alvará ativo com o número informado.
     *
     * @param numero número do alvará
     * @return o alvará ativo, se houver
     */
    public Optional<AlvaraDTO> buscarPorNumero(String numero) {
        if (numero == null) {
            return Optional.empty();
        }
        return consultarPrimeiro(qb -> qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false)
                .and().eq(Alvara.COLUNA_NUMERO, arg(numero)));
    }

    /**
     * Cria ou substitui o alvará da obra {@code dto.obraId()} (decisão D10): se a obra já tem alvará ativo, ele é
     * <b>atualizado</b> mantendo o mesmo id (o id do DTO é ignorado); senão, um alvará novo é inserido.
     *
     * @param dto dados do alvará
     * @return o alvará gravado
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException             se algum campo for inválido
     * @throws br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException se a obra não existir
     * @throws RegraDeNegocioException se o número já for usado por outro alvará ativo
     */
    public AlvaraDTO salvarDaObra(AlvaraDTO dto) {
        Objects.requireNonNull(dto, "dto");
        return banco.emTransacao(() -> {
            Optional<AlvaraDTO> existente = buscarPorObra(dto.obraId());
            if (existente.isPresent()) {
                return atualizar(comId(dto, existente.get().id()));
            }
            return inserir(dto);
        });
    }

    @Override
    protected void ordenar(QueryBuilder<Alvara, String> qb) throws SQLException {
        qb.orderBy(Alvara.COLUNA_NUMERO, true);
    }

    @Override
    protected AlvaraDTO prepararInsercao(AlvaraDTO novo) {
        return validar(novo);
    }

    @Override
    protected AlvaraDTO prepararAtualizacao(AlvaraDTO novo, AlvaraDTO atual) {
        return validar(novo);
    }

    private AlvaraDTO validar(AlvaraDTO alvara) {
        RegrasAlvara.validar(alvara);
        exigir(repositorios.obras().buscarPorId(alvara.obraId()), NomesEntidade.OBRA, alvara.obraId());
        buscarPorObra(alvara.obraId())
                .filter(outro -> !outro.id().equals(alvara.id()))
                .ifPresent(outro -> {
                    throw new RegraDeNegocioException("A obra já possui um alvará ativo (nº " + outro.numero()
                            + "). Edite-o ou exclua-o antes de cadastrar outro.");
                });
        buscarPorNumero(alvara.numero())
                .filter(outro -> !outro.id().equals(alvara.id()))
                .ifPresent(outro -> {
                    throw new RegraDeNegocioException("Já existe um alvará com o número " + alvara.numero() + ".");
                });
        return alvara;
    }

    private static AlvaraDTO comId(AlvaraDTO a, String id) {
        return new AlvaraDTO(id, a.criadoEm(), a.atualizadoEm(), a.excluido(), a.obraId(), a.numero(),
                a.orgaoEmissor(), a.dataEmissao(), a.dataValidade());
    }
}
