package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.model.DetailPesanan;
import com.hananiafood.model.Kurir;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pengiriman;
import com.hananiafood.model.Pesanan;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * DAO JDBC murni untuk tabel pengiriman lengkap dengan join pesanan, pelanggan, kurir, dan detail_pesanan.
 */
public class PengirimanDAO implements BaseDAO<Pengiriman, Integer> {

    private static final String BASE_SELECT =
            "SELECT pg.id_pengiriman, pg.id_pesanan, pg.id_kurir, pg.jadwal_kirim, pg.estimasi_tiba, "
                    + "pg.catatan_kirim, pg.tanggal_terima, pg.bukti_antar_path, pg.catatan_serah_terima, "
                    + "pg.tgl_unggah_bukti, pg.tgl_verifikasi_antar, pg.status_bukti_antar, "
                    + "pg.alasan_tolak_bukti, pg.catatan_antar, pg.status_kirim, "
                    + "ps.no_invoice, ps.id_pelanggan, ps.cara_serah, ps.no_telp_penerima, ps.alamat_kirim, "
                    + "ps.tgl_butuh, ps.jam_butuh, ps.catatan_pesanan, ps.tanggal_pesan, ps.total_harga, "
                    + "ps.stok_dikurangi, ps.stok_dikembalikan, ps.status AS status_pesanan, "
                    + "up.nama AS nama_pelanggan, up.username AS username_pelanggan, up.no_telp AS telp_pelanggan, "
                    + "up.aktif AS aktif_pelanggan, pl.alamat AS alamat_pelanggan, "
                    + "uk.nama AS nama_kurir, uk.username AS username_kurir, uk.no_telp AS telp_kurir, "
                    + "uk.aktif AS aktif_kurir, kr.kendaraan AS kendaraan_kurir, kr.tersedia AS tersedia_kurir "
                    + "FROM pengiriman pg "
                    + "JOIN pesanan ps ON ps.id_pesanan = pg.id_pesanan "
                    + "JOIN pelanggan pl ON pl.id_pengguna = ps.id_pelanggan "
                    + "JOIN pengguna up ON up.id_pengguna = pl.id_pengguna "
                    + "LEFT JOIN kurir kr ON kr.id_pengguna = pg.id_kurir "
                    + "LEFT JOIN pengguna uk ON uk.id_pengguna = kr.id_pengguna ";

    @Override
    public Optional<Pengiriman> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE pg.id_pengiriman = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Pengiriman pg = mapRow(rs);
                    Map<Integer, Pesanan> map = new LinkedHashMap<>();
                    map.put(pg.getPesanan().getIdPesanan(), pg.getPesanan());
                    loadDetailBatch(conn, map);
                    return Optional.of(pg);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data pengiriman berdasarkan ID: " + e.getMessage(), e);
        }
    }

    public Optional<Pengiriman> findByIdForUpdate(Connection conn, int idPengiriman) throws SQLException {
        String sql = BASE_SELECT + "WHERE pg.id_pengiriman = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengiriman);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        }
    }

    public Optional<Pengiriman> findByPesananId(int idPesanan) {
        if (idPesanan <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE pg.id_pesanan = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Pengiriman pg = mapRow(rs);
                    Map<Integer, Pesanan> map = new LinkedHashMap<>();
                    map.put(pg.getPesanan().getIdPesanan(), pg.getPesanan());
                    loadDetailBatch(conn, map);
                    return Optional.of(pg);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil pengiriman berdasarkan pesanan: " + e.getMessage(), e);
        }
    }

    public Optional<Pengiriman> findByPesananIdForUpdate(Connection conn, int idPesanan) throws SQLException {
        String sql = BASE_SELECT + "WHERE pg.id_pesanan = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        }
    }

    @Override
    public List<Pengiriman> findAll() {
        return findAllFiltered(null, null);
    }

    public List<Pengiriman> findAllFiltered(String statusFilter, String keyword) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        String status = statusFilter == null ? "" : statusFilter.trim();
        if (!status.isEmpty() && !"semua".equalsIgnoreCase(status)) {
            if ("verifikasi".equalsIgnoreCase(status)) {
                sql.append("AND pg.status_bukti_antar = 'menunggu' ");
            } else {
                sql.append("AND pg.status_kirim = ? ");
                params.add(status);
            }
        }

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim().toLowerCase() + "%";
            sql.append("AND (LOWER(ps.no_invoice) LIKE ? ")
                    .append("OR LOWER(up.nama) LIKE ? ")
                    .append("OR LOWER(COALESCE(uk.nama, '')) LIKE ? ")
                    .append("OR LOWER(COALESCE(ps.alamat_kirim, '')) LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }

        sql.append("ORDER BY COALESCE(pg.jadwal_kirim, ps.tgl_butuh) ASC, pg.id_pengiriman DESC");
        return executeList(sql.toString(), params);
    }

    public List<Pengiriman> findByKurirId(int idKurir, String statusFilter) {
        if (idKurir <= 0) {
            return new ArrayList<>();
        }
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE pg.id_kurir = ? ");
        List<Object> params = new ArrayList<>();
        params.add(idKurir);

        String filter = statusFilter == null ? "" : statusFilter.trim().toLowerCase();
        if ("aktif".equals(filter)) {
            sql.append("AND pg.status_kirim IN ('Siap Dikirim', 'Dikirim') AND pg.status_bukti_antar <> 'menunggu' ");
        } else if ("menunggu".equals(filter)) {
            sql.append("AND pg.status_bukti_antar = 'menunggu' ");
        } else if ("riwayat".equals(filter) || "selesai".equals(filter)) {
            sql.append("AND pg.status_kirim IN ('Terkirim', 'Selesai') ");
        } else if (!filter.isEmpty() && !"semua".equals(filter)) {
            sql.append("AND pg.status_kirim = ? ");
            params.add(statusFilter.trim());
        }

        sql.append("ORDER BY COALESCE(pg.jadwal_kirim, ps.tgl_butuh) ASC, pg.id_pengiriman DESC");
        return executeList(sql.toString(), params);
    }

    @Override
    public Integer save(Pengiriman entity) {
        try (Connection conn = DBConnection.getConnection()) {
            return saveWithConnection(conn, entity);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan pengiriman: " + e.getMessage(), e);
        }
    }

    public Integer saveWithConnection(Connection conn, Pengiriman p) throws SQLException {
        if (p == null) {
            throw new IllegalArgumentException("Data pengiriman tidak boleh null.");
        }
        String sql = "INSERT INTO pengiriman ("
                + "id_pesanan, id_kurir, jadwal_kirim, estimasi_tiba, catatan_kirim, tanggal_terima, "
                + "bukti_antar_path, catatan_serah_terima, tgl_unggah_bukti, tgl_verifikasi_antar, "
                + "status_bukti_antar, alasan_tolak_bukti, catatan_antar, status_kirim"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindWriteFields(ps, p);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setIdPengiriman(id);
                    return id;
                }
            }
            throw new SQLException("Gagal mendapatkan ID pengiriman baru.");
        }
    }

    @Override
    public boolean update(Pengiriman entity) {
        try (Connection conn = DBConnection.getConnection()) {
            return updateWithConnection(conn, entity);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui pengiriman: " + e.getMessage(), e);
        }
    }

    public boolean updateWithConnection(Connection conn, Pengiriman p) throws SQLException {
        if (p == null || p.getIdPengiriman() <= 0) {
            return false;
        }
        String sql = "UPDATE pengiriman SET id_pesanan = ?, id_kurir = ?, jadwal_kirim = ?, estimasi_tiba = ?, "
                + "catatan_kirim = ?, tanggal_terima = ?, bukti_antar_path = ?, catatan_serah_terima = ?, "
                + "tgl_unggah_bukti = ?, tgl_verifikasi_antar = ?, status_bukti_antar = ?, "
                + "alasan_tolak_bukti = ?, catatan_antar = ?, status_kirim = ? "
                + "WHERE id_pengiriman = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindWriteFields(ps, p);
            ps.setInt(15, p.getIdPengiriman());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateBuktiWithConnection(Connection conn, int idPengiriman, String buktiPath,
                                             String catatanSerahTerima) throws SQLException {
        String sql = "UPDATE pengiriman SET bukti_antar_path = ?, catatan_serah_terima = ?, "
                + "catatan_antar = ?, tgl_unggah_bukti = NOW(), status_bukti_antar = 'menunggu', "
                + "alasan_tolak_bukti = NULL WHERE id_pengiriman = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, buktiPath);
            setNullableString(ps, 2, catatanSerahTerima);
            setNullableString(ps, 3, catatanSerahTerima);
            ps.setInt(4, idPengiriman);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateVerifikasiWithConnection(Connection conn, int idPengiriman, boolean diterima,
                                                  String alasanTolak) throws SQLException {
        String sql = diterima
                ? "UPDATE pengiriman SET status_bukti_antar = 'terverifikasi', status_kirim = 'Terkirim', "
                + "tgl_verifikasi_antar = NOW(), tanggal_terima = NOW(), alasan_tolak_bukti = NULL "
                + "WHERE id_pengiriman = ?"
                : "UPDATE pengiriman SET status_bukti_antar = 'ditolak', status_kirim = 'Dikirim', "
                + "alasan_tolak_bukti = ? WHERE id_pengiriman = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (diterima) {
                ps.setInt(1, idPengiriman);
            } else {
                ps.setString(1, alasanTolak);
                ps.setInt(2, idPengiriman);
            }
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateEstimasiWithConnection(Connection conn, int idPengiriman, LocalTime estimasiTiba)
            throws SQLException {
        String sql = "UPDATE pengiriman SET estimasi_tiba = ? WHERE id_pengiriman = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTime(1, Time.valueOf(estimasiTiba));
            ps.setInt(2, idPengiriman);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatusKirimWithConnection(Connection conn, int idPengiriman, String statusKirim)
            throws SQLException {
        String sql = "UPDATE pengiriman SET status_kirim = ? WHERE id_pengiriman = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusKirim);
            ps.setInt(2, idPengiriman);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM pengiriman WHERE id_pengiriman = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus pengiriman: " + e.getMessage(), e);
        }
    }

    private List<Pengiriman> executeList(String sql, List<Object> params) {
        List<Pengiriman> hasil = new ArrayList<>();
        Map<Integer, Pesanan> pesananMap = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pengiriman pg = mapRow(rs);
                    hasil.add(pg);
                    pesananMap.put(pg.getPesanan().getIdPesanan(), pg.getPesanan());
                }
            }
            if (!pesananMap.isEmpty()) {
                loadDetailBatch(conn, pesananMap);
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar pengiriman: " + e.getMessage(), e);
        }
    }

    private void loadDetailBatch(Connection conn, Map<Integer, Pesanan> pesananMap) throws SQLException {
        if (pesananMap.isEmpty()) return;
        StringJoiner placeholders = new StringJoiner(", ");
        for (int i = 0; i < pesananMap.size(); i++) {
            placeholders.add("?");
        }
        String sql = "SELECT id_detail_pesanan, id_pesanan, id_menu, nama_menu_snapshot, "
                + "kategori_snapshot, satuan_snapshot, jumlah, harga_satuan "
                + "FROM detail_pesanan WHERE id_pesanan IN (" + placeholders + ") "
                + "ORDER BY id_detail_pesanan ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Integer id : pesananMap.keySet()) {
                ps.setInt(idx++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pesanan pesanan = pesananMap.get(rs.getInt("id_pesanan"));
                    if (pesanan == null) continue;
                    int rawIdMenu = rs.getInt("id_menu");
                    Integer idMenu = rs.wasNull() ? null : rawIdMenu;
                    pesanan.tambahDetail(new DetailPesanan(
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

    private void bindWriteFields(PreparedStatement ps, Pengiriman p) throws SQLException {
        ps.setInt(1, p.getIdPesanan());
        if (p.getIdKurir() == null || p.getIdKurir() <= 0) ps.setNull(2, Types.INTEGER);
        else ps.setInt(2, p.getIdKurir());
        if (p.getJadwalKirim() == null) ps.setNull(3, Types.DATE);
        else ps.setDate(3, Date.valueOf(p.getJadwalKirim()));
        if (p.getEstimasiTiba() == null) ps.setNull(4, Types.TIME);
        else ps.setTime(4, Time.valueOf(p.getEstimasiTiba()));
        setNullableString(ps, 5, p.getCatatanKirim());
        setNullableTimestamp(ps, 6, p.getTanggalTerima());
        setNullableString(ps, 7, p.getBuktiAntarPath());
        setNullableString(ps, 8, p.getCatatanSerahTerima());
        setNullableTimestamp(ps, 9, p.getTglUnggahBukti());
        setNullableTimestamp(ps, 10, p.getTglVerifikasiAntar());
        ps.setString(11, p.getStatusBuktiAntar());
        setNullableString(ps, 12, p.getAlasanTolakBukti());
        setNullableString(ps, 13, p.getCatatanAntar());
        ps.setString(14, p.getStatusKirim());
    }

    private Pengiriman mapRow(ResultSet rs) throws SQLException {
        Pelanggan pel = new Pelanggan();
        pel.setIdPengguna(rs.getInt("id_pelanggan"));
        pel.setNama(rs.getString("nama_pelanggan"));
        pel.setUsername(rs.getString("username_pelanggan"));
        pel.setNoTelp(rs.getString("telp_pelanggan"));
        pel.setAktif(rs.getBoolean("aktif_pelanggan"));
        pel.setAlamat(rs.getString("alamat_pelanggan"));

        Pesanan psn = new Pesanan();
        psn.setIdPesanan(rs.getInt("id_pesanan"));
        psn.setNoInvoice(rs.getString("no_invoice"));
        psn.setIdPelanggan(rs.getInt("id_pelanggan"));
        psn.setPelanggan(pel);
        psn.setCaraSerah(rs.getString("cara_serah"));
        psn.setNoTelpPenerima(rs.getString("no_telp_penerima"));
        psn.setAlamatKirim(rs.getString("alamat_kirim"));
        Date tglButuh = rs.getDate("tgl_butuh");
        if (tglButuh != null) psn.setTglButuh(tglButuh.toLocalDate());
        Time jamButuh = rs.getTime("jam_butuh");
        if (jamButuh != null) psn.setJamButuh(jamButuh.toLocalTime());
        psn.setCatatanPesanan(rs.getString("catatan_pesanan"));
        Timestamp tglPesan = rs.getTimestamp("tanggal_pesan");
        if (tglPesan != null) psn.setTanggalPesan(tglPesan.toLocalDateTime());
        psn.setTotalHarga(rs.getDouble("total_harga"));
        psn.setStokDikurangi(rs.getBoolean("stok_dikurangi"));
        psn.setStokDikembalikan(rs.getBoolean("stok_dikembalikan"));
        psn.setStatus(rs.getString("status_pesanan"));

        Pengiriman pg = new Pengiriman();
        pg.setIdPengiriman(rs.getInt("id_pengiriman"));
        pg.setIdPesanan(rs.getInt("id_pesanan"));
        pg.setPesanan(psn);

        int idKurir = rs.getInt("id_kurir");
        if (!rs.wasNull()) {
            pg.setIdKurir(idKurir);
            String namaKurir = rs.getString("nama_kurir");
            if (namaKurir != null) {
                Kurir kurir = new Kurir();
                kurir.setIdPengguna(idKurir);
                kurir.setNama(namaKurir);
                kurir.setUsername(rs.getString("username_kurir"));
                kurir.setNoTelp(rs.getString("telp_kurir"));
                kurir.setAktif(rs.getBoolean("aktif_kurir"));
                kurir.setKendaraan(rs.getString("kendaraan_kurir"));
                kurir.setTersedia(rs.getBoolean("tersedia_kurir"));
                pg.setKurir(kurir);
            }
        }

        Date jadwal = rs.getDate("jadwal_kirim");
        if (jadwal != null) pg.setJadwalKirim(jadwal.toLocalDate());
        Time est = rs.getTime("estimasi_tiba");
        if (est != null) pg.setEstimasiTiba(est.toLocalTime());
        pg.setCatatanKirim(rs.getString("catatan_kirim"));
        Timestamp tglTerima = rs.getTimestamp("tanggal_terima");
        if (tglTerima != null) pg.setTanggalTerima(tglTerima.toLocalDateTime());
        pg.setBuktiAntarPath(rs.getString("bukti_antar_path"));
        pg.setCatatanSerahTerima(rs.getString("catatan_serah_terima"));
        Timestamp tglUnggah = rs.getTimestamp("tgl_unggah_bukti");
        if (tglUnggah != null) pg.setTglUnggahBukti(tglUnggah.toLocalDateTime());
        Timestamp tglVerif = rs.getTimestamp("tgl_verifikasi_antar");
        if (tglVerif != null) pg.setTglVerifikasiAntar(tglVerif.toLocalDateTime());
        pg.setStatusBuktiAntar(rs.getString("status_bukti_antar"));
        pg.setAlasanTolakBukti(rs.getString("alasan_tolak_bukti"));
        pg.setCatatanAntar(rs.getString("catatan_antar"));
        pg.setStatusKirim(rs.getString("status_kirim"));

        psn.setPengiriman(pg);
        return pg;
    }

    private void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) ps.setNull(index, Types.VARCHAR);
        else ps.setString(index, value);
    }

    private void setNullableTimestamp(PreparedStatement ps, int index, java.time.LocalDateTime value) throws SQLException {
        if (value == null) ps.setNull(index, Types.TIMESTAMP);
        else ps.setTimestamp(index, Timestamp.valueOf(value));
    }
}
