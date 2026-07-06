/*
 * Serializa Instant al formato dd/MM/yyyy HH:mm:ss (zona America/Montevideo) en respuestas JSON.
 */
package com.sabore.config;

import java.io.IOException;
import java.time.Instant;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

public class InstantApiSerializer extends JsonSerializer<Instant> {

	@Override
	public void serialize(Instant value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
		if (value == null) {
			gen.writeNull();
			return;
		}
		gen.writeString(JacksonConfig.FECHA_HORA_API.withZone(JacksonConfig.ZONA_APP).format(value));
	}
}
