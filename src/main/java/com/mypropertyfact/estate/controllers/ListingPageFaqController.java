package com.mypropertyfact.estate.controllers;

import com.mypropertyfact.estate.dtos.ListingPageFaqBulkDto;
import com.mypropertyfact.estate.dtos.ListingPageFaqDto;
import com.mypropertyfact.estate.dtos.ListingPageFaqGroupDto;
import com.mypropertyfact.estate.dtos.ListingPageFaqPageResponse;
import com.mypropertyfact.estate.models.Response;
import com.mypropertyfact.estate.services.ListingPageFaqService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/listing-page-faqs")
@RequiredArgsConstructor
public class ListingPageFaqController {

    private final ListingPageFaqService listingPageFaqService;

    @GetMapping("/get-all")
    public ResponseEntity<ListingPageFaqPageResponse> getAllFaqs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return new ResponseEntity<>(listingPageFaqService.getAllFaqsGrouped(page, size), HttpStatus.OK);
    }

    @GetMapping("/summaries")
    public ResponseEntity<List<ListingPageFaqGroupDto>> getSummaries() {
        return new ResponseEntity<>(listingPageFaqService.getAllSummaries(), HttpStatus.OK);
    }

    @GetMapping("/get-by-slug")
    public ResponseEntity<List<Map<String, Object>>> getBySlugParam(@RequestParam("slug") String slug) {
        return new ResponseEntity<>(listingPageFaqService.getBySlug(slug), HttpStatus.OK);
    }

    @GetMapping("/get/{slug}")
    public ResponseEntity<List<Map<String, Object>>> getBySlug(@PathVariable("slug") String slug) {
        return new ResponseEntity<>(listingPageFaqService.getBySlug(slug), HttpStatus.OK);
    }

    @PostMapping("/add-update")
    @PreAuthorize("@adminPermissionService.can(authentication, 'MANAGE_LISTING_FAQS')")
    public ResponseEntity<Response> addUpdateFaq(@RequestBody ListingPageFaqDto dto) {
        return new ResponseEntity<>(listingPageFaqService.addUpdateFaq(dto), HttpStatus.OK);
    }

    @PostMapping("/bulk-add")
    @PreAuthorize("@adminPermissionService.can(authentication, 'BULK_LISTING_FAQS')")
    public ResponseEntity<Response> bulkAddFaqs(@RequestBody ListingPageFaqBulkDto bulkDto) {
        return new ResponseEntity<>(listingPageFaqService.bulkAddFaqs(bulkDto), HttpStatus.OK);
    }

    /** Delete several FAQs in one request. Body: {"ids": [1, 2, 3]} */
    @PostMapping("/delete-many")
    @PreAuthorize("@adminPermissionService.can(authentication, 'MANAGE_LISTING_FAQS')")
    public ResponseEntity<Response> deleteFaqs(@RequestBody Map<String, List<Integer>> body) {
        List<Integer> ids = body == null ? null : body.get("ids");
        return new ResponseEntity<>(listingPageFaqService.deleteFaqs(ids), HttpStatus.OK);
    }

    @DeleteMapping("/delete/{id}")
    @PreAuthorize("@adminPermissionService.can(authentication, 'MANAGE_LISTING_FAQS')")
    public ResponseEntity<Response> deleteFaq(@PathVariable("id") int id) {
        return new ResponseEntity<>(listingPageFaqService.deleteFaq(id), HttpStatus.OK);
    }
}
