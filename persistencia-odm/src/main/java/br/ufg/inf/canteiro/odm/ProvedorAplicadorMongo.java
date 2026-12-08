package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador;
import com.mongodb.ConnectionString;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

/**
 * Provedor do {@link AplicadorMongo}, registrado em
 * {@code META-INF/services/br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador}.
 *
 * <p>Endereço: propriedade {@value #PROPRIEDADE_URI}; se ausente, variável de ambiente {@value #VARIAVEL_URI} (a
 * mesma da API); se ausente, {@value #URI_PADRAO}. O banco é o da URI ({@code canteiro} se ela não indicar). O
 * driver conecta sob demanda: o integrador sobe mesmo com o MongoDB fora do ar, e os eventos esperam na fila de
 * reprocessamento.</p>
 */
public class ProvedorAplicadorMongo implements ProvedorAplicador {

    /** Propriedade com a URI do MongoDB. */
    public static final String PROPRIEDADE_URI = "canteiro.mongo.uri";
    /** Variável de ambiente com a URI do MongoDB. */
    public static final String VARIAVEL_URI = "CANTEIRO_MONGO_URI";
    /** URI padrão (tempo limite curto para falhar rápido com o MongoDB fora do ar). */
    public static final String URI_PADRAO = "mongodb://localhost:27017/canteiro?serverSelectionTimeoutMS=5000";
    /** Banco usado quando a URI não indica um. */
    public static final String BANCO_PADRAO = "canteiro";

    private static final Logger LOG = LoggerFactory.getLogger(ProvedorAplicadorMongo.class);

    /** Construtor usado pelo {@link java.util.ServiceLoader}. */
    public ProvedorAplicadorMongo() {
        // sem estado
    }

    /**
     * Banco em que o aplicador grava.
     *
     * @return {@link Origem#BD2}
     */
    @Override
    public Origem banco() {
        return Origem.BD2;
    }

    /**
     * Cria o cliente do MongoDB e o aplicador.
     *
     * @param propriedades configuração; usa {@value #PROPRIEDADE_URI}
     * @return aplicador dono do cliente
     */
    @Override
    public Aplicador criar(Properties propriedades) {
        ConnectionString uri = new ConnectionString(uri(propriedades, System.getenv(VARIAVEL_URI)));
        String banco = uri.getDatabase() != null ? uri.getDatabase() : BANCO_PADRAO;
        MongoClient cliente = MongoClients.create(uri);
        LOG.info("MongoDB do escritório: {} (banco {})", uri.getHosts(), banco);
        return new AplicadorMongo(cliente.getDatabase(banco), cliente);
    }

    /**
     * Escolhe a URI: propriedade, depois variável de ambiente, depois o padrão.
     *
     * @param propriedades configuração
     * @param ambiente     valor da variável de ambiente (pode ser {@code null})
     * @return URI do MongoDB
     */
    static String uri(Properties propriedades, String ambiente) {
        String propriedade = propriedades.getProperty(PROPRIEDADE_URI);
        if (propriedade != null && !propriedade.isBlank()) {
            return propriedade;
        }
        return ambiente != null && !ambiente.isBlank() ? ambiente : URI_PADRAO;
    }
}
