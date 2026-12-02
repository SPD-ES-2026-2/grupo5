package br.ufg.inf.canteiro.api.config;

import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.EventoPendente;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cria os índices do MongoDB, inclusive os únicos <strong>parciais</strong> que garantem unicidade só entre os
 * registros não excluídos (ver {@code docs/07-decisoes.md}, D9).
 *
 * <p>Roda como tarefa agendada, logo após a inicialização e de novo a cada minuto até conseguir: assim a API
 * sobe mesmo com o MongoDB fora do ar. {@code createIndex} é idempotente.</p>
 */
@Component
public class IndicesMongo {

    private static final Logger LOG = LoggerFactory.getLogger(IndicesMongo.class);
    private static final String EXCLUIDO = "excluido";

    private final MongoTemplate mongo;
    private volatile boolean criados;

    /**
     * Cria o componente.
     *
     * @param mongo acesso ao MongoDB
     */
    public IndicesMongo(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    /**
     * Garante a existência dos índices; não faz nada se já foram criados nesta execução.
     *
     * @return {@code true} se os índices existem ao final da chamada
     */
    @Scheduled(initialDelay = 0, fixedDelayString = "${canteiro.mongo.intervalo-indices:60s}")
    public boolean garantirIndices() {
        if (criados) {
            return true;
        }
        try {
            criarIndices();
            criados = true;
            LOG.info("Índices do MongoDB verificados/criados");
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível criar os índices do MongoDB agora (nova tentativa em breve): {}",
                    e.getMessage());
        }
        return criados;
    }

    private void criarIndices() {
        // únicos parciais: valem só entre os não excluídos
        mongo.indexOps(ObraDocumento.class).createIndex(new Index().on("alvara.numero", Sort.Direction.ASC)
                .named("ux_obras_alvara_numero").unique()
                .partial(PartialIndexFilter.of(Criteria.where("alvara.excluido").is(false))));
        mongo.indexOps(EtapaDocumento.class).createIndex(new Index()
                .on("obraId", Sort.Direction.ASC).on("ordem", Sort.Direction.ASC)
                .named("ux_etapas_obra_ordem").unique()
                .partial(PartialIndexFilter.of(Criteria.where(EXCLUIDO).is(false))));
        mongo.indexOps(FuncionarioDocumento.class).createIndex(new Index().on("cpf", Sort.Direction.ASC)
                .named("ux_funcionarios_cpf").unique()
                .partial(PartialIndexFilter.of(Criteria.where(EXCLUIDO).is(false))));

        // referências (consultas por pai)
        simples(EtapaDocumento.class, "obraId");
        simples(OcorrenciaDocumento.class, "etapaId");
        simples(AlocacaoDocumento.class, "funcionarioId");
        simples(AlocacaoDocumento.class, "obraId");
        simples(ConsumoDocumento.class, "materialId");
        simples(ConsumoDocumento.class, "etapaId");
        simples(EventoPendente.class, "criadoEm");
    }

    private void simples(Class<?> documento, String campo) {
        mongo.indexOps(documento).createIndex(new Index().on(campo, Sort.Direction.ASC).named("ix_" + campo));
    }

    /**
     * Indica se os índices já foram criados nesta execução.
     *
     * @return {@code true} se criados
     */
    public boolean isCriados() {
        return criados;
    }
}
