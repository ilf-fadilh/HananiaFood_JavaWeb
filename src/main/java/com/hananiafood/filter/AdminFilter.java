package com.hananiafood.filter;

import com.hananiafood.model.Pengguna;
import com.hananiafood.security.SessionManager;
import com.hananiafood.util.FlashUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Filter otorisasi khusus rute /admin/* agar hanya dapat diakses pengguna ber-role admin.
 * Dipetakan secara eksplisit di WEB-INF/web.xml setelah AuthFilter.
 */
public class AdminFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);
        SessionManager sm = SessionManager.getInstance();

        Pengguna pengguna = sm.getPengguna(session);
        if (pengguna == null || !pengguna.isAktif()) {
            FlashUtil.setError(req, "Silakan masuk terlebih dahulu.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        if (!sm.hasRole(session, "admin")) {
            FlashUtil.setError(req, "Akses ditolak. Halaman ini khusus administrator.");
            resp.sendRedirect(req.getContextPath() + pengguna.getDashboardUrl());
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }
}
