package pl.edu.vistula.exchange.product;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.vistula.exchange.shared.NotFoundException;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public List<ProductResponse> findAll() {
        return products.findAllByOrderByIdAsc().stream().map(ProductResponse::from).toList();
    }

    public ProductResponse find(Long id) {
        return ProductResponse.from(load(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product(request.name().trim(), normalize(request.description()), request.price());
        return ProductResponse.from(products.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = load(id);
        product.apply(request.name().trim(), normalize(request.description()), request.price());
        return ProductResponse.from(products.saveAndFlush(product));
    }

    @Transactional
    public void delete(Long id) {
        products.delete(load(id));
    }

    private Product load(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Product with id " + id + " not found"));
    }

    private static String normalize(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}
