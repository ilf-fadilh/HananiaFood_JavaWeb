package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Kurir;
import com.hananiafood.model.Pelanggan;
import com.hananiafood.model.Pengguna;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO JDBC murni untuk tabel pengguna, pelanggan, admin, kurir, dan keranjang (1:1).
 */
public class PenggunaDAO implements BaseDAO<Pengguna, Integer> {

    private static final String BASE_SELECT =
            "SELECT p.id_pengguna, p.nama, p.username, p.password_hash, p.no_telp, p.role, p.aktif, " +
            "       p.dibuat_pada, p.diubah_pada, " +
            "       pl.alamat, pl.setuju_data_pribadi, " +
            "       a.kode_admin, " +
            "       k.kendaraan, k.tersedia " +
            "FROM pengguna p " +
            "LEFT JOIN pelanggan pl ON pl.id_pengguna = p.id_pengguna " +
            "LEFT JOIN admin a ON a.id_pengguna = p.id_pengguna " +
            "LEFT JOIN kurir k ON k.id_pengguna = p.id_pengguna ";

    @Override
    public Optional<Pengguna> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE p.id_pengguna = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal mengambil data pengguna berdasarkan ID.", e);
        }
    }

    public Optional<Pengguna> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE p.username = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal mengambil data pengguna berdasarkan username.", e);
        }
    }

    @Override
    public List<Pengguna> findAll() {
        String sql = BASE_SELECT + "ORDER BY p.id_pengguna ASC";
        List<Pengguna> result = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal mengambil seluruh data pengguna.", e);
        }
    }

    public List<Pelanggan> findAllPelanggan(String keyword, String statusFilter) {
        StringBuilder sql = new StringBuilder(
                "SELECT p.id_pengguna, p.nama, p.username, p.password_hash, p.no_telp, p.role, p.aktif, " +
                "       p.dibuat_pada, p.diubah_pada, " +
                "       pl.alamat, pl.setuju_data_pribadi " +
                "FROM pengguna p " +
                "INNER JOIN pelanggan pl ON pl.id_pengguna = p.id_pengguna " +
                "WHERE p.role = 'pelanggan' "
        );

        List<Object> params = new ArrayList<>();
        String normalizedStatus = statusFilter == null ? "semua" : statusFilter.trim().toLowerCase();
        if ("aktif".equals(normalizedStatus)) {
            sql.append("AND p.aktif = 1 ");
        } else if ("nonaktif".equals(normalizedStatus)) {
            sql.append("AND p.aktif = 0 ");
        }

        String trimmedKeyword = keyword == null ? "" : keyword.trim();
        if (!trimmedKeyword.isEmpty()) {
            String pattern = "%" + trimmedKeyword + "%";
            sql.append("AND (p.nama LIKE ? OR p.username LIKE ? OR p.no_telp LIKE ? OR COALESCE(pl.alamat, '') LIKE ?) ");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        sql.append("ORDER BY p.dibuat_pada DESC, p.id_pengguna DESC");

        List<Pelanggan> result = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pelanggan pl = new Pelanggan();
                    populateBaseFields(pl, rs);
                    pl.setAlamat(rs.getString("alamat"));
                    pl.setSetujuDataPribadi(rs.getBoolean("setuju_data_pribadi"));
                    result.add(pl);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal mengambil daftar pelanggan.", e);
        }
    }

    public List<Kurir> findAllKurirAktif() {
        String sql =
                "SELECT p.id_pengguna, p.nama, p.username, p.password_hash, p.no_telp, p.role, p.aktif, " +
                "       p.dibuat_pada, p.diubah_pada, " +
                "       k.kendaraan, k.tersedia " +
                "FROM pengguna p " +
                "INNER JOIN kurir k ON k.id_pengguna = p.id_pengguna " +
                "WHERE p.role = 'kurir' AND p.aktif = 1 AND k.tersedia = 1 " +
                "ORDER BY p.nama ASC";

        List<Kurir> result = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Kurir kurir = new Kurir();
                populateBaseFields(kurir, rs);
                kurir.setKendaraan(rs.getString("kendaraan"));
                kurir.setTersedia(rs.getBoolean("tersedia"));
                result.add(kurir);
            }
            return result;
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal mengambil daftar kurir aktif.", e);
        }
    }

    public List<Admin> findAllAdminAktif() {
        String sql =
                "SELECT p.id_pengguna, p.nama, p.username, p.password_hash, p.no_telp, p.role, p.aktif, " +
                "       p.dibuat_pada, p.diubah_pada, " +
                "       a.kode_admin " +
                "FROM pengguna p " +
                "INNER JOIN admin a ON a.id_pengguna = p.id_pengguna " +
                "WHERE p.role = 'admin' AND p.aktif = 1 " +
                "ORDER BY p.id_pengguna ASC";

        List<Admin> result = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Admin admin = new Admin();
                populateBaseFields(admin, rs);
                String kode = rs.getString("kode_admin");
                admin.setKodeAdmin(kode != null && !kode.isBlank() ? kode : "ADM-000");
                result.add(admin);
            }
            return result;
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal mengambil daftar admin aktif.", e);
        }
    }

    public boolean existsByUsername(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        String sql = "SELECT 1 FROM pengguna WHERE LOWER(username) = LOWER(?) LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal memeriksa ketersediaan username.", e);
        }
    }

    @Override
    public Integer save(Pengguna entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Data pengguna tidak boleh null.");
        }

        String insertPengguna =
                "INSERT INTO pengguna (nama, username, password_hash, no_telp, role, aktif) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int newId;
                try (PreparedStatement ps = conn.prepareStatement(insertPengguna, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, entity.getNama());
                    ps.setString(2, entity.getUsername());
                    ps.setString(3, entity.getPasswordHash());
                    ps.setString(4, entity.getNoTelp());
                    ps.setString(5, entity.getRole());
                    ps.setBoolean(6, entity.isAktif());
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mendapatkan id_pengguna yang dibuat.");
                        }
                        newId = keys.getInt(1);
                    }
                }

                entity.setIdPengguna(newId);

                if (entity instanceof Pelanggan) {
                    Pelanggan pl = (Pelanggan) entity;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO pelanggan (id_pengguna, alamat, setuju_data_pribadi) VALUES (?, ?, ?)")) {
                        ps.setInt(1, newId);
                        if (pl.getAlamat() == null) {
                            ps.setNull(2, Types.VARCHAR);
                        } else {
                            ps.setString(2, pl.getAlamat());
                        }
                        ps.setBoolean(3, pl.isSetujuDataPribadi());
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO keranjang (id_pelanggan) VALUES (?)")) {
                        ps.setInt(1, newId);
                        ps.executeUpdate();
                    }
                } else if (entity instanceof Admin) {
                    Admin admin = (Admin) entity;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO admin (id_pengguna, kode_admin) VALUES (?, ?)")) {
                        ps.setInt(1, newId);
                        ps.setString(2, admin.getKodeAdmin());
                        ps.executeUpdate();
                    }
                } else if (entity instanceof Kurir) {
                    Kurir kurir = (Kurir) entity;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO kurir (id_pengguna, kendaraan, tersedia) VALUES (?, ?, ?)")) {
                        ps.setInt(1, newId);
                        ps.setString(2, kurir.getKendaraan());
                        ps.setBoolean(3, kurir.isTersedia());
                        ps.executeUpdate();
                    }
                } else {
                    throw new HananiaBusinessException("Tipe pengguna tidak dikenali: " + entity.getClass().getSimpleName());
                }

                conn.commit();
                return newId;
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                if (e instanceof HananiaBusinessException) {
                    throw (HananiaBusinessException) e;
                }
                if (e instanceof SQLException) {
                    SQLException sqlEx = (SQLException) e;
                    if (sqlEx.getSQLState() != null && sqlEx.getSQLState().startsWith("23")) {
                        throw new HananiaBusinessException("Username atau kode admin sudah terdaftar.", sqlEx);
                    }
                }
                throw new HananiaBusinessException("Gagal menyimpan data pengguna.", e);
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // Koneksi akan ditutup oleh try-with-resources.
                }
            }
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal membuka koneksi database saat menyimpan pengguna.", e);
        }
    }

    @Override
    public boolean update(Pengguna entity) {
        if (entity == null || entity.getIdPengguna() <= 0) {
            return false;
        }

        String updatePengguna =
                "UPDATE pengguna SET nama = ?, username = ?, no_telp = ?, aktif = ? WHERE id_pengguna = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(updatePengguna)) {
                    ps.setString(1, entity.getNama());
                    ps.setString(2, entity.getUsername());
                    ps.setString(3, entity.getNoTelp());
                    ps.setBoolean(4, entity.isAktif());
                    ps.setInt(5, entity.getIdPengguna());
                    updated = ps.executeUpdate();
                }

                if (updated == 0) {
                    conn.rollback();
                    return false;
                }

                if (entity instanceof Pelanggan) {
                    Pelanggan pl = (Pelanggan) entity;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE pelanggan SET alamat = ?, setuju_data_pribadi = ? WHERE id_pengguna = ?")) {
                        if (pl.getAlamat() == null) {
                            ps.setNull(1, Types.VARCHAR);
                        } else {
                            ps.setString(1, pl.getAlamat());
                        }
                        ps.setBoolean(2, pl.isSetujuDataPribadi());
                        ps.setInt(3, pl.getIdPengguna());
                        ps.executeUpdate();
                    }
                } else if (entity instanceof Admin) {
                    Admin admin = (Admin) entity;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE admin SET kode_admin = ? WHERE id_pengguna = ?")) {
                        ps.setString(1, admin.getKodeAdmin());
                        ps.setInt(2, admin.getIdPengguna());
                        ps.executeUpdate();
                    }
                } else if (entity instanceof Kurir) {
                    Kurir kurir = (Kurir) entity;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE kurir SET kendaraan = ?, tersedia = ? WHERE id_pengguna = ?")) {
                        ps.setString(1, kurir.getKendaraan());
                        ps.setBoolean(2, kurir.isTersedia());
                        ps.setInt(3, kurir.getIdPengguna());
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                    throw new HananiaBusinessException("Username atau kode admin sudah dipakai pengguna lain.", e);
                }
                throw new HananiaBusinessException("Gagal memperbarui data pengguna.", e);
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // Koneksi akan ditutup oleh try-with-resources.
                }
            }
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal membuka koneksi database saat memperbarui pengguna.", e);
        }
    }

    public boolean updateStatusAktif(int idPengguna, boolean aktif) {
        String sql = "UPDATE pengguna SET aktif = ? WHERE id_pengguna = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, aktif);
            ps.setInt(2, idPengguna);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal memperbarui status aktif pengguna.", e);
        }
    }

    public boolean updatePasswordHash(int idPengguna, String newHash) {
        if (newHash == null || newHash.isBlank()) {
            throw new IllegalArgumentException("Password hash baru tidak boleh kosong.");
        }
        String sql = "UPDATE pengguna SET password_hash = ? WHERE id_pengguna = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHash.trim());
            ps.setInt(2, idPengguna);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal memperbarui kata sandi pengguna.", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM pengguna WHERE id_pengguna = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new HananiaBusinessException("Gagal menghapus pengguna (mungkin masih memiliki data transaksi).", e);
        }
    }

    private Pengguna mapRow(ResultSet rs) throws SQLException {
        String role = rs.getString("role");
        Pengguna pengguna;
        if ("admin".equalsIgnoreCase(role)) {
            Admin admin = new Admin();
            String kodeAdmin = rs.getString("kode_admin");
            admin.setKodeAdmin(kodeAdmin != null && !kodeAdmin.isBlank() ? kodeAdmin : "ADM-000");
            pengguna = admin;
        } else if ("kurir".equalsIgnoreCase(role)) {
            Kurir kurir = new Kurir();
            kurir.setKendaraan(rs.getString("kendaraan"));
            boolean tersedia = rs.getBoolean("tersedia");
            if (rs.wasNull()) {
                tersedia = true;
            }
            kurir.setTersedia(tersedia);
            pengguna = kurir;
        } else if ("pelanggan".equalsIgnoreCase(role)) {
            Pelanggan pl = new Pelanggan();
            pl.setAlamat(rs.getString("alamat"));
            boolean setuju = rs.getBoolean("setuju_data_pribadi");
            if (rs.wasNull()) {
                setuju = true;
            }
            pl.setSetujuDataPribadi(setuju);
            pengguna = pl;
        } else {
            throw new SQLException("Role pengguna tidak dikenali: " + role);
        }

        populateBaseFields(pengguna, rs);
        return pengguna;
    }

    private void populateBaseFields(Pengguna pengguna, ResultSet rs) throws SQLException {
        pengguna.setIdPengguna(rs.getInt("id_pengguna"));
        pengguna.setNama(rs.getString("nama"));
        pengguna.setUsername(rs.getString("username"));
        pengguna.setPasswordHash(rs.getString("password_hash"));
        pengguna.setNoTelp(rs.getString("no_telp"));
        pengguna.setAktif(rs.getBoolean("aktif"));

        Timestamp dibuat = rs.getTimestamp("dibuat_pada");
        if (dibuat != null) {
            pengguna.setDibuatPada(dibuat.toLocalDateTime());
        }
        Timestamp diubah = rs.getTimestamp("diubah_pada");
        if (diubah != null) {
            pengguna.setDiubahPada(diubah.toLocalDateTime());
        }
    }
}
