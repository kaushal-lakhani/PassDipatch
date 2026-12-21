package com.example.PassDispatch.PassDispatch.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Page;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResponseListDTO {
    private List<?> items;
    private long totalItems;
    private int totalPages;
    private int currentPage;
    private int pageSize;

    public ResponseListDTO(Page<?> page) {
        this.items = page.getContent();
        this.totalItems = page.getTotalElements();
        this.totalPages = page.getTotalPages();
        this.currentPage = page.getNumber();
        this.pageSize = page.getSize();
    }
}
