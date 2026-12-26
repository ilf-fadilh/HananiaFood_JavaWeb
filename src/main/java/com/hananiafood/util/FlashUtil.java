package com.hananiafood.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * Utilitas PRG (Post-Redirect-Get) Flash Message berbasis HttpSession.
 */
public final class FlashUtil {

    public static final String KEY_SUCCESS = "flashSuccess";
    public static final String KEY_ERROR = "flashError";

    private FlashUtil() {
    }

    public static void setSuccess(HttpServletRequest req, String message) {
        if (req == null || message == null || message.isBlank()) {
            return;
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(KEY_SUCCESS, message.trim());
    }

    public static void setError(HttpServletRequest req, String message) {
        if (req == null || message == null || message.isBlank()) {
            return;
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(KEY_ERROR, message.trim());
    }

    public static void consumeFlash(HttpServletRequest req) {
        if (req == null) {
            return;
        }
        HttpSession session = req.getSession(false);
        if (session == null) {
            return;
        }
        moveAttribute(session, req, KEY_SUCCESS);
        moveAttribute(session, req, KEY_ERROR);
    }

    private static void moveAttribute(HttpSession session, HttpServletRequest req, String key) {
        Object value = session.getAttribute(key);
        if (value != null) {
            req.setAttribute(key, value);
            session.removeAttribute(key);
        }
    }
}
