package com.hananiafood.service;

import com.hananiafood.config.DBConnection;
import com.hananiafood.dao.PesananDAO;
import com.hananiafood.dao.ProduksiDAO;
import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.DetailPesanan;
import com.hananiafood.model.Notifikasi;
import com.hananiafood.model.Pesanan;
import com.hananiafood.model.Produksi;
import com.hananiafood.util.InputSanitizer;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Layanan bisnis untuk penjadwalan dapur, progres produksi, dan transisi status pesanan.
 */
public class ProduksiService {

    private final ProduksiDAO produksiDAO;
    private final PesananDAO pesananDAO;
    private final NotifikasiService notifikasiService;

    public ProduksiService() {
        this.produksiDAO = new ProduksiDAO();
        this.pesananDAO = new PesananDAO();
        this.notifikasiService = new NotifikasiService();
    }

    /**
     * Menggabungkan pesanan berstatus 'Diterima' yang belum memiliki jadwal produksi
     * bersama seluruh record produksi yang sudah tercatat.
     */
    public List<Produksi> daftarAntreanProduksi(String statusFilter, String keyword) {
        String filter = InputSanitizer.sanitasi(statusFilter);
        String kw = InputSanitizer.sanitasi(keyword).toLowerCase();

        List<Produksi> hasil = new ArrayList<>();
        boolean includeBelum = filter.isEmpty()
                || "semua".equalsIgnoreCase(filter)
                || Produksi.STATUS_BELUM_DIJADWALKAN.equalsIgnoreCase(filter);

        List<Produksi> existing = produksiDAO.findAllFiltered(null, null);
        java.util.Set<Integer> pesananSudahAda = new java.util.HashSet<>();
        for (Produksi pr : existing) {
            pesananSudahAda.add(pr.getIdPesanan());
        }

        if (includeBelum) {
            List<Pesanan> diterima = pesananDAO.findAllFiltered(Pesanan.STATUS_DITERIMA, null);
            for (Pesanan psn : diterima) {
                if (pesananSudahAda.contains(psn.getIdPesanan())) {
                    continue;
                }
                if (!matchesKeyword(psn, kw)) {
                    continue;
                }
                hasil.add(new Produksi(psn));
            }
        }

        if (!Produksi.STATUS_BELUM_DIJADWALKAN.equalsIgnoreCase(filter)) {
            for (Produksi pr : existing) {
                if (!filter.isEmpty() && !"semua".equalsIgnoreCase(filter)
                        && !filter.equalsIgnoreCase(pr.getStatusProduksi())) {
                    continue;
                }
                if (!matchesKeyword(pr.getPesanan(), kw)) {
                    continue;
                }
                hasil.add(pr);
            }
        }

        return hasil;
    }

    public Map<String, Integer> rekapKebutuhanDapur() {
        Map<String, Integer> rekap = new LinkedHashMap<>();
        List<Pesanan> diterima = pesananDAO.findAllFiltered(Pesanan.STATUS_DITERIMA, null);
        List<Pesanan> diproses = pesananDAO.findAllFiltered(Pesanan.STATUS_DIPROSES, null);

        for (Pesanan p : diterima) {
            for (DetailPesanan d : p.getDetail()) {
                rekap.merge(d.getNamaMenuSnapshot(), d.getJumlah(), Integer::sum);
            }
        }
        for (Pesanan p : diproses) {
            for (DetailPesanan d : p.getDetail()) {
                rekap.merge(d.getNamaMenuSnapshot(), d.getJumlah(), Integer::sum);
            }
        }
        return rekap;
    }

    public Produksi jadwalkanProduksi(int idPesanan, Admin admin, LocalDate tglProduksi,
                                      LocalTime jamMulai, LocalTime estimasiSelesai, String catatan) {
        if (admin == null || admin.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Hanya administrator yang dapat menjadwalkan produksi.");
        }
        if (tglProduksi == null) {
            throw new HananiaBusinessException("Tanggal jadwal produksi wajib diisi.");
        }
        if (jamMulai != null && estimasiSelesai != null && estimasiSelesai.isBefore(jamMulai)) {
            throw new HananiaBusinessException("Estimasi selesai tidak boleh lebih awal dari jam mulai.");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pesanan pesanan = pesananDAO.findByIdForUpdate(conn, idPesanan)
                    .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

            if (!Pesanan.STATUS_DITERIMA.equals(pesanan.getStatus())) {
                throw new HananiaBusinessException(
                        "Produksi hanya dapat dijadwalkan untuk pesanan berstatus 'Diterima' (saat ini: "
                                + pesanan.getStatus() + ")."
                );
            }
            if (produksiDAO.findByPesananIdWithConnection(conn, idPesanan).isPresent()) {
                throw new HananiaBusinessException("Pesanan ini sudah memiliki jadwal produksi.");
            }

            Produksi produksi = new Produksi(pesanan);
            produksi.mulaiProduksi(tglProduksi, jamMulai, estimasiSelesai, catatan, admin.getIdPengguna());
            produksiDAO.saveWithConnection(conn, produksi);
            pesananDAO.updateStatus(conn, idPesanan, Pesanan.STATUS_DIPROSES);

            conn.commit();
            return produksiDAO.findById(produksi.getIdProduksi()).orElse(produksi);
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal menjadwalkan produksi: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void updateStatusProduksi(int idProduksi, Admin admin, String statusBaru, String catatan) {
        if (admin == null || admin.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Hanya administrator yang dapat memperbarui status produksi.");
        }
        String statusBersih = InputSanitizer.sanitasi(statusBaru);
        if (!Produksi.STATUS_VALID.contains(statusBersih)) {
            throw new HananiaBusinessException("Status produksi tidak valid: " + statusBersih);
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Produksi produksi = produksiDAO.findByIdForUpdate(conn, idProduksi)
                    .orElseThrow(() -> new HananiaBusinessException("Data produksi tidak ditemukan."));
            Pesanan pesanan = pesananDAO.findByIdForUpdate(conn, produksi.getIdPesanan())
                    .orElseThrow(() -> new HananiaBusinessException("Pesanan terkait tidak ditemukan."));

            if (Pesanan.STATUS_SELESAI.equals(pesanan.getStatus())
                    || Pesanan.STATUS_DIBATALKAN.equals(pesanan.getStatus())) {
                throw new HananiaBusinessException("Pesanan sudah final dan status produksi tidak dapat diubah.");
            }

            produksiDAO.updateStatusWithConnection(conn, idProduksi, statusBersih, catatan, admin.getIdPengguna());

            if (Produksi.STATUS_SELESAI_DIKEMAS.equals(statusBersih)) {
                String statusPesananBaru = Pesanan.CARA_AMBIL.equalsIgnoreCase(pesanan.getCaraSerah())
                        ? Pesanan.STATUS_SIAP_DIAMBIL
                        : Pesanan.STATUS_SIAP_DIKIRIM;
                pesananDAO.updateStatus(conn, pesanan.getIdPesanan(), statusPesananBaru);
            } else if (Produksi.STATUS_SEDANG_DIPROSES.equals(statusBersih)
                    && Pesanan.STATUS_DITERIMA.equals(pesanan.getStatus())) {
                pesananDAO.updateStatus(conn, pesanan.getIdPesanan(), Pesanan.STATUS_DIPROSES);
            }

            conn.commit();
            if (Produksi.STATUS_SELESAI_DIKEMAS.equals(statusBersih)) {
                boolean ambil = Pesanan.CARA_AMBIL.equalsIgnoreCase(pesanan.getCaraSerah());
                notifikasiService.kirimAman(
                        pesanan.getIdPelanggan(),
                        ambil ? "Pesanan siap diambil" : "Pesanan siap dikirim",
                        "Produksi pesanan " + pesanan.getNoInvoice()
                                + (ambil ? " selesai dikemas dan siap diambil di dapur." : " selesai dikemas dan siap dikirim kurir."),
                        Notifikasi.KATEGORI_SUKSES,
                        "/pesanan"
                );
            }
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memperbarui status produksi: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void selesaikanProduksiByPesanan(int idPesanan, Admin admin, String catatan) {
        if (admin == null || admin.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Hanya administrator yang dapat menyelesaikan produksi.");
        }
        Produksi produksi = produksiDAO.findByPesananId(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Jadwal produksi untuk pesanan ini belum dibuat."));
        updateStatusProduksi(produksi.getIdProduksi(), admin, Produksi.STATUS_SELESAI_DIKEMAS, catatan);
    }

    private boolean matchesKeyword(Pesanan p, String kw) {
        if (kw.isEmpty() || p == null) {
            return true;
        }
        if (p.getNoInvoice() != null && p.getNoInvoice().toLowerCase().contains(kw)) {
            return true;
        }
        if (p.getPelanggan() != null && p.getPelanggan().getNama() != null
                && p.getPelanggan().getNama().toLowerCase().contains(kw)) {
            return true;
        }
        for (DetailPesanan d : p.getDetail()) {
            if (d.getNamaMenuSnapshot() != null && d.getNamaMenuSnapshot().toLowerCase().contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
