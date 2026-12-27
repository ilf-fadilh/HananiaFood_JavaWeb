package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pembayaran;
import com.hananiafood.model.Pesanan;
import com.hananiafood.model.QRIS;
import com.hananiafood.model.TransferBank;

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
import java.util.List;
import java.util.Optional;

/**
 * DAO JDBC murni untuk tabel pembayaran (Single Table Inheritance: TransferBank & QRIS).
 */
public class PembayaranDAO implements BaseDAO<Pembayaran, Integer> {

    private static final String BASE_SELECT =
            "SELECT pb.id_pembayaran, pb.id_pesanan, pb.metode, pb.nominal, pb.bukti_path, "
                    + "pb.nama_pengirim, pb.catatan_pengirim, pb.tgl_unggah_bukti, pb.tanggal_bayar, "
                    + "pb.status, pb.catatan_admin, pb.tgl_verifikasi, pb.tgl_tolak, "
                    + "pb.nama_bank, pb.no_rekening, pb.atas_nama, pb.kode_qr, pb.nama_merchant, "
                    + "pb.id_admin_verifikator, "
                    + "ps.no_invoice, ps.id_pelanggan, ps.cara_serah, ps.no_telp_penerima, ps.alamat_kirim, "
                    + "ps.tgl_butuh, ps.jam_butuh, ps.catatan_pesanan, ps.tanggal_pesan, ps.total_harga, "
                    + "ps.stok_dikurangi, ps.stok_dikembalikan, ps.status AS status_pesanan, "
                    + "u.nama AS nama_pelanggan, u.username AS username_pelanggan, u.no_telp AS telp_pelanggan, "
                    + "u.aktif AS aktif_pelanggan, pl.alamat AS alamat_pelanggan "
                    + "FROM pembayaran pb "
                    + "JOIN pesanan ps ON ps.id_pesanan = pb.id_pesanan "
                    + "JOIN pelanggan pl ON pl.id_pengguna = ps.id_pelanggan "
                    + "JOIN pengguna u ON u.id_pengguna = pl.id_pengguna ";

    @Override
    public Optional<Pembayaran> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE pb.id_pembayaran = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowWithPesanan(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil pembayaran berdasarkan ID: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Pembayaran> findAll() {
        return findAllFiltered("semua", null);
    }

    public List<Pembayaran> findByPesananId(int idPesanan) {
        List<Pembayaran> hasil = new ArrayList<>();
        if (idPesanan <= 0) {
            return hasil;
        }
        String sql = BASE_SELECT + "WHERE pb.id_pesanan = ? ORDER BY pb.id_pembayaran DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapRowWithPesanan(rs));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil pembayaran berdasarkan pesanan: " + e.getMessage(), e);
        }
    }

    public Optional<Pembayaran> findLatestByPesananId(int idPesanan) {
        if (idPesanan <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE pb.id_pesanan = ? ORDER BY pb.id_pembayaran DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowWithPesanan(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil pembayaran terbaru pesanan: " + e.getMessage(), e);
        }
    }

    public List<Pembayaran> findMenungguVerifikasi() {
        return findAllFiltered(Pembayaran.STATUS_MENUNGGU_VERIFIKASI, null);
    }

    public List<Pembayaran> findAllFiltered(String statusFilter, String keyword) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        String status = statusFilter == null ? "" : statusFilter.trim();
        if (!status.isEmpty() && !"semua".equalsIgnoreCase(status)) {
            sql.append("AND pb.status = ? ");
            params.add(status);
        }

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim().toLowerCase() + "%";
            sql.append("AND (LOWER(ps.no_invoice) LIKE ? ")
                    .append("OR LOWER(u.nama) LIKE ? ")
                    .append("OR LOWER(COALESCE(pb.nama_pengirim, '')) LIKE ? ")
                    .append("OR LOWER(pb.metode) LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }

        sql.append("ORDER BY COALESCE(pb.tgl_unggah_bukti, ps.tanggal_pesan) DESC, pb.id_pembayaran DESC");

        List<Pembayaran> hasil = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapRowWithPesanan(rs));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar pembayaran: " + e.getMessage(), e);
        }
    }

    @Override
    public Integer save(Pembayaran entity) {
        try (Connection conn = DBConnection.getConnection()) {
            return saveWithConnection(conn, entity);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan pembayaran: " + e.getMessage(), e);
        }
    }

    public Integer saveWithConnection(Connection conn, Pembayaran p) throws SQLException {
        if (p == null) {
            throw new IllegalArgumentException("Pembayaran tidak boleh null.");
        }
        String sql = "INSERT INTO pembayaran ("
                + "id_pesanan, metode, nominal, bukti_path, nama_pengirim, catatan_pengirim, "
                + "tgl_unggah_bukti, tanggal_bayar, status, catatan_admin, tgl_verifikasi, tgl_tolak, "
                + "nama_bank, no_rekening, atas_nama, kode_qr, nama_merchant, id_admin_verifikator"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getIdPesanan());
            ps.setString(2, p.getMetode());
            ps.setDouble(3, p.getNominal());
            setNullableString(ps, 4, p.getBuktiPath());
            setNullableString(ps, 5, p.getNamaPengirim());
            setNullableString(ps, 6, p.getCatatanPengirim());
            setNullableTimestamp(ps, 7, p.getTglUnggahBukti());
            setNullableTimestamp(ps, 8, p.getTanggalBayar());
            ps.setString(9, p.getStatus());
            setNullableString(ps, 10, p.getCatatanAdmin());
            setNullableTimestamp(ps, 11, p.getTglVerifikasi());
            setNullableTimestamp(ps, 12, p.getTglTolak());

            if (p instanceof TransferBank) {
                TransferBank tb = (TransferBank) p;
                setNullableString(ps, 13, tb.getNamaBank());
                setNullableString(ps, 14, tb.getNoRekening());
                setNullableString(ps, 15, tb.getAtasNama());
                ps.setNull(16, Types.VARCHAR);
                ps.setNull(17, Types.VARCHAR);
            } else if (p instanceof QRIS) {
                QRIS qris = (QRIS) p;
                ps.setNull(13, Types.VARCHAR);
                ps.setNull(14, Types.VARCHAR);
                ps.setNull(15, Types.VARCHAR);
                setNullableString(ps, 16, qris.getKodeQR());
                setNullableString(ps, 17, qris.getNamaMerchant());
            } else {
                ps.setNull(13, Types.VARCHAR);
                ps.setNull(14, Types.VARCHAR);
                ps.setNull(15, Types.VARCHAR);
                ps.setNull(16, Types.VARCHAR);
                ps.setNull(17, Types.VARCHAR);
            }

            if (p.getIdAdminVerifikator() != null && p.getIdAdminVerifikator() > 0) {
                ps.setInt(18, p.getIdAdminVerifikator());
            } else {
                ps.setNull(18, Types.INTEGER);
            }

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    p.setIdPembayaran(id);
                    return id;
                }
            }
            throw new SQLException("Gagal mendapatkan ID pembayaran baru.");
        }
    }

    public boolean updateBuktiWithConnection(Connection conn, int idPembayaran, String buktiPath,
                                             String namaPengirim, String catatanPengirim) throws SQLException {
        String sql = "UPDATE pembayaran SET bukti_path = ?, nama_pengirim = ?, catatan_pengirim = ?, "
                + "tgl_unggah_bukti = NOW(), tanggal_bayar = NOW(), status = ?, "
                + "catatan_admin = NULL, tgl_tolak = NULL "
                + "WHERE id_pembayaran = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, buktiPath);
            setNullableString(ps, 2, namaPengirim);
            setNullableString(ps, 3, catatanPengirim);
            ps.setString(4, Pembayaran.STATUS_MENUNGGU_VERIFIKASI);
            ps.setInt(5, idPembayaran);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateBuktiWithMetodeConnection(Connection conn, Pembayaran p) throws SQLException {
        String sql = "UPDATE pembayaran SET metode = ?, bukti_path = ?, nama_pengirim = ?, catatan_pengirim = ?, "
                + "tgl_unggah_bukti = NOW(), tanggal_bayar = NOW(), status = ?, "
                + "catatan_admin = NULL, tgl_tolak = NULL, "
                + "nama_bank = ?, no_rekening = ?, atas_nama = ?, kode_qr = ?, nama_merchant = ? "
                + "WHERE id_pembayaran = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getMetode());
            ps.setString(2, p.getBuktiPath());
            setNullableString(ps, 3, p.getNamaPengirim());
            setNullableString(ps, 4, p.getCatatanPengirim());
            ps.setString(5, Pembayaran.STATUS_MENUNGGU_VERIFIKASI);
            if (p instanceof TransferBank) {
                TransferBank tb = (TransferBank) p;
                setNullableString(ps, 6, tb.getNamaBank());
                setNullableString(ps, 7, tb.getNoRekening());
                setNullableString(ps, 8, tb.getAtasNama());
                ps.setNull(9, Types.VARCHAR);
                ps.setNull(10, Types.VARCHAR);
            } else if (p instanceof QRIS) {
                QRIS qris = (QRIS) p;
                ps.setNull(6, Types.VARCHAR);
                ps.setNull(7, Types.VARCHAR);
                ps.setNull(8, Types.VARCHAR);
                setNullableString(ps, 9, qris.getKodeQR());
                setNullableString(ps, 10, qris.getNamaMerchant());
            } else {
                ps.setNull(6, Types.VARCHAR);
                ps.setNull(7, Types.VARCHAR);
                ps.setNull(8, Types.VARCHAR);
                ps.setNull(9, Types.VARCHAR);
                ps.setNull(10, Types.VARCHAR);
            }
            ps.setInt(11, p.getIdPembayaran());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateVerifikasiWithConnection(Connection conn, int idPembayaran, String statusBaru,
                                                  String catatanAdmin, int idAdminVerifikator) throws SQLException {
        boolean diterima = Pembayaran.STATUS_DITERIMA.equals(statusBaru);
        String sql = diterima
                ? "UPDATE pembayaran SET status = ?, catatan_admin = ?, tgl_verifikasi = NOW(), "
                + "id_admin_verifikator = ? WHERE id_pembayaran = ?"
                : "UPDATE pembayaran SET status = ?, catatan_admin = ?, tgl_tolak = NOW(), "
                + "id_admin_verifikator = ? WHERE id_pembayaran = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusBaru);
            setNullableString(ps, 2, catatanAdmin);
            ps.setInt(3, idAdminVerifikator);
            ps.setInt(4, idPembayaran);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean update(Pembayaran entity) {
        if (entity == null || entity.getIdPembayaran() <= 0) {
            return false;
        }
        try (Connection conn = DBConnection.getConnection()) {
            return updateBuktiWithMetodeConnection(conn, entity);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui pembayaran: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM pembayaran WHERE id_pembayaran = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus pembayaran: " + e.getMessage(), e);
        }
    }

    public static Pembayaran mapPolymorphic(ResultSet rs) throws SQLException {
        String metode = rs.getString("metode");
        Pembayaran p;
        if (Pembayaran.METODE_QRIS.equalsIgnoreCase(metode)) {
            QRIS qris = new QRIS();
            String kodeQr = rs.getString("kode_qr");
            String merchant = rs.getString("nama_merchant");
            if (kodeQr != null && !kodeQr.isBlank()) {
                qris.setKodeQR(kodeQr);
            }
            if (merchant != null && !merchant.isBlank()) {
                qris.setNamaMerchant(merchant);
            }
            p = qris;
        } else {
            TransferBank tb = new TransferBank();
            String namaBank = rs.getString("nama_bank");
            String noRek = rs.getString("no_rekening");
            String atasNama = rs.getString("atas_nama");
            if (namaBank != null && !namaBank.isBlank()) {
                tb.setNamaBank(namaBank);
            }
            if (noRek != null && !noRek.isBlank()) {
                tb.setNoRekening(noRek);
            }
            if (atasNama != null && !atasNama.isBlank()) {
                tb.setAtasNama(atasNama);
            }
            p = tb;
        }

        p.setIdPembayaran(rs.getInt("id_pembayaran"));
        p.setIdPesanan(rs.getInt("id_pesanan"));
        if (metode != null && !metode.isBlank()) {
            p.setMetode(metode);
        }
        p.setNominal(rs.getDouble("nominal"));
        p.setBuktiPath(rs.getString("bukti_path"));
        p.setNamaPengirim(rs.getString("nama_pengirim"));
        p.setCatatanPengirim(rs.getString("catatan_pengirim"));
        Timestamp tglUnggah = rs.getTimestamp("tgl_unggah_bukti");
        if (tglUnggah != null) p.setTglUnggahBukti(tglUnggah.toLocalDateTime());
        Timestamp tglBayar = rs.getTimestamp("tanggal_bayar");
        if (tglBayar != null) p.setTanggalBayar(tglBayar.toLocalDateTime());
        p.setStatus(rs.getString("status"));
        p.setCatatanAdmin(rs.getString("catatan_admin"));
        Timestamp tglVerif = rs.getTimestamp("tgl_verifikasi");
        if (tglVerif != null) p.setTglVerifikasi(tglVerif.toLocalDateTime());
        Timestamp tglTolak = rs.getTimestamp("tgl_tolak");
        if (tglTolak != null) p.setTglTolak(tglTolak.toLocalDateTime());
        int idAdmin = rs.getInt("id_admin_verifikator");
        if (!rs.wasNull()) {
            p.setIdAdminVerifikator(idAdmin);
        }
        return p;
    }

    private Pembayaran mapRowWithPesanan(ResultSet rs) throws SQLException {
        Pembayaran p = mapPolymorphic(rs);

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

        p.setPesanan(psn);
        return p;
    }

    private void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private void setNullableTimestamp(PreparedStatement ps, int index, java.time.LocalDateTime value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(index, Timestamp.valueOf(value));
        }
    }
}
