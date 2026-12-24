package pl.edu.vistula.exchange.partner;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PartnerService {

    private static final Logger log = LoggerFactory.getLogger(PartnerService.class);
    private static final String SOURCE = "external";

    private final PartnerClient client;
    private final PartnerProperties properties;
    private final Clock clock;
    private final AtomicReference<Snapshot> lastSuccess = new AtomicReference<>();

    public PartnerService(PartnerClient client, PartnerProperties properties, Clock clock) {
        this.client = client;
        this.properties = properties;
        this.clock = clock;
    }

    public ExternalProductsResponse externalProducts() {
        if (!properties.configured()) {
            return new ExternalProductsResponse(false, false, SOURCE, "Partner API URL is not configured", null, List.of());
        }
        try {
            List<PartnerProduct> products = client.fetchProducts();
            Snapshot snapshot = new Snapshot(Instant.now(clock), products);
            lastSuccess.set(snapshot);
            return new ExternalProductsResponse(true, false, SOURCE, null, snapshot.fetchedAt(), products);
        } catch (PartnerUnavailableException ex) {
            log.warn("Partner application is unavailable: {}", ex.getMessage());
            Snapshot cached = lastSuccess.get();
            if (cached != null) {
                return new ExternalProductsResponse(false, true, SOURCE, "Partner application is unavailable, showing last known data", cached.fetchedAt(), cached.products());
            }
            return new ExternalProductsResponse(false, false, SOURCE, "Partner application is unavailable", null, List.of());
        }
    }

    private record Snapshot(Instant fetchedAt, List<PartnerProduct> products) {
    }
}
