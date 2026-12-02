package com.example.fleet.management.demo.common.response;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Standard paginated list envelope matching the MVP API specification.
 */
public record PagedResponse<T>(
	List<T> items,
	int page,
	int size,
	long totalElements
) {
	public static <T> PagedResponse<T> from(Page<T> pageData) {
		return new PagedResponse<>(
			pageData.getContent(),
			pageData.getNumber(),
			pageData.getSize(),
			pageData.getTotalElements()
		);
	}
}
