package com.mypropertyfact.estate.controllers;

import com.mypropertyfact.estate.dtos.ProjectSeoDtos.*;
import com.mypropertyfact.estate.services.ProjectSeoBulkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Bulk editor for property page meta titles and descriptions.
 * Flow: read rows (Google Sheet link or uploaded Excel, parsed in the admin UI)
 * -> POST bulk-update with dryRun=true to preview -> POST again with dryRun=false to apply.
 */
@RestController
@RequestMapping("/api/v1/admin/project-seo")
@RequiredArgsConstructor
public class AdminProjectSeoController {

    private final ProjectSeoBulkService projectSeoBulkService;

    /** Current slug, name, meta title and meta description of every project (for the template). */
    @GetMapping("/export")
    @PreAuthorize("@adminPermissionService.can(authentication, 'MANAGE_PROJECTS')")
    public ResponseEntity<List<SeoRow>> export() {
        return ResponseEntity.ok(projectSeoBulkService.exportRows());
    }

    /** Reads rows from a Google Sheet link (sheet must be viewable by anyone with the link). */
    @PostMapping("/read-sheet")
    @PreAuthorize("@adminPermissionService.can(authentication, 'MANAGE_PROJECTS')")
    public ResponseEntity<SheetResponse> readSheet(@RequestBody SheetRequest request) {
        return ResponseEntity.ok(projectSeoBulkService.readGoogleSheet(request.getSheetUrl()));
    }

    /** Previews (dryRun=true) or applies (dryRun=false) meta title / description updates by slug. */
    @PostMapping("/bulk-update")
    @PreAuthorize("@adminPermissionService.can(authentication, 'MANAGE_PROJECTS')")
    public ResponseEntity<BulkUpdateResponse> bulkUpdate(@RequestBody BulkUpdateRequest request) {
        return ResponseEntity.ok(projectSeoBulkService.bulkUpdate(request));
    }
}
