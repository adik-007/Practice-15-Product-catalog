package catalog;

import java.util.Objects;

/**
 * Product domain model with encapsulated state and invariant validation.
 */
public final class Product {
    private final String code;
    private String name;
    private String category;
    private double price;
    private int stock;

    /**
     * Creates a validated product instance.
     *
     * @param code     unique non-blank product code (immutable after creation)
     * @param name     non-blank product name
     * @param category non-blank product category
     * @param price    finite non-negative price
     * @param stock    non-negative stock quantity
     * @throws IllegalArgumentException if any field violates model invariants
     */
    public Product(String code, String name, String category, double price, int stock) {
        this.code = validateText(code, "code");
        setName(name);
        setCategory(category);
        changePrice(price);
        changeStock(stock);
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    /**
     * Updates the product name after validating it is non-blank and CSV-safe.
     */
    public void setName(String name) {
        this.name = validateText(name, "name");
    }

    /**
     * Updates the product category after validating it is non-blank and CSV-safe.
     */
    public void setCategory(String category) {
        this.category = validateText(category, "category");
    }

    /**
     * Updates the product price after validating it is finite and non-negative.
     */
    public void changePrice(double newPrice) {
        if (!Double.isFinite(newPrice) || newPrice < 0) {
            throw new IllegalArgumentException("price must be a finite number >= 0");
        }
        // Normalize -0.0 to +0.0 to keep numeric comparisons consistent.
        this.price = newPrice == 0.0 ? 0.0 : newPrice;
    }

    /**
     * Updates the stock quantity after validating it is non-negative.
     */
    public void changeStock(int newStock) {
        if (newStock < 0) {
            throw new IllegalArgumentException("stock must be >= 0");
        }
        this.stock = newStock;
    }

    private static String validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank");
        }
        if (value.indexOf(';') >= 0 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException(fieldName + " must not contain ';' or line breaks");
        }
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Product other)) {
            return false;
        }
        return Double.compare(other.price, price) == 0
                && stock == other.stock
                && Objects.equals(code, other.code)
                && Objects.equals(name, other.name)
                && Objects.equals(category, other.category);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, name, category, price, stock);
    }

    @Override
    public String toString() {
        return "Product{"
                + "code='" + code + '\''
                + ", name='" + name + '\''
                + ", category='" + category + '\''
                + ", price=" + price
                + ", stock=" + stock
                + '}';
    }
}
