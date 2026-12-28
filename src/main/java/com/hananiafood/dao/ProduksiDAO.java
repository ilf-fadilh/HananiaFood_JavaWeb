package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.model.DetailPesanan;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pesanan;
import com.hananiafood.model.Produksi;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * DAO JDBC murni untuk tabel produksi lengkap dengan join pesanan, pelanggan, dan detail_pesanan.
 */
public class ProduksiDAO implements BaseDAO<Produksi, Integer> {

    private static final String BASE_SELECT =
            "SELECT pr.id_produksi, pr.id_pesanan, pr.jadwal_produksi, pr.jam_mulai, pr.estimasi_selesai, "
                    + "pr.status_produksi, pr.catatan_hasil, pr.tgl_mulai, pr.tgl_selesai, pr.id_admin, "
                    + "ps.no_invoice, ps.id_pelanggan, ps.cara_serah, ps.no_telp_penerima, ps.alamat_kirim, "
                    + "ps.tgl_butuh, ps.jam_butuh, ps.catatan_pesanan, ps.tanggal_pesan, ps.total_harga, "
                    + "ps.stok_dikurangi, ps.stok_dikembalikan, ps.status AS status_pesanan, "
                    + "u.nama AS nama_pelanggan, u.username AS username_pelanggan, u.no_telp AS telp_pelanggan, "
                    + "u.aktif AS aktif_pelanggan, pl.alamat AS alamat_pelanggan "
                    + "FROM produksi pr "
                    + "JOIN pesanan ps ON ps.id_pesanan = pr.id_pesanan "
                    + "JOIN pelanggan pl ON pl.id_pengguna = ps.id_pelanggan "
                    + "JOIN pengguna u ON u.id_pengguna = pl.id_pengguna ";

    @Override
    public Optional<Produksi> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE pr.id_produksi = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Produksi pr = mapRow(rs);
                    Map<Integer, Pesanan> map = new LinkedHashMap<>();
                    map.put(pr.getPesanan().getIdPesanan(), pr.getPesanan());
                    loadDetailBatch(conn, map);
                    return Optional.of(pr);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data produksi berdasarkan ID: " + e.getMessage(), e);
        }
    }

    public Optional<Produksi> findByPesananId(int idPesanan) {
        if (idPesanan <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE pr.id_pesanan = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Produksi pr = mapRow(rs);
                    Map<Integer, Pesanan> map = new LinkedHashMap<>();
                    map.put(pr.getPesanan().getIdPesanan(), pr.getPesanan());
                    loadDetailBatch(conn, map);
                    return Optional.of(pr);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data produksi berdasarkan pesanan: " + e.getMessage(), e);
        }
    }

    public Optional<Produksi> findByPesananIdWithConnection(Connection conn, int idPesanan) throws SQLException {
        String sql = BASE_SELECT + "WHERE pr.id_pesanan = ? FOR UPDATE";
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

    public Optional<Produksi> findByIdForUpdate(Connection conn, int idProduksi) throws SQLException {
        String sql = BASE_SELECT + "WHERE pr.id_produksi = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProduksi);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        }
    }

    @Override
    public List<Produksi> findAll() {
        return findAllFiltered(null, null);
    }

    public List<Produksi> findAllFiltered(String statusFilter, String keyword) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        String status = statusFilter == null ? "" : statusFilter.trim();
        if (!status.isEmpty() && !"semua".equalsIgnoreCase(status)) {
            sql.append("AND pr.status_produksi = ? ");
            params.add(status);
        }

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim().toLowerCase() + "%";
            sql.append("AND (LOWER(ps.no_invoice) LIKE ? ")
                    .append("OR LOWER(u.nama) LIKE ? ")
                    .append("OR EXISTS (SELECT 1 FROM detail_pesanan dp ")
                    .append("           WHERE dp.id_pesanan = ps.id_pesanan ")
                    .append("             AND LOWER(dp.nama_menu_snapshot) LIKE ?)) ");
            params.add(like);
            params.add(like);
            params.add(like);
        }

        sql.append("ORDER BY COALESCE(pr.jadwal_produksi, ps.tgl_butuh) ASC, pr.id_produksi DESC");

        List<Produksi> hasil = new ArrayList<>();
        Map<Integer, Pesanan> pesananMap = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Produksi pr = mapRow(rs);
                    hasil.add(pr);
                    pesananMap.put(pr.getPesanan().getIdPesanan(), pr.getPesanan());
                }
            }
            if (!pesananMap.isEmpty()) {
                loadDetailBatch(conn, pesananMap);
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar produksi: " + e.getMessage(), e);
        }
    }

    @Override
    public Integer save(Produksi entity) {
        try (Connection conn = DBConnection.getConnection()) {
            return saveWithConnection(conn, entity);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan jadwal produksi: " + e.getMessage(), e);
        }
    }

    public Integer saveWithConnection(Connection conn, Produksi p) throws SQLException {
        if (p == null) {
            throw new IllegalArgumentException("Data produksi tidak boleh null.");
        }
        String sql = "INSERT INTO produksi ("
                + "id_pesanan, jadwal_produksi, jam_mulai, estimasi_selesai, status_produksi, "
                + "catatan_hasil, tgl_mulai, tgl_selesai, id_admin"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getIdPesanan());
            if (p.getJadwalProduksi() == null) ps.setNull(2, Types.DATE);
            else ps.setDate(2, Date.valueOf(p.getJadwalProduksi()));
            if (p.getJamMulai() == null) ps.setNull(3, Types.TIME);
            else ps.setTime(3, Time.valueOf(p.getJamMulai()));
            if (p.getEstimasiSelesai() == null) ps.setNull(4, Types.TIME);
            else ps.setTime(4, Time.valueOf(p.getEstimasiSelesai()));
            ps.setString(5, p.getStatusProduksi());
            if (p.getCatatanHasil() == null || p.getCatatanHasil().isBlank()) ps.setNull(6, Types.VARCHAR);
            else ps.setString(6, p.getCatatanHasil());
            if (p.getTglMulai() == null) ps.setNull(7, Types.TIMESTAMP);
            else ps.setTimestamp(7, Timestamp.valueOf(p.getTglMulai()));
            if (p.getTglSelesai() == null) ps.setNull(8, Types.TIMESTAMP);
            else ps.setTimestamp(8, Timestamp.valueOf(p.getTglSelesai()));
            if (p.getIdAdmin() == null || p.getIdAdmin() <= 0) ps.setNull(9, Types.INTEGER);
            else ps.setInt(9, p.getIdAdmin());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setIdProduksi(id);
                    return id;
                }
            }
            throw new SQLException("Gagal mendapatkan ID produksi baru.");
        }
    }

    @Override
    public boolean update(Produksi entity) {
        try (Connection conn = DBConnection.getConnection()) {
            return updateWithConnection(conn, entity);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui jadwal produksi: " + e.getMessage(), e);
        }
    }

    public boolean updateWithConnection(Connection conn, Produksi p) throws SQLException {
        if (p == null || p.getIdProduksi() <= 0) {
            return false;
        }
        String sql = "UPDATE produksi SET jadwal_produksi = ?, jam_mulai = ?, estimasi_selesai = ?, "
                + "status_produksi = ?, catatan_hasil = ?, tgl_mulai = ?, tgl_selesai = ?, id_admin = ? "
                + "WHERE id_produksi = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (p.getJadwalProduksi() == null) ps.setNull(1, Types.DATE);
            else ps.setDate(1, Date.valueOf(p.getJadwalProduksi()));
            if (p.getJamMulai() == null) ps.setNull(2, Types.TIME);
            else ps.setTime(2, Time.valueOf(p.getJamMulai()));
            if (p.getEstimasiSelesai() == null) ps.setNull(3, Types.TIME);
            else ps.setTime(3, Time.valueOf(p.getEstimasiSelesai()));
            ps.setString(4, p.getStatusProduksi());
            if (p.getCatatanHasil() == null || p.getCatatanHasil().isBlank()) ps.setNull(5, Types.VARCHAR);
            else ps.setString(5, p.getCatatanHasil());
            if (p.getTglMulai() == null) ps.setNull(6, Types.TIMESTAMP);
            else ps.setTimestamp(6, Timestamp.valueOf(p.getTglMulai()));
            if (p.getTglSelesai() == null) ps.setNull(7, Types.TIMESTAMP);
            else ps.setTimestamp(7, Timestamp.valueOf(p.getTglSelesai()));
            if (p.getIdAdmin() == null || p.getIdAdmin() <= 0) ps.setNull(8, Types.INTEGER);
            else ps.setInt(8, p.getIdAdmin());
            ps.setInt(9, p.getIdProduksi());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatusWithConnection(Connection conn, int idProduksi, String statusBaru,
                                              String catatanHasil, Integer idAdmin) throws SQLException {
        boolean isSelesai = Produksi.STATUS_SELESAI_DIKEMAS.equals(statusBaru);
        boolean isProses = Produksi.STATUS_SEDANG_DIPROSES.equals(statusBaru);

        String sql;
        if (isSelesai) {
            sql = "UPDATE produksi SET status_produksi = ?, catatan_hasil = COALESCE(?, catatan_hasil), "
                    + "tgl_mulai = COALESCE(tgl_mulai, NOW()), tgl_selesai = NOW(), "
                    + "id_admin = COALESCE(?, id_admin) WHERE id_produksi = ?";
        } else if (isProses) {
            sql = "UPDATE produksi SET status_produksi = ?, catatan_hasil = COALESCE(?, catatan_hasil), "
                    + "tgl_mulai = COALESCE(tgl_mulai, NOW()), "
                    + "id_admin = COALESCE(?, id_admin) WHERE id_produksi = ?";
        } else {
            sql = "UPDATE produksi SET status_produksi = ?, catatan_hasil = COALESCE(?, catatan_hasil), "
                    + "id_admin = COALESCE(?, id_admin) WHERE id_produksi = ?";
        }

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusBaru);
            if (catatanHasil == null || catatanHasil.isBlank()) ps.setNull(2, Types.VARCHAR);
            else ps.setString(2, catatanHasil.trim());
            if (idAdmin == null || idAdmin <= 0) ps.setNull(3, Types.INTEGER);
            else ps.setInt(3, idAdmin);
            ps.setInt(4, idProduksi);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM produksi WHERE id_produksi = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus data produksi: " + e.getMessage(), e);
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

    private Produksi mapRow(ResultSet rs) throws SQLException {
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

        Produksi pr = new Produksi();
        pr.setIdProduksi(rs.getInt("id_produksi"));
        pr.setIdPesanan(rs.getInt("id_pesanan"));
        pr.setPesanan(psn);
        Date jadwal = rs.getDate("jadwal_produksi");
        if (jadwal != null) pr.setJadwalProduksi(jadwal.toLocalDate());
        Time jamMulai = rs.getTime("jam_mulai");
        if (jamMulai != null) pr.setJamMulai(jamMulai.toLocalTime());
        Time est = rs.getTime("estimasi_selesai");
        if (est != null) pr.setEstimasiSelesai(est.toLocalTime());
        pr.setStatusProduksi(rs.getString("status_produksi"));
        pr.setCatatanHasil(rs.getString("catatan_hasil"));
        Timestamp tglMulai = rs.getTimestamp("tgl_mulai");
        if (tglMulai != null) pr.setTglMulai(tglMulai.toLocalDateTime());
        Timestamp tglSelesai = rs.getTimestamp("tgl_selesai");
        if (tglSelesai != null) pr.setTglSelesai(tglSelesai.toLocalDateTime());
        int idAdmin = rs.getInt("id_admin");
        if (!rs.wasNull()) pr.setIdAdmin(idAdmin);

        psn.setProduksi(pr);
        return pr;
    }
}
