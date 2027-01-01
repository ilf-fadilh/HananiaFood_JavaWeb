package com.hananiafood.service;

import com.hananiafood.dao.LaporanDAO;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.LaporanPenjualan;
import com.hananiafood.model.Pesanan;
import com.hananiafood.util.InputSanitizer;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Layanan bisnis untuk menyusun laporan penjualan per periode, ekspor CSV aman, dan arsip laporan.
 */
public class LaporanService {

    private static final String UTF8_BOM = "\uFEFF";

    private final LaporanDAO laporanDAO;

    public LaporanService() {
        this.laporanDAO = new LaporanDAO();
    }

    public LaporanPenjualan generateLaporan(String periode, LocalDate tanggalMulai,
                                            LocalDate tanggalSelesai, String metodeFilter) {
        return generateLaporan(periode, tanggalMulai, tanggalSelesai, "selesai", metodeFilter);
    }

    public LaporanPenjualan generateLaporan(String periode, LocalDate tanggalMulai,
                                            LocalDate tanggalSelesai, String statusFilter,
                                            String metodeFilter) {
        String p = InputSanitizer.sanitasi(periode).toLowerCase(Locale.ROOT);
        if (!LaporanPenjualan.PERIODE_VALID.contains(p)) {
            p = LaporanPenjualan.PERIODE_BULANAN;
        }

        LocalDate today = LocalDate.now();
        LocalDate mulai;
        LocalDate selesai;

        if (LaporanPenjualan.PERIODE_HARIAN.equals(p)) {
            mulai = today;
            selesai = today;
        } else if (LaporanPenjualan.PERIODE_MINGGUAN.equals(p)) {
            mulai = today.minusDays(6);
            selesai = today;
        } else if (LaporanPenjualan.PERIODE_BULANAN.equals(p)) {
            mulai = today.withDayOfMonth(1);
            selesai = today;
        } else {
            if (tanggalMulai == null || tanggalSelesai == null) {
                throw new HananiaBusinessException("Tanggal mulai dan tanggal selesai wajib diisi untuk periode kustom.");
            }
            if (tanggalMulai.isAfter(tanggalSelesai)) {
                throw new HananiaBusinessException("Tanggal mulai tidak boleh lebih besar dari tanggal selesai.");
            }
            mulai = tanggalMulai;
            selesai = tanggalSelesai;
        }

        String statusNormal = "terverifikasi".equalsIgnoreCase(InputSanitizer.sanitasi(statusFilter))
                ? "terverifikasi"
                : "selesai";
        String metodeNormal = InputSanitizer.sanitasi(metodeFilter);

        List<Pesanan> daftar = laporanDAO.findPesananUntukLaporan(mulai, selesai, statusNormal, metodeNormal);
        return new LaporanPenjualan(p, mulai, selesai, statusNormal, metodeNormal, daftar);
    }

    public byte[] generateCsvBytes(LaporanPenjualan laporan) {
        if (laporan == null) {
            throw new IllegalArgumentException("Laporan penjualan tidak boleh null.");
        }
        String csv = UTF8_BOM + laporan.eksporCsv();
        return csv.getBytes(StandardCharsets.UTF_8);
    }

    public Integer simpanArsipLaporan(LaporanPenjualan laporan, Admin admin) {
        if (laporan == null || admin == null || admin.getIdPengguna() <= 0) {
            throw new HananiaBusinessException("Data arsip laporan atau admin tidak valid.");
        }
        laporan.setIdAdmin(admin.getIdPengguna());
        return laporanDAO.saveArsipLaporan(laporan);
    }

    public List<LaporanPenjualan> daftarArsipLaporan(int limit) {
        return laporanDAO.findRecentArsipLaporan(limit);
    }
}
