package catalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductServiceTest {

    @Test
    void addsProductSuccessfully() {
        ProductService service = new ProductService();
        Product tea = new Product("P1", "Tea", "Food", 150, 10);

        service.addProduct(tea);

        assertEquals(List.of(tea), service.listAll());
        assertEquals(tea, service.findByCode("P1").orElseThrow());
    }

    @Test
    void rejectsDuplicateCodeAndKeepsExisting() {
        ProductService service = new ProductService();
        Product original = new Product("P1", "Tea", "Food", 100, 5);
        service.addProduct(original);

        assertThrows(IllegalArgumentException.class, () ->
                service.addProduct(new Product("P1", "Milk", "Food", 150, 3)));

        assertEquals(1, service.listAll().size());
        assertEquals("Tea", service.findByCode("P1").orElseThrow().getName());
    }

    @Test
    void rejectsNegativePrice() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product("P1", "Tea", "Food", -1, 5));

        Product product = new Product("P1", "Tea", "Food", 100, 5);
        assertThrows(IllegalArgumentException.class, () -> product.changePrice(-1));
        assertEquals(100.0, product.getPrice(), 1e-9);
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1.0, -0.01, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void rejectsInvalidPricesInConstructorAndMutator(double invalidPrice) {
        assertThrows(IllegalArgumentException.class, () ->
                new Product("P1", "Tea", "Food", invalidPrice, 5));

        Product product = new Product("P1", "Tea", "Food", 100, 5);
        assertThrows(IllegalArgumentException.class, () -> product.changePrice(invalidPrice));
        assertEquals(100.0, product.getPrice(), 1e-9);
    }

    @Test
    void rejectsInvalidProductFields() {
        assertThrows(IllegalArgumentException.class, () -> new Product(" ", "Tea", "Food", 100, 5));
        assertThrows(IllegalArgumentException.class, () -> new Product("P1", "", "Food", 100, 5));
        assertThrows(IllegalArgumentException.class, () -> new Product("P1", "Tea", null, 100, 5));
        assertThrows(IllegalArgumentException.class, () -> new Product("P1", "Tea", "Food", 100, -1));
        assertThrows(IllegalArgumentException.class, () -> new Product("P;1", "Tea", "Food", 100, 5));
        assertThrows(IllegalArgumentException.class, () -> new Product("P1", "Green\nTea", "Food", 100, 5));
        assertThrows(IllegalArgumentException.class, () -> new Product("P1", "Tea", "Food;Drinks", 100, 5));
    }

    @Test
    void sortsByPriceDescAndNameAsc() {
        ProductService service = new ProductService();
        Product tea = new Product("P1", "Tea", "Food", 150, 10);
        Product coffee = new Product("P2", "Coffee", "Food", 320, 4);
        Product apple = new Product("P3", "Apple", "Food", 90, 2);

        service.addProduct(tea);
        service.addProduct(coffee);
        service.addProduct(apple);

        assertEquals(List.of("P2", "P1", "P3"),
                service.listSortedByPriceDesc().stream().map(Product::getCode).toList());
        assertEquals(List.of("P3", "P2", "P1"),
                service.listSortedByNameAsc().stream().map(Product::getCode).toList());
    }

    @Test
    void calculatesStreamApiReports() {
        ProductService service = new ProductService();
        service.addProduct(new Product("P1", "Tea", "Food", 150, 10));
        service.addProduct(new Product("P2", "Coffee", "Food", 320, 0));
        service.addProduct(new Product("P3", "Cup", "Kitchen", 250, 4));
        service.addProduct(new Product("P4", "Sugar", "Food", 80, 5));

        List<String> inStockCodes = service.listInStockSortedByPrice().stream()
                .map(Product::getCode)
                .toList();
        assertEquals(List.of("P4", "P1", "P3"), inStockCodes);

        assertEquals(150 * 10 + 320 * 0 + 250 * 4 + 80 * 5,
                service.calculateTotalInventoryValue(), 1e-9);

        assertEquals(Map.of("Food", 3L, "Kitchen", 1L), service.countByCategory());
    }

    @Test
    void savesAndLoadsCsvAndReportsBadLine(@TempDir Path tempDir) throws IOException {
        CsvStorage storage = new CsvStorage();

        Path roundTripFile = tempDir.resolve("roundtrip.csv");
        List<Product> original = List.of(
                new Product("P1", "Tea", "Food", 150, 10),
                new Product("P2", "Cup", "Kitchen", 250.5, 4)
        );
        storage.save(roundTripFile, original);

        CsvStorage.LoadResult loadedRoundTrip = storage.load(roundTripFile);
        assertTrue(loadedRoundTrip.errors().isEmpty());
        assertEquals(original, loadedRoundTrip.products());

        Path invalidFile = tempDir.resolve("bad.csv");
        Files.writeString(invalidFile,
                "P1;Tea;Food;150;10\nP2;Bad;Food;abc;5\n",
                StandardCharsets.UTF_8);

        CsvStorage.LoadResult badResult = storage.load(invalidFile);
        assertEquals(1, badResult.products().size());
        assertEquals("P1", badResult.products().get(0).getCode());
        assertEquals(1, badResult.errors().size());
        assertTrue(badResult.errors().get(0).contains("2"),
                "Expected line number 2 in error message: " + badResult.errors().get(0));
    }
}
