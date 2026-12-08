package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.evento.NomesEntidade;

import java.util.Map;

/**
 * Nome da coleção do MongoDB de cada entidade — os mesmos que a API do escritório usa.
 *
 * <p>O alvará não tem coleção: fica embutido no documento da obra, no campo {@value #CAMPO_ALVARA}.</p>
 */
public final class Colecoes {

    /** Coleção das obras (com o alvará embutido). */
    public static final String OBRAS = "obras";
    /** Campo da obra que guarda o alvará. */
    public static final String CAMPO_ALVARA = "alvara";

    private static final Map<String, String> POR_ENTIDADE = Map.of(
            NomesEntidade.OBRA, OBRAS,
            NomesEntidade.ETAPA, "etapas",
            NomesEntidade.OCORRENCIA, "ocorrencias",
            NomesEntidade.FUNCIONARIO, "funcionarios",
            NomesEntidade.ALOCACAO, "alocacoes",
            NomesEntidade.MATERIAL, "materiais",
            NomesEntidade.CONSUMO, "consumos");

    private Colecoes() {
    }

    /**
     * Coleção de uma entidade que tem documento próprio.
     *
     * @param entidade nome da entidade (ex.: {@code Etapa})
     * @return nome da coleção
     * @throws IllegalArgumentException para {@code Alvara} (embutido) ou nome desconhecido
     */
    public static String de(String entidade) {
        String colecao = POR_ENTIDADE.get(entidade);
        if (colecao == null) {
            throw new IllegalArgumentException("Entidade sem coleção própria: " + entidade);
        }
        return colecao;
    }
}
