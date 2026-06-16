package com.nayaneyecare.controller;

import com.nayaneyecare.dto.CreateInventoryItemRequest;
import com.nayaneyecare.dto.InventoryItemViewDto;
import com.nayaneyecare.dto.PaginatedResponse;
import com.nayaneyecare.dto.UpdateInventoryItemRequest;
import com.nayaneyecare.entity.InventoryItem;
import com.nayaneyecare.service.InventoryItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@Tag(name = "Inventory", description = "Inventory item management with tenant isolation")
@RestController
@RequestMapping("/api/inventory")
@PreAuthorize("hasAnyRole('SUPPLIER', 'ADMIN')")
public class InventoryController {

    private final InventoryItemService inventoryItemService;

    public InventoryController(InventoryItemService inventoryItemService) {
        this.inventoryItemService = inventoryItemService;
    }

    @Operation(summary = "Get all inventory items for current supplier")
    @GetMapping
    public ResponseEntity<?> getAllInventoryItems(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        // If pagination params provided, return paginated response
        if (page != null || size != null) {
            int pageNum = page != null ? page : 0;
            int pageSize = size != null ? Math.min(size, 100) : 20;
            List<InventoryItemViewDto> all = inventoryItemService.getAllInventoryItemViews();
            int start = Math.min(pageNum * pageSize, all.size());
            int end = Math.min(start + pageSize, all.size());
            List<InventoryItemViewDto> pageContent = all.subList(start, end);
            return ResponseEntity.ok(new PaginatedResponse<>(pageContent, pageNum, pageSize, all.size()));
        }
        // Default: return full list for backward compatibility
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getAllInventoryItemViews();
        return ResponseEntity.ok(inventoryItems);
    }

    @Operation(summary = "Get inventory item by ID")
    @GetMapping("/{id}")
    public ResponseEntity<InventoryItemViewDto> getInventoryItemById(@PathVariable Long id) {
        Optional<InventoryItemViewDto> inventoryItem = inventoryItemService.getInventoryItemViewById(id);
        return inventoryItem.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/product-code/{productCode}")
    public ResponseEntity<InventoryItemViewDto> getInventoryItemByProductCode(@PathVariable String productCode) {
        Optional<InventoryItemViewDto> inventoryItem = inventoryItemService.getInventoryItemViewByProductCode(productCode);
        return inventoryItem.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<List<InventoryItemViewDto>> getInventoryItemsByCategory(@PathVariable String category) {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getInventoryItemViewsByCategory(category);
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/subcategory/{subcategory}")
    public ResponseEntity<List<InventoryItemViewDto>> getInventoryItemsBySubcategory(@PathVariable String subcategory) {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getInventoryItemViewsBySubcategory(subcategory);
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/supplier/{supplierName}")
    public ResponseEntity<List<InventoryItemViewDto>> getInventoryItemsBySupplier(@PathVariable String supplierName) {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getInventoryItemViewsBySupplier(supplierName);
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/search")
    public ResponseEntity<List<InventoryItemViewDto>> searchInventoryItems(@RequestParam String searchTerm) {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.searchInventoryItemViews(searchTerm);
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryItemViewDto>> getLowStockItems() {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getLowStockItemViews();
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/out-of-stock")
    public ResponseEntity<List<InventoryItemViewDto>> getOutOfStockItems() {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getOutOfStockItemViews();
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/stock-level")
    public ResponseEntity<List<InventoryItemViewDto>> getItemsByStockLevel() {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getInventoryItemViewsByStockLevel();
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/expiring")
    public ResponseEntity<List<InventoryItemViewDto>> getExpiringItems(@RequestParam String expiryDate) {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getExpiringItemViews(expiryDate);
        return ResponseEntity.ok(inventoryItems);
    }

    @GetMapping("/need-reorder")
    public ResponseEntity<List<InventoryItemViewDto>> getItemsNeedingReorder() {
        List<InventoryItemViewDto> inventoryItems = inventoryItemService.getItemsNeedingReorderViews();
        return ResponseEntity.ok(inventoryItems);
    }

    @Operation(summary = "Create a new inventory item")
    @PostMapping
    public ResponseEntity<InventoryItemViewDto> createInventoryItem(@Valid @RequestBody CreateInventoryItemRequest request) {
        InventoryItem inventoryItem = mapCreateRequestToEntity(request);
        InventoryItem created = inventoryItemService.createInventoryItem(inventoryItem);
        return inventoryItemService.getInventoryItemViewById(created.getId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Update an existing inventory item")
    @PutMapping("/{id}")
    public ResponseEntity<InventoryItemViewDto> updateInventoryItem(
            @PathVariable Long id, @Valid @RequestBody UpdateInventoryItemRequest request) {
        InventoryItem details = mapUpdateRequestToEntity(request);
        InventoryItem updated = inventoryItemService.updateInventoryItem(id, details);
        if (updated != null) {
            return inventoryItemService.getInventoryItemViewById(updated.getId())
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInventoryItem(@PathVariable Long id) {
        boolean deleted = inventoryItemService.deleteInventoryItem(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}/stock")
    public ResponseEntity<InventoryItemViewDto> updateStockQuantity(@PathVariable Long id, @RequestParam Integer quantity) {
        InventoryItem updated = inventoryItemService.updateStockQuantity(id, quantity);
        if (updated != null) {
            return inventoryItemService.getInventoryItemViewById(updated.getId())
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}/add-stock")
    public ResponseEntity<InventoryItemViewDto> addStock(@PathVariable Long id, @RequestParam Integer quantity) {
        InventoryItem updated = inventoryItemService.addStock(id, quantity);
        if (updated != null) {
            return inventoryItemService.getInventoryItemViewById(updated.getId())
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}/remove-stock")
    public ResponseEntity<InventoryItemViewDto> removeStock(@PathVariable Long id, @RequestParam Integer quantity) {
        InventoryItem updated = inventoryItemService.removeStock(id, quantity);
        if (updated != null) {
            return inventoryItemService.getInventoryItemViewById(updated.getId())
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/by-code/{productCode}/add-stock")
    public ResponseEntity<Boolean> addStockByProductCode(@PathVariable String productCode, @RequestParam Integer quantity) {
        boolean success = inventoryItemService.addStockByProductCode(productCode, quantity);
        if (success) {
            return ResponseEntity.ok(true);
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/by-code/{productCode}/remove-stock")
    public ResponseEntity<Boolean> removeStockByProductCode(@PathVariable String productCode, @RequestParam Integer quantity) {
        boolean success = inventoryItemService.removeStockByProductCode(productCode, quantity);
        if (success) {
            return ResponseEntity.ok(true);
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/cleanup")
    public ResponseEntity<InventoryItemService.CleanupResult> cleanupOrphanedItems() {
        InventoryItemService.CleanupResult result = inventoryItemService.cleanupOrphanedItemsWithResult();
        return ResponseEntity.ok(result);
    }

    // ---- Mapping helpers ----

    private InventoryItem mapCreateRequestToEntity(CreateInventoryItemRequest req) {
        InventoryItem item = new InventoryItem();
        item.setProductName(req.getProductName());
        item.setProductCode(req.getProductCode());
        item.setCategory(req.getCategory());
        item.setSubcategory(req.getSubcategory());
        item.setDescription(req.getDescription());
        item.setHsnCode(req.getHsnCode());
        item.setQuantity(req.getQuantity());
        item.setPurchasePrice(req.getPurchasePrice());
        item.setSellingPrice(req.getSellingPrice());
        item.setGstPercentage(req.getGstPercentage());
        item.setSupplierName(req.getSupplierName());
        item.setSupplierAddress(req.getSupplierAddress());
        item.setSupplierGstin(req.getSupplierGstin());
        item.setPurchaseDate(req.getPurchaseDate());
        item.setExpiryDate(req.getExpiryDate());
        item.setMinimumStock(req.getMinimumStock());
        item.setMaximumStock(req.getMaximumStock());
        item.setReorderPoint(req.getReorderPoint());
        item.setRemarks(req.getRemarks());
        return item;
    }

    private InventoryItem mapUpdateRequestToEntity(UpdateInventoryItemRequest req) {
        InventoryItem item = new InventoryItem();
        item.setProductName(req.getProductName());
        item.setProductCode(req.getProductCode());
        item.setCategory(req.getCategory());
        item.setSubcategory(req.getSubcategory());
        item.setDescription(req.getDescription());
        item.setHsnCode(req.getHsnCode());
        item.setQuantity(req.getQuantity());
        item.setPurchasePrice(req.getPurchasePrice());
        item.setSellingPrice(req.getSellingPrice());
        item.setGstPercentage(req.getGstPercentage());
        item.setSupplierName(req.getSupplierName());
        item.setSupplierAddress(req.getSupplierAddress());
        item.setSupplierGstin(req.getSupplierGstin());
        item.setPurchaseDate(req.getPurchaseDate());
        item.setExpiryDate(req.getExpiryDate());
        item.setMinimumStock(req.getMinimumStock());
        item.setMaximumStock(req.getMaximumStock());
        item.setReorderPoint(req.getReorderPoint());
        item.setRemarks(req.getRemarks());
        return item;
    }
}
