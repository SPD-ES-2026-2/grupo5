package br.ufg.inf.canteiro.comum.sincronizacao;

import br.ufg.inf.canteiro.comum.evento.Origem;

import java.util.Properties;

/**
 * Fábrica de {@link Aplicador}, descoberta pelo {@link java.util.ServiceLoader}.
 *
 * <p>Cada módulo que sabe gravar num banco registra a sua implementação no arquivo
 * {@code META-INF/services/br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador}. A implementação precisa
 * de um construtor público sem parâmetros.</p>
 */
public interface ProvedorAplicador {

    /**
     * Banco em que os aplicadores criados por este provedor gravam.
     *
     * @return {@code BD1} ou {@code BD2}
     */
    Origem banco();

    /**
     * Cria o aplicador lendo a configuração necessária (endereço do banco etc.).
     *
     * @param propriedades configuração do processo (normalmente {@link System#getProperties()})
     * @return aplicador pronto para uso
     * @throws RuntimeException se não for possível abrir o banco
     */
    Aplicador criar(Properties propriedades);
}
