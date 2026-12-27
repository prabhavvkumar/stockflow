package com.stockflow.service;

import com.stockflow.dto.PageResponse;
import com.stockflow.dto.ProductRequest;
import com.stockflow.dto.ProductResponse;
import com.stockflow.dto.ProductSort;
import com.stockflow.entity.Product;
import com.stockflow.exception.NotFoundException;
import com.stockflow.exception.SkuAlreadyUsedException;
import com.stockflow.repository.ProductRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(
            String search, String category, Boolean active, ProductSort sort, int page, int size) {
        return PageResponse.from(productRepository
                .search(Paging.blankToNull(search), Paging.blankToNull(category), active,
                        Paging.of(page, size, sort.toSort()))
                .map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public List<String> listCategories() {
        return productRepository.findCategories();
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(findProduct(id));
    }

    // A new product starts with no stock. Stock is added through InventoryService.
    @Transactional
    public ProductResponse create(ProductRequest request) {
        String sku = normalizeSku(request.sku());
        if (productRepository.existsBySku(sku)) {
            throw new SkuAlreadyUsedException();
        }
        return save(new Product(sku, request.name().trim(), Paging.blankToNull(request.description()),
                request.category().trim(), request.purchasePrice(), request.sellingPrice(),
                request.reorderLevel()));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findProduct(id);
        String sku = normalizeSku(request.sku());
        if (productRepository.existsBySkuAndIdNot(sku, id)) {
            throw new SkuAlreadyUsedException();
        }
        product.update(sku, request.name().trim(), Paging.blankToNull(request.description()),
                request.category().trim(), request.purchasePrice(), request.sellingPrice(),
                request.reorderLevel());
        return save(product);
    }

    @Transactional
    public ProductResponse changeActive(Long id, boolean active) {
        Product product = findProduct(id);
        product.setActive(active);
        return ProductResponse.from(product);
    }

    private ProductResponse save(Product product) {
        try {
            return ProductResponse.from(productRepository.saveAndFlush(product));
        } catch (DataIntegrityViolationException e) {
            // Another request used the same SKU after our check.
            throw new SkuAlreadyUsedException();
        }
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new NotFoundException("Product"));
    }

    // "kb-01" and "KB-01" are the same code.
    private String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }
}
