package br.ufg.inf.canteiro.comum.json;

import br.ufg.inf.canteiro.comum.Exemplos;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class GsonFactoryTest {

    private final Gson gson = GsonFactory.criar();

    static Stream<RegistroSincronizavel> todosOsDtos() {
        return Exemplos.umDeCadaEntidade();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("todosOsDtos")
    @DisplayName("ida e volta de cada DTO preserva todos os campos")
    void devePreservarCamposQuandoIdaEVolta(RegistroSincronizavel dto) {
        String json = gson.toJson(dto);

        assertThat(gson.fromJson(json, dto.getClass())).isEqualTo(dto);
    }

    @Test
    @DisplayName("grava datas em ISO-8601 e decimais como texto, preservando a escala")
    void deveUsarFormatosDoProjetoQuandoSerializa() {
        ConsumoDTO consumo = Exemplos.consumo(Exemplos.id(), Exemplos.id(), "12.500", "35.90");

        JsonObject json = JsonParser.parseString(gson.toJson(consumo)).getAsJsonObject();

        assertThat(json.get("criadoEm").getAsString()).isEqualTo("2026-12-02T13:48:00Z");
        assertThat(json.get("data").getAsString()).isEqualTo("2026-12-02");
        assertThat(json.get("quantidade").getAsJsonPrimitive().isString()).isTrue();
        assertThat(json.get("quantidade").getAsString()).isEqualTo("12.500");
    }

    @Test
    @DisplayName("escreve campos nulos explicitamente")
    void deveEscreverNulosQuandoCampoOpcionalAusente() {
        ObraDTO o = Exemplos.obra();
        ObraDTO semResponsavel = new ObraDTO(o.id(), o.criadoEm(), o.atualizadoEm(), false, o.nome(), o.endereco(),
                o.cidade(), o.uf(), null, o.dataInicio(), o.dataPrevistaFim(), o.status());

        JsonObject json = JsonParser.parseString(gson.toJson(semResponsavel)).getAsJsonObject();

        assertThat(json.has("responsavelTecnico")).isTrue();
        assertThat(json.get("responsavelTecnico").isJsonNull()).isTrue();
    }

    @Test
    @DisplayName("aceita decimal enviado como número")
    void deveAceitarDecimalNumericoQuandoDesserializa() {
        String json = "{\"nome\":\"Areia\",\"unidade\":\"M3\",\"custoUnitario\":120.5,\"excluido\":false}";

        MaterialDTO material = gson.fromJson(json, MaterialDTO.class);

        assertThat(material.custoUnitario()).isEqualByComparingTo("120.50");
    }
}
