package com.mypropertyfact.estate.services;

import com.mypropertyfact.estate.dtos.ProjectSeoDtos.*;
import com.mypropertyfact.estate.entities.Blog;
import com.mypropertyfact.estate.entities.Builder;
import com.mypropertyfact.estate.entities.City;
import com.mypropertyfact.estate.entities.Project;
import com.mypropertyfact.estate.repositories.BlogRepository;
import com.mypropertyfact.estate.repositories.BuilderRepository;
import com.mypropertyfact.estate.repositories.CityRepository;
import com.mypropertyfact.estate.repositories.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bulk update of meta titles and descriptions from rows collected in an Excel /
 * Google Sheet. Each row's URL decides which page it updates:
 * /blog/{slug} → blog, /builder/{slug} → builder, /city/{slug} → city,
 * anything else (or a bare slug) → property (project) page.
 */
@Service
@RequiredArgsConstructor
public class ProjectSeoBulkService {

    static final int MAX_ROWS = 5000;
    static final int MAX_TITLE = 255;
    private static final int MAX_SHEET_BYTES = 5 * 1024 * 1024;
    private static final Pattern SHEET_ID = Pattern.compile("/spreadsheets/d/([a-zA-Z0-9_-]+)");
    private static final Pattern SHEET_GID = Pattern.compile("[#&?]gid=(\\d+)");

    private final ProjectRepository projectRepository;
    private final BlogRepository blogRepository;
    private final BuilderRepository builderRepository;
    private final CityRepository cityRepository;
    private final AdminDashboardActivityService adminDashboardActivityService;

    public List<SeoRow> exportRows() {
        List<SeoRow> rows = new ArrayList<>();
        for (Object[] r : projectRepository.findSeoRows()) {
            rows.add(new SeoRow(
                    r[0] == null ? 0 : ((Number) r[0]).intValue(),
                    (String) r[1], (String) r[2], (String) r[3], (String) r[4]));
        }
        return rows;
    }

    @Transactional
    @CacheEvict(value = "projectShortDetails", allEntries = true)
    public BulkUpdateResponse bulkUpdate(BulkUpdateRequest request) {
        List<UpdateRow> rows = request.getRows() == null ? List.of() : request.getRows();
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No rows to update");
        }
        if (rows.size() > MAX_ROWS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Too many rows (" + rows.size() + "). The limit is " + MAX_ROWS + " per upload.");
        }

        // Group the slugs by page type so each table is queried once.
        Set<String> projectSlugs = new HashSet<>();
        for (UpdateRow row : rows) {
            PageRef ref = PageRef.parse(row.getSlug());
            if (ref.type == PageType.PROJECT && !ref.slug.isEmpty()) projectSlugs.add(ref.slug);
        }
        Map<String, Project> projects = new HashMap<>();
        if (!projectSlugs.isEmpty()) {
            for (Project p : projectRepository.findBySlugURLIn(projectSlugs)) {
                if (p.getSlugURL() != null) projects.put(p.getSlugURL().trim().toLowerCase(Locale.ROOT), p);
            }
        }

        BulkUpdateResponse response = new BulkUpdateResponse();
        response.setDryRun(request.isDryRun());
        response.setTotal(rows.size());
        Set<String> seen = new HashSet<>();
        List<Project> projectsToSave = new ArrayList<>();
        List<Blog> blogsToSave = new ArrayList<>();
        List<Builder> buildersToSave = new ArrayList<>();
        List<City> citiesToSave = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            UpdateRow row = rows.get(i);
            int rowNumber = i + 2; // sheet row number (row 1 is the header)
            PageRef ref = PageRef.parse(row.getSlug());
            String newTitle = clean(row.getMetaTitle());
            String newDesc = clean(row.getMetaDescription());

            RowResult result = new RowResult();
            result.setRowNumber(rowNumber);
            result.setSlug(ref.slug);
            result.setPageType(ref.type.label);
            result.setPath(ref.path());

            if (ref.slug.isEmpty()) {
                fail(response, result, "INVALID", "Slug / URL is empty");
                continue;
            }
            if (!seen.add(ref.type + ":" + ref.slug)) {
                fail(response, result, "DUPLICATE", "This page appears more than once; only the first row is used");
                continue;
            }
            if (newTitle == null && newDesc == null) {
                fail(response, result, "INVALID", "Both meta title and meta description are empty");
                continue;
            }
            if (newTitle != null && newTitle.length() > MAX_TITLE) {
                fail(response, result, "INVALID", "Meta title is longer than " + MAX_TITLE + " characters");
                continue;
            }

            String oldTitle;
            String oldDesc;
            Object entity;
            switch (ref.type) {
                case BLOG -> {
                    Blog blog = blogRepository.findBySlugUrl(ref.slug);
                    entity = blog;
                    oldTitle = blog == null ? null : blog.getBlogTitle();
                    oldDesc = blog == null ? null : blog.getBlogMetaDescription();
                }
                case BUILDER -> {
                    Builder builder = builderRepository.findBySlugUrl(ref.slug).orElse(null);
                    entity = builder;
                    oldTitle = builder == null ? null : builder.getMetaTitle();
                    oldDesc = builder == null ? null : builder.getMetaDesc();
                }
                case CITY -> {
                    City city = cityRepository.findBySlugUrl(ref.slug).orElse(null);
                    entity = city;
                    oldTitle = city == null ? null : city.getMetaTitle();
                    oldDesc = city == null ? null : city.getMetaDescription();
                }
                default -> {
                    Project project = projects.get(ref.slug);
                    entity = project;
                    oldTitle = project == null ? null : project.getMetaTitle();
                    oldDesc = project == null ? null : project.getMetaDescription();
                }
            }
            if (entity == null) {
                fail(response, result, "NOT_FOUND", "No " + ref.type.label.toLowerCase(Locale.ROOT) + " page with this URL");
                continue;
            }

            result.setOldMetaTitle(oldTitle);
            result.setOldMetaDescription(oldDesc);
            String finalTitle = newTitle != null ? newTitle : oldTitle;
            String finalDesc = newDesc != null ? newDesc : oldDesc;
            result.setNewMetaTitle(finalTitle);
            result.setNewMetaDescription(finalDesc);

            boolean changed = !Objects.equals(finalTitle, oldTitle) || !Objects.equals(finalDesc, oldDesc);
            if (!changed) {
                result.setStatus("UNCHANGED");
                result.setMessage("Already up to date");
                response.setUnchanged(response.getUnchanged() + 1);
            } else {
                result.setStatus(request.isDryRun() ? "WILL_UPDATE" : "UPDATED");
                response.setChanged(response.getChanged() + 1);
                if (!request.isDryRun()) {
                    if (entity instanceof Blog blog) {
                        blog.setBlogTitle(finalTitle);
                        blog.setBlogMetaDescription(finalDesc);
                        blogsToSave.add(blog);
                    } else if (entity instanceof Builder builder) {
                        builder.setMetaTitle(finalTitle);
                        builder.setMetaDesc(finalDesc);
                        builder.setUpdatedAt(LocalDateTime.now());
                        buildersToSave.add(builder);
                    } else if (entity instanceof City city) {
                        city.setMetaTitle(finalTitle);
                        city.setMetaDescription(finalDesc);
                        citiesToSave.add(city);
                    } else if (entity instanceof Project project) {
                        project.setMetaTitle(finalTitle);
                        project.setMetaDescription(finalDesc);
                        projectsToSave.add(project);
                    }
                }
            }
            response.getResults().add(result);
        }

        int saved = projectsToSave.size() + blogsToSave.size() + buildersToSave.size() + citiesToSave.size();
        if (!request.isDryRun() && saved > 0) {
            if (!projectsToSave.isEmpty()) projectRepository.saveAll(projectsToSave);
            if (!blogsToSave.isEmpty()) blogRepository.saveAll(blogsToSave);
            if (!buildersToSave.isEmpty()) builderRepository.saveAll(buildersToSave);
            if (!citiesToSave.isEmpty()) cityRepository.saveAll(citiesToSave);
            adminDashboardActivityService.recordForCurrentUser(
                    "PROJECT_SEO",
                    "Bulk updated meta title/description: " + projectsToSave.size() + " property, "
                            + blogsToSave.size() + " blog, " + buildersToSave.size() + " builder, "
                            + citiesToSave.size() + " city pages",
                    "/admin/dashboard/manage-project-seo");
        }
        return response;
    }

    enum PageType {
        PROJECT("Property"), BLOG("Blog"), BUILDER("Builder"), CITY("City");
        final String label;
        PageType(String label) { this.label = label; }
    }

    /** Which page a sheet row points at, worked out from its URL (or bare slug). */
    static final class PageRef {
        final PageType type;
        final String slug;

        PageRef(PageType type, String slug) { this.type = type; this.slug = slug; }

        String path() {
            return switch (type) {
                case BLOG -> "/blog/" + slug;
                case BUILDER -> "/builder/" + slug;
                case CITY -> "/city/" + slug;
                default -> "/" + slug;
            };
        }

        static PageRef parse(String value) {
            if (value == null) return new PageRef(PageType.PROJECT, "");
            String v = value.trim();
            int q = v.indexOf('?');
            if (q >= 0) v = v.substring(0, q);
            int h = v.indexOf('#');
            if (h >= 0) v = v.substring(0, h);
            v = v.replaceFirst("(?i)^https?://[^/]+", "");
            List<String> parts = new ArrayList<>();
            for (String p : v.split("/")) {
                if (!p.isBlank()) parts.add(p.trim().toLowerCase(Locale.ROOT));
            }
            if (parts.isEmpty()) return new PageRef(PageType.PROJECT, "");
            String last = parts.get(parts.size() - 1);
            if (parts.size() >= 2) {
                switch (parts.get(parts.size() - 2)) {
                    case "blog": return new PageRef(PageType.BLOG, last);
                    case "builder": return new PageRef(PageType.BUILDER, last);
                    case "city": return new PageRef(PageType.CITY, last);
                    default: break;
                }
            }
            return new PageRef(PageType.PROJECT, last);
        }
    }

    /** Reads a Google Sheet (shared as "Anyone with the link can view") as rows. */
    public SheetResponse readGoogleSheet(String sheetUrl) {
        String url = sheetUrl == null ? "" : sheetUrl.trim();
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That is not a valid link");
        }
        if (!"docs.google.com".equalsIgnoreCase(uri.getHost())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only Google Sheets links (docs.google.com) are supported. For an Excel file, upload it instead.");
        }
        Matcher id = SHEET_ID.matcher(url);
        if (!id.find()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not find the sheet ID in that link");
        }
        Matcher gid = SHEET_GID.matcher(url);
        String exportUrl = "https://docs.google.com/spreadsheets/d/" + id.group(1) + "/export?format=csv"
                + (gid.find() ? "&gid=" + gid.group(1) : "");

        String csv;
        try {
            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            HttpResponse<byte[]> res = client.send(
                    HttpRequest.newBuilder(URI.create(exportUrl)).timeout(Duration.ofSeconds(30)).GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            String type = res.headers().firstValue("content-type").orElse("");
            if (res.statusCode() != 200 || type.contains("text/html")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Could not read the sheet. Share it as \"Anyone with the link can view\" and try again.");
            }
            if (res.body().length > MAX_SHEET_BYTES) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The sheet is too large (over 5 MB)");
            }
            csv = new String(res.body(), StandardCharsets.UTF_8);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Reading the sheet was interrupted");
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not reach Google Sheets");
        }
        return rowsFromTable(parseCsv(csv));
    }

    /** Maps a table (first row = headers) to update rows using flexible header names. */
    static SheetResponse rowsFromTable(List<List<String>> table) {
        List<String> warnings = new ArrayList<>();
        if (table.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The sheet is empty");
        }
        String[] slugNames = {"slug", "slug url", "slugurl", "page url", "url", "property url", "project url", "link"};
        int headerRow = -1;
        for (int r = 0; r < Math.min(20, table.size()); r++) {
            if (findColumn(table.get(r), slugNames) >= 0) { headerRow = r; break; }
        }
        if (headerRow < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No header row with a \"Slug\" / \"Page URL\" column in the first 20 rows");
        }
        List<String> header = table.get(headerRow);
        int slugCol = findColumn(header, slugNames);
        // "New Meta Title (...)" wins over a plain "Meta Title"; the old "Title" column is ignored.
        int titleCol = findColumnByPrefix(header, "new meta title");
        if (titleCol < 0) titleCol = findColumn(header, "meta title", "metatitle");
        int descCol = findColumnByPrefix(header, "new meta description");
        if (descCol < 0) descCol = findColumn(header, "meta description", "metadescription");
        if (slugCol < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The sheet needs a \"Slug\" (or \"URL\") column in the first row");
        }
        if (titleCol < 0 && descCol < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The sheet needs a \"Meta Title\" and/or \"Meta Description\" column in the first row");
        }
        if (titleCol < 0) warnings.add("No \"Meta Title\" column: titles will stay unchanged.");
        if (descCol < 0) warnings.add("No \"Meta Description\" column: descriptions will stay unchanged.");

        List<UpdateRow> rows = new ArrayList<>();
        for (int r = headerRow + 1; r < table.size(); r++) {
            List<String> line = table.get(r);
            String slug = cell(line, slugCol);
            String title = cell(line, titleCol);
            String desc = cell(line, descCol);
            if (slug.isBlank() && title.isBlank() && desc.isBlank()) continue;
            rows.add(new UpdateRow(slug, decodeEntities(title), decodeEntities(desc)));
        }
        return new SheetResponse(rows, warnings);
    }

    private static int findColumn(List<String> header, String... names) {
        for (String name : names) {
            for (int i = 0; i < header.size(); i++) {
                String h = header.get(i) == null ? "" : header.get(i).trim().toLowerCase(Locale.ROOT)
                        .replaceAll("[_\\-]+", " ").replaceAll("\\s+", " ");
                if (h.equals(name)) return i;
            }
        }
        return -1;
    }

    private static int findColumnByPrefix(List<String> header, String prefix) {
        for (int i = 0; i < header.size(); i++) {
            String h = header.get(i) == null ? "" : header.get(i).trim().toLowerCase(Locale.ROOT)
                    .replaceAll("[_\\-]+", " ").replaceAll("\\s+", " ");
            if (h.startsWith(prefix)) return i;
        }
        return -1;
    }

    private static String decodeEntities(String v) {
        if (v == null) return "";
        return v.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">");
    }

    private static String cell(List<String> line, int col) {
        if (col < 0 || col >= line.size() || line.get(col) == null) return "";
        return line.get(col).trim();
    }

    /** RFC 4180 CSV parser (quoted fields, escaped quotes, newlines inside quotes). */
    static List<List<String>> parseCsv(String csv) {
        List<List<String>> table = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        String s = csv.startsWith("\uFEFF") ? csv.substring(1) : csv;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < s.length() && s.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < s.length() && s.charAt(i + 1) == '\n') i++;
                row.add(field.toString());
                field.setLength(0);
                table.add(row);
                row = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            table.add(row);
        }
        return table;
    }

    /** Accepts a bare slug or a full page URL; returns the lower-case slug. */
    static String normalizeSlug(String value) {
        if (value == null) return "";
        String v = value.trim();
        int q = v.indexOf('?');
        if (q >= 0) v = v.substring(0, q);
        int h = v.indexOf('#');
        if (h >= 0) v = v.substring(0, h);
        while (v.endsWith("/")) v = v.substring(0, v.length() - 1);
        int slash = v.lastIndexOf('/');
        if (slash >= 0) v = v.substring(slash + 1);
        return v.trim().toLowerCase(Locale.ROOT);
    }

    private static String clean(String value) {
        if (value == null) return null;
        String v = value.replace('\u00A0', ' ').trim().replaceAll("\\s+", " ");
        return v.isEmpty() ? null : v;
    }

    private static void fail(BulkUpdateResponse response, RowResult result, String status, String message) {
        result.setStatus(status);
        result.setMessage(message);
        response.setFailed(response.getFailed() + 1);
        response.getResults().add(result);
    }
}
