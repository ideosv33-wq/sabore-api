package com.sabore.service;

import com.sabore.exception.SinConexionTomTomException;
import com.sabore.model.Direccion;
import com.sabore.exception.DireccionInvalidaException;

import java.io.IOException;
import java.net.http.HttpRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;


@Service
public class RoutingAPIsService {
    @Value("${app.tomtom.api-key}")
    private String tomtomApiKey;
    private static final String TOMTOM_GEOCODE_URL = "https://api.tomtom.com/search/2/geocode/%s.json?key=%s&countrySet=UY&limit=1";


    private final HttpClient httpClient = HttpClient.newHttpClient();

    public void validarDireccion(Direccion direccion) {
        String query = direccion.getCalle() + " " + direccion.getNumero() + ", " +
                direccion.getLocalidad() + ", " + direccion.getDepartamento() + ", Uruguay";


        String url = String.format(TOMTOM_GEOCODE_URL, URLEncoder.encode(query, StandardCharsets.UTF_8), tomtomApiKey);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println(response.body());
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response.body());
            int numResults = root.path("summary").path("numResults").asInt();

            double confidence = root.path("results").path(0).path("matchConfidence").path("score").asDouble();

            if (numResults == 0 || confidence < 0.7) {
                throw new DireccionInvalidaException("La dirección no fue encontrada");
            }

            String returnedStreet = root.path("results").path(0).path("address").path("streetName").asText().toLowerCase();
            String inputStreet = direccion.getCalle().toLowerCase();

            if (!returnedStreet.contains(inputStreet) && !inputStreet.contains(returnedStreet)) {
                throw new DireccionInvalidaException("La dirección no fue encontrada");
            }
        } catch (DireccionInvalidaException e) {
            throw e;
        } catch (IOException | InterruptedException e) {
            throw new SinConexionTomTomException("Error al contactar TomTom");
        }
    }



}
