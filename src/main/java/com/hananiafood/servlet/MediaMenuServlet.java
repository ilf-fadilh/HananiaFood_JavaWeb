package com.hananiafood.servlet;

import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.util.PrivateFileUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Servlet publik untuk men-stream foto menu hasil unggahan admin dari direktori penyimpanan privat.
 * Hanya mengizinkan path di bawah subdirektori menu/.
 */
@WebServlet(name = "MediaMenuServlet", urlPatterns = {"/media/menu"})
public class MediaMenuServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String fileParam = req.getParameter("file");
        if (fileParam == null || fileParam.isBlank()) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parameter file wajib diisi.");
            return;
        }

        String cleaned = fileParam.trim().replace('\\', '/');
        if (!cleaned.startsWith("menu/") || cleaned.contains("..") || cleaned.indexOf('\0') >= 0) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Akses file tidak diizinkan.");
            return;
        }

        try {
            PrivateFileUtil.streamPrivateFile(resp, cleaned);
        } catch (AksesDitolakException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        }
    }
}
