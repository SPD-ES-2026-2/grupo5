package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.ServiceLoader;

/**
 * Descobre os aplicadores instalados no classpath ({@link ServiceLoader} de {@link ProvedorAplicador}) e cria um
 * para cada banco de destino.
 */
public final class CarregadorAplicadores {

    private static final Logger LOG = LoggerFactory.getLogger(CarregadorAplicadores.class);

    private CarregadorAplicadores() {
    }

    /**
     * Cria os aplicadores de todos os provedores registrados no classpath.
     *
     * @param propriedades configuração repassada aos provedores
     * @return aplicador de cada banco encontrado (pode ser vazio)
     * @throws IllegalStateException se dois provedores gravarem no mesmo banco
     */
    public static Map<Origem, Aplicador> carregar(Properties propriedades) {
        return carregar(ServiceLoader.load(ProvedorAplicador.class), propriedades);
    }

    /**
     * Cria os aplicadores dos provedores informados.
     *
     * @param provedores   provedores a usar
     * @param propriedades configuração repassada aos provedores
     * @return aplicador de cada banco
     * @throws IllegalStateException se dois provedores gravarem no mesmo banco
     */
    public static Map<Origem, Aplicador> carregar(Iterable<? extends ProvedorAplicador> provedores,
                                                  Properties propriedades) {
        Objects.requireNonNull(propriedades, "propriedades");
        Map<Origem, Aplicador> aplicadores = new EnumMap<>(Origem.class);
        try {
            for (ProvedorAplicador provedor : provedores) {
                if (aplicadores.containsKey(provedor.banco())) {
                    throw new IllegalStateException("Mais de um aplicador para " + provedor.banco() + ": "
                            + provedor.getClass().getName());
                }
                Aplicador aplicador = provedor.criar(propriedades);
                aplicadores.put(provedor.banco(), aplicador);
                LOG.info("Aplicador para {} instalado: {}", provedor.banco(), aplicador.getClass().getSimpleName());
            }
        } catch (RuntimeException e) {
            fechar(aplicadores);
            throw e;
        }
        for (Origem banco : Origem.values()) {
            if (!aplicadores.containsKey(banco)) {
                LOG.warn("Nenhum aplicador para {}: eventos destinados a ele serão apenas registrados no log", banco);
            }
        }
        return aplicadores;
    }

    /**
     * Fecha todos os aplicadores, registrando (sem propagar) eventuais erros.
     *
     * @param aplicadores aplicadores a fechar
     */
    public static void fechar(Map<Origem, Aplicador> aplicadores) {
        for (Aplicador aplicador : aplicadores.values()) {
            try {
                aplicador.close();
            } catch (Exception e) {
                LOG.warn("Erro ao fechar {}: {}", aplicador.getClass().getSimpleName(), e.getMessage());
            }
        }
    }
}
