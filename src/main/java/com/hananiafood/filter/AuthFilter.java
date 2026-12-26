package com.hananiafood.filter;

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
import java.io.IOException;

/**
 * Filter autentikasi dasar untuk memastikan seluruh rute privat hanya diakses pengguna yang sudah login.
 * Dipetakan secara eksplisit di WEB-INF/web.xml agar urutan eksekusi di Tomcat 9 terjamin.
 */
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if (!SessionManager.getInstance().isLoggedIn(req.getSession(false))) {
            FlashUtil.setError(req, "Silakan masuk terlebih dahulu.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }
}
