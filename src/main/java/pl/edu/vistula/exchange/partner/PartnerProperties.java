package pl.edu.vistula.exchange.partner;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "partner")
public record PartnerProperties(
        String apiUrl,
        @DefaultValue("3s") Duration connectTimeout,
        @DefaultValue("5s") Duration readTimeout
) {

    public boolean configured() {
        return apiUrl != null && !apiUrl.isBlank();
    }
}
