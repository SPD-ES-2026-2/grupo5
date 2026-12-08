package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import org.bson.Document;
import org.bson.types.Decimal128;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Date;
import java.util.Objects;
import java.util.Set;

/**
 * Transformação DTO ↔ documento BSON, no mesmo formato que o Spring Data grava na API do escritório.
 *
 * <ul>
 *   <li>campo {@code id} → {@code _id} (no alvará embutido continua {@code id});</li>
 *   <li>{@link Instant} → data BSON; {@link LocalDate} → data BSON à meia-noite UTC;</li>
 *   <li>{@link BigDecimal} → {@link Decimal128} (sem perder casas decimais);</li>
 *   <li>enum → nome; campos nulos não são gravados;</li>
 *   <li>o alvará vira subdocumento da obra, sem o {@code obraId}.</li>
 * </ul>
 *
 * <p>Os campos são os componentes dos records de DTO do módulo {@code comum}, na mesma ordem.</p>
 */
public final class ConversorDocumentos {

    /** Nome do identificador nos documentos de coleção. */
    public static final String ID = "_id";

    private static final Set<String> FORA_DO_ALVARA_EMBUTIDO = Set.of("obraId");

    private ConversorDocumentos() {
    }

    /**
     * Converte um DTO no documento da sua coleção.
     *
     * @param dto DTO de qualquer entidade com coleção própria
     * @return documento com {@code _id}
     */
    public static Document paraDocumento(RegistroSincronizavel dto) {
        Objects.requireNonNull(dto, "dto");
        Document documento = new Document();
        for (RecordComponent componente : dto.getClass().getRecordComponents()) {
            Object valor = paraBson(ler(componente, dto));
            if (valor != null) {
                documento.append(nomeNoDocumento(componente.getName()), valor);
            }
        }
        return documento;
    }

    /**
     * Converte um alvará no subdocumento embutido na obra.
     *
     * @param alvara DTO do alvará
     * @return subdocumento (com {@code id}, sem {@code obraId})
     */
    public static Document paraAlvaraEmbutido(AlvaraDTO alvara) {
        Objects.requireNonNull(alvara, "alvara");
        Document documento = new Document();
        for (RecordComponent componente : AlvaraDTO.class.getRecordComponents()) {
            Object valor = paraBson(ler(componente, alvara));
            if (valor != null && !FORA_DO_ALVARA_EMBUTIDO.contains(componente.getName())) {
                documento.append(componente.getName(), valor);
            }
        }
        return documento;
    }

    /**
     * Converte um documento lido do MongoDB no DTO.
     *
     * @param documento documento da coleção
     * @param tipo      classe do DTO
     * @param <T>       tipo do DTO
     * @return DTO
     */
    public static <T extends RegistroSincronizavel> T paraDTO(Document documento, Class<T> tipo) {
        Objects.requireNonNull(documento, "documento");
        RecordComponent[] componentes = tipo.getRecordComponents();
        Object[] valores = new Object[componentes.length];
        for (int i = 0; i < componentes.length; i++) {
            valores[i] = deBson(documento.get(nomeNoDocumento(componentes[i].getName())), componentes[i].getType());
        }
        return construir(tipo, componentes, valores);
    }

    /**
     * Converte o alvará embutido de uma obra no DTO.
     *
     * @param subdocumento campo {@code alvara} da obra
     * @param obraId       id da obra que contém o alvará
     * @return DTO do alvará
     */
    public static AlvaraDTO alvaraDeEmbutido(Document subdocumento, String obraId) {
        Objects.requireNonNull(subdocumento, "subdocumento");
        RecordComponent[] componentes = AlvaraDTO.class.getRecordComponents();
        Object[] valores = new Object[componentes.length];
        for (int i = 0; i < componentes.length; i++) {
            String nome = componentes[i].getName();
            valores[i] = "obraId".equals(nome) ? obraId : deBson(subdocumento.get(nome), componentes[i].getType());
        }
        return construir(AlvaraDTO.class, componentes, valores);
    }

    /**
     * Converte um valor Java no valor BSON gravado (data, {@link Decimal128}, nome do enum...).
     *
     * @param valor valor do DTO (pode ser {@code null})
     * @return valor para o documento
     */
    public static Object paraBson(Object valor) {
        if (valor instanceof Instant instante) {
            return Date.from(instante);
        }
        if (valor instanceof LocalDate data) {
            return Date.from(data.atStartOfDay(ZoneOffset.UTC).toInstant());
        }
        if (valor instanceof BigDecimal decimal) {
            return new Decimal128(decimal);
        }
        if (valor instanceof Enum<?> constante) {
            return constante.name();
        }
        return valor;
    }

    private static String nomeNoDocumento(String componente) {
        return "id".equals(componente) ? ID : componente;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object deBson(Object valor, Class<?> tipo) {
        if (valor == null) {
            if (tipo == int.class) {
                return 0;
            }
            return tipo == boolean.class ? Boolean.FALSE : null;
        }
        if (tipo == Instant.class) {
            return ((Date) valor).toInstant();
        }
        if (tipo == LocalDate.class) {
            return LocalDate.ofInstant(((Date) valor).toInstant(), ZoneOffset.UTC);
        }
        if (tipo == BigDecimal.class) {
            return valor instanceof Decimal128 d ? d.bigDecimalValue() : new BigDecimal(valor.toString());
        }
        if (tipo.isEnum()) {
            return Enum.valueOf((Class<Enum>) tipo, valor.toString());
        }
        if (tipo == int.class) {
            return ((Number) valor).intValue();
        }
        return valor;
    }

    private static Object ler(RecordComponent componente, Object dto) {
        try {
            return componente.getAccessor().invoke(dto);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Não foi possível ler " + componente.getName(), e);
        }
    }

    private static <T> T construir(Class<T> tipo, RecordComponent[] componentes, Object[] valores) {
        try {
            Class<?>[] tipos = Arrays.stream(componentes).map(RecordComponent::getType).toArray(Class<?>[]::new);
            Constructor<T> construtor = tipo.getDeclaredConstructor(tipos);
            return construtor.newInstance(valores);
        } catch (InvocationTargetException e) {
            throw new IllegalArgumentException("Documento incompatível com " + tipo.getSimpleName() + ": "
                    + e.getCause().getMessage(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Não foi possível criar " + tipo.getSimpleName(), e);
        }
    }
}
