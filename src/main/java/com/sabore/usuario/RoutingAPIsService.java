package com.sabore.usuario;

import com.sabore.exception.SinConexionTomTomException;
import com.sabore.exception.DireccionInvalidaException;
import com.sabore.exception.DireccionSinCoordenadasException;

import java.io.IOException;
import java.net.http.HttpRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;


@Service
public class RoutingAPIsService {
    private static final Logger log = LoggerFactory.getLogger(RoutingAPIsService.class);

    @Value("${app.tomtom.api-key}")
    private String tomtomApiKey;
    private static final String TOMTOM_GEOCODE_URL = "https://api.tomtom.com/search/2/geocode/%s.json?key=%s&countrySet=UY&limit=1";
    private static final String TOMTOM_ROUTING_URL = "https://api.tomtom.com/routing/1/calculateRoute/%f,%f:%f,%f/json?key=%s&traffic=true";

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
            log.debug("Respuesta TomTom geocode: {}", response.body());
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

    public DistanceResponse calcularDistancia(Direccion direccionCliente, Direccion direccionLocal) {
        Coordenada origen  = geocodificar(direccionCliente);
        Coordenada destino = geocodificar(direccionLocal);
        return calcularRuta(origen, destino);
    }

    // ── Distancia lineal (haversine, sin TomTom) ──────────────────────────────

    /*
     * Distancia lineal en km entre dos direcciones usando las lat/lon ya
     * persistidas (haversine sobre la Tierra como esfera de radio 6371 km).
     * No llama a TomTom: misma fórmula embebida en LocalRepositoryImpl, pero
     * en Java y reutilizable. Lanza DireccionSinCoordenadasException si alguna
     * dirección no fue geocodificada.
     */
    public Double distanciaLinealKm(Direccion origen, Direccion destino) {
        if (origen == null || destino == null
                || origen.getLat() == null || origen.getLon() == null
                || destino.getLat() == null || destino.getLon() == null) {
            throw new DireccionSinCoordenadasException(
                    "La dirección no tiene coordenadas geocodificadas");
        }

        final double radioTierraKm = 6371.0;
        double latOrigen  = Math.toRadians(origen.getLat());
        double lonOrigen  = Math.toRadians(origen.getLon());
        double latDestino = Math.toRadians(destino.getLat());
        double lonDestino = Math.toRadians(destino.getLon());

        double deltaLat = latDestino - latOrigen;
        double deltaLon = lonDestino - lonOrigen;

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(latOrigen) * Math.cos(latDestino)
                * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return radioTierraKm * c;
    }

    // ── Geocodificación ──────────────────────────────────────────────────────

    public Coordenada geocodificar(Direccion direccion) {

        String query = direccion.getCalle() + " " + direccion.getNumero() + ", " +
                direccion.getLocalidad() + ", " + direccion.getDepartamento() + ", Uruguay";

        String url = String.format(TOMTOM_GEOCODE_URL, URLEncoder.encode(query, StandardCharsets.UTF_8), tomtomApiKey);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode root       = objectMapper.readTree(response.body());
            int      numResults = root.path("summary").path("numResults").asInt();
            double   confidence = root.path("results").path(0).path("matchConfidence").path("score").asDouble();

            if (numResults == 0 || confidence < 0.7) {
                throw new DireccionInvalidaException("La dirección no fue encontrada");
            }

            String returnedStreet = root.path("results").path(0).path("address").path("streetName").asText().toLowerCase();
            String inputStreet    = direccion.getCalle().toLowerCase();

            if (!returnedStreet.contains(inputStreet) && !inputStreet.contains(returnedStreet)) {
                throw new DireccionInvalidaException("La calle no coincide con la dirección ingresada");
            }

            double lat   = root.path("results").path(0).path("position").path("lat").asDouble();
            double lon   = root.path("results").path(0).path("position").path("lon").asDouble();
            String label = root.path("results").path(0).path("address").path("freeformAddress").asText();

            return new Coordenada(lat, lon, label);

        } catch (IOException | InterruptedException e) {
            throw new SinConexionTomTomException("Error al contactar TomTom");
        }
    }
    // ── Routing ──────────────────────────────────────────────────────────────

    private DistanceResponse calcularRuta(Coordenada origen, Coordenada destino) {

        String url = String.format(TOMTOM_ROUTING_URL,
                origen.lat(), origen.lon(), destino.lat(), destino.lon(), tomtomApiKey);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode root   = objectMapper.readTree(response.body());
            JsonNode routes = root.path("routes");

            if (routes.isEmpty()) {
                log.warn("TomTom no devolvió rutas: {}", response.body());
                throw new RuntimeException("No se encontró ruta entre las direcciones indicadas");
            }

            JsonNode summary    = routes.path(0).path("summary");
            int      metros     = summary.path("lengthInMeters").asInt();
            int      tiempoSeg  = summary.path("travelTimeInSeconds").asInt();
            int      traficoSeg = summary.path("trafficDelayInSeconds").asInt();
            double   distanciaKm = Math.round(metros / 100.0) / 10.0;

            log.debug("Summary TomTom: {}", summary.toPrettyString());

            return new DistanceResponse(
                    origen.label(),
                    destino.label(),
                    origen.lat(),
                    origen.lon(),
                    destino.lat(),
                    destino.lon(),
                    distanciaKm,
                    tiempoSeg,
                    formatearTiempo(tiempoSeg),
                    traficoSeg);

        } catch (IOException | InterruptedException e) {
            throw new SinConexionTomTomException("Error al contactar TomTom");
        }
    }

    // ── Utilidades ───────────────────────────────────────────────────────────

    private String formatearTiempo(int segundos) {
        int horas   = segundos / 3600;
        int minutos = (segundos % 3600) / 60;
        if (horas > 0) return horas + "h " + minutos + "min";
        return minutos + " min";
    }

    private double toDouble(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        return Double.parseDouble(value.toString());
    }

    private int toInt(Object value) {
        if (value instanceof Number n) return n.intValue();
        return Integer.parseInt(value.toString());
    }

    // ── Record interno ───────────────────────────────────────────────────────

    public record Coordenada(double lat, double lon, String label) {}

}
