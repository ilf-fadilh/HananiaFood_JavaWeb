package com.hananiafood.util;

import com.hananiafood.config.DBConnection;
import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.exception.HananiaBusinessException;

import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Helper penyimpanan dan pembacaan file privat di luar webroot dengan proteksi path traversal,
 * batas ukuran 5 MB, dan validasi magic bytes gambar (JPEG/PNG/WebP) serta PDF.
 */
public final class PrivateFileUtil {

    public static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;
    private static final int BUFFER_SIZE = 8192;
    private static final Pattern SAFE_SEGMENT = Pattern.compile("^[a-zA-Z0-9_-]+$");

    private PrivateFileUtil() {
    }

    public static String savePrivateFile(Part part, String subDir, boolean allowPdf) throws IOException {
        if (part == null) {
            throw new HananiaBusinessException("File unggahan tidak boleh kosong.");
        }
        try (InputStream in = part.getInputStream()) {
            return savePrivateFile(in, part.getSize(), subDir, allowPdf);
        }
    }

    public static String savePrivateFile(InputStream in, long declaredSize, String subDir, boolean allowPdf) throws IOException {
        if (in == null) {
            throw new HananiaBusinessException("Stream file unggahan tidak valid.");
        }
        if (declaredSize > MAX_FILE_SIZE) {
            throw new HananiaBusinessException("Ukuran file melebihi batas maksimal 5 MB.");
        }

        String normalizedSubDir = validateSubDir(subDir);
        byte[] data = readBounded(in, MAX_FILE_SIZE);
        if (data.length == 0) {
            throw new HananiaBusinessException("File unggahan kosong.");
        }

        String mime = detectMimeType(data, data.length);
        if (mime == null) {
            throw new HananiaBusinessException(
                    allowPdf
                            ? "Format file tidak didukung. Gunakan JPG, PNG, WebP, atau PDF yang valid."
                            : "Format gambar tidak didukung. Gunakan JPG, PNG, atau WebP yang valid."
            );
        }
        if ("application/pdf".equals(mime) && !allowPdf) {
            throw new HananiaBusinessException("Format PDF tidak diizinkan untuk unggahan ini.");
        }

        String ext = extensionForMime(mime);
        String fileName = UUID.randomUUID().toString() + ext;
        String relativePath = normalizedSubDir.isEmpty() ? fileName : normalizedSubDir + "/" + fileName;

        Path targetPath = resolveSafePath(relativePath);
        Files.createDirectories(targetPath.getParent());
        Files.write(targetPath, data, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        return relativePath;
    }

    public static void streamPrivateFile(HttpServletResponse resp, String relativePath) throws IOException {
        Path filePath = resolveSafePath(relativePath);
        if (!Files.isRegularFile(filePath)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "File tidak ditemukan.");
            return;
        }

        byte[] header = readHeader(filePath, 16);
        String mime = detectMimeType(header, header.length);
        if (mime == null) {
            resp.sendError(HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE, "Tipe file tidak diizinkan.");
            return;
        }

        long size = Files.size(filePath);
        String safeFileName = filePath.getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");

        resp.setContentType(mime);
        resp.setContentLengthLong(size);
        resp.setHeader("Cache-Control", "private, no-store");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Content-Disposition", "inline; filename=\"" + safeFileName + "\"");

        try (InputStream in = Files.newInputStream(filePath);
             OutputStream out = resp.getOutputStream()) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            out.flush();
        }
    }

    public static boolean deletePrivateFile(String relativePath) throws IOException {
        Path filePath = resolveSafePath(relativePath);
        return Files.deleteIfExists(filePath);
    }

    public static Path resolveSafePath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new AksesDitolakException("Path file tidak valid.");
        }
        if (relativePath.indexOf('\0') >= 0) {
            throw new AksesDitolakException("Path file mengandung karakter terlarang.");
        }
        String cleaned = relativePath.trim().replace('\\', '/');
        if (cleaned.startsWith("/")) {
            throw new AksesDitolakException("Path absolut tidak diizinkan.");
        }
        String[] segments = cleaned.split("/");
        for (String seg : segments) {
            if (seg.equals("..") || seg.equals(".") || seg.isEmpty()) {
                throw new AksesDitolakException("Path traversal terdeteksi.");
            }
        }

        Path baseDir = DBConnection.getPrivateStorageDir().toAbsolutePath().normalize();
        Path resolved = baseDir.resolve(cleaned).normalize();
        if (!resolved.startsWith(baseDir) || resolved.equals(baseDir)) {
            throw new AksesDitolakException("Akses di luar direktori penyimpanan privat ditolak.");
        }
        return resolved;
    }

    public static String detectMimeType(byte[] data, int len) {
        if (data == null || len <= 0) {
            return null;
        }
        // JPEG: FF D8 FF
        if (len >= 3
                && (data[0] & 0xFF) == 0xFF
                && (data[1] & 0xFF) == 0xD8
                && (data[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (len >= 8
                && (data[0] & 0xFF) == 0x89
                && data[1] == 0x50
                && data[2] == 0x4E
                && data[3] == 0x47
                && data[4] == 0x0D
                && data[5] == 0x0A
                && data[6] == 0x1A
                && data[7] == 0x0A) {
            return "image/png";
        }
        // WebP: RIFF....WEBP
        if (len >= 12
                && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return "image/webp";
        }
        // PDF: %PDF-
        if (len >= 5
                && data[0] == '%' && data[1] == 'P' && data[2] == 'D' && data[3] == 'F' && data[4] == '-') {
            return "application/pdf";
        }
        return null;
    }

    private static String extensionForMime(String mime) {
        switch (mime) {
            case "image/jpeg":
                return ".jpg";
            case "image/png":
                return ".png";
            case "image/webp":
                return ".webp";
            case "application/pdf":
                return ".pdf";
            default:
                throw new HananiaBusinessException("Tipe MIME tidak didukung: " + mime);
        }
    }

    private static String validateSubDir(String subDir) {
        if (subDir == null || subDir.isBlank()) {
            return "";
        }
        String cleaned = subDir.trim().replace('\\', '/');
        if (cleaned.startsWith("/") || cleaned.endsWith("/")) {
            throw new AksesDitolakException("Nama subdirektori tidak valid.");
        }
        String[] segments = cleaned.split("/");
        for (String seg : segments) {
            if (!SAFE_SEGMENT.matcher(seg).matches()) {
                throw new AksesDitolakException("Subdirektori mengandung karakter tidak aman.");
            }
        }
        return cleaned;
    }

    private static byte[] readBounded(InputStream in, long maxBytes) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[BUFFER_SIZE];
        long total = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            total += n;
            if (total > maxBytes) {
                throw new HananiaBusinessException("Ukuran file melebihi batas maksimal 5 MB.");
            }
            baos.write(buffer, 0, n);
        }
        return baos.toByteArray();
    }

    private static byte[] readHeader(Path filePath, int maxBytes) throws IOException {
        byte[] header = new byte[maxBytes];
        try (InputStream in = Files.newInputStream(filePath)) {
            int readTotal = 0;
            while (readTotal < maxBytes) {
                int n = in.read(header, readTotal, maxBytes - readTotal);
                if (n == -1) {
                    break;
                }
                readTotal += n;
            }
            if (readTotal == maxBytes) {
                return header;
            }
            byte[] exact = new byte[readTotal];
            System.arraycopy(header, 0, exact, 0, readTotal);
            return exact;
        }
    }
}
