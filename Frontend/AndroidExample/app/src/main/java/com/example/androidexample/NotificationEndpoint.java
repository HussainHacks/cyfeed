package com.example.androidexample;

import java.net.URI;
import java.net.URISyntaxException;

/** Derive the notification socket from the same server used by Volley. */
final class NotificationEndpoint {
    static URI forUser(String server, long userId) {
        if (userId <= 0) throw new IllegalArgumentException("A signed-in user is required");
        URI base = URI.create(server);
        String scheme;
        if ("http".equalsIgnoreCase(base.getScheme())) scheme = "ws";
        else if ("https".equalsIgnoreCase(base.getScheme())) scheme = "wss";
        else throw new IllegalArgumentException("Expected an HTTP or HTTPS server");
        if (base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null)
            throw new IllegalArgumentException("Invalid backend address");
        String path = base.getPath() == null ? "" : base.getPath().replaceAll("/+$", "");
        try {
            return new URI(scheme, null, base.getHost(), base.getPort(), path + "/ws/notifications",
                    "userId=" + userId, null);
        } catch (URISyntaxException e) { throw new IllegalArgumentException(e); }
    }
    private NotificationEndpoint() { }
}
