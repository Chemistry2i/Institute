package com.server.TIMS.common.api;

import java.util.List;

public record CursorPageResponse<T>(List<T> content, String nextCursor, boolean hasNext) {
    public CursorPageResponse {
        content = List.copyOf(content);
    }
}
