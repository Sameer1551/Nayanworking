package com.nayaneyecare.service;

import com.nayaneyecare.entity.BillingRecord;
import com.nayaneyecare.entity.InventoryItem;
import com.nayaneyecare.repository.BillingRecordRepository;
import com.nayaneyecare.repository.InventoryItemRepository;
import com.nayaneyecare.util.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * Service for exporting data to CSV format.
 * All exports respect tenant isolation via unique key filtering.
 */
@Service
public class ExportService {

    private final InventoryItemRepository inventoryItemRepository;
    private final BillingRecordRepository billingRecordRepository;

    public ExportService(InventoryItemRepository inventoryItemRepository,
                         BillingRecordRepository billingRecordRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.billingRecordRepository = billingRecordRepository;
    }

    /**
     * Export inventory items to CSV format.
     */
    @Transactional(readOnly = true)
    public byte[] exportInventoryToCsv() {
        List<InventoryItem> items;
        if (SecurityUtils.isAdmin()) {
            items = inventoryItemRepository.findAll();
        } else {
            String uniqueKey = SecurityUtils.getCurrentSupplierKey();
            items = inventoryItemRepository.findAllByUniqueKey(uniqueKey);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));

        // CSV Header
        writer.println("Product Code,Product Name,Category,Subcategory,HSN Code,Quantity,Purchase Price,Selling Price,GST %,Supplier,Expiry Date,Status");

        for (InventoryItem item : items) {
            writer.printf("%s,%s,%s,%s,%s,%d,%s,%s,%s,%s,%s,%s%n",
                    escapeCsv(item.getProductCode()),
                    escapeCsv(item.getProductName()),
                    escapeCsv(item.getCategory()),
                    escapeCsv(item.getSubcategory()),
                    escapeCsv(item.getHsnCode()),
                    item.getQuantity() != null ? item.getQuantity() : 0,
                    item.getPurchasePrice() != null ? item.getPurchasePrice().toPlainString() : "0",
                    item.getSellingPrice() != null ? item.getSellingPrice().toPlainString() : "0",
                    item.getGstPercentage() != null ? item.getGstPercentage().toPlainString() : "0",
                    escapeCsv(item.getSupplierName()),
                    item.getExpiryDate() != null ? item.getExpiryDate().toString() : "",
                    getStockStatus(item));
        }

        writer.flush();
        return out.toByteArray();
    }

    /**
     * Export billing records to CSV format with optional date range filter.
     */
    @Transactional(readOnly = true)
    public byte[] exportBillingToCsv(LocalDate from, LocalDate to) {
        String uniqueKey = SecurityUtils.isAdmin() ? null : SecurityUtils.getCurrentSupplierKey();
        List<BillingRecord> records;

        if (SecurityUtils.isAdmin()) {
            records = billingRecordRepository.queryAllGlobalWithProducts();
        } else {
            records = billingRecordRepository.findAllWithProducts(uniqueKey);
        }

        // Filter by date range if provided
        if (from != null || to != null) {
            records = records.stream()
                    .filter(r -> r.getBillDate() != null)
                    .filter(r -> from == null || !r.getBillDate().isBefore(from))
                    .filter(r -> to == null || !r.getBillDate().isAfter(to))
                    .toList();
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));

        writer.println("Bill Number,Bill Date,Branch,Customer Name,Contact,Subtotal,GST,Discount,Final Amount,Payment Status,Payment Method");

        for (BillingRecord record : records) {
            writer.printf("%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s%n",
                    escapeCsv(record.getBillNumber()),
                    record.getBillDate() != null ? record.getBillDate().toString() : "",
                    escapeCsv(record.getBranchName()),
                    escapeCsv(record.getCustomerName()),
                    escapeCsv(record.getCustomerContact()),
                    record.getSubtotal() != null ? record.getSubtotal().toPlainString() : "0",
                    record.getTotalGst() != null ? record.getTotalGst().toPlainString() : "0",
                    record.getDiscount() != null ? record.getDiscount().toPlainString() : "0",
                    record.getFinalPayable() != null ? record.getFinalPayable().toPlainString() : "0",
                    escapeCsv(record.getPaymentStatus()),
                    escapeCsv(record.getPaymentMethod()));
        }

        writer.flush();
        return out.toByteArray();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String getStockStatus(InventoryItem item) {
        int qty = item.getQuantity() != null ? item.getQuantity() : 0;
        int min = item.getMinimumStock() != null ? item.getMinimumStock() : 0;
        if (qty <= 0) return "Out of Stock";
        if (min > 0 && qty <= min) return "Low Stock";
        return "In Stock";
    }
}
