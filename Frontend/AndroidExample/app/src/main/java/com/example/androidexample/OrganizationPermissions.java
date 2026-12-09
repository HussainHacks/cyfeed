package com.example.androidexample;

/** UI affordances only; the server must independently authorize every mutation. */
final class OrganizationPermissions {
    static boolean manages(String role) { return "OWNER".equals(role) || "ADMIN".equals(role); }
    static boolean changesRole(String actorRole, String targetRole) {
        return "OWNER".equals(actorRole) && ("MEMBER".equals(targetRole) || "ADMIN".equals(targetRole));
    }
    static boolean removes(String actorRole, String targetRole, long actorId, long targetId) {
        return manages(actorRole) && "MEMBER".equals(targetRole) && actorId > 0 && targetId > 0 && actorId != targetId;
    }
    static boolean leaves(String role) { return "MEMBER".equals(role) || "ADMIN".equals(role); }
    private OrganizationPermissions() { }
}
