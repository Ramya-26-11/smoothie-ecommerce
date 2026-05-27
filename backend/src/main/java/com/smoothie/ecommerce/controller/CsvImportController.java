package com.smoothie.ecommerce.controller;

import com.smoothie.ecommerce.service.CsvImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/import")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class CsvImportController {

    private final CsvImportService csvImportService;

    /**
     * Upload an Excel (.xlsx) or CSV file to import/update products.
     * File is automatically uploaded to Azure Blob Storage and parsed.
     *
     * Expected CSV columns:
     * sku, name, description, category, base_price, b2b_price,
     * stock_quantity, back_order_allowed, back_order_limit, image_url
     */
    @PostMapping("/products")
    public ResponseEntity<Map<String, Object>> importProducts(
            @RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }
        String name = file.getOriginalFilename();
        if (name == null || (!name.endsWith(".csv") && !name.endsWith(".xlsx"))) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only .csv and .xlsx files supported"));
        }
        return ResponseEntity.ok(csvImportService.importProducts(file));
    }
}
