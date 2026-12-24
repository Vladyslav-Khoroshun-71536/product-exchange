package pl.edu.vistula.exchange.partner;

import java.util.List;

public interface PartnerClient {

    List<PartnerProduct> fetchProducts();
}
