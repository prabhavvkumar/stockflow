package com.stockflow.dto;

import com.stockflow.entity.Supplier;

public record SupplierResponse(
        Long id, String name, String email, String phone, String address, boolean active) {

    public static SupplierResponse from(Supplier supplier) {
        return new SupplierResponse(supplier.getId(), supplier.getName(), supplier.getEmail(),
                supplier.getPhone(), supplier.getAddress(), supplier.isActive());
    }
}
