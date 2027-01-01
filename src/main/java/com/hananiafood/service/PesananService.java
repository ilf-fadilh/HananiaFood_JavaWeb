package com.hananiafood.service;

import com.hananiafood.config.DBConnection;
import com.hananiafood.dao.KeranjangDAO;
import com.hananiafood.dao.MenuDAO;
import com.hananiafood.dao.PembayaranDAO;
import com.hananiafood.dao.PesananDAO;
import com.hananiafood.exception.AksesDitolakException;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.exception.JadwalTidakValidException;
import com.hananiafood.exception.StokTidakCukupException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.DetailKeranjang;
import com.hananiafood.model.DetailPesanan;
import com.hananiafood.model.Keranjang;
import com.hananiafood.model.Menu;
import com.hananiafood.model.MenuSatuan;
import com.hananiafood.model.Notifikasi;
import com.hananiafood.model.PaketCatering;
import com.hananiafood.model.PaketCateringItem;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pembayaran;
import com.hananiafood.model.Pengguna;
import com.hananiafood.model.Pesanan;
import com.hananiafood.util.InputSanitizer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Layanan bisnis untuk checkout atomik, validasi jadwal, pembatalan idempoten,
 * konfirmasi selesai, dan manajemen status pesanan.
 */
public class PesananService {

    private static final LocalTime JAM_BUKA = LocalTime.of(8, 0);
    private static final LocalTime JAM_TUTUP = LocalTime.of(17, 0);
    private static final DateTimeFormatter FMT_INV_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PesananDAO pesananDAO;
    private final PembayaranDAO pembayaranDAO;
    private final KeranjangDAO keranjangDAO;
    private final MenuDAO menuDAO;
    private final NotifikasiService notifikasiService;

    public PesananService() {
        this.pesananDAO = new PesananDAO();
        this.pembayaranDAO = new PembayaranDAO();
        this.keranjangDAO = new KeranjangDAO();
        this.menuDAO = new MenuDAO();
        this.notifikasiService = new NotifikasiService();
    }

    public LocalDate getTanggalMinimalCheckout() {
        return LocalDate.now().plusDays(1);
    }

    public LocalDate getTanggalDefaultCheckout() {
        LocalDate tgl = getTanggalMinimalCheckout();
        if (tgl.getDayOfWeek() == DayOfWeek.SUNDAY) {
            tgl = tgl.plusDays(1);
        }
        return tgl;
    }

    public void validasiJadwalButuh(LocalDate tglButuh, LocalTime jamButuh) {
        if (tglButuh == null || jamButuh == null) {
            throw new JadwalTidakValidException("Tanggal dan jam dibutuhkan wajib diisi.");
        }
        if (!tglButuh.isAfter(LocalDate.now())) {
            throw new JadwalTidakValidException("Pemesanan minimal H-1 (tanggal harus setelah hari ini).");
        }
        if (tglButuh.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new JadwalTidakValidException("Dapur Hanania Food libur pada hari Minggu. Pilih hari Senin sampai Sabtu.");
        }
        if (jamButuh.isBefore(JAM_BUKA) || jamButuh.isAfter(JAM_TUTUP)) {
            throw new JadwalTidakValidException("Jam dibutuhkan harus berada dalam jam operasional 08:00 sampai 17:00 WIB.");
        }
    }

    public Pesanan checkout(Pelanggan pelanggan, String caraSerah, String noTelpPenerima,
                            String alamatKirim, LocalDate tglButuh, LocalTime jamButuh,
                            String catatanPesanan, String metodeBayar) {
        if (pelanggan == null || pelanggan.getIdPengguna() <= 0) {
            throw new HananiaBusinessException("Sesi pelanggan tidak valid.");
        }

        String caraBersih = InputSanitizer.sanitasi(caraSerah);
        if (!Pesanan.CARA_ANTAR.equalsIgnoreCase(caraBersih) && !Pesanan.CARA_AMBIL.equalsIgnoreCase(caraBersih)) {
            throw new HananiaBusinessException("Cara penerimaan harus 'Antar' atau 'Ambil'.");
        }
        String caraNormal = Pesanan.CARA_AMBIL.equalsIgnoreCase(caraBersih) ? Pesanan.CARA_AMBIL : Pesanan.CARA_ANTAR;

        String telpBersih = InputSanitizer.sanitasi(noTelpPenerima);
        if (telpBersih.length() < 8) {
            throw new HananiaBusinessException("Nomor telepon penerima wajib diisi (minimal 8 digit).");
        }

        String alamatBersih = InputSanitizer.sanitasi(alamatKirim);
        if (Pesanan.CARA_ANTAR.equals(caraNormal) && alamatBersih.isEmpty()) {
            throw new HananiaBusinessException("Alamat pengiriman wajib diisi untuk pesanan diantar kurir.");
        }

        String metodeBersih = InputSanitizer.sanitasi(metodeBayar);
        if (metodeBersih.isEmpty()) {
            metodeBersih = Pembayaran.METODE_TRANSFER_BCA;
        }
        if (!Pembayaran.METODE_VALID.contains(metodeBersih)) {
            // Normalisasi case-insensitive
            String matched = null;
            for (String m : Pembayaran.METODE_VALID) {
                if (m.equalsIgnoreCase(metodeBersih)) {
                    matched = m;
                    break;
                }
            }
            if (matched == null) {
                throw new HananiaBusinessException("Metode pembayaran tidak valid.");
            }
            metodeBersih = matched;
        }

        validasiJadwalButuh(tglButuh, jamButuh);

        Keranjang keranjang = keranjangDAO.findOrCreateByPelanggan(pelanggan);
        if (keranjang.isKosong()) {
            throw new HananiaBusinessException("Keranjang belanja masih kosong.");
        }

        // Validasi menu tersedia, minimal porsi, dan agregasi kebutuhan stok per id_menu_satuan (terurut untuk cegah deadlock)
        Map<Integer, Integer> kebutuhanStok = new TreeMap<>();
        for (DetailKeranjang item : keranjang.getItems()) {
            Menu menu = item.getMenu();
            if (menu == null || !menu.isTersedia()) {
                String nama = menu == null ? "Menu" : menu.getNama();
                throw new HananiaBusinessException("Menu '" + nama + "' sedang tidak tersedia.");
            }
            int qty = item.getJumlah();
            if (menu instanceof PaketCatering) {
                PaketCatering pc = (PaketCatering) menu;
                if (qty < pc.getMinimalPorsi()) {
                    throw new HananiaBusinessException(
                            "Minimal pemesanan untuk " + pc.getNama() + " adalah " + pc.getMinimalPorsi() + " porsi."
                    );
                }
                if (pc.getKomponenPaket().isEmpty()) {
                    throw new HananiaBusinessException("Paket '" + pc.getNama() + "' belum memiliki komponen menu.");
                }
                for (PaketCateringItem komp : pc.getKomponenPaket()) {
                    int idSat = komp.getMenuSatuan().getIdMenu();
                    int butuh = komp.getJumlahKomponen() * qty;
                    kebutuhanStok.merge(idSat, butuh, Integer::sum);
                }
            } else if (menu instanceof MenuSatuan) {
                kebutuhanStok.merge(menu.getIdMenu(), qty, Integer::sum);
            }
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // Kunci baris menu_satuan secara terurut (FOR UPDATE), validasi stok, lalu kurangi stok
            for (Map.Entry<Integer, Integer> entry : kebutuhanStok.entrySet()) {
                int idMenuSatuan = entry.getKey();
                int butuh = entry.getValue();
                lockAndCheckStok(conn, idMenuSatuan, butuh);
                boolean updated = menuDAO.updateStok(conn, idMenuSatuan, -butuh);
                if (!updated) {
                    throw new StokTidakCukupException("Stok menu tidak mencukupi saat proses checkout.");
                }
            }

            // Susun objek Pesanan + DetailPesanan snapshot
            String noInvoice = generateUniqueInvoice(conn);
            Pesanan pesanan = new Pesanan();
            pesanan.setNoInvoice(noInvoice);
            pesanan.setIdPelanggan(pelanggan.getIdPengguna());
            pesanan.setPelanggan(pelanggan);
            pesanan.setCaraSerah(caraNormal);
            pesanan.setNoTelpPenerima(telpBersih);
            pesanan.setAlamatKirim(Pesanan.CARA_AMBIL.equals(caraNormal) ? null : alamatBersih);
            pesanan.setTglButuh(tglButuh);
            pesanan.setJamButuh(jamButuh);
            pesanan.setCatatanPesanan(InputSanitizer.sanitasi(catatanPesanan));
            pesanan.setStokDikurangi(true);
            pesanan.setStokDikembalikan(false);
            pesanan.setStatus(Pesanan.STATUS_MENUNGGU_PEMBAYARAN);

            for (DetailKeranjang item : keranjang.getItems()) {
                pesanan.tambahDetail(new DetailPesanan(item.getMenu(), item.getJumlah()));
            }
            pesanan.hitungTotal();

            int idPesanan = pesananDAO.saveWithConnection(conn, pesanan);
            pesanan.setIdPesanan(idPesanan);

            // Buat pembayaran polimorfik (TransferBank / QRIS)
            Pembayaran pembayaran = Pembayaran.buat(pesanan, metodeBersih);
            pembayaran.setIdPesanan(idPesanan);
            pembayaran.setNominal(pesanan.getTotalHarga());
            pembayaranDAO.saveWithConnection(conn, pembayaran);
            pesanan.setPembayaran(pembayaran);

            // Kosongkan detail_keranjang pada koneksi transaksi yang sama
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM detail_keranjang WHERE id_keranjang = ?")) {
                ps.setInt(1, keranjang.getIdKeranjang());
                ps.executeUpdate();
            }

            conn.commit();
            keranjang.kosongkan();
            notifikasiService.kirimKeSemuaAdminAman(
                    "Pesanan baru masuk",
                    "Pesanan " + noInvoice + " dari " + pelanggan.getNama() + " menunggu pembayaran.",
                    Notifikasi.KATEGORI_PESANAN,
                    "/admin/pesanan?q=" + noInvoice
            );
            notifikasiService.kirimAman(
                    pelanggan.getIdPengguna(),
                    "Pesanan berhasil dibuat",
                    "Pesanan " + noInvoice + " berhasil dibuat. Segera unggah bukti pembayaran.",
                    Notifikasi.KATEGORI_PESANAN,
                    "/bayar?id=" + idPesanan
            );
            return pesananDAO.findById(idPesanan).orElse(pesanan);
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memproses checkout pesanan: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void batalkanPesanan(int idPesanan, Pengguna aktor, String alasan) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        String alasanBersih = InputSanitizer.sanitasi(alasan);
        if (alasanBersih.length() < 3) {
            throw new HananiaBusinessException("Alasan pembatalan wajib diisi (minimal 3 karakter).");
        }

        boolean isAdmin = aktor instanceof Admin || "admin".equalsIgnoreCase(aktor.getRole());
        boolean isPelanggan = aktor instanceof Pelanggan || "pelanggan".equalsIgnoreCase(aktor.getRole());
        if (!isAdmin && !isPelanggan) {
            throw new AksesDitolakException("Role Anda tidak diizinkan membatalkan pesanan.");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pesanan pesanan = pesananDAO.findByIdForUpdate(conn, idPesanan)
                    .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

            if (isPelanggan && !isAdmin && pesanan.getIdPelanggan() != aktor.getIdPengguna()) {
                throw new AksesDitolakException("Anda tidak berhak membatalkan pesanan milik pelanggan lain.");
            }

            // Idempotensi & validasi status
            if (Pesanan.STATUS_DIBATALKAN.equals(pesanan.getStatus())) {
                throw new HananiaBusinessException("Pesanan ini sudah dibatalkan sebelumnya.");
            }
            if (Pesanan.STATUS_SELESAI.equals(pesanan.getStatus())) {
                throw new HananiaBusinessException("Pesanan yang sudah selesai tidak dapat dibatalkan.");
            }
            if (!isAdmin && !pesanan.isBisaDibatalkanPelanggan()) {
                throw new HananiaBusinessException("Pesanan yang sudah diterima/diproses tidak dapat dibatalkan oleh pelanggan.");
            }

            boolean restorasiDilakukan = pesanan.isStokDikembalikan();
            if (pesanan.isStokDikurangi() && !pesanan.isStokDikembalikan()) {
                Map<Integer, Integer> stokKembali = hitungKebutuhanStokDariDetail(conn, pesanan.getDetail());
                for (Map.Entry<Integer, Integer> entry : stokKembali.entrySet()) {
                    lockMenuSatuanForRestore(conn, entry.getKey());
                    menuDAO.updateStok(conn, entry.getKey(), entry.getValue());
                }
                restorasiDilakukan = true;
            }

            String oleh = isAdmin ? "admin" : "pelanggan";
            pesananDAO.markDibatalkan(conn, idPesanan, alasanBersih, oleh, restorasiDilakukan);
            conn.commit();
            if (isAdmin) {
                notifikasiService.kirimAman(
                        pesanan.getIdPelanggan(),
                        "Pesanan dibatalkan admin",
                        "Pesanan " + pesanan.getNoInvoice() + " dibatalkan. Alasan: " + alasanBersih,
                        Notifikasi.KATEGORI_PERINGATAN,
                        "/pesanan"
                );
            } else {
                notifikasiService.kirimKeSemuaAdminAman(
                        "Pesanan dibatalkan pelanggan",
                        "Pesanan " + pesanan.getNoInvoice() + " dibatalkan pelanggan. Alasan: " + alasanBersih,
                        Notifikasi.KATEGORI_PERINGATAN,
                        "/admin/pesanan?q=" + pesanan.getNoInvoice()
                );
            }
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal membatalkan pesanan: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void konfirmasiSelesai(int idPesanan, Pengguna aktor) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        boolean isAdmin = aktor instanceof Admin || "admin".equalsIgnoreCase(aktor.getRole());
        boolean isPelanggan = aktor instanceof Pelanggan || "pelanggan".equalsIgnoreCase(aktor.getRole());
        if (!isAdmin && !isPelanggan) {
            throw new AksesDitolakException("Role Anda tidak diizinkan mengonfirmasi penyelesaian pesanan.");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pesanan pesanan = pesananDAO.findByIdForUpdate(conn, idPesanan)
                    .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

            if (isPelanggan && !isAdmin && pesanan.getIdPelanggan() != aktor.getIdPengguna()) {
                throw new AksesDitolakException("Anda tidak berhak mengonfirmasi pesanan milik pelanggan lain.");
            }
            if (Pesanan.STATUS_SELESAI.equals(pesanan.getStatus())) {
                throw new HananiaBusinessException("Pesanan sudah ditandai Selesai.");
            }
            if (!pesanan.isBisaDikonfirmasiSelesai()) {
                throw new HananiaBusinessException(
                        "Pesanan hanya dapat diselesaikan bila berstatus 'Terkirim' (atau 'Siap Diambil' untuk Ambil sendiri)."
                );
            }

            String oleh = isAdmin ? "admin" : "pelanggan";
            pesananDAO.markSelesai(conn, idPesanan, oleh);
            conn.commit();
            notifikasiService.kirimAman(
                    pesanan.getIdPelanggan(),
                    "Pesanan selesai",
                    "Terima kasih! Pesanan " + pesanan.getNoInvoice() + " telah selesai.",
                    Notifikasi.KATEGORI_SUKSES,
                    "/pesanan?status=selesai"
            );
            notifikasiService.kirimKeSemuaAdminAman(
                    "Pesanan selesai",
                    "Pesanan " + pesanan.getNoInvoice() + " dikonfirmasi selesai oleh " + oleh + ".",
                    Notifikasi.KATEGORI_SUKSES,
                    "/admin/pesanan?q=" + pesanan.getNoInvoice()
            );
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal mengonfirmasi penyelesaian pesanan: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public void ubahStatusAdmin(int idPesanan, String statusBaru) {
        String bersih = InputSanitizer.sanitasi(statusBaru);
        if (!Pesanan.STATUS_VALID.contains(bersih)) {
            throw new HananiaBusinessException("Status pesanan tidak valid: " + bersih);
        }
        if (Pesanan.STATUS_DIBATALKAN.equals(bersih)) {
            throw new HananiaBusinessException("Gunakan aksi Batalkan beserta alasan agar stok dikembalikan secara otomatis.");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Pesanan pesanan = pesananDAO.findByIdForUpdate(conn, idPesanan)
                    .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

            if (Pesanan.STATUS_SELESAI.equals(pesanan.getStatus())
                    || Pesanan.STATUS_DIBATALKAN.equals(pesanan.getStatus())) {
                throw new HananiaBusinessException(
                        "Pesanan berstatus '" + pesanan.getStatus() + "' sudah final dan tidak dapat diubah lagi."
                );
            }

            if (Pesanan.STATUS_SELESAI.equals(bersih)) {
                pesananDAO.markSelesai(conn, idPesanan, "admin");
            } else {
                pesananDAO.updateStatus(conn, idPesanan, bersih);
            }
            conn.commit();
        } catch (HananiaBusinessException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memperbarui status pesanan: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public Pesanan getDetailPesanan(int idPesanan, Pengguna aktor) {
        if (aktor == null) {
            throw new AksesDitolakException("Silakan masuk terlebih dahulu.");
        }
        Pesanan pesanan = pesananDAO.findById(idPesanan)
                .orElseThrow(() -> new HananiaBusinessException("Pesanan tidak ditemukan."));

        boolean isAdmin = "admin".equalsIgnoreCase(aktor.getRole());
        if (!isAdmin && pesanan.getIdPelanggan() != aktor.getIdPengguna()) {
            throw new AksesDitolakException("Anda tidak memiliki akses ke pesanan ini.");
        }
        return pesanan;
    }

    public List<Pesanan> daftarPesananPelanggan(int idPelanggan, String statusFilter) {
        return pesananDAO.findByPelanggan(idPelanggan, statusFilter);
    }

    public List<Pesanan> daftarSemuaPesananAdmin(String statusFilter, String keyword) {
        return pesananDAO.findAllFiltered(statusFilter, keyword);
    }

    private void lockAndCheckStok(Connection conn, int idMenuSatuan, int butuh) throws SQLException {
        String sql = "SELECT ms.stok, ms.satuan, m.nama "
                + "FROM menu_satuan ms "
                + "JOIN menu m ON m.id_menu = ms.id_menu "
                + "WHERE ms.id_menu = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMenuSatuan);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new HananiaBusinessException("Komponen menu satuan ID " + idMenuSatuan + " tidak ditemukan.");
                }
                int stok = rs.getInt("stok");
                String satuan = rs.getString("satuan");
                String nama = rs.getString("nama");
                if (stok < butuh) {
                    throw new StokTidakCukupException(
                            "Stok " + nama + " tidak mencukupi (tersedia: " + stok + " " + satuan
                                    + ", dibutuhkan: " + butuh + ")."
                    );
                }
            }
        }
    }

    private void lockMenuSatuanForRestore(Connection conn, int idMenuSatuan) throws SQLException {
        String sql = "SELECT id_menu FROM menu_satuan WHERE id_menu = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMenuSatuan);
            try (ResultSet ignored = ps.executeQuery()) {
                // Lock saja untuk menghindari race condition saat pengembalian stok.
            }
        }
    }

    private Map<Integer, Integer> hitungKebutuhanStokDariDetail(Connection conn, List<DetailPesanan> details)
            throws SQLException {
        Map<Integer, Integer> stokKembali = new TreeMap<>();
        String cekJenisSql = "SELECT jenis_menu FROM menu WHERE id_menu = ?";
        String ambilKomponenSql = "SELECT id_menu_satuan, jumlah_komponen FROM paket_catering_item WHERE id_paket = ?";

        for (DetailPesanan d : details) {
            if (d.getIdMenu() == null || d.getIdMenu() <= 0) {
                continue;
            }
            int idMenu = d.getIdMenu();
            String jenis = null;
            try (PreparedStatement ps = conn.prepareStatement(cekJenisSql)) {
                ps.setInt(1, idMenu);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        jenis = rs.getString("jenis_menu");
                    }
                }
            }
            if ("satuan".equalsIgnoreCase(jenis)) {
                stokKembali.merge(idMenu, d.getJumlah(), Integer::sum);
            } else if ("paket".equalsIgnoreCase(jenis)) {
                try (PreparedStatement ps = conn.prepareStatement(ambilKomponenSql)) {
                    ps.setInt(1, idMenu);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            int idSatuan = rs.getInt("id_menu_satuan");
                            int jmlKomp = rs.getInt("jumlah_komponen");
                            stokKembali.merge(idSatuan, jmlKomp * d.getJumlah(), Integer::sum);
                        }
                    }
                }
            }
        }
        return stokKembali;
    }

    private String generateUniqueInvoice(Connection conn) throws SQLException {
        LocalDate today = LocalDate.now();
        String prefix = "INV-" + today.format(FMT_INV_DATE) + "-";
        int urutan = pesananDAO.countByInvoicePrefix(conn, prefix) + 1;
        while (urutan < 99999) {
            String candidate = Pesanan.generateNoInvoice(today, urutan);
            if (!pesananDAO.existsByNoInvoice(conn, candidate)) {
                return candidate;
            }
            urutan++;
        }
        return Pesanan.generateNoInvoice();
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
