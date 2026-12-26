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
 * Filter otorisasi RBAC untuk memisahkan rute pelanggan dan rute kurir.
 * Dipetakan secara eksplisit di WEB-INF/web.xml setelah AuthFilter.
 */
public class RoleFilter implements Filter {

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

        String contextPath = req.getContextPath();
        String uri = req.getRequestURI();
        String path = (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath))
                ? uri.substring(contextPath.length())
                : uri;

        String requiredRole = resolveRequiredRole(path);
        if (requiredRole != null && !sm.hasRole(session, requiredRole)) {
            FlashUtil.setError(req, "Akses ditolak. Role Anda tidak diizinkan mengakses halaman tersebut.");
            resp.sendRedirect(contextPath + pengguna.getDashboardUrl());
            return;
        }

        chain.doFilter(request, response);
    }

    private String resolveRequiredRole(String path) {
        if (path.equals("/kurir") || path.startsWith("/kurir/")) {
            return "kurir";
        }
        if (path.equals("/keranjang") || path.equals("/checkout") || path.equals("/bayar") || path.equals("/pesanan")) {
            return "pelanggan";
        }
        return null;
    }

    @Override
    public void destroy() {
    }
}
