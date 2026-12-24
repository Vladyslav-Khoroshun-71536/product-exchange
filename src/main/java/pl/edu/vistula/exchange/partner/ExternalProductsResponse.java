package pl.edu.vistula.exchange.partner;

import java.time.Instant;
import java.util.List;

public record ExternalProductsResponse(
        boolean available,
        boolean stale,
        String source,
        String message,
        Instant fetchedAt,
        List<PartnerProduct> products
) {
}
