/*
 * Serializa Instant al formato dd/MM/yyyy HH:mm:ss (UTC) en respuestas JSON.
 */
package com.sabore.config;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;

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
		gen.writeString(JacksonConfig.FECHA_HORA_API.withZone(ZoneOffset.UTC).format(value));
	}
}
