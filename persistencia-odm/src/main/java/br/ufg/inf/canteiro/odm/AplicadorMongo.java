package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import br.ufg.inf.canteiro.comum.sincronizacao.ResultadoAplicacao;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.RecordComponent;
import java.util.Date;
import java.util.Objects;

/**
 * Aplica no MongoDB do escritório ({@code BD2}) os eventos que vêm do canteiro ({@code BD1}).
 *
 * <p>Grava direto pelo driver, sem passar pela API: por isso não gera novo evento (sem eco). "Última escrita
 * vence" é garantida na própria operação, de forma atômica: o documento só é alterado se o seu
 * {@code atualizadoEm} for <b>anterior</b> ao do evento — no empate fica a versão do escritório.</p>
 *
 * <ul>
 *   <li>documento existente e mais antigo: {@code $set} dos campos do DTO e {@code $unset} dos que ficaram nulos
 *       (os demais campos do documento, como o alvará embutido na obra, são preservados);</li>
 *   <li>documento inexistente: {@code insertOne};</li>
 *   <li>alvará: {@code $set} do subdocumento {@code alvara} na obra {@code obraId}; se a obra ainda não chegou ao
 *       MongoDB, a falha é recuperável e o integrador tenta de novo;</li>
 *   <li>exclusão: o DTO chega com {@code excluido = true} e é gravado como qualquer outro (exclusão lógica).</li>
 * </ul>
 */
public class AplicadorMongo implements Aplicador {

    private static final Logger LOG = LoggerFactory.getLogger(AplicadorMongo.class);
    private static final String ATUALIZADO_EM = "atualizadoEm";

    private final MongoDatabase banco;
    private final MongoClient cliente;

    /**
     * Cria o aplicador.
     *
     * @param banco   banco do escritório (ex.: {@code canteiro})
     * @param cliente cliente a fechar em {@link #close()}, ou {@code null} se quem chamou for o dono
     */
    public AplicadorMongo(MongoDatabase banco, MongoClient cliente) {
        this.banco = Objects.requireNonNull(banco, "banco");
        this.cliente = cliente;
    }

    /**
     * Banco em que este aplicador grava.
     *
     * @return {@link Origem#BD2}
     */
    @Override
    public Origem banco() {
        return Origem.BD2;
    }

    /**
     * Aplica o registro do evento no MongoDB.
     *
     * @param evento evento com origem {@code BD1}
     * @return {@link ResultadoAplicacao#APLICADO} ou {@link ResultadoAplicacao#DESCARTADO_LWW}
     * @throws FalhaAplicacaoException definitiva para evento de outra origem ou dados ilegíveis; recuperável para
     *                                 MongoDB fora do ar, obra ainda ausente (alvará) ou conflito de unicidade
     */
    @Override
    public ResultadoAplicacao aplicar(EventoSincronizacao evento) {
        Objects.requireNonNull(evento, "evento");
        if (evento.source() != Origem.BD1) {
            throw FalhaAplicacaoException.definitiva("O MongoDB só recebe eventos do canteiro (BD1), não de "
                    + evento.source(), null);
        }
        RegistroSincronizavel dto;
        try {
            dto = evento.dados();
        } catch (RuntimeException e) {
            throw FalhaAplicacaoException.definitiva("Dados ilegíveis no evento " + evento.eventId() + ": "
                    + e.getMessage(), e);
        }
        if (dto.id() == null || dto.atualizadoEm() == null) {
            throw FalhaAplicacaoException.definitiva("Evento " + evento.eventId() + " sem id ou atualizadoEm", null);
        }
        try {
            if (dto instanceof AlvaraDTO alvara) {
                return aplicarAlvara(alvara);
            }
            return aplicarDocumento(banco.getCollection(Colecoes.de(evento.entity())), dto);
        } catch (MongoException e) {
            throw FalhaAplicacaoException.recuperavel("MongoDB recusou " + evento.entity() + " " + dto.id() + ": "
                    + e.getMessage(), e);
        }
    }

    private ResultadoAplicacao aplicarDocumento(MongoCollection<Document> colecao, RegistroSincronizavel dto) {
        Date remoto = Date.from(dto.atualizadoEm());
        Bson maisAntigo = Filters.and(Filters.eq(ConversorDocumentos.ID, dto.id()), Filters.lt(ATUALIZADO_EM, remoto));
        UpdateResult resultado = colecao.updateOne(maisAntigo, alteracoes(dto));
        if (resultado.getMatchedCount() == 1) {
            return ResultadoAplicacao.APLICADO;
        }
        try {
            colecao.insertOne(ConversorDocumentos.paraDocumento(dto));
            return ResultadoAplicacao.APLICADO;
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                throw e;
            }
            if (colecao.countDocuments(Filters.eq(ConversorDocumentos.ID, dto.id())) > 0) {
                LOG.debug("{} {}: o MongoDB já tem versão igual ou mais recente", colecao.getNamespace(), dto.id());
                return ResultadoAplicacao.DESCARTADO_LWW;
            }
            // outro documento ocupa a mesma chave única (ex.: mesma ordem de etapa na obra)
            throw e;
        }
    }

    private ResultadoAplicacao aplicarAlvara(AlvaraDTO alvara) {
        MongoCollection<Document> obras = banco.getCollection(Colecoes.OBRAS);
        String campo = Colecoes.CAMPO_ALVARA;
        Bson semAlvaraOuMaisAntigo = Filters.and(Filters.eq(ConversorDocumentos.ID, alvara.obraId()),
                Filters.or(Filters.eq(campo, null),
                        Filters.lt(campo + "." + ATUALIZADO_EM, Date.from(alvara.atualizadoEm()))));
        Document set = new Document("$set", new Document(campo, ConversorDocumentos.paraAlvaraEmbutido(alvara)));
        if (obras.updateOne(semAlvaraOuMaisAntigo, set).getMatchedCount() == 1) {
            return ResultadoAplicacao.APLICADO;
        }
        if (obras.countDocuments(Filters.eq(ConversorDocumentos.ID, alvara.obraId())) == 0) {
            throw FalhaAplicacaoException.recuperavel("A obra " + alvara.obraId() + " do alvará " + alvara.id()
                    + " ainda não existe no MongoDB", null);
        }
        return ResultadoAplicacao.DESCARTADO_LWW;
    }

    private static Document alteracoes(RegistroSincronizavel dto) {
        Document set = new Document();
        Document unset = new Document();
        for (RecordComponent componente : dto.getClass().getRecordComponents()) {
            String nome = componente.getName();
            if ("id".equals(nome)) {
                continue;
            }
            Object valor;
            try {
                valor = ConversorDocumentos.paraBson(componente.getAccessor().invoke(dto));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Não foi possível ler " + nome, e);
            }
            if (valor == null) {
                unset.append(nome, "");
            } else {
                set.append(nome, valor);
            }
        }
        Document alteracoes = new Document("$set", set);
        if (!unset.isEmpty()) {
            alteracoes.append("$unset", unset);
        }
        return alteracoes;
    }

    /**
     * Fecha o cliente do MongoDB, se o aplicador for o dono dele.
     */
    @Override
    public void close() {
        if (cliente != null) {
            cliente.close();
        }
    }
}
