package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.model.DetailKeranjang;
import com.hananiafood.model.Keranjang;
import com.hananiafood.model.Menu;
import com.hananiafood.model.Pelanggan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * DAO JDBC murni untuk tabel keranjang dan detail_keranjang.
 */
public class KeranjangDAO {

    private final MenuDAO menuDAO;

    public KeranjangDAO() {
        this.menuDAO = new MenuDAO();
    }

    public Keranjang findOrCreateByPelanggan(Pelanggan pelanggan) {
        if (pelanggan == null || pelanggan.getIdPengguna() <= 0) {
            throw new IllegalArgumentException("Pelanggan tidak valid.");
        }

        int idKeranjang = findOrInsertKeranjangId(pelanggan.getIdPengguna());
        Keranjang keranjang = new Keranjang(idKeranjang, pelanggan);

        String sql = "SELECT id_detail_keranjang, id_menu, jumlah "
                + "FROM detail_keranjang WHERE id_keranjang = ? ORDER BY id_detail_keranjang ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKeranjang);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idDetail = rs.getInt("id_detail_keranjang");
                    int idMenu = rs.getInt("id_menu");
                    int jumlah = rs.getInt("jumlah");
                    Optional<Menu> menuOpt = menuDAO.findById(idMenu);
                    if (menuOpt.isPresent()) {
                        keranjang.addLoadedItem(new DetailKeranjang(idDetail, menuOpt.get(), jumlah));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat isi keranjang: " + e.getMessage(), e);
        }

        pelanggan.setKeranjang(keranjang);
        return keranjang;
    }

    public int countTotalQtyByPelanggan(int idPelanggan) {
        if (idPelanggan <= 0) {
            return 0;
        }
        String sql = "SELECT COALESCE(SUM(dk.jumlah), 0) AS total_qty "
                + "FROM keranjang k "
                + "LEFT JOIN detail_keranjang dk ON dk.id_keranjang = k.id_keranjang "
                + "WHERE k.id_pelanggan = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPelanggan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total_qty");
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghitung jumlah item keranjang: " + e.getMessage(), e);
        }
    }

    public void upsertItem(int idKeranjang, int idMenu, int jumlahBaru) {
        if (idKeranjang <= 0 || idMenu <= 0 || jumlahBaru < 1) {
            throw new IllegalArgumentException("Parameter upsert item keranjang tidak valid.");
        }
        String sql = "INSERT INTO detail_keranjang (id_keranjang, id_menu, jumlah) "
                + "VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE jumlah = VALUES(jumlah)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKeranjang);
            ps.setInt(2, idMenu);
            ps.setInt(3, jumlahBaru);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan item keranjang: " + e.getMessage(), e);
        }
    }

    public void deleteItem(int idKeranjang, int idMenu) {
        if (idKeranjang <= 0 || idMenu <= 0) {
            return;
        }
        String sql = "DELETE FROM detail_keranjang WHERE id_keranjang = ? AND id_menu = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKeranjang);
            ps.setInt(2, idMenu);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus item keranjang: " + e.getMessage(), e);
        }
    }

    public void clearKeranjang(int idKeranjang) {
        if (idKeranjang <= 0) {
            return;
        }
        String sql = "DELETE FROM detail_keranjang WHERE id_keranjang = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKeranjang);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengosongkan keranjang: " + e.getMessage(), e);
        }
    }

    private int findOrInsertKeranjangId(int idPelanggan) {
        String findSql = "SELECT id_keranjang FROM keranjang WHERE id_pelanggan = ?";
        String insertSql = "INSERT INTO keranjang (id_pelanggan) VALUES (?)";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(findSql)) {
                ps.setInt(1, idPelanggan);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("id_keranjang");
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, idPelanggan);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }
            throw new SQLException("Gagal membuat keranjang baru untuk pelanggan ID " + idPelanggan);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mencari atau membuat keranjang: " + e.getMessage(), e);
        }
    }
}
