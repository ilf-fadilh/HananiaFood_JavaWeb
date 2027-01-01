package com.hananiafood.service;

import com.hananiafood.config.DBConnection;
import com.hananiafood.dao.PembayaranDAO;
import com.hananiafood.dao.PesananDAO;
import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Notifikasi;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pembayaran;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pesanan;
import com.hananiafood.util.InputSanitizer;
import com.hananiafood.util.PrivateFileUtil;

import javax.servlet.http.Part;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Layanan bisnis untuk pengelolaan bukti pembayaran, verifikasi admin, dan proteksi IDOR.
 */
public class PembayaranService {

    private final PembayaranDAO pembayaranDAO;
    private final PesananDAO pesananDAO;
    private final NotifikasiService notifikasiService;

    public PembayaranService() {
        this.pembayaranDAO = new PembayaranDAO();
        this.pesananDAO = new PesananDAO();
        this.notifikasiService = new NotifikasiService();
    }

    public Pembayaran getPembayaranPesanan(int idPesanan, Pengguna aktor) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        Pesanan pesanan = pesananDAO.findById(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

        boolean isAdmin = "admin".equalsIgnoreCase(aktor.getRole());
        if (!isAdmin && pesanan.getIdPelanggan() != aktor.getIdPengguna()) {
            throw new AksesDitolakException("Anda tidak memiliki akses ke pembayaran pesanan ini.");
        }

        return pembayaranDAO.findLatestByPesananId(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Data pembayaran untuk pesanan ini tidak ditemukan."));
    }

    public void unggahBuktiBayar(int idPesanan, Pelanggan pelanggan, Part filePart,
                                 String namaPengirim, String catatanPengirim) {
        unggahBuktiBayar(idPesanan, pelanggan, filePart, namaPengirim, catatanPengirim, null);
    }

    public void unggahBuktiBayar(int idPesanan, Pelanggan pelanggan, Part filePart,
                                 String namaPengirim, String catatanPengirim, String metodeBaru) {
        if (pelanggan == null || pelanggan.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Silakan masuk sebagai pelanggan terlebih dahulu.");
        }
        if (filePart == null || filePart.getSize() <= 0) {
            throw new HananiaBusinessException("File bukti pembayaran wajib dipilih.");
        }

        Pesanan pesanan = pesananDAO.findById(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

        if (pesanan.getIdPelanggan() != pelanggan.getIdPengguna()) {
            throw new AksesDitolakException("Anda tidak berhak mengunggah bukti untuk pesanan milik pelanggan lain.");
        }
        if (Pesanan.STATUS_DIBATALKAN.equals(pesanan.getStatus())
                || Pesanan.STATUS_SELESAI.equals(pesanan.getStatus())) {
            throw new HananiaBusinessException("Pesanan yang sudah dibatalkan atau selesai tidak dapat dibayar.");
        }

        Pembayaran pembayaran = pembayaranDAO.findLatestByPesananId(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Data pembayaran tidak ditemukan."));

        boolean bolehUnggah = Pesanan.STATUS_MENUNGGU_PEMBAYARAN.equals(pesanan.getStatus())
                || Pembayaran.STATUS_DITOLAK.equals(pembayaran.getStatus());
        if (!bolehUnggah) {
            throw new HananiaBusinessException(
                    "Bukti pembayaran tidak dapat diunggah ulang pada status '" + pembayaran.getStatus() + "'."
            );
        }

        String buktiPathLama = pembayaran.getBuktiPath();
        String buktiPathBaru;
        try {
            buktiPathBaru = PrivateFileUtil.savePrivateFile(filePart, "bukti-bayar", true);
        } catch (IOException e) {
            throw new HananiaBusinessException("Gagal menyimpan file bukti pembayaran: " + e.getMessage(), e);
        }

        String pengirimBersih = InputSanitizer.sanitasi(namaPengirim);
        String catatanBersih = InputSanitizer.sanitasi(catatanPengirim);
        String metodeBersih = InputSanitizer.sanitasi(metodeBaru);

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            if (!metodeBersih.isEmpty() && Pembayaran.METODE_VALID.contains(metodeBersih)
                    && !metodeBersih.equalsIgnoreCase(pembayaran.getMetode())) {
                Pembayaran baru = Pembayaran.buat(pesanan, metodeBersih);
                baru.setIdPembayaran(pembayaran.getIdPembayaran());
                baru.setIdPesanan(idPesanan);
                baru.setNominal(pembayaran.getNominal());
                baru.unggahBukti(buktiPathBaru);
                baru.setNamaPengirim(pengirimBersih);
                baru.setCatatanPengirim(catatanBersih);
                pembayaranDAO.updateBuktiWithMetodeConnection(conn, baru);
            } else {
                pembayaranDAO.updateBuktiWithConnection(
                        conn,
                        pembayaran.getIdPembayaran(),
                        buktiPathBaru,
                        pengirimBersih,
                        catatanBersih
                );
            }

            pesananDAO.updateStatus(conn, idPesanan, Pesanan.STATUS_MENUNGGU_VERIFIKASI);
            conn.commit();
            notifikasiService.kirimKeSemuaAdminAman(
                    "Bukti bayar masuk",
                    "Bukti pembayaran untuk " + pesanan.getNoInvoice() + " menunggu verifikasi admin.",
                    Notifikasi.KATEGORI_BAYAR,
                    "/admin/bayar"
            );

            // Hapus file bukti lama jika ada dan berbeda
            if (buktiPathLama != null && !buktiPathLama.equals(buktiPathBaru)
                    && buktiPathLama.startsWith("bukti-bayar/")) {
                hapusFileAman(buktiPathLama);
            }
        } catch (SQLException e) {
            rollbackQuietly(conn);
            hapusFileAman(buktiPathBaru);
            throw new RuntimeException("Gagal memperbarui bukti pembayaran: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            rollbackQuietly(conn);
            hapusFileAman(buktiPathBaru);
            throw e;
        } finally {
            closeQuietly(conn);
        }
    }

    public void verifikasiPembayaran(int idPembayaran, Admin admin, boolean diterima, String catatanAdmin) {
        if (admin == null || admin.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Hanya administrator yang dapat memverifikasi pembayaran.");
        }
        String catatanBersih = InputSanitizer.sanitasi(catatanAdmin);
        if (!diterima && catatanBersih.length() < 3) {
            throw new HananiaBusinessException("Alasan penolakan wajib diisi (minimal 3 karakter).");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int idPesanan;
            String statusSaatIni;
            String lockSql = "SELECT id_pesanan, status FROM pembayaran WHERE id_pembayaran = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                ps.setInt(1, idPembayaran);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new HananiaBusinessException("Data pembayaran tidak ditemukan.");
                    }
                    idPesanan = rs.getInt("id_pesanan");
                    statusSaatIni = rs.getString("status");
                }
            }

            if (!Pembayaran.STATUS_MENUNGGU_VERIFIKASI.equals(statusSaatIni)) {
                throw new HananiaBusinessException(
                        "Hanya pembayaran berstatus 'Menunggu Verifikasi' yang dapat diverifikasi."
                );
            }

            String statusBayarBaru = diterima ? Pembayaran.STATUS_DITERIMA : Pembayaran.STATUS_DITOLAK;
            String statusPesananBaru = diterima ? Pesanan.STATUS_DITERIMA : Pesanan.STATUS_MENUNGGU_PEMBAYARAN;

            pembayaranDAO.updateVerifikasiWithConnection(
                    conn, idPembayaran, statusBayarBaru, catatanBersih, admin.getIdPengguna()
            );
            pesananDAO.updateStatus(conn, idPesanan, statusPesananBaru);
            conn.commit();
            Pesanan psn = pesananDAO.findById(idPesanan).orElse(null);
            if (psn != null) {
                if (diterima) {
                    notifikasiService.kirimAman(
                            psn.getIdPelanggan(),
                            "Pembayaran diterima",
                            "Pembayaran pesanan " + psn.getNoInvoice() + " terverifikasi. Pesanan segera diproses.",
                            Notifikasi.KATEGORI_SUKSES,
                            "/pesanan"
                    );
                } else {
                    notifikasiService.kirimAman(
                            psn.getIdPelanggan(),
                            "Bukti pembayaran ditolak",
                            "Bukti bayar " + psn.getNoInvoice() + " ditolak: " + catatanBersih + ". Silakan unggah ulang.",
                            Notifikasi.KATEGORI_PERINGATAN,
                            "/bayar?id=" + idPesanan
                    );
                }
            }
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memverifikasi pembayaran: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public String getBuktiPathAuthorized(int idPembayaran, Pengguna aktor) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        Pembayaran pembayaran = pembayaranDAO.findById(idPembayaran)
                .orElseThrow(() -> new HananiaBusinessException("Data pembayaran tidak ditemukan."));

        boolean isAdmin = "admin".equalsIgnoreCase(aktor.getRole());
        boolean isOwner = pembayaran.getPesanan() != null
                && pembayaran.getPesanan().getIdPelanggan() == aktor.getIdPengguna();
        if (!isAdmin && !isOwner) {
            throw new AksesDitolakException("Anda tidak diizinkan mengakses bukti pembayaran ini.");
        }

        if (pembayaran.getBuktiPath() == null || pembayaran.getBuktiPath().isBlank()) {
            return null;
        }
        return pembayaran.getBuktiPath();
    }

    public String getBuktiPathAuthorizedByPesanan(int idPesanan, Pengguna aktor) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        Pembayaran pembayaran = pembayaranDAO.findLatestByPesananId(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Data pembayaran tidak ditemukan."));
        return getBuktiPathAuthorized(pembayaran.getIdPembayaran(), aktor);
    }

    public List<Pembayaran> daftarPembayaranAdmin(String statusFilter, String keyword) {
        return pembayaranDAO.findAllFiltered(statusFilter, keyword);
    }

    private void hapusFileAman(String relativePath) {
        try {
            PrivateFileUtil.deletePrivateFile(relativePath);
        } catch (IOException | RuntimeException ignored) {
        }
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
