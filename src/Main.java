import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class Main {
    //cliente iniciado pras duas funcoes
    static HttpClient client = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        // Cria o servidor HTTP rodando na porta 8080
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Cria uma rota "/" (quando acessar http://localhost:8080/)
        server.createContext("/", exchange -> {

            try {
                // Lê o arquivo HTML que está dentro dos recursos do projeto (ex: src/main/resources)
                InputStream is = Main.class.getResourceAsStream("/main.html");

                // Converte o conteúdo do HTML em um array de bytes (para enviar na resposta)
                byte[] html = is.readAllBytes();

                // Define no cabeçalho da resposta que o conteúdo é HTML
                exchange.getResponseHeaders().add("Content-Type", "text/html");

                // Envia status 200 (OK) + tamanho da resposta
                exchange.sendResponseHeaders(200, html.length);



                // Pega o "canal" de saída da resposta (pra escrever o que vai pro navegador)
                OutputStream os = exchange.getResponseBody();

                // Escreve o conteúdo do HTML na resposta
                os.write(html);

                // Fecha o OutputStream (finaliza a resposta)
                os.close();




            } catch (Exception e) {

                // Caso dê erro, cria uma mensagem simples
                String erro = "Erro ao carregar HTML";

                // Retorna status 500 (erro interno do servidor)
                exchange.sendResponseHeaders(500, erro.length());

                // Pega o OutputStream para enviar a mensagem de erro
                OutputStream os = exchange.getResponseBody();

                // Escreve a mensagem de erro como resposta
                os.write(erro.getBytes());

                // Fecha o fluxo
                os.close();
            }


        });
        // 🔹 ROTA 2 → RECEBER JSON
        server.createContext("/cep", exchange -> {

            if ("POST".equals(exchange.getRequestMethod())) {

                try {
                    InputStream is = exchange.getRequestBody();
                    String json = new String(is.readAllBytes());


                    // pega o cep sem biblioteca
                    String cep = json.split("\"cep\":\"")[1].split("\"")[0];

                    System.out.println("CEP: " + cep);


                    String url1 = "https://brasilapi.com.br/api/cep/v1/" + cep;
                    String url2 = "https://cep.awesomeapi.com.br/json/" + cep;
                    String url3 = "https://viacep.com.br/ws/" + cep + "/json/";

                    CompletableFuture<String> s1 = callService(url1);
                    CompletableFuture<String> s2 = callService(url2);
                    CompletableFuture<String> s3 = callService(url3);

                    String result = (String) CompletableFuture.anyOf(s1, s2, s3).join();
                    System.out.println(result);

                }catch (Exception e) {
                    String erro = "Erro ao processar CEP";
                    exchange.sendResponseHeaders(500, erro.length());
                    OutputStream os = exchange.getResponseBody();
                    os.write(erro.getBytes());
                    os.close();
                }
            }
        });




        server.setExecutor(null);
        server.start();

        System.out.println("Servidor rodando em http://localhost:8080");
    }

    public static CompletableFuture<String> callService(String url) {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        long start = System.currentTimeMillis();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    long time = System.currentTimeMillis() - start;

                    return "URL: " + url +
                            "\nTempo: " + time + "ms" +
                            "\nJSON: " + response.body();
                });
    }
}