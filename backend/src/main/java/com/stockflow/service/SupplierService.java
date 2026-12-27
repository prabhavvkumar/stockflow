package com.stockflow.service;

import com.stockflow.dto.PageResponse;
import com.stockflow.dto.SupplierRequest;
import com.stockflow.dto.SupplierResponse;
import com.stockflow.entity.Supplier;
import com.stockflow.exception.NotFoundException;
import com.stockflow.repository.SupplierRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> list(String search, Boolean active, int page, int size) {
        return PageResponse.from(supplierRepository
                .search(Paging.blankToNull(search), active, Paging.of(page, size, Sort.by("name", "id")))
                .map(SupplierResponse::from));
    }

    @Transactional(readOnly = true)
    public SupplierResponse get(Long id) {
        return SupplierResponse.from(findSupplier(id));
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        return SupplierResponse.from(supplierRepository.save(new Supplier(request.name().trim(),
                Paging.blankToNull(request.email()), Paging.blankToNull(request.phone()),
                Paging.blankToNull(request.address()))));
    }

    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = findSupplier(id);
        supplier.update(request.name().trim(), Paging.blankToNull(request.email()),
                Paging.blankToNull(request.phone()), Paging.blankToNull(request.address()));
        return SupplierResponse.from(supplier);
    }

    @Transactional
    public SupplierResponse changeActive(Long id, boolean active) {
        Supplier supplier = findSupplier(id);
        supplier.setActive(active);
        return SupplierResponse.from(supplier);
    }

    private Supplier findSupplier(Long id) {
        return supplierRepository.findById(id).orElseThrow(() -> new NotFoundException("Supplier"));
    }
}
