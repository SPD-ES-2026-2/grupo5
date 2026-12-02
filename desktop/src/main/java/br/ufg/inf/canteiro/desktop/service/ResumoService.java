package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.CalculadoraResumoObra;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.desktop.model.CartaoObra;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Calcula o {@link ResumoObraDTO} de uma obra (percentual geral, atraso, custo de materiais, equipe e alvará)
 * reunindo os dados no SQLite e delegando o cálculo à função pura {@link CalculadoraResumoObra} de {@code comum},
 * a mesma usada pela API.
 */
public class ResumoService {

    private final Repositorios repos;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param repos   repositórios do SQLite
     * @param relogio relógio que define o "hoje" do resumo
     */
    public ResumoService(Repositorios repos, Clock relogio) {
        this.repos = Objects.requireNonNull(repos, "repos");
        this.relogio = Objects.requireNonNull(relogio, "relogio");
    }

    /**
     * Calcula o resumo de uma obra pelo id.
     *
     * @param obraId id da obra
     * @return o resumo calculado na data de hoje
     * @throws EntidadeNaoEncontradaException se a obra não existir
     */
    public ResumoObraDTO resumir(String obraId) {
        ObraDTO obra = repos.obras().buscarPorId(obraId)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(NomesEntidade.OBRA, obraId));
        return resumir(obra);
    }

    /**
     * Calcula o resumo de uma obra já carregada.
     *
     * @param obra obra a resumir
     * @return o resumo calculado na data de hoje
     */
    public ResumoObraDTO resumir(ObraDTO obra) {
        return CalculadoraResumoObra.calcular(obra,
                repos.alvaras().buscarPorObra(obra.id()).orElse(null),
                repos.etapas().listarPorObra(obra.id()),
                repos.ocorrencias().listarPorObra(obra.id()),
                repos.consumos().listarPorObra(obra.id()),
                repos.alocacoes().listarPorObra(obra.id()),
                hoje());
    }

    /**
     * Monta os cards do painel: uma entrada por obra não excluída, em ordem de nome.
     *
     * @return obras com os respectivos resumos
     */
    public List<CartaoObra> painel() {
        return repos.obras().listar().stream()
                .map(obra -> new CartaoObra(obra, resumir(obra)))
                .toList();
    }

    private LocalDate hoje() {
        return LocalDate.now(relogio);
    }
}
