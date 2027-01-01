package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.model.DashboardRingkasan;
import com.hananiafood.model.DetailPesanan;
import com.hananiafood.model.LaporanPenjualan;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pembayaran;
import com.hananiafood.model.Pesanan;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

/**
 * DAO JDBC murni untuk agregasi KPI dashboard admin, laporan penjualan, dan arsip laporan_penjualan.
 */
public class LaporanDAO {

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final DateTimeFormatter FMT_DAY_LABEL = DateTimeFormatter.ofPattern("dd MMM", LOCALE_ID);

    public int[] getAdminSidebarCounts() {
        int antreBayar = 0;
        int antreProduksi = 0;
        int antreKirim = 0;
        int antrePelanggan = 0;

        try (Connection conn = DBConnection.getConnection()) {
            antreBayar = queryInt(conn,
                    "SELECT COUNT(*) FROM pembayaran WHERE status = 'Menunggu Verifikasi'");
            antreProduksi = queryInt(conn,
                    "SELECT COUNT(*) FROM pesanan WHERE status IN ('Diterima', 'Diproses')");
            int siapKirim = queryInt(conn,
                    "SELECT COUNT(*) FROM pesanan WHERE status = 'Siap Dikirim' AND cara_serah = 'Antar'");
            int cekBuktiAntar = queryInt(conn,
                    "SELECT COUNT(*) FROM pengiriman WHERE status_bukti_antar = 'menunggu'");
            antreKirim = siapKirim + cekBuktiAntar;
            antrePelanggan = queryInt(conn,
                    "SELECT COUNT(*) FROM pengguna WHERE role = 'pelanggan' AND aktif = 0");
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil ringkasan antrean admin: " + e.getMessage(), e);
        }
        return new int[]{antreBayar, antreProduksi, antreKirim, antrePelanggan};
    }

    public DashboardRingkasan getDashboardRingkasan() {
        DashboardRingkasan dto = new DashboardRingkasan();
        LocalDate hariIni = LocalDate.now();
        LocalDate mulai7Hari = hariIni.minusDays(6);
        LocalDate awalBulan = hariIni.withDayOfMonth(1);
        LocalDate mulai30Hari = hariIni.minusDays(29);

        try (Connection conn = DBConnection.getConnection()) {
            // Distribusi status pesanan & pendapatan
            String statusSql = "SELECT status, COUNT(*) AS jml, COALESCE(SUM(total_harga), 0) AS total "
                    + "FROM pesanan GROUP BY status";
            int totalPesanan = 0;
            double totalTerverifikasi = 0.0;
            double totalSelesai = 0.0;
            try (PreparedStatement ps = conn.prepareStatement(statusSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String status = rs.getString("status");
                    int jml = rs.getInt("jml");
                    double total = rs.getDouble("total");
                    totalPesanan += jml;

                    if (Pesanan.STATUS_MENUNGGU_PEMBAYARAN.equals(status)) {
                        dto.setMenungguPembayaran(jml);
                    } else if (Pesanan.STATUS_MENUNGGU_VERIFIKASI.equals(status)) {
                        dto.setPerluVerifikasiBayar(jml);
                    } else if (Pesanan.STATUS_DITERIMA.equals(status)) {
                        dto.setPerluProduksi(dto.getPerluProduksi() + jml);
                        totalTerverifikasi += total;
                    } else if (Pesanan.STATUS_DIPROSES.equals(status)) {
                        dto.setPerluProduksi(dto.getPerluProduksi() + jml);
                        totalTerverifikasi += total;
                    } else if (Pesanan.STATUS_SIAP_DIKIRIM.equals(status) || Pesanan.STATUS_DIKIRIM.equals(status)) {
                        dto.setSiapKirimAtauDikirim(dto.getSiapKirimAtauDikirim() + jml);
                        totalTerverifikasi += total;
                    } else if (Pesanan.STATUS_SIAP_DIAMBIL.equals(status) || Pesanan.STATUS_TERKIRIM.equals(status)) {
                        totalTerverifikasi += total;
                    } else if (Pesanan.STATUS_SELESAI.equals(status)) {
                        dto.setSelesai(jml);
                        totalTerverifikasi += total;
                        totalSelesai += total;
                    } else if (Pesanan.STATUS_DIBATALKAN.equals(status)) {
                        dto.setDibatalkan(jml);
                    }
                }
            }

            int cekBuktiBayar = queryInt(conn,
                    "SELECT COUNT(*) FROM pembayaran WHERE status = 'Menunggu Verifikasi'");
            int cekBuktiAntar = queryInt(conn,
                    "SELECT COUNT(*) FROM pengiriman WHERE status_bukti_antar = 'menunggu'");
            int siapKirimAntar = queryInt(conn,
                    "SELECT COUNT(*) FROM pesanan WHERE status = 'Siap Dikirim' AND cara_serah = 'Antar'");
            int pelAktif = queryInt(conn,
                    "SELECT COUNT(*) FROM pengguna WHERE role = 'pelanggan' AND aktif = 1");
            int pelNonaktif = queryInt(conn,
                    "SELECT COUNT(*) FROM pengguna WHERE role = 'pelanggan' AND aktif = 0");
            int menuTersedia = queryInt(conn,
                    "SELECT COUNT(*) FROM menu WHERE tersedia = 1");

            dto.setTotalPesanan(totalPesanan);
            dto.setPerluVerifikasiBayar(cekBuktiBayar);
            dto.setPerluCekBuktiAntar(cekBuktiAntar);
            dto.setAntreKirim(siapKirimAntar + cekBuktiAntar);
            dto.setMenungguTindakan(cekBuktiBayar + dto.getPerluProduksi() + siapKirimAntar + cekBuktiAntar);
            dto.setPelangganAktif(pelAktif);
            dto.setPelangganMenungguAktivasi(pelNonaktif);
            dto.setMenuTersedia(menuTersedia);
            dto.setTotalPendapatanTerverifikasi(totalTerverifikasi);
            dto.setTotalPendapatanSelesai(totalSelesai);

            // Omzet hari ini & bulan ini (pesanan terverifikasi, bukan Menunggu/Dibatalkan)
            String omzetHariSql = "SELECT COALESCE(SUM(total_harga), 0) FROM pesanan "
                    + "WHERE status IN ('Diterima','Diproses','Siap Dikirim','Siap Diambil','Dikirim','Terkirim','Selesai') "
                    + "AND DATE(COALESCE(tgl_selesai, tanggal_pesan)) = ?";
            dto.setOmzetHariIni(queryDouble(conn, omzetHariSql, Date.valueOf(hariIni)));

            String omzetBulanSql = "SELECT COALESCE(SUM(total_harga), 0) FROM pesanan "
                    + "WHERE status IN ('Diterima','Diproses','Siap Dikirim','Siap Diambil','Dikirim','Terkirim','Selesai') "
                    + "AND DATE(COALESCE(tgl_selesai, tanggal_pesan)) BETWEEN ? AND ?";
            try (PreparedStatement ps = conn.prepareStatement(omzetBulanSql)) {
                ps.setDate(1, Date.valueOf(awalBulan));
                ps.setDate(2, Date.valueOf(hariIni));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) dto.setOmzetBulanIni(rs.getDouble(1));
                }
            }

            // Penjualan mingguan (7 hari terakhir, zero-filled)
            Map<LocalDate, Double> rawHarian = new LinkedHashMap<>();
            for (int i = 0; i < 7; i++) {
                rawHarian.put(mulai7Hari.plusDays(i), 0.0);
            }
            String mingguanSql = "SELECT DATE(COALESCE(tgl_selesai, tanggal_pesan)) AS tgl, "
                    + "COALESCE(SUM(total_harga), 0) AS total "
                    + "FROM pesanan "
                    + "WHERE status IN ('Diterima','Diproses','Siap Dikirim','Siap Diambil','Dikirim','Terkirim','Selesai') "
                    + "AND DATE(COALESCE(tgl_selesai, tanggal_pesan)) BETWEEN ? AND ? "
                    + "GROUP BY DATE(COALESCE(tgl_selesai, tanggal_pesan)) "
                    + "ORDER BY tgl ASC";
            try (PreparedStatement ps = conn.prepareStatement(mingguanSql)) {
                ps.setDate(1, Date.valueOf(mulai7Hari));
                ps.setDate(2, Date.valueOf(hariIni));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Date d = rs.getDate("tgl");
                        if (d != null) {
                            rawHarian.put(d.toLocalDate(), rs.getDouble("total"));
                        }
                    }
                }
            }
            Map<String, Double> penjualanMingguan = new LinkedHashMap<>();
            for (Map.Entry<LocalDate, Double> e : rawHarian.entrySet()) {
                penjualanMingguan.put(e.getKey().format(FMT_DAY_LABEL), e.getValue());
            }
            dto.setPenjualanMingguan(penjualanMingguan);

            // Transaksi bulanan (30 hari terakhir) dikelompokkan per status
            Map<String, Integer> transaksiBulanan = new LinkedHashMap<>();
            String bulananSql = "SELECT status, COUNT(*) AS jml FROM pesanan "
                    + "WHERE DATE(tanggal_pesan) BETWEEN ? AND ? "
                    + "GROUP BY status ORDER BY jml DESC";
            try (PreparedStatement ps = conn.prepareStatement(bulananSql)) {
                ps.setDate(1, Date.valueOf(mulai30Hari));
                ps.setDate(2, Date.valueOf(hariIni));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        transaksiBulanan.put(rs.getString("status"), rs.getInt("jml"));
                    }
                }
            }
            dto.setTransaksiBulanan(transaksiBulanan);

            // Top 5 menu terlaris (dari pesanan terverifikasi/selesai)
            Map<String, Integer> menuTerlaris = new LinkedHashMap<>();
            String larisSql = "SELECT dp.nama_menu_snapshot, COALESCE(SUM(dp.jumlah), 0) AS total_porsi "
                    + "FROM detail_pesanan dp "
                    + "JOIN pesanan ps ON ps.id_pesanan = dp.id_pesanan "
                    + "WHERE ps.status IN ('Diterima','Diproses','Siap Dikirim','Siap Diambil','Dikirim','Terkirim','Selesai') "
                    + "GROUP BY dp.nama_menu_snapshot "
                    + "ORDER BY total_porsi DESC, dp.nama_menu_snapshot ASC "
                    + "LIMIT 5";
            try (PreparedStatement ps = conn.prepareStatement(larisSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    menuTerlaris.put(rs.getString("nama_menu_snapshot"), rs.getInt("total_porsi"));
                }
            }
            dto.setMenuTerlaris(menuTerlaris);

            // 8 pesanan terbaru
            dto.setPesananTerbaru(loadPesananTerbaru(conn, 8));
            return dto;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyusun ringkasan dashboard admin: " + e.getMessage(), e);
        }
    }

    public List<Pesanan> findPesananUntukLaporan(LocalDate tanggalMulai, LocalDate tanggalSelesai,
                                                 String statusFilter, String metodeFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT ps.id_pesanan, ps.no_invoice, ps.id_pelanggan, ps.cara_serah, ps.no_telp_penerima, "
                        + "ps.alamat_kirim, ps.tgl_butuh, ps.jam_butuh, ps.catatan_pesanan, ps.tanggal_pesan, "
                        + "ps.total_harga, ps.stok_dikurangi, ps.stok_dikembalikan, ps.status, "
                        + "ps.tgl_selesai, ps.dikonfirmasi_oleh, "
                        + "u.nama AS nama_pelanggan, u.username AS username_pelanggan, u.no_telp AS telp_pelanggan, "
                        + "u.aktif AS aktif_pelanggan, pl.alamat AS alamat_pelanggan "
                        + "FROM pesanan ps "
                        + "JOIN pelanggan pl ON pl.id_pengguna = ps.id_pelanggan "
                        + "JOIN pengguna u ON u.id_pengguna = pl.id_pengguna "
                        + "WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        String status = statusFilter == null ? "selesai" : statusFilter.trim().toLowerCase(Locale.ROOT);
        if ("terverifikasi".equals(status)) {
            sql.append("AND ps.status IN ('Diterima','Diproses','Siap Dikirim','Siap Diambil','Dikirim','Terkirim','Selesai') ");
        } else {
            sql.append("AND ps.status = 'Selesai' ");
        }

        if (tanggalMulai != null && tanggalSelesai != null) {
            sql.append("AND DATE(COALESCE(ps.tgl_selesai, ps.tanggal_pesan)) BETWEEN ? AND ? ");
            params.add(Date.valueOf(tanggalMulai));
            params.add(Date.valueOf(tanggalSelesai));
        }

        if (metodeFilter != null && !metodeFilter.isBlank()) {
            sql.append("AND EXISTS (SELECT 1 FROM pembayaran pb "
                    + "            WHERE pb.id_pesanan = ps.id_pesanan "
                    + "              AND LOWER(pb.metode) = LOWER(?)) ");
            params.add(metodeFilter.trim());
        }

        sql.append("ORDER BY COALESCE(ps.tgl_selesai, ps.tanggal_pesan) DESC, ps.id_pesanan DESC");

        List<Pesanan> hasil = new ArrayList<>();
        Map<Integer, Pesanan> map = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pesanan p = mapPesananRow(rs);
                    hasil.add(p);
                    map.put(p.getIdPesanan(), p);
                }
            }
            if (!map.isEmpty()) {
                loadDetailBatch(conn, map);
                loadPembayaranBatch(conn, map);
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat data laporan penjualan: " + e.getMessage(), e);
        }
    }

    public Integer saveArsipLaporan(LaporanPenjualan laporan) {
        if (laporan == null || laporan.getIdAdmin() <= 0) {
            throw new IllegalArgumentException("Data arsip laporan tidak valid.");
        }
        String sql = "INSERT INTO laporan_penjualan "
                + "(id_admin, periode, periode_mulai, periode_selesai, jumlah_pesanan, total_penjualan) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, laporan.getIdAdmin());
            ps.setString(2, laporan.getPeriode());
            ps.setDate(3, Date.valueOf(laporan.getTanggalMulai()));
            ps.setDate(4, Date.valueOf(laporan.getTanggalSelesai()));
            ps.setInt(5, laporan.getTotalTransaksi());
            ps.setDouble(6, laporan.getTotalPendapatan());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    laporan.setIdLaporan(id);
                    return id;
                }
            }
            throw new SQLException("Gagal mendapatkan ID arsip laporan.");
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan arsip laporan penjualan: " + e.getMessage(), e);
        }
    }

    public List<LaporanPenjualan> findRecentArsipLaporan(int limit) {
        int safeLimit = limit <= 0 ? 10 : Math.min(limit, 50);
        String sql = "SELECT id_laporan, id_admin, periode, periode_mulai, periode_selesai, "
                + "jumlah_pesanan, total_penjualan, dibuat_pada "
                + "FROM laporan_penjualan ORDER BY dibuat_pada DESC, id_laporan DESC LIMIT ?";
        List<LaporanPenjualan> hasil = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LaporanPenjualan lp = new LaporanPenjualan();
                    lp.setIdLaporan(rs.getInt("id_laporan"));
                    lp.setIdAdmin(rs.getInt("id_admin"));
                    lp.setPeriode(rs.getString("periode"));
                    Date mulai = rs.getDate("periode_mulai");
                    if (mulai != null) lp.setTanggalMulai(mulai.toLocalDate());
                    Date selesai = rs.getDate("periode_selesai");
                    if (selesai != null) lp.setTanggalSelesai(selesai.toLocalDate());
                    lp.setTotalTransaksi(rs.getInt("jumlah_pesanan"));
                    lp.setTotalPendapatan(rs.getDouble("total_penjualan"));
                    Timestamp dibuat = rs.getTimestamp("dibuat_pada");
                    if (dibuat != null) lp.setDibuatPada(dibuat.toLocalDateTime());
                    hasil.add(lp);
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat arsip laporan penjualan: " + e.getMessage(), e);
        }
    }

    private List<Pesanan> loadPesananTerbaru(Connection conn, int limit) throws SQLException {
        String sql = "SELECT ps.id_pesanan, ps.no_invoice, ps.id_pelanggan, ps.cara_serah, ps.no_telp_penerima, "
                + "ps.alamat_kirim, ps.tgl_butuh, ps.jam_butuh, ps.catatan_pesanan, ps.tanggal_pesan, "
                + "ps.total_harga, ps.stok_dikurangi, ps.stok_dikembalikan, ps.status, "
                + "ps.tgl_selesai, ps.dikonfirmasi_oleh, "
                + "u.nama AS nama_pelanggan, u.username AS username_pelanggan, u.no_telp AS telp_pelanggan, "
                + "u.aktif AS aktif_pelanggan, pl.alamat AS alamat_pelanggan "
                + "FROM pesanan ps "
                + "JOIN pelanggan pl ON pl.id_pengguna = ps.id_pelanggan "
                + "JOIN pengguna u ON u.id_pengguna = pl.id_pengguna "
                + "ORDER BY ps.tanggal_pesan DESC, ps.id_pesanan DESC LIMIT ?";
        List<Pesanan> hasil = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapPesananRow(rs));
                }
            }
        }
        return hasil;
    }

    private void loadDetailBatch(Connection conn, Map<Integer, Pesanan> pesananMap) throws SQLException {
        StringJoiner ph = new StringJoiner(", ");
        for (int i = 0; i < pesananMap.size(); i++) ph.add("?");
        String sql = "SELECT id_detail_pesanan, id_pesanan, id_menu, nama_menu_snapshot, "
                + "kategori_snapshot, satuan_snapshot, jumlah, harga_satuan "
                + "FROM detail_pesanan WHERE id_pesanan IN (" + ph + ") ORDER BY id_detail_pesanan ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Integer id : pesananMap.keySet()) ps.setInt(idx++, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pesanan p = pesananMap.get(rs.getInt("id_pesanan"));
                    if (p == null) continue;
                    int rawIdMenu = rs.getInt("id_menu");
                    Integer idMenu = rs.wasNull() ? null : rawIdMenu;
                    p.tambahDetail(new DetailPesanan(
                            rs.getInt("id_detail_pesanan"),
                            rs.getInt("id_pesanan"),
                            idMenu,
                            rs.getString("nama_menu_snapshot"),
                            rs.getString("kategori_snapshot"),
                            rs.getString("satuan_snapshot"),
                            rs.getInt("jumlah"),
                            rs.getDouble("harga_satuan")
                    ));
                }
            }
        }
    }

    private void loadPembayaranBatch(Connection conn, Map<Integer, Pesanan> pesananMap) throws SQLException {
        StringJoiner ph = new StringJoiner(", ");
        for (int i = 0; i < pesananMap.size(); i++) ph.add("?");
        String sql = "SELECT id_pembayaran, id_pesanan, metode, nominal, bukti_path, nama_pengirim, "
                + "catatan_pengirim, tgl_unggah_bukti, tanggal_bayar, status, catatan_admin, "
                + "tgl_verifikasi, tgl_tolak, nama_bank, no_rekening, atas_nama, kode_qr, nama_merchant, "
                + "id_admin_verifikator FROM pembayaran WHERE id_pesanan IN (" + ph + ") "
                + "ORDER BY id_pesanan ASC, id_pembayaran DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Integer id : pesananMap.keySet()) ps.setInt(idx++, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pesanan p = pesananMap.get(rs.getInt("id_pesanan"));
                    if (p == null || p.getPembayaran() != null) continue;
                    Pembayaran pb = PembayaranDAO.mapPolymorphic(rs);
                    pb.setPesanan(p);
                    p.setPembayaran(pb);
                }
            }
        }
    }

    private Pesanan mapPesananRow(ResultSet rs) throws SQLException {
        Pelanggan pel = new Pelanggan();
        pel.setIdPengguna(rs.getInt("id_pelanggan"));
        pel.setNama(rs.getString("nama_pelanggan"));
        pel.setUsername(rs.getString("username_pelanggan"));
        pel.setNoTelp(rs.getString("telp_pelanggan"));
        pel.setAktif(rs.getBoolean("aktif_pelanggan"));
        pel.setAlamat(rs.getString("alamat_pelanggan"));

        Pesanan p = new Pesanan();
        p.setIdPesanan(rs.getInt("id_pesanan"));
        p.setNoInvoice(rs.getString("no_invoice"));
        p.setIdPelanggan(rs.getInt("id_pelanggan"));
        p.setPelanggan(pel);
        p.setCaraSerah(rs.getString("cara_serah"));
        p.setNoTelpPenerima(rs.getString("no_telp_penerima"));
        p.setAlamatKirim(rs.getString("alamat_kirim"));
        Date tglButuh = rs.getDate("tgl_butuh");
        if (tglButuh != null) p.setTglButuh(tglButuh.toLocalDate());
        Time jamButuh = rs.getTime("jam_butuh");
        if (jamButuh != null) p.setJamButuh(jamButuh.toLocalTime());
        p.setCatatanPesanan(rs.getString("catatan_pesanan"));
        Timestamp tglPesan = rs.getTimestamp("tanggal_pesan");
        if (tglPesan != null) p.setTanggalPesan(tglPesan.toLocalDateTime());
        p.setTotalHarga(rs.getDouble("total_harga"));
        p.setStokDikurangi(rs.getBoolean("stok_dikurangi"));
        p.setStokDikembalikan(rs.getBoolean("stok_dikembalikan"));
        p.setStatus(rs.getString("status"));
        Timestamp tglSelesai = rs.getTimestamp("tgl_selesai");
        if (tglSelesai != null) p.setTglSelesai(tglSelesai.toLocalDateTime());
        p.setDikonfirmasiOleh(rs.getString("dikonfirmasi_oleh"));
        return p;
    }

    private int queryInt(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private double queryDouble(Connection conn, String sql, Date param) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        }
    }
}
