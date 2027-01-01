package com.hananiafood.service;

import com.hananiafood.config.DBConnection;
import com.hananiafood.dao.PenggunaDAO;
import com.hananiafood.dao.PengirimanDAO;
import com.hananiafood.dao.PesananDAO;
import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Kurir;
import com.hananiafood.model.Notifikasi;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pengiriman;
import com.hananiafood.model.Pesanan;
import com.hananiafood.util.InputSanitizer;
import com.hananiafood.util.PrivateFileUtil;

import javax.servlet.http.Part;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Layanan bisnis untuk penugasan kurir, unggah bukti antar, verifikasi admin, dan proteksi IDOR.
 */
public class PengirimanService {

    private final PengirimanDAO pengirimanDAO;
    private final PesananDAO pesananDAO;
    private final PenggunaDAO penggunaDAO;
    private final NotifikasiService notifikasiService;

    public PengirimanService() {
        this.pengirimanDAO = new PengirimanDAO();
        this.pesananDAO = new PesananDAO();
        this.penggunaDAO = new PenggunaDAO();
        this.notifikasiService = new NotifikasiService();
    }

    public List<Kurir> daftarKurirAktif() {
        return penggunaDAO.findAllKurirAktif();
    }

    /**
     * Menggabungkan pesanan Antar berstatus 'Siap Dikirim' yang belum punya record pengiriman
     * bersama seluruh record pengiriman yang sudah ada.
     */
    public List<Pengiriman> daftarPengirimanAdmin(String statusFilter, String keyword) {
        String filter = InputSanitizer.sanitasi(statusFilter);
        String kw = InputSanitizer.sanitasi(keyword).toLowerCase();

        List<Pengiriman> hasil = new ArrayList<>();
        List<Pengiriman> existing = pengirimanDAO.findAllFiltered(null, null);
        Set<Integer> pesananSudahAda = new HashSet<>();
        for (Pengiriman pg : existing) {
            pesananSudahAda.add(pg.getIdPesanan());
        }

        boolean includeSiap = filter.isEmpty()
                || "semua".equalsIgnoreCase(filter)
                || Pengiriman.STATUS_MENUNGGU_PENUGASAN.equalsIgnoreCase(filter)
                || Pengiriman.STATUS_SIAP_DIKIRIM.equalsIgnoreCase(filter);

        if (includeSiap) {
            List<Pesanan> siapDikirim = pesananDAO.findAllFiltered(Pesanan.STATUS_SIAP_DIKIRIM, null);
            for (Pesanan psn : siapDikirim) {
                if (!Pesanan.CARA_ANTAR.equalsIgnoreCase(psn.getCaraSerah())) {
                    continue;
                }
                if (pesananSudahAda.contains(psn.getIdPesanan())) {
                    continue;
                }
                if (!matchesKeyword(psn, null, kw)) {
                    continue;
                }
                hasil.add(new Pengiriman(psn));
            }
        }

        for (Pengiriman pg : existing) {
            if (!filter.isEmpty() && !"semua".equalsIgnoreCase(filter)) {
                if ("verifikasi".equalsIgnoreCase(filter)) {
                    if (!pg.isMenungguVerifikasi()) {
                        continue;
                    }
                } else if (!filter.equalsIgnoreCase(pg.getStatusKirim())) {
                    continue;
                }
            }
            if (!matchesKeyword(pg.getPesanan(), pg.getKurir(), kw)) {
                continue;
            }
            hasil.add(pg);
        }

        return hasil;
    }

    public List<Pengiriman> daftarTugasKurir(int idKurir, String tab) {
        String filter = InputSanitizer.sanitasi(tab).toLowerCase();
        if (filter.isEmpty()) {
            filter = "aktif";
        }
        return pengirimanDAO.findByKurirId(idKurir, filter);
    }

    /**
     * Mengembalikan array KPI kurir: [aktif, menungguVerifikasi, selesai].
     */
    public int[] hitungKpiKurir(int idKurir) {
        List<Pengiriman> semua = pengirimanDAO.findByKurirId(idKurir, "semua");
        int aktif = 0;
        int menunggu = 0;
        int selesai = 0;
        for (Pengiriman pg : semua) {
            if (Pengiriman.STATUS_TERKIRIM.equals(pg.getStatusKirim())
                    || Pengiriman.STATUS_SELESAI.equals(pg.getStatusKirim())) {
                selesai++;
            } else if (Pengiriman.BUKTI_MENUNGGU.equals(pg.getStatusBuktiAntar())) {
                menunggu++;
            } else {
                aktif++;
            }
        }
        return new int[]{aktif, menunggu, selesai};
    }

    public Pengiriman tugaskanKurir(int idPesanan, int idKurir, Admin admin,
                                    LocalDateTime jadwalKirim, String catatan) {
        LocalDate tgl = jadwalKirim != null ? jadwalKirim.toLocalDate() : null;
        LocalTime jam = jadwalKirim != null ? jadwalKirim.toLocalTime() : null;
        return tugaskanKurir(idPesanan, idKurir, admin, tgl, jam, catatan);
    }

    public Pengiriman tugaskanKurir(int idPesanan, int idKurir, Admin admin,
                                    LocalDate jadwalKirim, LocalTime estimasiTiba, String catatan) {
        if (admin == null || admin.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Hanya administrator yang dapat menugaskan kurir.");
        }
        Pengguna calonKurir = penggunaDAO.findById(idKurir)
                .orElseThrow(() -> new HananiaBusinessException("Kurir tidak ditemukan."));
        if (!(calonKurir instanceof Kurir) || !calonKurir.isAktif()) {
            throw new HananiaBusinessException("Akun yang dipilih bukan kurir aktif.");
        }
        Kurir kurir = (Kurir) calonKurir;

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pesanan pesanan = pesananDAO.findByIdForUpdate(conn, idPesanan)
                    .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

            if (!Pesanan.CARA_ANTAR.equalsIgnoreCase(pesanan.getCaraSerah())) {
                throw new HananiaBusinessException("Pesanan Ambil sendiri tidak memerlukan penugasan kurir.");
            }
            if (!Pesanan.STATUS_SIAP_DIKIRIM.equals(pesanan.getStatus())) {
                throw new HananiaBusinessException(
                        "Kurir hanya dapat ditugaskan untuk pesanan berstatus 'Siap Dikirim' (saat ini: "
                                + pesanan.getStatus() + ")."
                );
            }

            LocalDate tglFinal = jadwalKirim != null ? jadwalKirim : pesanan.getTglButuh();
            LocalTime estFinal = estimasiTiba != null ? estimasiTiba : pesanan.getJamButuh();

            Pengiriman pengiriman = pengirimanDAO.findByPesananIdForUpdate(conn, idPesanan)
                    .orElseGet(() -> new Pengiriman(pesanan));
            pengiriman.setIdPesanan(idPesanan);
            pengiriman.setIdKurir(kurir.getIdPengguna());
            pengiriman.setKurir(kurir);
            pengiriman.setJadwalKirim(tglFinal);
            pengiriman.setEstimasiTiba(estFinal);
            pengiriman.setCatatanKirim(catatan);
            pengiriman.setStatusKirim(Pengiriman.STATUS_DIKIRIM);
            if (pengiriman.getStatusBuktiAntar() == null) {
                pengiriman.setStatusBuktiAntar(Pengiriman.BUKTI_KOSONG);
            }

            if (pengiriman.getIdPengiriman() <= 0) {
                pengirimanDAO.saveWithConnection(conn, pengiriman);
            } else {
                pengirimanDAO.updateWithConnection(conn, pengiriman);
            }

            pesananDAO.updateStatus(conn, idPesanan, Pesanan.STATUS_DIKIRIM);
            conn.commit();
            notifikasiService.kirimAman(
                    kurir.getIdPengguna(),
                    "Tugas antar baru",
                    "Anda ditugaskan mengantar pesanan " + pesanan.getNoInvoice() + ".",
                    Notifikasi.KATEGORI_PESANAN,
                    "/kurir?tab=aktif"
            );
            notifikasiService.kirimAman(
                    pesanan.getIdPelanggan(),
                    "Pesanan sedang dikirim",
                    "Pesanan " + pesanan.getNoInvoice() + " sedang diantar oleh kurir " + kurir.getNama() + ".",
                    Notifikasi.KATEGORI_PESANAN,
                    "/pesanan"
            );
            return pengirimanDAO.findById(pengiriman.getIdPengiriman()).orElse(pengiriman);
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal menugaskan kurir: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void mulaiAntar(int idPengiriman, Kurir kurir) {
        if (kurir == null || kurir.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Silakan masuk sebagai kurir terlebih dahulu.");
        }
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pengiriman pg = pengirimanDAO.findByIdForUpdate(conn, idPengiriman)
                    .orElseThrow(() -> new HananiaBusinessException("Tugas pengiriman tidak ditemukan."));
            if (pg.getIdKurir() == null || pg.getIdKurir() != kurir.getIdPengguna()) {
                throw new AksesDitolakException("Anda tidak berhak mengubah tugas pengiriman kurir lain.");
            }
            pg.mulaiKirim();
            pengirimanDAO.updateStatusKirimWithConnection(conn, idPengiriman, Pengiriman.STATUS_DIKIRIM);
            pesananDAO.updateStatus(conn, pg.getIdPesanan(), Pesanan.STATUS_DIKIRIM);
            conn.commit();
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memulai pengantaran: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void perbaruiEstimasi(int idPengiriman, Kurir kurir, LocalTime estimasiTiba) {
        if (kurir == null || kurir.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Silakan masuk sebagai kurir terlebih dahulu.");
        }
        if (estimasiTiba == null) {
            throw new HananiaBusinessException("Estimasi tiba wajib diisi.");
        }
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pengiriman pg = pengirimanDAO.findByIdForUpdate(conn, idPengiriman)
                    .orElseThrow(() -> new HananiaBusinessException("Tugas pengiriman tidak ditemukan."));
            if (pg.getIdKurir() == null || pg.getIdKurir() != kurir.getIdPengguna()) {
                throw new AksesDitolakException("Anda tidak berhak mengubah tugas pengiriman kurir lain.");
            }
            if (Pengiriman.STATUS_TERKIRIM.equals(pg.getStatusKirim())
                    || Pengiriman.STATUS_SELESAI.equals(pg.getStatusKirim())) {
                throw new HananiaBusinessException("Estimasi tidak dapat diubah karena pesanan sudah terkirim.");
            }
            pengirimanDAO.updateEstimasiWithConnection(conn, idPengiriman, estimasiTiba);
            conn.commit();
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memperbarui estimasi tiba: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void unggahBuktiAntar(int idPengiriman, Kurir kurir, Part filePart, String catatanKurir) {
        if (kurir == null || kurir.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Silakan masuk sebagai kurir terlebih dahulu.");
        }
        if (filePart == null || filePart.getSize() <= 0) {
            throw new HananiaBusinessException("Foto bukti pengiriman wajib dipilih.");
        }

        Pengiriman pg = pengirimanDAO.findById(idPengiriman)
                .orElseThrow(() -> new HananiaBusinessException("Tugas pengiriman tidak ditemukan."));
        if (pg.getIdKurir() == null || pg.getIdKurir() != kurir.getIdPengguna()) {
            throw new AksesDitolakException("Anda tidak berhak mengunggah bukti untuk pengiriman kurir lain.");
        }
        if (!pg.isBisaUnggahBukti()) {
            throw new HananiaBusinessException("Bukti antar sudah diverifikasi dan tidak dapat diunggah ulang.");
        }

        String buktiLama = pg.getBuktiAntarPath();
        String buktiBaru;
        try {
            buktiBaru = PrivateFileUtil.savePrivateFile(filePart, "bukti-antar", false);
        } catch (IOException e) {
            throw new HananiaBusinessException("Gagal menyimpan foto bukti antar: " + e.getMessage(), e);
        }

        String catatanBersih = InputSanitizer.sanitasi(catatanKurir);
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            pengirimanDAO.updateBuktiWithConnection(conn, idPengiriman, buktiBaru, catatanBersih);
            conn.commit();
            String noInv = pg.getPesanan() != null ? pg.getPesanan().getNoInvoice() : ("#" + pg.getIdPesanan());
            notifikasiService.kirimKeSemuaAdminAman(
                    "Bukti antar menunggu cek",
                    "Kurir " + kurir.getNama() + " mengunggah bukti antar untuk " + noInv + ".",
                    Notifikasi.KATEGORI_PESANAN,
                    "/admin/kirim?status=verifikasi"
            );

            if (buktiLama != null && !buktiLama.equals(buktiBaru) && buktiLama.startsWith("bukti-antar/")) {
                hapusFileAman(buktiLama);
            }
        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(conn);
            hapusFileAman(buktiBaru);
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new RuntimeException("Gagal memperbarui bukti antar: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void verifikasiBuktiAntar(int idPengiriman, Admin admin, boolean diterima, String catatanAdmin) {
        if (admin == null || admin.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Hanya administrator yang dapat memverifikasi bukti antar.");
        }
        String catatanBersih = InputSanitizer.sanitasi(catatanAdmin);
        if (!diterima && catatanBersih.length() < 3) {
            throw new HananiaBusinessException("Alasan penolakan bukti antar wajib diisi (minimal 3 karakter).");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pengiriman pg = pengirimanDAO.findByIdForUpdate(conn, idPengiriman)
                    .orElseThrow(() -> new HananiaBusinessException("Data pengiriman tidak ditemukan."));
            if (!pg.isMenungguVerifikasi()) {
                throw new HananiaBusinessException(
                        "Hanya bukti antar berstatus 'menunggu' yang dapat diverifikasi."
                );
            }

            pengirimanDAO.updateVerifikasiWithConnection(conn, idPengiriman, diterima, catatanBersih);
            String statusPesananBaru = diterima ? Pesanan.STATUS_TERKIRIM : Pesanan.STATUS_DIKIRIM;
            pesananDAO.updateStatus(conn, pg.getIdPesanan(), statusPesananBaru);
            conn.commit();
            String noInv = pg.getPesanan() != null ? pg.getPesanan().getNoInvoice() : ("#" + pg.getIdPesanan());
            if (diterima) {
                if (pg.getIdKurir() != null) {
                    notifikasiService.kirimAman(
                            pg.getIdKurir(),
                            "Bukti antar diterima",
                            "Bukti pengantaran " + noInv + " telah diverifikasi admin.",
                            Notifikasi.KATEGORI_SUKSES,
                            "/kurir?tab=riwayat"
                    );
                }
                if (pg.getPesanan() != null) {
                    notifikasiService.kirimAman(
                            pg.getPesanan().getIdPelanggan(),
                            "Pesanan telah terkirim",
                            "Pesanan " + noInv + " telah terkirim. Silakan konfirmasi pesanan diterima.",
                            Notifikasi.KATEGORI_SUKSES,
                            "/pesanan"
                    );
                }
            } else if (pg.getIdKurir() != null) {
                notifikasiService.kirimAman(
                        pg.getIdKurir(),
                        "Bukti antar ditolak",
                        "Bukti antar " + noInv + " ditolak: " + catatanBersih + ". Mohon unggah ulang.",
                        Notifikasi.KATEGORI_PERINGATAN,
                        "/kurir?tab=aktif"
                );
            }
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memverifikasi bukti antar: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void selesaikanPengirimanAdmin(int idPesanan, Admin admin) {
        if (admin == null || admin.getIdPengguna() <= 0) {
            throw new AksesDitolakException("Hanya administrator yang dapat menyelesaikan pesanan.");
        }
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pesanan pesanan = pesananDAO.findByIdForUpdate(conn, idPesanan)
                    .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));
            if (!pesanan.isBisaDikonfirmasiSelesai()) {
                throw new HananiaBusinessException(
                        "Pesanan hanya dapat diselesaikan bila berstatus 'Terkirim' (atau 'Siap Diambil' untuk Ambil sendiri)."
                );
            }
            pesananDAO.markSelesai(conn, idPesanan, "admin");
            java.util.Optional<Pengiriman> pgOpt = pengirimanDAO.findByPesananIdForUpdate(conn, idPesanan);
            if (pgOpt.isPresent()) {
                pengirimanDAO.updateStatusKirimWithConnection(
                        conn, pgOpt.get().getIdPengiriman(), Pengiriman.STATUS_SELESAI
                );
            }
            conn.commit();
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal menyelesaikan pesanan: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    /**
     * Proteksi IDOR penuh untuk akses bukti antar:
     * hanya Admin, Kurir yang ditugaskan, atau Pelanggan pemilik pesanan terkait yang diizinkan.
     */
    public String getBuktiAntarPathAuthorized(int idPengiriman, Pengguna aktor) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        Pengiriman pg = pengirimanDAO.findById(idPengiriman)
                .orElseThrow(() -> new HananiaBusinessException("Data pengiriman tidak ditemukan."));

        boolean isAdmin = "admin".equalsIgnoreCase(aktor.getRole());
        boolean isAssignedKurir = pg.getIdKurir() != null
                && pg.getIdKurir() == aktor.getIdPengguna()
                && "kurir".equalsIgnoreCase(aktor.getRole());
        boolean isOwnerPelanggan = pg.getPesanan() != null
                && pg.getPesanan().getIdPelanggan() == aktor.getIdPengguna()
                && "pelanggan".equalsIgnoreCase(aktor.getRole());

        if (!isAdmin && !isAssignedKurir && !isOwnerPelanggan) {
            throw new AksesDitolakException("Anda tidak diizinkan mengakses bukti pengiriman ini.");
        }
        if (pg.getBuktiAntarPath() == null || pg.getBuktiAntarPath().isBlank()) {
            return null;
        }
        return pg.getBuktiAntarPath();
    }

    public String getBuktiAntarPathAuthorizedByPesanan(int idPesanan, Pengguna aktor) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        Pengiriman pg = pengirimanDAO.findByPesananId(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Data pengiriman untuk pesanan ini tidak ditemukan."));
        return getBuktiAntarPathAuthorized(pg.getIdPengiriman(), aktor);
    }

    private boolean matchesKeyword(Pesanan p, Kurir k, String kw) {
        if (kw.isEmpty()) {
            return true;
        }
        if (p != null) {
            if (p.getNoInvoice() != null && p.getNoInvoice().toLowerCase().contains(kw)) return true;
            if (p.getAlamatKirim() != null && p.getAlamatKirim().toLowerCase().contains(kw)) return true;
            if (p.getPelanggan() != null && p.getPelanggan().getNama() != null
                    && p.getPelanggan().getNama().toLowerCase().contains(kw)) return true;
        }
        if (k != null && k.getNama() != null && k.getNama().toLowerCase().contains(kw)) {
            return true;
        }
        return false;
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
