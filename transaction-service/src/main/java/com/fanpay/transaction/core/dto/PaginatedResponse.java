package com.fanpay.transaction.core.dto;

import java.util.List;

public record PaginatedResponse<T>(
                List<T> data,
                int page,
                int size,
                long totalElements,
                int totalPages,
                boolean hasNext,
                boolean hasPrevious) {

}
