package pl.edu.vistula.exchange.partner;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpPartnerClient implements PartnerClient {

    private final PartnerProperties properties;
    private final RestClient restClient;

    public HttpPartnerClient(PartnerProperties properties, RestClient.Builder builder) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeout());
        factory.setReadTimeout(properties.readTimeout());
        this.restClient = builder.requestFactory(factory).build();
    }

    @Override
    public List<PartnerProduct> fetchProducts() {
        String url = stripTrailingSlash(properties.apiUrl()) + "/api/products";
        try {
            PartnerProduct[] body = restClient.get()
                    .uri(url)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(PartnerProduct[].class);
            if (body == null) {
                return List.of();
            }
            return Arrays.stream(body)
                    .filter(Objects::nonNull)
                    .filter(product -> product.name() != null && !product.name().isBlank())
                    .toList();
        } catch (RestClientException ex) {
            throw new PartnerUnavailableException("Partner API request failed: " + ex.getMessage(), ex);
        }
    }

    private static String stripTrailingSlash(String url) {
        String trimmed = url.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }
}
