package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;

/** Mantém a distinção legada entre pH explicitamente nulo e metadado sem ajuste. */
public final class AjusteSoloSerializer extends JsonSerializer<DocumentoAgricola.AjusteSolo> {
    @Override
    public void serialize(DocumentoAgricola.AjusteSolo solo, JsonGenerator json, SerializerProvider provider) throws IOException {
        json.writeStartObject();
        if (solo.phPresente()) json.writeStringField("ph", solo.ph());
        if (solo.fonte() != null) json.writeStringField("fonte", solo.fonte());
        if (solo.personalizacao() != null) json.writeObjectField("personalizacao", solo.personalizacao());
        if (solo.phNecessario() != null) json.writeStringField("phNecessario", solo.phNecessario());
        json.writeEndObject();
    }
}
