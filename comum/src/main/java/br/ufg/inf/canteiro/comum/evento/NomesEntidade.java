package br.ufg.inf.canteiro.comum.evento;

import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nomes das entidades no campo {@code entity} do evento e a classe de DTO correspondente.
 */
public final class NomesEntidade {

    /** Obra. */
    public static final String OBRA = "Obra";
    /** Alvará (1:1 com obra). */
    public static final String ALVARA = "Alvara";
    /** Etapa (1:N com obra). */
    public static final String ETAPA = "Etapa";
    /** Ocorrência (1:N com etapa). */
    public static final String OCORRENCIA = "Ocorrencia";
    /** Funcionário. */
    public static final String FUNCIONARIO = "Funcionario";
    /** Alocação (N:M funcionário–obra). */
    public static final String ALOCACAO = "Alocacao";
    /** Material. */
    public static final String MATERIAL = "Material";
    /** Consumo (N:M material–etapa). */
    public static final String CONSUMO = "Consumo";

    private static final Map<String, Class<? extends RegistroSincronizavel>> CLASSES = new LinkedHashMap<>();

    static {
        CLASSES.put(OBRA, ObraDTO.class);
        CLASSES.put(ALVARA, AlvaraDTO.class);
        CLASSES.put(ETAPA, EtapaDTO.class);
        CLASSES.put(OCORRENCIA, OcorrenciaDTO.class);
        CLASSES.put(FUNCIONARIO, FuncionarioDTO.class);
        CLASSES.put(ALOCACAO, AlocacaoDTO.class);
        CLASSES.put(MATERIAL, MaterialDTO.class);
        CLASSES.put(CONSUMO, ConsumoDTO.class);
    }

    private NomesEntidade() {
    }

    /**
     * Devolve todos os nomes válidos, na ordem de dependência (pais antes dos filhos).
     *
     * @return lista imutável de nomes
     */
    public static List<String> todos() {
        return List.copyOf(CLASSES.keySet());
    }

    /**
     * Indica se o nome é de uma entidade sincronizável.
     *
     * @param nome nome a verificar
     * @return {@code true} se for válido
     */
    public static boolean valido(String nome) {
        return nome != null && CLASSES.containsKey(nome);
    }

    /**
     * Devolve a classe de DTO de uma entidade.
     *
     * @param nome nome da entidade (ex.: {@code Etapa})
     * @return classe do DTO
     * @throws IllegalArgumentException se o nome não for de uma entidade conhecida
     */
    public static Class<? extends RegistroSincronizavel> classeDTO(String nome) {
        Class<? extends RegistroSincronizavel> classe = CLASSES.get(nome);
        if (classe == null) {
            throw new IllegalArgumentException("Entidade desconhecida: " + nome);
        }
        return classe;
    }

    /**
     * Devolve o nome da entidade representada por um DTO.
     *
     * @param dto DTO de uma das entidades
     * @return nome da entidade
     * @throws IllegalArgumentException se o tipo do DTO não for conhecido
     */
    public static String nomeDe(RegistroSincronizavel dto) {
        for (Map.Entry<String, Class<? extends RegistroSincronizavel>> e : CLASSES.entrySet()) {
            if (e.getValue().isInstance(dto)) {
                return e.getKey();
            }
        }
        throw new IllegalArgumentException("Tipo de DTO desconhecido: " + dto.getClass().getName());
    }
}
