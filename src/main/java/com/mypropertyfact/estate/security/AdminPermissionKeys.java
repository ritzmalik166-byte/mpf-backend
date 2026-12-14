package com.mypropertyfact.estate.security;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Granular capabilities assignable to {@code ADMIN} by {@code SUPERADMIN}.
 * Super Admin implicitly has all permissions.
 */
public final class AdminPermissionKeys {

    private AdminPermissionKeys() {}

    public static final String MANAGE_WEBSITE = "MANAGE_WEBSITE";
    public static final String MANAGE_LISTING_FAQS = "MANAGE_LISTING_FAQS";
    public static final String MANAGE_OPTIONS = "MANAGE_OPTIONS";
    public static final String MANAGE_PROJECTS = "MANAGE_PROJECTS";
    public static final String MANAGE_INSIGHTS = "MANAGE_INSIGHTS";
    public static final String MANAGE_BLOGS = "MANAGE_BLOGS";
    public static final String MANAGE_AMENITIES = "MANAGE_AMENITIES";
    public static final String MANAGE_FEATURES = "MANAGE_FEATURES";
    public static final String MANAGE_NEARBY_BENEFITS = "MANAGE_NEARBY_BENEFITS";
    public static final String MANAGE_PROPERTY_APPROVALS = "MANAGE_PROPERTY_APPROVALS";
    public static final String MANAGE_ENQUIRIES = "MANAGE_ENQUIRIES";
    /** Pro: bulk-add FAQs across multiple listing pages in one request. */
    public static final String BULK_LISTING_FAQS = "BULK_LISTING_FAQS";

    // Super Admin tools (left sidebar) that Super Admin may delegate to an Admin. Always explicit-grant.
    public static final String VIEW_LIVE_LISTINGS = "VIEW_LIVE_LISTINGS";
    public static final String VIEW_PROJECT_LISTINGS = "VIEW_PROJECT_LISTINGS";
    public static final String VIEW_LISTING_AVERAGES = "VIEW_LISTING_AVERAGES";
    public static final String MANAGE_USERS = "MANAGE_USERS";
    public static final String MANAGE_PORTAL_USERS = "MANAGE_PORTAL_USERS";
    public static final String VIEW_PORTAL_LISTING_STATS = "VIEW_PORTAL_LISTING_STATS";
    public static final String MANAGE_PENDING_PERMISSIONS = "MANAGE_PENDING_PERMISSIONS";
    public static final String VIEW_TRAFFIC_LOGS = "VIEW_TRAFFIC_LOGS";
    public static final String VIEW_SEARCH_REPORTS = "VIEW_SEARCH_REPORTS";
    public static final String VIEW_ACTIVITY_LOG = "VIEW_ACTIVITY_LOG";
    public static final String MANAGE_DATA_BACKUP = "MANAGE_DATA_BACKUP";

    public static final String GROUP_CMS = "cms";
    public static final String GROUP_PRO = "pro";
    public static final String GROUP_ADVANCED = "advanced";

    private static final Set<String> ADVANCED_KEYS = Set.of(
            VIEW_LIVE_LISTINGS,
            VIEW_PROJECT_LISTINGS,
            VIEW_LISTING_AVERAGES,
            MANAGE_USERS,
            MANAGE_PORTAL_USERS,
            VIEW_PORTAL_LISTING_STATS,
            MANAGE_PENDING_PERMISSIONS,
            VIEW_TRAFFIC_LOGS,
            VIEW_SEARCH_REPORTS,
            VIEW_ACTIVITY_LOG,
            MANAGE_DATA_BACKUP);

    private static final List<Map<String, String>> DEFINITION_ROWS = List.of(
            entry(MANAGE_WEBSITE, "Manage website", "Home banners and similar site content", false),
            entry(MANAGE_LISTING_FAQS, "Manage listing page FAQs", "FAQs and SEO content for listing pages (commercial property, new projects, flats, apartments, BHK, shops, etc.)", false),
            entry(MANAGE_OPTIONS, "Manage options", "Countries, states, cities, builders, project types, careers, etc.", false),
            entry(MANAGE_PROJECTS, "Manage projects", "Projects, banners, galleries, FAQs, amenities, floor plans, Excel bulk upload", false),
            entry(MANAGE_INSIGHTS, "Insight management", "City price data, locality scores, headers, insight categories, top developers", false),
            entry(MANAGE_BLOGS, "Blog management", "Blogs and blog categories", false),
            entry(MANAGE_AMENITIES, "Amenities", "Master amenities list", false),
            entry(MANAGE_FEATURES, "Features", "Property features", false),
            entry(MANAGE_NEARBY_BENEFITS, "Nearby benefits", "Location / nearby benefit content", false),
            entry(MANAGE_PROPERTY_APPROVALS, "Property approvals", "Review and approve user-submitted property listings", false),
            entry(MANAGE_ENQUIRIES, "Manage enquiries", "View leads and enquiries after entering the 4-digit code set by Super Admin", false),
            entry(BULK_LISTING_FAQS, "Bulk FAQ add", "Add multiple FAQs for various listing pages in one go", true),
            entry(VIEW_LIVE_LISTINGS, "Live listings", "See every listing that is live on the website", false),
            entry(VIEW_PROJECT_LISTINGS, "Project listings", "Timeline of projects and listings created, with who listed them (view only)", false),
            entry(VIEW_LISTING_AVERAGES, "Listing averages", "Average listings per person per day, week and month", false),
            entry(MANAGE_USERS, "Manage users", "Create, edit, activate, deactivate and delete regular users. Admin and Super Admin accounts, roles and permissions stay with Super Admin", false),
            entry(MANAGE_PORTAL_USERS, "Manage portal users", "Edit, activate and deactivate broker and owner accounts from the portal", false),
            entry(VIEW_PORTAL_LISTING_STATS, "Portal listing counts", "How many properties each broker and owner has listed", false),
            entry(MANAGE_PENDING_PERMISSIONS, "Pending permissions", "Approve or reject waiting staff accounts and password reset requests (not for Super Admin accounts)", false),
            entry(VIEW_TRAFFIC_LOGS, "Traffic & logs", "Website traffic, IP tracking and admin audit logs", false),
            entry(VIEW_SEARCH_REPORTS, "Search reports", "Weekly and monthly search keyword reports with Excel export", false),
            entry(VIEW_ACTIVITY_LOG, "Activity log", "History of actions taken in the admin panel", false),
            entry(MANAGE_DATA_BACKUP, "Data backup", "Run, cancel and download database and media backups", false));

    private static Map<String, String> entry(String key, String label, String description, boolean pro) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        m.put("description", description);
        m.put("pro", pro ? "true" : "false");
        m.put("group", pro ? GROUP_PRO : (ADVANCED_KEYS.contains(key) ? GROUP_ADVANCED : GROUP_CMS));
        return m;
    }

    public static List<Map<String, String>> definitions() {
        return DEFINITION_ROWS;
    }

    public static Set<String> allKeys() {
        return DEFINITION_ROWS.stream().map(r -> r.get("key")).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Permissions that must be granted explicitly (never in default / legacy full CMS access).
     */
    public static boolean isExplicitGrantOnly(String key) {
        return MANAGE_ENQUIRIES.equals(key) || BULK_LISTING_FAQS.equals(key) || ADVANCED_KEYS.contains(key);
    }

    /**
     * Default CMS permissions for staff Admin (all modules except explicit-grant / pro features).
     * Enquiries and pro features must be granted explicitly by Super Admin.
     */
    public static Set<String> defaultStaffAdminKeys() {
        return DEFINITION_ROWS.stream()
                .map(r -> r.get("key"))
                .filter(k -> !isExplicitGrantOnly(k))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Returns the canonical uppercase key from {@link #allKeys()}, or null if unknown.
     */
    public static String canonicalizePermissionKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim();
        for (String k : allKeys()) {
            if (k.equalsIgnoreCase(t)) {
                return k;
            }
        }
        return null;
    }
}
