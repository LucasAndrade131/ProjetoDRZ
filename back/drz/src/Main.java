import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;

public class Main {

    static String textoBase = "";  // Armazena o texto base em memória

    public static void main(String[] args) throws Exception {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(3000), 0); // Criei um servidor HTTP
            // Endpoint para upload do texto (armazena em memória)
            server.createContext("/upload-text", (HttpExchange exchange) -> {
                // Tratamento de preflight CORS
                if ("OPTIONS".equals(exchange.getRequestMethod())) {
                    exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                    exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
                    exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
                    exchange.sendResponseHeaders(204, -1);
                    return;
                }

                if ("POST".equals(exchange.getRequestMethod())) {
                    String body = new String(exchange.getRequestBody().readAllBytes());
                    textoBase = body.replace("{\"texto\":\"", "").replace("\"}", "");

                    String response = "{\"status\": \"Texto armazenado\"}";
                    byte[] bytes = response.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
                    exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                    exchange.sendResponseHeaders(200, bytes.length);

                    OutputStream os = exchange.getResponseBody();
                    os.write(bytes);
                    os.close();
                }
            });

            // Endpoint para perguntas (usa IA com base no texto)
            server.createContext("/ask", (HttpExchange exchange) -> {
                // Tratamento de preflight CORS
                if ("OPTIONS".equals(exchange.getRequestMethod())) {
                    exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                    exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
                    exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
                    exchange.sendResponseHeaders(204, -1);
                    return;
                }
                if ("POST".equals(exchange.getRequestMethod())) {
                    String body = new String(exchange.getRequestBody().readAllBytes());
                    String pergunta = body.replace("{\"question\":\"", "").replace("\"}", "");// Extrai a pergunta

                    // Constrói prompt para IA: texto base + pergunta + instrução para responder só com base no texto
                    String prompt = "Baseado APENAS no texto abaixo, responda a pergunta. "
                            + "Se a resposta não estiver no texto, diga exatamente: 'Não sei com base nas informações fornecidas.'\n\n"
                            + "TEXTO:\n" + textoBase + "\n\nPERGUNTA:\n" + pergunta;

                    String response = chamarIA(prompt);  // Chama Groq com o prompt

                    byte[] bytes = response.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
                    exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                    exchange.sendResponseHeaders(200, bytes.length);

                    OutputStream os = exchange.getResponseBody();
                    os.write(bytes);
                    os.close();
                }
            });

            server.start();
            System.out.println("Servidor rodando na porta 3000");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static String chamarIA(String input) {
        try {
            // Escapar caracteres especiais para JSON válido
            input = input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");

            URL url = new URL("https://api.groq.com/openai/v1/chat/completions");
            HttpURLConnection con = (HttpURLConnection) url.openConnection();

            con.setRequestMethod("POST");
            con.setRequestProperty("Authorization", "Bearer SUA_API_KEY");
            con.setRequestProperty("Content-Type", "application/json");
            con.setDoOutput(true);

            String json = "{ \"model\": \"llama-3.1-8b-instant\", \"messages\": [{\"role\": \"user\", \"content\": \"" + input + "\"}] }";

            try (OutputStream os = con.getOutputStream()) {
                os.write(json.getBytes());
            }

            int status = con.getResponseCode();
            System.out.println("Status Groq: " + status);

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(
                            status < 400 ? con.getInputStream() : con.getErrorStream()
                    )
            );

            StringBuilder response = new StringBuilder();
            String line;

            while ((line = br.readLine()) != null) {
                response.append(line);
            }

            System.out.println("Resposta Groq: " + response.toString());

            // Extrair apenas o conteúdo da mensagem do JSON da resposta
            String conteudo = extrairConteudo(response.toString());

            return "{\"resposta\": \"" + conteudo + "\"}";

        } catch (Exception e) {
            e.printStackTrace();
            return "{\"resposta\": \"Erro ao chamar IA: " + e.getMessage() + "\"}";
        }
    }

    // Método para extrair o conteúdo da resposta do Groq
    static String extrairConteudo(String jsonResponse) {
        try {
            // Procura por "content":"
            int startIndex = jsonResponse.indexOf("\"content\":\"");
            if (startIndex == -1) {
                return "Erro ao processar resposta";
            }
            startIndex += 11; // Pula "content":"

            int endIndex = jsonResponse.indexOf("\"", startIndex);
            if (endIndex == -1) {
                endIndex = jsonResponse.length();
            }

            String conteudo = jsonResponse.substring(startIndex, endIndex);
            // Desescapar caracteres
            conteudo = conteudo.replace("\\n", "\n")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\");

            return conteudo;
        } catch (Exception e) {
            return "Erro ao extrair conteúdo";
        }
    }
}