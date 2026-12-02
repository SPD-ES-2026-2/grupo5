package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.RegrasAlvara;
import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

import static br.ufg.inf.canteiro.desktop.util.Formatadores.textoOuNulo;

/**
 * Casos de uso do {@code Alvara} (1:1 com a obra): consultar, cadastrar ou substituir (mantendo o id) e excluir.
 */
public class AlvaraService {

    private final Repositorios repos;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param repos   repositórios do SQLite
     * @param relogio relógio que define o "hoje" da situação do alvará
     */
    public AlvaraService(Repositorios repos, Clock relogio) {
        this.repos = Objects.requireNonNull(repos, "repos");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
    }

    /**
     * Busca o alvará ativo de uma obra.
     *
     * @param obraId id da obra
     * @return o alvará, se houver
     */
    public Optional<AlvaraDTO> buscarDaObra(String obraId) {
        return repos.alvaras().buscarPorObra(obraId);
    }

    /**
     * Cadastra o alvará da obra ou substitui o existente (o registro mantém o mesmo id).
     *
     * @param alvara dados do formulário ({@code obraId} obrigatório)
     * @return o alvará gravado
     * @throws br.ufg.inf.canteiro.comum.erro.ValidacaoException     se algum campo for inválido
     * @throws br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException se o número já for usado por outro alvará
     */
    public AlvaraDTO salvar(AlvaraDTO alvara) {
        Objects.requireNonNull(alvara, "alvara");
        return repos.alvaras().salvarDaObra(new AlvaraDTO(alvara.id(), alvara.criadoEm(), alvara.atualizadoEm(),
                false, alvara.obraId(), textoOuNulo(alvara.numero()), textoOuNulo(alvara.orgaoEmissor()),
                alvara.dataEmissao(), alvara.dataValidade()));
    }

    /**
     * Exclui logicamente o alvará.
     *
     * @param id id do alvará
     */
    public void excluir(String id) {
        repos.alvaras().excluir(id);
    }

    /**
     * Situação do alvará na data de hoje.
     *
     * @param alvara alvará (nulo = sem alvará)
     * @return situação
     */
    public SituacaoAlvara situacao(AlvaraDTO alvara) {
        return RegrasAlvara.situacao(alvara, LocalDate.now(relogio));
    }
}
