package com.mypropertyfact.estate.services;

import com.mypropertyfact.estate.entities.MasterRole;
import com.mypropertyfact.estate.entities.User;
import com.mypropertyfact.estate.repositories.MasterRoleRepository;
import com.mypropertyfact.estate.repositories.UserRepository;
import com.mypropertyfact.estate.security.AdminPermissionKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Limits what an Admin with delegated {@code MANAGE_USERS} / {@code MANAGE_PORTAL_USERS} can do.
 * Super Admin is never limited. A delegated Admin can never touch Admin / Super Admin accounts,
 * never assign those roles, and never grant admin permissions, so the delegation cannot be used
 * to gain more access than Super Admin gave.
 */
@Service
@RequiredArgsConstructor
public class UserManagementGuard {

    private final UserRoleService userRoleService;
    private final AdminPermissionService adminPermissionService;
    private final UserRepository userRepository;
    private final MasterRoleRepository masterRoleRepository;

    public User currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof User actor) || actor.getId() == null) {
            throw new AccessDeniedException("Not signed in.");
        }
        return actor;
    }

    public boolean isSuperAdmin(User actor) {
        return actor != null && actor.getId() != null && userRoleService.userHasRole(actor.getId(), "SUPERADMIN");
    }

    public boolean currentActorIsSuperAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof User actor && isSuperAdmin(actor);
    }

    /** Any role whose name contains ADMIN (ADMIN, ADMINUSER, SUPERADMIN) marks a staff account. */
    public static boolean isStaffRoleName(String roleName) {
        return roleName != null && roleName.trim().toUpperCase(Locale.ROOT).contains("ADMIN");
    }

    public static boolean isStaffAccount(User user) {
        return user != null && user.getRoles() != null && user.getRoles().stream()
                .anyMatch(r -> r != null && isStaffRoleName(r.getRoleName()));
    }

    /** Broker / owner accounts from the public portal (mirrors the frontend isPortalManagedUser). */
    public static boolean isPortalManagedUser(User user) {
        if (user == null) {
            return false;
        }
        String category = user.getUserCategory() == null ? "" : user.getUserCategory().trim().toUpperCase(Locale.ROOT);
        if ("PORTAL_USER".equals(category)) {
            return true;
        }
        return user.getRoles() != null && user.getRoles().stream().anyMatch(r -> {
            String n = r == null || r.getRoleName() == null ? "" : r.getRoleName().trim().toUpperCase(Locale.ROOT);
            return "BROKER".equals(n) || "OWNER".equals(n) || "PROPERTY_OWNER".equals(n);
        });
    }

    /** Users the caller may see in the list. */
    public List<User> filterVisible(List<User> users) {
        User actor = currentActor();
        if (isSuperAdmin(actor) || adminPermissionService.can(actor, AdminPermissionKeys.MANAGE_USERS)) {
            return users;
        }
        return users.stream().filter(UserManagementGuard::isPortalManagedUser).toList();
    }

    /** Throws unless the caller may read or change the given account. */
    public void assertCanManage(Integer targetUserId) {
        User actor = currentActor();
        if (isSuperAdmin(actor)) {
            return;
        }
        User target = targetUserId == null ? null : userRepository.findById(targetUserId).orElse(null);
        if (target == null) {
            // Let the caller answer "not found" as before.
            return;
        }
        if (isStaffAccount(target)) {
            throw new AccessDeniedException("Only Super Admin can manage Admin and Super Admin accounts.");
        }
        if (adminPermissionService.can(actor, AdminPermissionKeys.MANAGE_USERS)) {
            return;
        }
        if (adminPermissionService.can(actor, AdminPermissionKeys.MANAGE_PORTAL_USERS) && isPortalManagedUser(target)) {
            return;
        }
        throw new AccessDeniedException("You are not allowed to manage this user.");
    }

    /** Throws when a delegated Admin tries to assign an Admin / Super Admin role. */
    public void assertRolesAssignable(List<Integer> roleIds) {
        if (currentActorIsSuperAdmin() || roleIds == null) {
            return;
        }
        for (Integer roleId : roleIds) {
            if (roleId == null) {
                continue;
            }
            MasterRole role = masterRoleRepository.findById(roleId).orElse(null);
            if (role != null && isStaffRoleName(role.getRoleName())) {
                throw new AccessDeniedException("Only Super Admin can assign Admin or Super Admin roles.");
            }
        }
    }

    /** Pending approvals: a delegated Admin can never act on a Super Admin account. */
    public void assertNotSuperAdminTarget(Integer targetUserId) {
        if (currentActorIsSuperAdmin() || targetUserId == null) {
            return;
        }
        if (userRoleService.userHasRole(targetUserId, "SUPERADMIN")) {
            throw new AccessDeniedException("Only Super Admin can act on a Super Admin account.");
        }
    }
}
