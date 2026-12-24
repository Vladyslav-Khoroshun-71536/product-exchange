package pl.edu.vistula.exchange.partner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class HttpPartnerClientTest {

    private HttpServer server;

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String start(int status, String body) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/products", exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    private static HttpPartnerClient client(String url) {
        return new HttpPartnerClient(new PartnerProperties(url, Duration.ofSeconds(1), Duration.ofSeconds(1)), RestClient.builder());
    }

    @Test
    void readsProductsFromPartnerApi() throws IOException {
        String url = start(200, "[{\"id\":7,\"name\":\"Mug\",\"description\":\"Ceramic\",\"price\":12.5,\"extra\":true},{\"id\":8,\"name\":\"\",\"price\":1}]");

        List<PartnerProduct> products = client(url).fetchProducts();

        assertThat(products).hasSize(1);
        assertThat(products.get(0).name()).isEqualTo("Mug");
        assertThat(products.get(0).price()).isEqualByComparingTo("12.5");
    }

    @Test
    void wrapsServerErrors() throws IOException {
        String url = start(500, "{\"error\":\"boom\"}");

        assertThatThrownBy(() -> client(url).fetchProducts()).isInstanceOf(PartnerUnavailableException.class);
    }

    @Test
    void wrapsConnectionFailures() throws IOException {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }

        assertThatThrownBy(() -> client("http://127.0.0.1:" + port).fetchProducts()).isInstanceOf(PartnerUnavailableException.class);
    }
}
