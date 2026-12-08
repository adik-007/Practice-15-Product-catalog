package catalog;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Application service coordinating catalog rules, sorting, and Stream API analytics.
 */
public final class ProductService {
    public static final Comparator<Product> BY_PRICE_DESC =
            Comparator.comparingDouble(Product::getPrice)
                    .reversed()
                    .thenComparing(Product::getCode);

    public static final Comparator<Product> BY_NAME_ASC =
            Comparator.comparing(Product::getName)
                    .thenComparing(Product::getCode);

    public static final Comparator<Product> BY_PRICE_DESC_THEN_NAME_ASC =
            Comparator.comparingDouble(Product::getPrice)
                    .reversed()
                    .thenComparing(Product::getName)
                    .thenComparing(Product::getCode);

    private final ProductRepository repository;

    public ProductService() {
        this(new InMemoryProductRepository());
    }

    public ProductService(ProductRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    /**
     * Adds a product if its code does not already exist in the catalog.
     */
    public void addProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("product must not be null");
        }
        if (repository.findByCode(product.getCode()).isPresent()) {
            throw new IllegalArgumentException("Duplicate product code: " + product.getCode());
        }
        repository.save(product);
    }

    public Optional<Product> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return repository.findByCode(code);
    }

    public List<Product> listAll() {
        return repository.findAll();
    }

    /**
     * Atomically replaces catalog contents after validating non-null items and unique codes.
     */
    public void replaceAll(Collection<Product> products) {
        if (products == null) {
            throw new IllegalArgumentException("products must not be null");
        }
        Set<String> seenCodes = new HashSet<>();
        for (Product product : products) {
            if (product == null) {
                throw new IllegalArgumentException("product element must not be null");
            }
            if (!seenCodes.add(product.getCode())) {
                throw new IllegalArgumentException("Duplicate product code: " + product.getCode());
            }
        }
        repository.replaceAll(products);
    }

    public List<Product> listSortedByPriceDesc() {
        return listSorted(BY_PRICE_DESC);
    }

    public List<Product> listSortedByNameAsc() {
        return listSorted(BY_NAME_ASC);
    }

    public List<Product> listSortedByPriceDescThenNameAsc() {
        return listSorted(BY_PRICE_DESC_THEN_NAME_ASC);
    }

    /**
     * Returns in-stock products (stock > 0) sorted by ascending price.
     */
    public List<Product> listInStockSortedByPrice() {
        return repository.findAll().stream()
                .filter(p -> p.getStock() > 0)
                .sorted(Comparator.comparingDouble(Product::getPrice).thenComparing(Product::getCode))
                .toList();
    }

    /**
     * Calculates total inventory value across all products: sum(price * stock).
     */
    public double calculateTotalInventoryValue() {
        return repository.findAll().stream()
                .mapToDouble(p -> p.getPrice() * p.getStock())
                .sum();
    }

    /**
     * Groups products by category and counts items in each category.
     */
    public Map<String, Long> countByCategory() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(Product::getCategory, Collectors.counting()));
    }

    private List<Product> listSorted(Comparator<Product> comparator) {
        return repository.findAll().stream()
                .sorted(comparator)
                .toList();
    }
}
