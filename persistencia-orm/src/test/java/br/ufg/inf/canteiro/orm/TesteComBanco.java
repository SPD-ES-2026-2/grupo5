package br.ufg.inf.canteiro.orm;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.orm.modelo.RegistroOutbox;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;
import com.j256.ormlite.dao.GenericRawResults;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

/**
 * Base dos testes que usam banco: um arquivo SQLite novo em {@code @TempDir} por teste e relógio ajustável.
 */
public abstract class TesteComBanco {

    @TempDir
    protected Path pasta;

    protected RelogioAjustavel relogio;
    protected Banco banco;
    protected Repositorios repos;

    @BeforeEach
    void abrirBanco() {
        relogio = new RelogioAjustavel(Exemplos.AGORA);
        banco = new Banco("jdbc:sqlite:" + pasta.resolve("canteiro-teste.sqlite"), relogio);
        repos = new Repositorios(banco);
    }

    @AfterEach
    void fecharBanco() {
        banco.close();
    }

    protected ObraDTO novaObra() {
        return repos.obras().inserir(Exemplos.obra());
    }

    protected EtapaDTO novaEtapa(String obraId, int ordem) {
        return repos.etapas().inserir(Exemplos.etapa(obraId, ordem, 0));
    }

    protected FuncionarioDTO novoFuncionario(String cpf) {
        return repos.funcionarios().inserir(Exemplos.funcionario(cpf));
    }

    protected MaterialDTO novoMaterial() {
        return repos.materiais().inserir(Exemplos.material("Cimento CP-II", Unidade.SACO, "35.90"));
    }

    /** Consulta SQL crua — só nos testes, para conferir como os valores ficaram gravados. */
    protected List<String[]> sqlCru(String sql) {
        try (GenericRawResults<String[]> r = banco.dao(RegistroOutbox.class).queryRaw(sql)) {
            return r.getResults();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    protected String sqlCruValor(String sql) {
        List<String[]> linhas = sqlCru(sql);
        return linhas.isEmpty() ? null : linhas.get(0)[0];
    }

    /** Executa uma instrução SQL crua (ignora o repositório) — só nos testes. */
    protected int executarCru(String sql) throws Exception {
        return banco.dao(RegistroOutbox.class).executeRaw(sql);
    }
}
