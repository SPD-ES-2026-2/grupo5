package br.ufg.inf.canteiro.orm.sincronizacao;

import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador;
import br.ufg.inf.canteiro.orm.Banco;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Properties;

/**
 * Provedor do {@link AplicadorSqlite}, registrado em
 * {@code META-INF/services/br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador}.
 *
 * <p>Abre o arquivo indicado pela propriedade {@value Banco#PROPRIEDADE_URL} (o mesmo do desktop; padrão
 * {@code ~/.canteiro/canteiro.sqlite}) e apaga recebimentos com mais de {@link #RETENCAO_RECEBIMENTOS}.</p>
 */
public class ProvedorAplicadorSqlite implements ProvedorAplicador {

    /** Por quanto tempo os avisos de recebimento ficam guardados. */
    public static final Duration RETENCAO_RECEBIMENTOS = Duration.ofDays(7);

    private static final Logger LOG = LoggerFactory.getLogger(ProvedorAplicadorSqlite.class);

    /** Construtor usado pelo {@link java.util.ServiceLoader}. */
    public ProvedorAplicadorSqlite() {
        // sem estado
    }

    /**
     * Banco em que o aplicador grava.
     *
     * @return {@link Origem#BD1}
     */
    @Override
    public Origem banco() {
        return Origem.BD1;
    }

    /**
     * Abre o SQLite e cria o aplicador.
     *
     * @param propriedades configuração; usa {@value Banco#PROPRIEDADE_URL}
     * @return aplicador dono do banco aberto
     */
    @Override
    public Aplicador criar(Properties propriedades) {
        String url = propriedades.getProperty(Banco.PROPRIEDADE_URL, Banco.urlConfigurada());
        Banco banco = new Banco(url);
        AplicadorSqlite aplicador = new AplicadorSqlite(banco, true);
        int apagados = aplicador.repositorios().recebimentos()
                .limparAntesDe(banco.getRelogio().instant().minus(RETENCAO_RECEBIMENTOS));
        LOG.info("SQLite do canteiro: {}{}", url, apagados > 0 ? " (" + apagados + " aviso(s) antigos apagados)" : "");
        return aplicador;
    }
}
