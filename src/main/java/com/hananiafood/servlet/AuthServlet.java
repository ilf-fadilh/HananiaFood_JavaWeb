package com.hananiafood.servlet;

import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Pengguna;
import com.hananiafood.security.SessionManager;
import com.hananiafood.service.AuthService;
import com.hananiafood.util.FlashUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Controller MVC (pola PRG) untuk autentikasi: /login, /daftar, dan /logout.
 */
@WebServlet(name = "AuthServlet", urlPatterns = {"/login", "/daftar", "/logout"})
public class AuthServlet extends HttpServlet {

    private final AuthService authService;

    public AuthServlet() {
        this.authService = new AuthService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        String ctx = req.getContextPath();
        SessionManager sm = SessionManager.getInstance();

        if ("/logout".equals(path)) {
            handleLogout(req, resp);
            return;
        }

        Pengguna aktif = sm.getPengguna(req.getSession(false));
        if (aktif != null && aktif.isAktif()) {
            resp.sendRedirect(ctx + aktif.getDashboardUrl());
            return;
        }

        FlashUtil.consumeFlash(req);
        if ("/daftar".equals(path)) {
            req.getRequestDispatcher("/WEB-INF/views/daftar.jsp").forward(req, resp);
            return;
        }
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();

        if ("/logout".equals(path)) {
            handleLogout(req, resp);
            return;
        }
        if ("/daftar".equals(path)) {
            handleRegister(req, resp);
            return;
        }
        handleLogin(req, resp);
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String ctx = req.getContextPath();
        String username = req.getParameter("username");
        String password = req.getParameter("password");

        try {
            Pengguna pengguna = authService.login(username, password);
            HttpSession oldSession = req.getSession(false);
            HttpSession session;
            if (oldSession != null) {
                req.changeSessionId();
                session = oldSession;
            } else {
                session = req.getSession(true);
            }
            SessionManager.getInstance().setPengguna(session, pengguna);
            resp.sendRedirect(ctx + pengguna.getDashboardUrl());
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
            resp.sendRedirect(ctx + "/login");
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String ctx = req.getContextPath();
        String nama = req.getParameter("nama");
        String username = req.getParameter("username");
        String noTelp = req.getParameter("noTelp");
        String alamat = req.getParameter("alamat");
        String password = req.getParameter("password");
        String konfirmasi = req.getParameter("konfirmasiPassword");
        String setujuParam = req.getParameter("setujuDataPribadi");
        boolean setuju = "on".equalsIgnoreCase(setujuParam)
                || "true".equalsIgnoreCase(setujuParam)
                || "1".equals(setujuParam);

        try {
            if (konfirmasi != null && !konfirmasi.equals(password)) {
                throw new HananiaBusinessException("Kata sandi dan konfirmasi kata sandi tidak sama.");
            }
            authService.registrasiPelanggan(nama, username, password, noTelp, alamat, setuju);
            FlashUtil.setSuccess(req, "Pendaftaran berhasil. Akun Anda menunggu aktivasi admin.");
            resp.sendRedirect(ctx + "/login");
        } catch (HananiaBusinessException | IllegalArgumentException e) {
            FlashUtil.setError(req, e.getMessage());
            resp.sendRedirect(ctx + "/daftar");
        }
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionManager.getInstance().logout(req.getSession(false));
        FlashUtil.setSuccess(req, "Anda berhasil keluar.");
        resp.sendRedirect(req.getContextPath() + "/login");
    }
}
