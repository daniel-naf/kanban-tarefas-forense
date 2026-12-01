package com.danielnaf.laboratorio.infra;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamWriteFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Serialização JSON da API: datas ISO-8601, campos desconhecidos ignorados. */
public final class Json {

    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            // Quem fecha o stream da resposta é o container.
            .disable(StreamWriteFeature.AUTO_CLOSE_TARGET)
            .build();

    /** @throws JsonProcessingException se o conteúdo não for JSON válido para o tipo. */
    public <T> T ler(InputStream entrada, Class<T> tipo) throws IOException {
        return mapper.readValue(entrada, tipo);
    }

    public <T> T ler(String texto, Class<T> tipo) throws JsonProcessingException {
        return mapper.readValue(texto, tipo);
    }

    public void escrever(OutputStream saida, Object valor) throws IOException {
        mapper.writeValue(saida, valor);
    }

    /** Lê um JSON que veio do nosso próprio banco (coluna {@code jsonb}), sem tipo fixo. */
    public JsonNode arvore(String texto) {
        try {
            return mapper.readTree(texto);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("JSON inválido vindo do banco", e);
        }
    }

    /** Para colunas {@code jsonb}: grava com {@code ?::jsonb}. */
    public String paraTexto(Object valor) {
        try {
            return mapper.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Valor não serializável em JSON", e);
        }
    }
}
