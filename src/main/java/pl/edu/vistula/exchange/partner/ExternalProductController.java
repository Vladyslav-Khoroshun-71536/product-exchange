package pl.edu.vistula.exchange.partner;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/external/products")
public class ExternalProductController {

    private final PartnerService service;

    public ExternalProductController(PartnerService service) {
        this.service = service;
    }

    @GetMapping
    public ExternalProductsResponse list() {
        return service.externalProducts();
    }
}
