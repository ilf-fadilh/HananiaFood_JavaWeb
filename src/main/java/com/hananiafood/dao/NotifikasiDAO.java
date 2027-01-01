package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.model.Notifikasi;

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
 * DAO JDBC murni untuk tabel notifikasi_in_app.
 */
public class NotifikasiDAO implements BaseDAO<Notifikasi, Integer> {

    private static final String BASE_SELECT =
            "SELECT id_notifikasi, id_pengguna, judul, pesan, tautan, kategori, dibaca, dibuat_pada "
                    + "FROM notifikasi_in_app ";

    @Override
    public Optional<Notifikasi> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE id_notifikasi = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil notifikasi berdasarkan ID: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Notifikasi> findAll() {
        String sql = BASE_SELECT + "ORDER BY dibuat_pada DESC, id_notifikasi DESC";
        List<Notifikasi> hasil = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(mapRow(rs));
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat seluruh notifikasi: " + e.getMessage(), e);
        }
    }

    public List<Notifikasi> findByPengguna(int idPengguna, int limit) {
        List<Notifikasi> hasil = new ArrayList<>();
        if (idPengguna <= 0) {
            return hasil;
        }
        int safeLimit = limit <= 0 ? 15 : Math.min(limit, 100);
        String sql = BASE_SELECT + "WHERE id_pengguna = ? ORDER BY dibuat_pada DESC, id_notifikasi DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengguna);
            ps.setInt(2, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(mapRow(rs));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat notifikasi pengguna: " + e.getMessage(), e);
        }
    }

    public int countUnreadByPengguna(int idPengguna) {
        if (idPengguna <= 0) {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM notifikasi_in_app WHERE id_pengguna = ? AND dibaca = 0";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengguna);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghitung notifikasi belum dibaca: " + e.getMessage(), e);
        }
    }

    @Override
    public Integer save(Notifikasi entity) {
        try (Connection conn = DBConnection.getConnection()) {
            return saveWithConnection(conn, entity);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan notifikasi: " + e.getMessage(), e);
        }
    }

    public Integer saveWithConnection(Connection conn, Notifikasi n) throws SQLException {
        if (n == null) {
            throw new IllegalArgumentException("Notifikasi tidak boleh null.");
        }
        String sql = "INSERT INTO notifikasi_in_app (id_pengguna, judul, pesan, tautan, kategori, dibaca) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, n.getIdPengguna());
            ps.setString(2, n.getJudul());
            ps.setString(3, n.getPesan());
            if (n.getTautan() == null || n.getTautan().isBlank()) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, n.getTautan());
            }
            ps.setString(5, n.getKategori());
            ps.setBoolean(6, n.isDibaca());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    n.setIdNotifikasi(id);
                    return id;
                }
            }
            throw new SQLException("Gagal mendapatkan ID notifikasi baru.");
        }
    }

    public boolean markAsRead(int idNotifikasi, int idPengguna) {
        if (idNotifikasi <= 0 || idPengguna <= 0) {
            return false;
        }
        String sql = "UPDATE notifikasi_in_app SET dibaca = 1 WHERE id_notifikasi = ? AND id_pengguna = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idNotifikasi);
            ps.setInt(2, idPengguna);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menandai notifikasi dibaca: " + e.getMessage(), e);
        }
    }

    public int markAllAsRead(int idPengguna) {
        if (idPengguna <= 0) {
            return 0;
        }
        String sql = "UPDATE notifikasi_in_app SET dibaca = 1 WHERE id_pengguna = ? AND dibaca = 0";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengguna);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menandai semua notifikasi dibaca: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Notifikasi entity) {
        if (entity == null || entity.getIdNotifikasi() <= 0) {
            return false;
        }
        String sql = "UPDATE notifikasi_in_app SET judul = ?, pesan = ?, tautan = ?, kategori = ?, dibaca = ? "
                + "WHERE id_notifikasi = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, entity.getJudul());
            ps.setString(2, entity.getPesan());
            if (entity.getTautan() == null || entity.getTautan().isBlank()) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, entity.getTautan());
            }
            ps.setString(4, entity.getKategori());
            ps.setBoolean(5, entity.isDibaca());
            ps.setInt(6, entity.getIdNotifikasi());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui notifikasi: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM notifikasi_in_app WHERE id_notifikasi = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus notifikasi: " + e.getMessage(), e);
        }
    }

    private Notifikasi mapRow(ResultSet rs) throws SQLException {
        Notifikasi n = new Notifikasi();
        n.setIdNotifikasi(rs.getInt("id_notifikasi"));
        n.setIdPengguna(rs.getInt("id_pengguna"));
        n.setJudul(rs.getString("judul"));
        n.setPesan(rs.getString("pesan"));
        n.setTautan(rs.getString("tautan"));
        n.setKategori(rs.getString("kategori"));
        n.setDibaca(rs.getBoolean("dibaca"));
        Timestamp dibuat = rs.getTimestamp("dibuat_pada");
        if (dibuat != null) {
            n.setDibuatPada(dibuat.toLocalDateTime());
        }
        return n;
    }
}
