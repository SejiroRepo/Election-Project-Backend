package com.ellectronic.voting.election.support;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class ElectionPageRequests {

  private static final int DEFAULT_PAGE_SIZE = 10;
  private static final int MAX_PAGE_SIZE = 50;
  private static final String DEFAULT_SORT_FIELD = "createdAt";
  private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
    "title",
    "startDate",
    "endDate",
    "status",
    "createdAt",
    "updatedAt",
    "publishedAt",
    "openedAt",
    "closedAt",
    "cancelledAt"
  );

  private ElectionPageRequests() {
  }

  public static Pageable of(Integer page, Integer size, String sortBy, String direction) {
    int resolvedPage = page == null || page < 0 ? 0 : page;
    int resolvedSize = size == null || size < 1
      ? DEFAULT_PAGE_SIZE
      : Math.min(size, MAX_PAGE_SIZE);
    String resolvedSortBy = sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)
      ? sortBy
      : DEFAULT_SORT_FIELD;
    Sort.Direction resolvedDirection = "ASC".equalsIgnoreCase(direction)
      ? Sort.Direction.ASC
      : Sort.Direction.DESC;
    return PageRequest.of(resolvedPage, resolvedSize, Sort.by(resolvedDirection, resolvedSortBy));
  }
}
