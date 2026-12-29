package com.route.lms.common.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

// The page and size query parameters. Both are optional.
public record PageQuery(

        @Min(0)
        Integer page,

        @Min(1)
        @Max(50)
        Integer size) {

    public PageQuery {
        page = page == null ? 0 : page;
        size = size == null ? 10 : size;
    }
}
