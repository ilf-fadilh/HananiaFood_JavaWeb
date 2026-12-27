package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.model.DetailPesanan;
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
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * DAO JDBC murni untuk tabel pesanan dan detail_pesanan.
 */
public class PesananDAO implements BaseDAO<Pesanan, Integer> {

    private static final String BASE_SELECT =
            "SELECT ps.id_pesanan, ps.no_invoice, ps.id_pelanggan, ps.cara_serah, ps.no_telp_penerima, "
                    + "ps.alamat_kirim, ps.tgl_butuh, ps.jam_butuh, ps.catatan_pesanan, ps.tanggal_pesan, "
                    + "ps.total_harga, ps.stok_dikurangi, ps.stok_dikembalikan, ps.status, "
                    + "ps.catatan_batal, ps.tgl_batal, ps.dibatalkan_oleh, ps.tgl_selesai, ps.dikonfirmasi_oleh, "
                    + "ps.dilihat_pelanggan, ps.dilihat_admin, "
                    + "u.nama AS nama_pelanggan, u.username AS username_pelanggan, u.no_telp AS telp_pelanggan, "
                    + "u.aktif AS aktif_pelanggan, pl.alamat AS alamat_pelanggan "
                    + "FROM pesanan ps "
                    + "JOIN pelanggan pl ON pl.id_pengguna = ps.id_pelanggan "
                    + "JOIN pengguna u ON u.id_pengguna = pl.id_pengguna ";

    @Override
    public Optional<Pesanan> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE ps.id_pesanan = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Pesanan pesanan = mapRow(rs);
                    Map<Integer, Pesanan> map = new LinkedHashMap<>();
                    map.put(pesanan.getIdPesanan(), pesanan);
                    loadDetailBatch(conn, map);
                    loadPembayaranTerbaruBatch(conn, map);
                    return Optional.of(pesanan);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil pesanan berdasarkan ID: " + e.getMessage(), e);
        }
    }

    public Optional<Pesanan> findByNoInvoice(String noInvoice) {
        if (noInvoice == null || noInvoice.isBlank()) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE ps.no_invoice = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, noInvoice.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Pesanan pesanan = mapRow(rs);
                    Map<Integer, Pesanan> map = new LinkedHashMap<>();
                    map.put(pesanan.getIdPesanan(), pesanan);
                    loadDetailBatch(conn, map);
                    loadPembayaranTerbaruBatch(conn, map);
                    return Optional.of(pesanan);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil pesanan berdasarkan invoice: " + e.getMessage(), e);
        }
    }

    public Optional<Pesanan> findByIdForUpdate(Connection conn, int idPesanan) throws SQLException {
        if (idPesanan <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE ps.id_pesanan = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Pesanan pesanan = mapRow(rs);
                    Map<Integer, Pesanan> map = new LinkedHashMap<>();
                    map.put(pesanan.getIdPesanan(), pesanan);
                    loadDetailBatch(conn, map);
                    loadPembayaranTerbaruBatch(conn, map);
                    return Optional.of(pesanan);
                }
            }
            return Optional.empty();
        }
    }

    @Override
    public List<Pesanan> findAll() {
        return findAllFiltered(null, null);
    }

    public List<Pesanan> findByPelanggan(int idPelanggan, String statusFilter) {
        if (idPelanggan <= 0) {
            return new ArrayList<>();
        }
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE ps.id_pelanggan = ? ");
        List<Object> params = new ArrayList<>();
        params.add(idPelanggan);

        String filter = statusFilter == null ? "" : statusFilter.trim();
        if (!filter.isEmpty() && !"semua".equalsIgnoreCase(filter)) {
            if ("aktif".equalsIgnoreCase(filter)) {
                sql.append("AND ps.status NOT IN ('Selesai', 'Dibatalkan') ");
            } else if ("selesai".equalsIgnoreCase(filter)) {
                sql.append("AND ps.status = 'Selesai' ");
            } else if ("batal".equalsIgnoreCase(filter) || "dibatalkan".equalsIgnoreCase(filter)) {
                sql.append("AND ps.status = 'Dibatalkan' ");
            } else {
                sql.append("AND ps.status = ? ");
                params.add(filter);
            }
        }
        sql.append("ORDER BY ps.tanggal_pesan DESC, ps.id_pesanan DESC");
        return executeQueryList(sql.toString(), params);
    }

    public List<Pesanan> findAllFiltered(String statusFilter, String keyword) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        String status = statusFilter == null ? "" : statusFilter.trim();
        if (!status.isEmpty() && !"semua".equalsIgnoreCase(status)) {
            sql.append("AND ps.status = ? ");
            params.add(status);
        }

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim().toLowerCase() + "%";
            sql.append("AND (LOWER(ps.no_invoice) LIKE ? ")
                    .append("OR LOWER(u.nama) LIKE ? ")
                    .append("OR LOWER(ps.no_telp_penerima) LIKE ? ")
                    .append("OR EXISTS (SELECT 1 FROM detail_pesanan dp ")
                    .append("           WHERE dp.id_pesanan = ps.id_pesanan ")
                    .append("             AND LOWER(dp.nama_menu_snapshot) LIKE ?)) ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }

        sql.append("ORDER BY ps.tanggal_pesan DESC, ps.id_pesanan DESC");
        return executeQueryList(sql.toString(), params);
    }

    @Override
    public Integer save(Pesanan entity) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            Integer id = saveWithConnection(conn, entity);
            conn.commit();
            return id;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw new RuntimeException("Gagal menyimpan pesanan: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public Integer saveWithConnection(Connection conn, Pesanan pesanan) throws SQLException {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan tidak boleh null.");
        }
        String sql = "INSERT INTO pesanan ("
                + "no_invoice, id_pelanggan, cara_serah, no_telp_penerima, alamat_kirim, "
                + "tgl_butuh, jam_butuh, catatan_pesanan, total_harga, stok_dikurangi, "
                + "stok_dikembalikan, status"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        int idPesanan;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, pesanan.getNoInvoice());
            ps.setInt(2, pesanan.getIdPelanggan());
            ps.setString(3, pesanan.getCaraSerah());
            ps.setString(4, pesanan.getNoTelpPenerima());
            if (pesanan.getAlamatKirim() == null || pesanan.getAlamatKirim().isBlank()) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, pesanan.getAlamatKirim());
            }
            ps.setDate(6, Date.valueOf(pesanan.getTglButuh()));
            ps.setTime(7, Time.valueOf(pesanan.getJamButuh()));
            if (pesanan.getCatatanPesanan() == null || pesanan.getCatatanPesanan().isBlank()) {
                ps.setNull(8, Types.VARCHAR);
            } else {
                ps.setString(8, pesanan.getCatatanPesanan());
            }
            ps.setDouble(9, pesanan.getTotalHarga());
            ps.setBoolean(10, pesanan.isStokDikurangi());
            ps.setBoolean(11, pesanan.isStokDikembalikan());
            ps.setString(12, pesanan.getStatus());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Gagal mendapatkan ID pesanan baru.");
                }
                idPesanan = keys.getInt(1);
            }
        }
        pesanan.setIdPesanan(idPesanan);

        String detailSql = "INSERT INTO detail_pesanan ("
                + "id_pesanan, id_menu, nama_menu_snapshot, kategori_snapshot, "
                + "satuan_snapshot, jumlah, harga_satuan"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(detailSql, Statement.RETURN_GENERATED_KEYS)) {
            for (DetailPesanan d : pesanan.getDetail()) {
                d.setIdPesanan(idPesanan);
                ps.setInt(1, idPesanan);
                if (d.getIdMenu() != null && d.getIdMenu() > 0) {
                    ps.setInt(2, d.getIdMenu());
                } else {
                    ps.setNull(2, Types.INTEGER);
                }
                ps.setString(3, d.getNamaMenuSnapshot());
                if (d.getKategoriSnapshot() == null || d.getKategoriSnapshot().isBlank()) {
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setString(4, d.getKategoriSnapshot());
                }
                ps.setString(5, d.getSatuanSnapshot());
                ps.setInt(6, d.getJumlah());
                ps.setDouble(7, d.getHargaSatuan());
                ps.addBatch();
            }
            ps.executeBatch();
        }

        return idPesanan;
    }

    public boolean updateStatus(int idPesanan, String statusBaru) {
        try (Connection conn = DBConnection.getConnection()) {
            return updateStatus(conn, idPesanan, statusBaru);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui status pesanan: " + e.getMessage(), e);
        }
    }

    public boolean updateStatus(Connection conn, int idPesanan, String statusBaru) throws SQLException {
        String sql = "UPDATE pesanan SET status = ? WHERE id_pesanan = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusBaru);
            ps.setInt(2, idPesanan);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean markDibatalkan(Connection conn, int idPesanan, String alasan, String oleh,
                                  boolean stokDikembalikan) throws SQLException {
        String sql = "UPDATE pesanan SET status = 'Dibatalkan', catatan_batal = ?, tgl_batal = NOW(), "
                + "dibatalkan_oleh = ?, stok_dikembalikan = ? WHERE id_pesanan = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, alasan);
            ps.setString(2, oleh);
            ps.setBoolean(3, stokDikembalikan);
            ps.setInt(4, idPesanan);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean markSelesai(Connection conn, int idPesanan, String oleh) throws SQLException {
        String sql = "UPDATE pesanan SET status = 'Selesai', tgl_selesai = NOW(), "
                + "dikonfirmasi_oleh = ? WHERE id_pesanan = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, oleh);
            ps.setInt(2, idPesanan);
            return ps.executeUpdate() > 0;
        }
    }

    public int countByInvoicePrefix(Connection conn, String prefix) throws SQLException {
        String sql = "SELECT COUNT(*) FROM pesanan WHERE no_invoice LIKE ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean existsByNoInvoice(Connection conn, String noInvoice) throws SQLException {
        String sql = "SELECT 1 FROM pesanan WHERE no_invoice = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, noInvoice);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public boolean update(Pesanan entity) {
        if (entity == null || entity.getIdPesanan() <= 0) {
            return false;
        }
        String sql = "UPDATE pesanan SET cara_serah = ?, no_telp_penerima = ?, alamat_kirim = ?, "
                + "tgl_butuh = ?, jam_butuh = ?, catatan_pesanan = ?, status = ? WHERE id_pesanan = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, entity.getCaraSerah());
            ps.setString(2, entity.getNoTelpPenerima());
            if (entity.getAlamatKirim() == null || entity.getAlamatKirim().isBlank()) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, entity.getAlamatKirim());
            }
            ps.setDate(4, Date.valueOf(entity.getTglButuh()));
            ps.setTime(5, Time.valueOf(entity.getJamButuh()));
            if (entity.getCatatanPesanan() == null || entity.getCatatanPesanan().isBlank()) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, entity.getCatatanPesanan());
            }
            ps.setString(7, entity.getStatus());
            ps.setInt(8, entity.getIdPesanan());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui pesanan: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM pesanan WHERE id_pesanan = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus pesanan: " + e.getMessage(), e);
        }
    }

    private List<Pesanan> executeQueryList(String sql, List<Object> params) {
        List<Pesanan> hasil = new ArrayList<>();
        Map<Integer, Pesanan> map = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pesanan pesanan = mapRow(rs);
                    hasil.add(pesanan);
                    map.put(pesanan.getIdPesanan(), pesanan);
                }
            }
            if (!map.isEmpty()) {
                loadDetailBatch(conn, map);
                loadPembayaranTerbaruBatch(conn, map);
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar pesanan: " + e.getMessage(), e);
        }
    }

    private void loadDetailBatch(Connection conn, Map<Integer, Pesanan> pesananMap) throws SQLException {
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
                    int idPesanan = rs.getInt("id_pesanan");
                    Pesanan pesanan = pesananMap.get(idPesanan);
                    if (pesanan == null) continue;
                    int rawIdMenu = rs.getInt("id_menu");
                    Integer idMenu = rs.wasNull() ? null : rawIdMenu;
                    DetailPesanan dp = new DetailPesanan(
                            rs.getInt("id_detail_pesanan"),
                            idPesanan,
                            idMenu,
                            rs.getString("nama_menu_snapshot"),
                            rs.getString("kategori_snapshot"),
                            rs.getString("satuan_snapshot"),
                            rs.getInt("jumlah"),
                            rs.getDouble("harga_satuan")
                    );
                    pesanan.tambahDetail(dp);
                }
            }
        }
    }

    private void loadPembayaranTerbaruBatch(Connection conn, Map<Integer, Pesanan> pesananMap) throws SQLException {
        StringJoiner placeholders = new StringJoiner(", ");
        for (int i = 0; i < pesananMap.size(); i++) {
            placeholders.add("?");
        }
        String sql = "SELECT pb.id_pembayaran, pb.id_pesanan, pb.metode, pb.nominal, pb.bukti_path, "
                + "pb.nama_pengirim, pb.catatan_pengirim, pb.tgl_unggah_bukti, pb.tanggal_bayar, "
                + "pb.status, pb.catatan_admin, pb.tgl_verifikasi, pb.tgl_tolak, "
                + "pb.nama_bank, pb.no_rekening, pb.atas_nama, pb.kode_qr, pb.nama_merchant, "
                + "pb.id_admin_verifikator "
                + "FROM pembayaran pb "
                + "WHERE pb.id_pesanan IN (" + placeholders + ") "
                + "ORDER BY pb.id_pesanan ASC, pb.id_pembayaran DESC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Integer id : pesananMap.keySet()) {
                ps.setInt(idx++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idPesanan = rs.getInt("id_pesanan");
                    Pesanan pesanan = pesananMap.get(idPesanan);
                    if (pesanan == null || pesanan.getPembayaran() != null) {
                        continue;
                    }
                    Pembayaran pb = PembayaranDAO.mapPolymorphic(rs);
                    pb.setPesanan(pesanan);
                    pesanan.setPembayaran(pb);
                }
            }
        }
    }

    private Pesanan mapRow(ResultSet rs) throws SQLException {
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
        p.setCatatanBatal(rs.getString("catatan_batal"));
        Timestamp tglBatal = rs.getTimestamp("tgl_batal");
        if (tglBatal != null) p.setTglBatal(tglBatal.toLocalDateTime());
        p.setDibatalkanOleh(rs.getString("dibatalkan_oleh"));
        Timestamp tglSelesai = rs.getTimestamp("tgl_selesai");
        if (tglSelesai != null) p.setTglSelesai(tglSelesai.toLocalDateTime());
        p.setDikonfirmasiOleh(rs.getString("dikonfirmasi_oleh"));
        p.setDilihatPelanggan(rs.getBoolean("dilihat_pelanggan"));
        p.setDilihatAdmin(rs.getBoolean("dilihat_admin"));
        return p;
    }
}
