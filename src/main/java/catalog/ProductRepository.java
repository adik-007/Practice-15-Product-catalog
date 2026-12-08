package catalog;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Storage contract for products keyed by unique product code.
 */
public interface ProductRepository {

    void save(Product product);

    Optional<Product> findByCode(String code);

    List<Product> findAll();

    void replaceAll(Collection<Product> products);
}
