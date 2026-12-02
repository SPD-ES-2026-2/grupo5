package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Base dos testes de services: um SQLite novo em {@code @TempDir} por teste, relógio fixo em
 * 02/12/2026 10:00 (Brasília) e atalhos para montar o cenário.
 */
abstract class CenarioDeTeste {

    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-02T13:00:00Z"), FUSO);
    static final LocalDate HOJE = LocalDate.of(2026, 12, 2);
    static final String CPF_VALIDO = "52998224725";
    static final String CPF_VALIDO_2 = "11144477735";

    @TempDir
    Path pasta;

    Banco banco;
    Repositorios repos;

    @BeforeEach
    void abrirBanco() {
        banco = new Banco("jdbc:sqlite:" + pasta.resolve("teste.sqlite"), RELOGIO);
        repos = new Repositorios(banco);
    }

    @AfterEach
    void fecharBanco() {
        banco.close();
    }

    ObraDTO novaObra(String nome) {
        return repos.obras().inserir(new ObraDTO(null, null, null, false, nome, "Rua 10, 100", "Goiânia", "GO",
                "Eng. Ana", LocalDate.of(2026, 1, 10), LocalDate.of(2027, 6, 30), StatusObra.EM_ANDAMENTO));
    }

    EtapaDTO novaEtapa(String obraId, int ordem, int percentual) {
        return repos.etapas().inserir(new EtapaDTO(null, null, null, false, obraId, "Etapa " + ordem, ordem,
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 8, 31), percentual, null));
    }

    FuncionarioDTO novoFuncionario(String nome, String cpf) {
        return repos.funcionarios().inserir(new FuncionarioDTO(null, null, null, false, nome, cpf, Funcao.PEDREIRO,
                "62999998888", true));
    }

    MaterialDTO novoMaterial(String nome, Unidade unidade, String custo) {
        return repos.materiais().inserir(new MaterialDTO(null, null, null, false, nome, unidade,
                new BigDecimal(custo)));
    }
}
