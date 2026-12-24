package pl.edu.vistula.exchange.partner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class PartnerServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-24T12:00:00Z");
    private static final PartnerProduct MUG = new PartnerProduct(7L, "Mug", "Ceramic", new BigDecimal("12.50"));

    private final PartnerClient client = mock(PartnerClient.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private PartnerService service(String url) {
        return new PartnerService(client, new PartnerProperties(url, Duration.ofSeconds(1), Duration.ofSeconds(1)), clock);
    }

    @Test
    void reportsMissingConfigurationWithoutCallingPartner() {
        ExternalProductsResponse response = service(" ").externalProducts();

        assertThat(response.available()).isFalse();
        assertThat(response.products()).isEmpty();
        assertThat(response.message()).contains("not configured");
        verifyNoInteractions(client);
    }

    @Test
    void returnsPartnerProducts() {
        when(client.fetchProducts()).thenReturn(List.of(MUG));

        ExternalProductsResponse response = service("https://partner.example").externalProducts();

        assertThat(response.available()).isTrue();
        assertThat(response.stale()).isFalse();
        assertThat(response.fetchedAt()).isEqualTo(NOW);
        assertThat(response.products()).containsExactly(MUG);
    }

    @Test
    void degradesGracefullyWhenPartnerIsDown() {
        when(client.fetchProducts()).thenThrow(new PartnerUnavailableException("connection refused", null));

        ExternalProductsResponse response = service("https://partner.example").externalProducts();

        assertThat(response.available()).isFalse();
        assertThat(response.stale()).isFalse();
        assertThat(response.products()).isEmpty();
    }

    @Test
    void servesLastKnownDataAfterPartnerFailure() {
        PartnerService service = service("https://partner.example");
        when(client.fetchProducts())
                .thenReturn(List.of(MUG))
                .thenThrow(new PartnerUnavailableException("timeout", null));

        service.externalProducts();
        ExternalProductsResponse response = service.externalProducts();

        assertThat(response.available()).isFalse();
        assertThat(response.stale()).isTrue();
        assertThat(response.products()).containsExactly(MUG);
        assertThat(response.fetchedAt()).isEqualTo(NOW);
    }
}
