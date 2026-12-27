package com.stockflow.dto;

import org.springframework.data.domain.Sort;

// The ways a product list can be sorted. Using an enum means clients cannot sort by any column.
public enum ProductSort {
    NAME(Sort.by("name")),
    PRICE(Sort.by("sellingPrice")),
    STOCK(Sort.by("quantityInStock")),
    NEWEST(Sort.by(Sort.Direction.DESC, "id"));

    private final Sort sort;

    ProductSort(Sort sort) {
        this.sort = sort;
    }

    // The id decides between equal values, so a product never appears on two pages.
    public Sort toSort() {
        return sort.and(Sort.by("id"));
    }
}
