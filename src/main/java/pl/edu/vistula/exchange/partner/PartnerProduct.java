package pl.edu.vistula.exchange.partner;

import java.math.BigDecimal;

public record PartnerProduct(Long id, String name, String description, BigDecimal price) {
}
