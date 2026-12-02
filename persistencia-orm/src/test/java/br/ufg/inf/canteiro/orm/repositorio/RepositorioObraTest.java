package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.modelo.Obra;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static br.ufg.inf.canteiro.orm.Exemplos.comStatus;
import static br.ufg.inf.canteiro.orm.Exemplos.obra;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioObraTest extends TesteComBanco {

    @Test
    @DisplayName("inserir gera id UUID e preenche os carimbos de tempo")
    void deveGerarIdECarimbosQuandoInsereSemId() {
        ObraDTO salva = repos.obras().inserir(obra());

        assertThat(UUID.fromString(salva.id())).isNotNull();
        assertThat(salva.criadoEm()).isEqualTo(AGORA);
        assertThat(salva.atualizadoEm()).isEqualTo(AGORA);
        assertThat(salva.excluido()).isFalse();
        assertThat(repos.obras().buscarPorId(salva.id())).contains(salva);
    }

    @Test
    @DisplayName("inserir mantém o id informado")
    void deveManterIdQuandoInsereComId() {
        String id = Exemplos.id();
        ObraDTO o = obra();

        ObraDTO salva = repos.obras().inserir(new ObraDTO(id, null, null, false, o.nome(), o.endereco(), o.cidade(),
                o.uf(), o.responsavelTecnico(), o.dataInicio(), o.dataPrevistaFim(), o.status()));

        assertThat(salva.id()).isEqualTo(id);
    }

    @Test
    @DisplayName("inserir com id já usado é rejeitado")
    void deveRejeitarQuandoIdJaExiste() {
        ObraDTO salva = novaObra();

        assertThatThrownBy(() -> repos.obras().inserir(salva)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("status nulo vira PLANEJADA na inserção")
    void deveAssumirPlanejadaQuandoStatusNulo() {
        ObraDTO salva = repos.obras().inserir(comStatus(obra(), null));

        assertThat(salva.status()).isEqualTo(StatusObra.PLANEJADA);
    }

    @Test
    @DisplayName("campos inválidos lançam ValidacaoException e nada é gravado")
    void deveRejeitarQuandoCamposInvalidos() {
        ObraDTO invalida = new ObraDTO(null, null, null, false, "AB", "Rua", "Goiânia", "XX", null,
                AGORA.atZone(java.time.ZoneOffset.UTC).toLocalDate(), null, StatusObra.PLANEJADA);

        assertThatThrownBy(() -> repos.obras().inserir(invalida))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKeys("nome", "uf", "dataPrevistaFim"));
        assertThat(repos.obras().contar()).isZero();
        assertThat(repos.outbox().contar()).isZero();
    }

    @Test
    @DisplayName("buscarPorId devolve vazio para id inexistente ou nulo")
    void deveDevolverVazioQuandoIdNaoExiste() {
        assertThat(repos.obras().buscarPorId(Exemplos.id())).isEmpty();
        assertThat(repos.obras().buscarPorId(null)).isEmpty();
    }

    @Test
    @DisplayName("listar ordena por nome e omite excluídas")
    void deveListarPorNomeSemExcluidasQuandoHaExcluida() {
        repos.obras().inserir(obra("Edifício Cerrado"));
        ObraDTO excluida = repos.obras().inserir(obra("Casa Aroeira"));
        repos.obras().inserir(obra("Bloco Buriti"));
        repos.obras().excluir(excluida.id());

        assertThat(repos.obras().listar()).extracting(ObraDTO::nome).containsExactly("Bloco Buriti", "Edifício Cerrado");
        assertThat(repos.obras().contar()).isEqualTo(2);
    }

    @Test
    @DisplayName("listarPorStatus filtra pelo status")
    void deveFiltrarQuandoListaPorStatus() {
        repos.obras().inserir(obra("Edifício Cerrado"));
        repos.obras().inserir(comStatus(obra("Casa Aroeira"), StatusObra.PLANEJADA));

        assertThat(repos.obras().listarPorStatus(StatusObra.PLANEJADA)).extracting(ObraDTO::nome)
                .containsExactly("Casa Aroeira");
    }

    @Test
    @DisplayName("atualizar mantém criadoEm e avança atualizadoEm")
    void deveManterCriadoEmQuandoAtualiza() {
        ObraDTO salva = novaObra();
        relogio.avancar(Duration.ofMinutes(5));

        ObraDTO atualizada = repos.obras().atualizar(new ObraDTO(salva.id(), null, null, true, "Residencial Ipê II",
                salva.endereco(), salva.cidade(), salva.uf(), null, salva.dataInicio(), salva.dataPrevistaFim(),
                salva.status()));

        assertThat(atualizada.criadoEm()).isEqualTo(AGORA);
        assertThat(atualizada.atualizadoEm()).isEqualTo(AGORA.plus(Duration.ofMinutes(5)));
        assertThat(atualizada.excluido()).isFalse();
        assertThat(repos.obras().buscarPorId(salva.id())).contains(atualizada);
    }

    @Test
    @DisplayName("atualizadoEm sempre cresce, mesmo com o relógio parado")
    void deveAvancarAtualizadoEmQuandoRelogioNaoAndou() {
        ObraDTO salva = novaObra();

        ObraDTO atualizada = repos.obras().atualizar(salva);

        assertThat(atualizada.atualizadoEm()).isAfter(salva.atualizadoEm());
    }

    @Test
    @DisplayName("transição de status não permitida é rejeitada")
    void deveRejeitarQuandoTransicaoDeStatusInvalida() {
        ObraDTO salva = novaObra();

        assertThatThrownBy(() -> repos.obras().atualizar(comStatus(salva, StatusObra.PLANEJADA)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("concluir obra com etapa pendente gravada é rejeitado")
    void deveRejeitarConclusaoQuandoHaEtapaPendente() {
        ObraDTO salva = novaObra();
        repos.etapas().inserir(Exemplos.etapa(salva.id(), 1, 100));
        repos.etapas().inserir(Exemplos.etapa(salva.id(), 2, 60));

        assertThatThrownBy(() -> repos.obras().atualizar(comStatus(salva, StatusObra.CONCLUIDA)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("etapas");
    }

    @Test
    @DisplayName("concluir obra com todas as etapas concluídas é permitido")
    void devePermitirConclusaoQuandoTodasEtapasConcluidas() {
        ObraDTO salva = novaObra();
        EtapaDTO etapa = repos.etapas().inserir(Exemplos.etapa(salva.id(), 1, 50));
        repos.etapas().atualizar(Exemplos.comPercentual(etapa, 100));

        ObraDTO concluida = repos.obras().atualizar(comStatus(salva, StatusObra.CONCLUIDA));

        assertThat(concluida.status()).isEqualTo(StatusObra.CONCLUIDA);
    }

    @Test
    @DisplayName("atualizar obra inexistente lança EntidadeNaoEncontradaException; sem id, ValidacaoException")
    void deveLancarExcecaoQuandoAtualizaInexistenteOuSemId() {
        ObraDTO semId = obra();
        ObraDTO inexistente = new ObraDTO(Exemplos.id(), null, null, false, semId.nome(), semId.endereco(),
                semId.cidade(), semId.uf(), null, semId.dataInicio(), semId.dataPrevistaFim(), semId.status());

        assertThatThrownBy(() -> repos.obras().atualizar(inexistente))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
        assertThatThrownBy(() -> repos.obras().atualizar(semId)).isInstanceOf(ValidacaoException.class);
    }

    @Test
    @DisplayName("excluir é lógico: some das consultas mas a linha continua no banco")
    void deveExcluirLogicamenteQuandoExclui() {
        ObraDTO salva = novaObra();
        relogio.avancar(Duration.ofSeconds(30));

        repos.obras().excluir(salva.id());

        assertThat(repos.obras().buscarPorId(salva.id())).isEmpty();
        assertThat(repos.obras().listar()).isEmpty();
        assertThat(sqlCru("SELECT excluido, atualizado_em FROM obra").get(0))
                .containsExactly("1", "2026-12-02T13:48:30.000000000Z");
    }

    @Test
    @DisplayName("excluir obra inexistente ou já excluída lança EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoExcluiDuasVezes() {
        ObraDTO salva = novaObra();
        repos.obras().excluir(salva.id());

        assertThatThrownBy(() -> repos.obras().excluir(salva.id()))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
        assertThatThrownBy(() -> repos.obras().atualizar(salva))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("as escritas também aceitam a entidade ORMLite e devolvem a entidade relida")
    void deveAceitarEntidadeQuandoInsereEAtualiza() {
        Obra entidade = br.ufg.inf.canteiro.orm.mapper.ObraMapper.paraEntidade(obra());

        Obra salva = repos.obras().inserir(entidade);
        salva.setNome("Residencial Ipê — Torre B");
        Obra atualizada = repos.obras().atualizar(salva);

        assertThat(salva.getId()).isNotNull();
        assertThat(salva.getEtapas()).isNotNull().isEmpty();
        assertThat(atualizada.getNome()).isEqualTo("Residencial Ipê — Torre B");
        assertThat(repos.obras().buscarEntidadePorId(salva.getId())).map(Obra::getNome)
                .contains("Residencial Ipê — Torre B");
    }
}
