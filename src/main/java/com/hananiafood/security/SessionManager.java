package com.hananiafood.security;

import com.hananiafood.model.Pengguna;

import javax.servlet.http.HttpSession;

/**
 * Web-safe Singleton untuk manajemen sesi login berbasis HttpSession.
 * Tidak menyimpan state Pengguna pada field static maupun instance agar thread-safe antar request.
 */
public final class SessionManager {

    public static final String SESSION_KEY_PENGGUNA = "penggunaAktif";
    private static final SessionManager INSTANCE = new SessionManager();

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public void setPengguna(HttpSession session, Pengguna p) {
        if (session == null) {
            throw new IllegalArgumentException("HttpSession tidak boleh null.");
        }
        if (p == null) {
            session.removeAttribute(SESSION_KEY_PENGGUNA);
            return;
        }
        session.setAttribute(SESSION_KEY_PENGGUNA, p);
    }

    public Pengguna getPengguna(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object attr = session.getAttribute(SESSION_KEY_PENGGUNA);
        return (attr instanceof Pengguna) ? (Pengguna) attr : null;
    }

    public boolean isLoggedIn(HttpSession session) {
        Pengguna p = getPengguna(session);
        return p != null && p.isAktif();
    }

    public boolean hasRole(HttpSession session, String role) {
        Pengguna p = getPengguna(session);
        return p != null && p.isAktif() && role != null && role.equalsIgnoreCase(p.getRole());
    }

    public void logout(HttpSession session) {
        if (session == null) {
            return;
        }
        session.removeAttribute(SESSION_KEY_PENGGUNA);
        session.invalidate();
    }
}
