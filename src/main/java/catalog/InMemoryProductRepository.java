package catalog;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * In-memory ProductRepository backed by a LinkedHashMap to preserve insertion order.
 */
public final class InMemoryProductRepository implements ProductRepository {
    private final Map<String, Product> byCode = new LinkedHashMap<>();

    @Override
    public void save(Product product) {
        Objects.requireNonNull(product, "product must not be null");
        byCode.put(product.getCode(), product);
    }

    @Override
    public Optional<Product> findByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byCode.get(code));
    }

    @Override
    public List<Product> findAll() {
        return List.copyOf(byCode.values());
    }

    @Override
    public void replaceAll(Collection<Product> products) {
        Objects.requireNonNull(products, "products must not be null");
        Map<String, Product> next = new LinkedHashMap<>();
        for (Product product : products) {
            Objects.requireNonNull(product, "product element must not be null");
            next.put(product.getCode(), product);
        }
        byCode.clear();
        byCode.putAll(next);
    }
}
