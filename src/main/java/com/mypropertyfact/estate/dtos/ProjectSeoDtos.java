package com.mypropertyfact.estate.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Request/response types for the bulk project meta title / description editor. */
public final class ProjectSeoDtos {
    private ProjectSeoDtos() {}

    /** One project's current SEO fields (export / template). */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SeoRow {
        private int id;
        private String slug;
        private String projectName;
        private String metaTitle;
        private String metaDescription;
    }

    /**
     * One row to apply. A null or blank metaTitle / metaDescription means
     * "leave that field unchanged", so a sheet can update only one of them.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRow {
        private String slug;
        private String metaTitle;
        private String metaDescription;
    }

    @Data
    @NoArgsConstructor
    public static class BulkUpdateRequest {
        private List<UpdateRow> rows = new ArrayList<>();
        /** true = only report what would change, write nothing. */
        private boolean dryRun = true;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RowResult {
        private int rowNumber;
        private String slug;
        /** Property, Blog, Builder or City */
        private String pageType;
        /** Site path of the page, e.g. /blog/some-slug */
        private String path;
        /** UPDATED, WILL_UPDATE, UNCHANGED, NOT_FOUND, INVALID, DUPLICATE */
        private String status;
        private String message;
        private String oldMetaTitle;
        private String newMetaTitle;
        private String oldMetaDescription;
        private String newMetaDescription;
    }

    @Data
    @NoArgsConstructor
    public static class BulkUpdateResponse {
        private boolean dryRun;
        private int total;
        private int changed;
        private int unchanged;
        private int failed;
        private List<RowResult> results = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    public static class SheetRequest {
        private String sheetUrl;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SheetResponse {
        private List<UpdateRow> rows;
        private List<String> warnings;
    }
}
