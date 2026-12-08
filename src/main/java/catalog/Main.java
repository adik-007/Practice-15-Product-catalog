package catalog;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

/**
 * Console application entry point for the Product Catalog.
 */
public final class Main {
    private static final Path DEFAULT_CSV_PATH = Path.of("products.csv");

    private final ProductService service;
    private final CsvStorage storage;
    private final Path csvPath;
    private final Scanner scanner;
    private final PrintStream out;

    public Main(ProductService service, CsvStorage storage, Path csvPath, Scanner scanner, PrintStream out) {
        this.service = service;
        this.storage = storage;
        this.csvPath = csvPath;
        this.scanner = scanner;
        this.out = out;
    }

    public static void main(String[] args) {
        Path path = args.length > 0 && !args[0].isBlank()
                ? Path.of(args[0])
                : DEFAULT_CSV_PATH;

        ProductService service = new ProductService();
        CsvStorage storage = new CsvStorage();
        PrintStream utf8Out = new PrintStream(System.out, true, StandardCharsets.UTF_8);

        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            Main app = new Main(service, storage, path, scanner, utf8Out);
            app.run();
        }
    }

    public void run() {
        out.println("=== Каталог товаров ===");
        loadOnStartup();

        while (true) {
            printMenu();
            String choice = readLine("Выберите пункт: ");
            if (choice == null) {
                out.println("Завершение работы (конец ввода).");
                break;
            }
            switch (choice.trim()) {
                case "1" -> handleAddProduct();
                case "2" -> handleFindByCode();
                case "3" -> printProducts("Все товары", service.listAll());
                case "4" -> printProducts("Сортировка: цена по убыванию", service.listSortedByPriceDesc());
                case "5" -> printProducts("Сортировка: название по возрастанию", service.listSortedByNameAsc());
                case "6" -> handleStreamReport();
                case "7" -> handleSave();
                case "8" -> handleLoad();
                case "0" -> {
                    out.println("Выход из программы.");
                    return;
                }
                default -> out.println("Неизвестная команда: '" + choice.trim() + "'. Выберите пункт 0-8.");
            }
        }
    }

    private void loadOnStartup() {
        if (!Files.exists(csvPath)) {
            out.println("Файл " + csvPath + " не найден, запуск с пустым каталогом.");
            return;
        }
        handleLoad();
    }

    private void printMenu() {
        out.println();
        out.println("--- Меню ---");
        out.println("1. Добавить товар");
        out.println("2. Найти товар по коду");
        out.println("3. Показать все товары");
        out.println("4. Сортировка: цена по убыванию");
        out.println("5. Сортировка: название по возрастанию");
        out.println("6. Отчёт Stream API");
        out.println("7. Сохранить в CSV (" + csvPath + ")");
        out.println("8. Загрузить из CSV (" + csvPath + ")");
        out.println("0. Выход");
    }

    private void handleAddProduct() {
        String code = readRequiredLine("Код: ");
        if (code == null) {
            return;
        }
        String name = readRequiredLine("Название: ");
        if (name == null) {
            return;
        }
        String category = readRequiredLine("Категория: ");
        if (category == null) {
            return;
        }
        String priceRaw = readRequiredLine("Цена: ");
        if (priceRaw == null) {
            return;
        }
        String stockRaw = readRequiredLine("Остаток: ");
        if (stockRaw == null) {
            return;
        }

        try {
            double price = Double.parseDouble(priceRaw.trim());
            int stock = Integer.parseInt(stockRaw.trim());
            Product product = new Product(code.trim(), name.trim(), category.trim(), price, stock);
            service.addProduct(product);
            out.println("Товар добавлен: " + formatProduct(product));
        } catch (NumberFormatException e) {
            out.println("Ошибка ввода числа: проверьте формат цены и целого остатка.");
        } catch (IllegalArgumentException e) {
            out.println("Ошибка: " + e.getMessage());
        }
    }

    private void handleFindByCode() {
        String code = readRequiredLine("Введите код товара: ");
        if (code == null) {
            return;
        }
        Optional<Product> found = service.findByCode(code.trim());
        if (found.isPresent()) {
            out.println("Найден: " + formatProduct(found.get()));
        } else {
            out.println("Товар с кодом '" + code.trim() + "' не найден.");
        }
    }

    private void handleStreamReport() {
        out.println("=== Отчёт Stream API ===");
        printProducts("Товары в наличии (stock > 0), по цене", service.listInStockSortedByPrice());
        out.printf(Locale.ROOT, "Общая стоимость остатков: %.2f%n", service.calculateTotalInventoryValue());

        Map<String, Long> byCategory = service.countByCategory();
        out.println("Количество по категориям:");
        if (byCategory.isEmpty()) {
            out.println("  (нет данных)");
        } else {
            byCategory.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> out.println("  " + entry.getKey() + ": " + entry.getValue()));
        }
    }

    private void handleSave() {
        try {
            List<Product> products = service.listAll();
            storage.save(csvPath, products);
            out.println("Сохранено товаров: " + products.size() + " в " + csvPath);
        } catch (IOException e) {
            out.println("Ошибка сохранения файла " + csvPath + ": " + e.getMessage());
        }
    }

    private void handleLoad() {
        try {
            CsvStorage.LoadResult result = storage.load(csvPath);
            service.replaceAll(result.products());
            out.println("Загружено товаров: " + result.products().size() + " из " + csvPath);
            if (!result.errors().isEmpty()) {
                out.println("Ошибки при чтении CSV (" + result.errors().size() + "):");
                for (String error : result.errors()) {
                    out.println("  - " + error);
                }
            }
        } catch (IOException e) {
            out.println("Ошибка чтения файла " + csvPath + ": " + e.getMessage());
        } catch (IllegalArgumentException e) {
            out.println("Ошибка загрузки каталога: " + e.getMessage());
        }
    }

    private void printProducts(String title, List<Product> products) {
        out.println("--- " + title + " (" + products.size() + ") ---");
        if (products.isEmpty()) {
            out.println("  (список пуст)");
            return;
        }
        for (Product p : products) {
            out.println("  " + formatProduct(p));
        }
    }

    private static String formatProduct(Product p) {
        return String.format(Locale.ROOT, "[%s] %s (%s) — цена: %.2f, остаток: %d",
                p.getCode(), p.getName(), p.getCategory(), p.getPrice(), p.getStock());
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine();
    }

    private String readRequiredLine(String prompt) {
        String line = readLine(prompt);
        if (line == null) {
            out.println("Ввод прерван.");
        }
        return line;
    }
}
