package br.com.alura.screensound.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class ConsultaGemini {

    public static String obterInformacao(String nomeArtista) {
        String apiKey = System.getenv("GEMINI_APIKEY");

        // 1. Validação prévia da chave
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return "Erro: A variável de ambiente GEMINI_APIKEY não foi encontrada no IntelliJ.";
        }

        String url =
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.6-flash:generateContent?key=" + apiKey;
        String textoLimpo = nomeArtista.replace("\"", "").trim();
        String prompt = "Forneça um breve resumo sobre a carreira e o estilo musical do artista: " + textoLimpo;
        String json = "{\"contents\": [{\"parts\":[{\"text\": \"" + prompt + "\"}]}]}";

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String responseBody = response.body();

            // 2. Usando Jackson para parsear o JSON de forma segura
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(responseBody);

            // 3. Verifica se a requisição foi um sucesso (HTTP 200)
            if (response.statusCode() == 200) {
                // Navega de forma segura pelos nós do JSON
                JsonNode textNode = rootNode.path("candidates").path(0).path("content").path("parts").path(0).path("text");

                if (!textNode.isMissingNode()) {
                    return textNode.asText().trim(); // asText() já resolve formatações e quebras de linha
                }
                return "Resumo não retornado pela API.";
            } else {
                // 4. Se deu erro (ex: chave inválida), mostra a mensagem real do Google
                return "Erro da API do Gemini (" + response.statusCode() + "): "
                        + rootNode.path("error").path("message").asText();
            }

        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Erro ao comunicar com a API do Gemini", e);
        }
    }
}
