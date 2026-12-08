package catalog;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * UTF-8 CSV serializer and parser for products using semicolon-delimited columns.
 */
public final class CsvStorage {
    public static final String HEADER = "code;name;category;price;stock";
    private static final int EXPECTED_COLUMNS = 5;

    /**
     * Result of loading a CSV file, containing valid products and per-line parse errors.
     */
    public record LoadResult(List<Product> products, List<String> errors) {
        public LoadResult {
            products = List.copyOf(products);
            errors = List.copyOf(errors);
        }
    }

    /**
     * Saves all products to a UTF-8 CSV file with a header line.
     */
    public void save(Path path, Collection<Product> products) throws IOException {
        Objects.requireNonNull(path, "path must not be null");
        Objects.requireNonNull(products, "products must not be null");

        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (Product product : products) {
                Objects.requireNonNull(product, "product must not be null");
                writer.write(formatRow(product));
                writer.newLine();
            }
        }
    }

    /**
     * Loads products from a UTF-8 CSV file, collecting errors with 1-based line numbers.
     */
    public LoadResult load(Path path) throws IOException {
        Objects.requireNonNull(path, "path must not be null");

        List<Product> products = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                if (line.isBlank()) {
                    continue;
                }
                if (lineNumber == 1 && line.trim().equalsIgnoreCase(HEADER)) {
                    continue;
                }
                try {
                    Product product = parseLine(line);
                    if (!seenCodes.add(product.getCode())) {
                        errors.add("Строка " + lineNumber + ": дубликат кода '" + product.getCode() + "'");
                        continue;
                    }
                    products.add(product);
                } catch (IllegalArgumentException e) {
                    errors.add("Строка " + lineNumber + ": " + e.getMessage());
                }
            }
        }

        return new LoadResult(products, errors);
    }

    private static String formatRow(Product p) {
        return String.join(";",
                p.getCode(),
                p.getName(),
                p.getCategory(),
                Double.toString(p.getPrice()),
                Integer.toString(p.getStock()));
    }

    private static Product parseLine(String line) {
        String[] parts = line.split(";", -1);
        if (parts.length != EXPECTED_COLUMNS) {
            throw new IllegalArgumentException(
                    "ожидалось 5 колонок (code;name;category;price;stock), получено " + parts.length);
        }
        String code = parts[0].trim();
        String name = parts[1].trim();
        String category = parts[2].trim();
        double price = parsePrice(parts[3].trim());
        int stock = parseStock(parts[4].trim());
        return new Product(code, name, category, price, stock);
    }

    private static double parsePrice(String raw) {
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("некорректная цена '" + raw + "'");
        }
    }

    private static int parseStock(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("некорректный остаток '" + raw + "'");
        }
    }
}
