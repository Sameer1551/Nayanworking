package com.nayaneyecare.controller;

import com.nayaneyecare.service.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Controller for data export endpoints.
 * Exports data as CSV files with proper Content-Disposition headers.
 */
@Tag(name = "Export", description = "Data export to CSV")
@RestController
@RequestMapping("/api/export")
@PreAuthorize("hasAnyRole('SUPPLIER', 'ADMIN')")
public class ExportController {

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @Operation(summary = "Export inventory items to CSV")
    @GetMapping("/inventory")
    public ResponseEntity<byte[]> exportInventory() {
        byte[] csv = exportService.exportInventoryToCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventory_export.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @Operation(summary = "Export billing records to CSV with optional date range")
    @GetMapping("/billing")
    public ResponseEntity<byte[]> exportBilling(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        byte[] csv = exportService.exportBillingToCsv(from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=billing_export.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
