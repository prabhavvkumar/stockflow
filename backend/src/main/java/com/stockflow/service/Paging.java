package com.stockflow.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

// Keeps page numbers and sizes within sensible limits.
final class Paging {

    private static final int MAX_PAGE_SIZE = 50;

    private Paging() {
    }

    static Pageable of(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort);
    }

    static Pageable newestFirst(int page, int size) {
        return of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    }

    // An empty search box should mean "no filter".
    static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
