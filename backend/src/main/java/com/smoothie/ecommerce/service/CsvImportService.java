package com.smoothie.ecommerce.service;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import com.smoothie.ecommerce.model.Category;
import com.smoothie.ecommerce.model.Product;
import com.smoothie.ecommerce.repository.CategoryRepository;
import com.smoothie.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CsvImportService {

    private final StorageService storageService;
    private final ProductRepository productRepo;
    private final CategoryRepository categoryRepo;

    /**
     * Accepts an Excel (.xlsx) or CSV file, converts to CSV if needed,
     * uploads to Azure Blob Storage, and imports products into MySQL.
     */
    @Transactional
    public Map<String, Object> importProducts(MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename();
        String csvContent;

        if (originalName != null && originalName.endsWith(".xlsx")) {
            csvContent = excelToCsv(file.getInputStream());
        } else {
            csvContent = new String(file.getBytes());
        }

        // Save CSV to local storage (free); swap StorageService impl for cloud
        storageService.saveFile("products.csv", csvContent.getBytes());

        // Parse and import
        return parseAndSave(csvContent);
    }

    /**
     * Scheduled job: auto-processes any CSV files dropped in uploads/scheduled/.
     */
    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 3600000)
    public void processScheduledImports() {
        try {
            storageService.listUploads(filePath -> {
                if (filePath.contains("scheduled")) {
                    try {
                        byte[] bytes = storageService.readFile(filePath);
                        parseAndSave(new String(bytes));
                        log.info("Processed scheduled import: {}", filePath);
                    } catch (Exception e) {
                        log.error("Failed to process {}: {}", filePath, e.getMessage());
                    }
                }
            });
        } catch (Exception e) {
            log.error("Scheduled import failed: {}", e.getMessage());
        }
    }

    private String excelToCsv(InputStream inputStream) throws IOException {
        StringBuilder csv = new StringBuilder();
        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                List<String> cells = new ArrayList<>();
                for (Cell cell : row) {
                    cells.add(switch (cell.getCellType()) {
                        case NUMERIC -> String.valueOf(cell.getNumericCellValue());
                        case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
                        default -> cell.getStringCellValue().trim();
                    });
                }
                csv.append(String.join(",", cells)).append("\n");
            }
        }
        return csv.toString();
    }

    private Map<String, Object> parseAndSave(String csvContent) {
        int saved = 0, updated = 0, errors = 0;
        List<String> errorMessages = new ArrayList<>();

        try (CSVReader reader = new CSVReader(new StringReader(csvContent))) {
            List<String[]> rows = reader.readAll();
            if (rows.isEmpty()) return Map.of("saved", 0, "errors", 0);

            // Skip header row — expected columns:
            // sku, name, description, category, base_price, b2b_price, stock_quantity,
            // back_order_allowed, back_order_limit, image_url, weight_ml, calories
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length < 5) continue;
                try {
                    String sku = row[0].trim();
                    String name = row[1].trim();
                    String description = row.length > 2 ? row[2].trim() : "";
                    String categoryName = row.length > 3 ? row[3].trim() : "General";
                    BigDecimal basePrice = new BigDecimal(row[4].trim());
                    BigDecimal b2bPrice = row.length > 5 && !row[5].isBlank() ? new BigDecimal(row[5].trim()) : null;
                    int stock = row.length > 6 && !row[6].isBlank() ? Integer.parseInt(row[6].trim()) : 0;
                    boolean backOrderAllowed = row.length > 7 && "true".equalsIgnoreCase(row[7].trim());
                    int backOrderLimit = row.length > 8 && !row[8].isBlank() ? Integer.parseInt(row[8].trim()) : 0;
                    String imageUrl = row.length > 9 ? row[9].trim() : null;

                    Category category = categoryRepo.findByParentIsNullAndActiveTrue().stream()
                        .filter(c -> c.getName().equalsIgnoreCase(categoryName))
                        .findFirst()
                        .orElseGet(() -> categoryRepo.save(Category.builder().name(categoryName).active(true).build()));

                    Optional<Product> existing = productRepo.findBySku(sku);
                    if (existing.isPresent()) {
                        Product p = existing.get();
                        p.setName(name);
                        p.setDescription(description);
                        p.setCategory(category);
                        p.setBasePrice(basePrice);
                        p.setB2bPrice(b2bPrice);
                        p.setStockQuantity(stock);
                        p.setBackOrderAllowed(backOrderAllowed);
                        p.setBackOrderLimit(backOrderLimit);
                        if (imageUrl != null) p.setImageUrl(imageUrl);
                        productRepo.save(p);
                        updated++;
                    } else {
                        productRepo.save(Product.builder()
                            .sku(sku).name(name).description(description).category(category)
                            .basePrice(basePrice).b2bPrice(b2bPrice).stockQuantity(stock)
                            .backOrderAllowed(backOrderAllowed).backOrderLimit(backOrderLimit)
                            .imageUrl(imageUrl).active(true).build());
                        saved++;
                    }
                } catch (Exception e) {
                    errors++;
                    errorMessages.add("Row " + (i + 1) + ": " + e.getMessage());
                }
            }
        } catch (IOException | CsvException e) {
            throw new RuntimeException("CSV parse error: " + e.getMessage());
        }

        log.info("CSV import complete — new: {}, updated: {}, errors: {}", saved, updated, errors);
        return Map.of("imported", saved, "updated", updated, "errors", errors, "errorDetails", errorMessages);
    }

}
