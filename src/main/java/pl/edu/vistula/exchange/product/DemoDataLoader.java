package pl.edu.vistula.exchange.product;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataLoader implements ApplicationRunner {

    private final ProductRepository products;

    public DemoDataLoader(ProductRepository products) {
        this.products = products;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (products.count() > 0) {
            return;
        }
        products.saveAll(List.of(
                new Product("Mechanical keyboard", "Hot-swappable switches, 75% layout", new BigDecimal("349.00")),
                new Product("USB-C hub", "7 ports, HDMI 4K, 100 W pass-through", new BigDecimal("129.99")),
                new Product("Noise cancelling headphones", "Bluetooth 5.3, 40 h battery", new BigDecimal("599.00"))
        ));
    }
}
