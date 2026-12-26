package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.KategoriMenu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO JDBC murni untuk tabel kategori_menu.
 */
public class KategoriMenuDAO implements BaseDAO<KategoriMenu, Integer> {

    @Override
    public Optional<KategoriMenu> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = "SELECT id_kategori, nama_kategori FROM kategori_menu WHERE id_kategori = ?";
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
            throw new RuntimeException("Gagal mengambil kategori menu berdasarkan ID: " + e.getMessage(), e);
        }
    }

    public Optional<KategoriMenu> findByNama(String nama) {
        if (nama == null || nama.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT id_kategori, nama_kategori FROM kategori_menu WHERE LOWER(nama_kategori) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nama.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil kategori menu berdasarkan nama: " + e.getMessage(), e);
        }
    }

    @Override
    public List<KategoriMenu> findAll() {
        List<KategoriMenu> hasil = new ArrayList<>();
        String sql = "SELECT id_kategori, nama_kategori FROM kategori_menu ORDER BY id_kategori ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(mapRow(rs));
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil daftar kategori menu: " + e.getMessage(), e);
        }
    }

    @Override
    public Integer save(KategoriMenu entity) {
        if (entity == null) {
            throw new IllegalArgumentException("KategoriMenu tidak boleh null.");
        }
        String sql = "INSERT INTO kategori_menu (nama_kategori) VALUES (?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, entity.getNamaKategori());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    entity.setIdKategori(id);
                    return id;
                }
            }
            throw new SQLException("Gagal mendapatkan ID kategori menu baru.");
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new HananiaBusinessException("Nama kategori '" + entity.getNamaKategori() + "' sudah ada.", e);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan kategori menu: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(KategoriMenu entity) {
        if (entity == null || entity.getIdKategori() <= 0) {
            return false;
        }
        String sql = "UPDATE kategori_menu SET nama_kategori = ? WHERE id_kategori = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, entity.getNamaKategori());
            ps.setInt(2, entity.getIdKategori());
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new HananiaBusinessException("Nama kategori '" + entity.getNamaKategori() + "' sudah digunakan.", e);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui kategori menu: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM kategori_menu WHERE id_kategori = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new HananiaBusinessException("Kategori tidak dapat dihapus karena masih digunakan oleh menu.", e);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus kategori menu: " + e.getMessage(), e);
        }
    }

    private KategoriMenu mapRow(ResultSet rs) throws SQLException {
        return new KategoriMenu(
                rs.getInt("id_kategori"),
                rs.getString("nama_kategori")
        );
    }
}
