package com.hananiafood.dao;

import com.hananiafood.config.DBConnection;
import com.hananiafood.exception.HananiaBusinessException;
import com.hananiafood.model.KategoriMenu;
import com.hananiafood.model.Menu;
import com.hananiafood.model.MenuSatuan;
import com.hananiafood.model.PaketCatering;
import com.hananiafood.model.PaketCateringItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * DAO JDBC murni untuk tabel menu, menu_satuan, paket_catering, dan paket_catering_item.
 * Mendukung pemetaan polimorfik ke MenuSatuan maupun PaketCatering lengkap dengan komponennya.
 */
public class MenuDAO implements BaseDAO<Menu, Integer> {

    private static final String BASE_SELECT =
            "SELECT m.id_menu, m.id_kategori, k.nama_kategori, m.jenis_menu, m.nama, m.deskripsi, "
                    + "m.harga_dasar, m.foto_path, m.tersedia, m.dibuat_pada, m.diubah_pada, "
                    + "ms.satuan, ms.stok, "
                    + "pc.diskon_persen, pc.minimal_porsi "
                    + "FROM menu m "
                    + "JOIN kategori_menu k ON k.id_kategori = m.id_kategori "
                    + "LEFT JOIN menu_satuan ms ON ms.id_menu = m.id_menu "
                    + "LEFT JOIN paket_catering pc ON pc.id_menu = m.id_menu ";

    @Override
    public Optional<Menu> findById(Integer id) {
        if (id == null || id <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE m.id_menu = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Menu menu = mapMenuRow(rs);
                    if (menu instanceof PaketCatering) {
                        Map<Integer, PaketCatering> map = new LinkedHashMap<>();
                        map.put(menu.getIdMenu(), (PaketCatering) menu);
                        loadKomponenPaket(conn, map);
                    }
                    return Optional.of(menu);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil menu berdasarkan ID: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Menu> findAll() {
        return searchAndFilter(null, null, false);
    }

    public List<Menu> findAllTersedia() {
        return searchAndFilter(null, null, true);
    }

    public List<Menu> searchAndFilter(String keyword, Integer idKategori, boolean hanyaTersedia) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (hanyaTersedia) {
            sql.append("AND m.tersedia = 1 ");
        }
        if (idKategori != null && idKategori > 0) {
            sql.append("AND m.id_kategori = ? ");
            params.add(idKategori);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(m.nama) LIKE ? OR LOWER(COALESCE(m.deskripsi, '')) LIKE ? OR LOWER(k.nama_kategori) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY m.id_menu ASC");

        List<Menu> hasil = new ArrayList<>();
        Map<Integer, PaketCatering> paketMap = new LinkedHashMap<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Menu menu = mapMenuRow(rs);
                    hasil.add(menu);
                    if (menu instanceof PaketCatering) {
                        paketMap.put(menu.getIdMenu(), (PaketCatering) menu);
                    }
                }
            }
            if (!paketMap.isEmpty()) {
                loadKomponenPaket(conn, paketMap);
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar menu: " + e.getMessage(), e);
        }
    }

    public List<MenuSatuan> findAllMenuSatuan() {
        List<MenuSatuan> hasil = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE m.jenis_menu = 'satuan' ORDER BY m.id_kategori ASC, m.nama ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Menu m = mapMenuRow(rs);
                if (m instanceof MenuSatuan) {
                    hasil.add((MenuSatuan) m);
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar menu satuan: " + e.getMessage(), e);
        }
    }

    public boolean existsByNama(String nama, Integer excludeId) {
        if (nama == null || nama.isBlank()) {
            return false;
        }
        String sql = excludeId != null && excludeId > 0
                ? "SELECT 1 FROM menu WHERE LOWER(nama) = LOWER(?) AND id_menu <> ? LIMIT 1"
                : "SELECT 1 FROM menu WHERE LOWER(nama) = LOWER(?) LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nama.trim());
            if (excludeId != null && excludeId > 0) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memeriksa keunikan nama menu: " + e.getMessage(), e);
        }
    }

    @Override
    public Integer save(Menu entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        if (entity.getKategori() == null || entity.getKategori().getIdKategori() <= 0) {
            throw new IllegalArgumentException("Kategori menu wajib valid.");
        }

        String insertMenuSql =
                "INSERT INTO menu (id_kategori, jenis_menu, nama, deskripsi, harga_dasar, foto_path, tersedia) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int newId;
            try (PreparedStatement ps = conn.prepareStatement(insertMenuSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, entity.getKategori().getIdKategori());
                ps.setString(2, entity instanceof PaketCatering ? "paket" : "satuan");
                ps.setString(3, entity.getNama());
                if (entity.getDeskripsi() == null || entity.getDeskripsi().isEmpty()) {
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setString(4, entity.getDeskripsi());
                }
                ps.setDouble(5, entity instanceof PaketCatering ? 0.0 : entity.getHargaDasar());
                if (entity.getFotoPath() == null || entity.getFotoPath().isEmpty()) {
                    ps.setNull(6, Types.VARCHAR);
                } else {
                    ps.setString(6, entity.getFotoPath());
                }
                ps.setBoolean(7, entity.isTersedia());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Gagal mendapatkan ID menu baru.");
                    }
                    newId = keys.getInt(1);
                }
            }
            entity.setIdMenu(newId);

            if (entity instanceof MenuSatuan) {
                MenuSatuan ms = (MenuSatuan) entity;
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO menu_satuan (id_menu, satuan, stok) VALUES (?, ?, ?)")) {
                    ps.setInt(1, newId);
                    ps.setString(2, ms.getSatuan());
                    ps.setInt(3, ms.getStok());
                    ps.executeUpdate();
                }
            } else if (entity instanceof PaketCatering) {
                PaketCatering pc = (PaketCatering) entity;
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO paket_catering (id_menu, diskon_persen, minimal_porsi) VALUES (?, ?, ?)")) {
                    ps.setInt(1, newId);
                    ps.setDouble(2, pc.getDiskonPersen());
                    ps.setInt(3, pc.getMinimalPorsi());
                    ps.executeUpdate();
                }
                insertKomponenPaket(conn, newId, pc.getKomponenPaket());
            }

            conn.commit();
            return newId;
        } catch (SQLIntegrityConstraintViolationException e) {
            rollbackQuietly(conn);
            throw new HananiaBusinessException("Nama menu '" + entity.getNama() + "' sudah digunakan atau relasi tidak valid.", e);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal menyimpan menu: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    @Override
    public boolean update(Menu entity) {
        if (entity == null || entity.getIdMenu() <= 0) {
            return false;
        }
        if (entity.getKategori() == null || entity.getKategori().getIdKategori() <= 0) {
            throw new IllegalArgumentException("Kategori menu wajib valid.");
        }

        String updateMenuSql =
                "UPDATE menu SET id_kategori = ?, nama = ?, deskripsi = ?, harga_dasar = ?, foto_path = ?, tersedia = ? "
                        + "WHERE id_menu = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int affected;
            try (PreparedStatement ps = conn.prepareStatement(updateMenuSql)) {
                ps.setInt(1, entity.getKategori().getIdKategori());
                ps.setString(2, entity.getNama());
                if (entity.getDeskripsi() == null || entity.getDeskripsi().isEmpty()) {
                    ps.setNull(3, Types.VARCHAR);
                } else {
                    ps.setString(3, entity.getDeskripsi());
                }
                ps.setDouble(4, entity instanceof PaketCatering ? 0.0 : entity.getHargaDasar());
                if (entity.getFotoPath() == null || entity.getFotoPath().isEmpty()) {
                    ps.setNull(5, Types.VARCHAR);
                } else {
                    ps.setString(5, entity.getFotoPath());
                }
                ps.setBoolean(6, entity.isTersedia());
                ps.setInt(7, entity.getIdMenu());
                affected = ps.executeUpdate();
            }
            if (affected == 0) {
                conn.rollback();
                return false;
            }

            if (entity instanceof MenuSatuan) {
                MenuSatuan ms = (MenuSatuan) entity;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE menu_satuan SET satuan = ?, stok = ? WHERE id_menu = ?")) {
                    ps.setString(1, ms.getSatuan());
                    ps.setInt(2, ms.getStok());
                    ps.setInt(3, ms.getIdMenu());
                    ps.executeUpdate();
                }
            } else if (entity instanceof PaketCatering) {
                PaketCatering pc = (PaketCatering) entity;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE paket_catering SET diskon_persen = ?, minimal_porsi = ? WHERE id_menu = ?")) {
                    ps.setDouble(1, pc.getDiskonPersen());
                    ps.setInt(2, pc.getMinimalPorsi());
                    ps.setInt(3, pc.getIdMenu());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM paket_catering_item WHERE id_paket = ?")) {
                    ps.setInt(1, pc.getIdMenu());
                    ps.executeUpdate();
                }
                insertKomponenPaket(conn, pc.getIdMenu(), pc.getKomponenPaket());
            }

            conn.commit();
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            rollbackQuietly(conn);
            throw new HananiaBusinessException("Gagal memperbarui menu karena duplikasi nama atau relasi data.", e);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new RuntimeException("Gagal memperbarui menu: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    public boolean updateTersedia(int idMenu, boolean tersedia) {
        String sql = "UPDATE menu SET tersedia = ? WHERE id_menu = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, tersedia);
            ps.setInt(2, idMenu);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui status ketersediaan menu: " + e.getMessage(), e);
        }
    }

    /**
     * Memperbarui stok menu satuan dalam koneksi transaksi pemanggil (delta boleh positif atau negatif).
     */
    public boolean updateStok(Connection conn, int idMenuSatuan, int delta) throws SQLException {
        if (conn == null) {
            throw new IllegalArgumentException("Koneksi transaksi tidak boleh null.");
        }
        String sql = delta < 0
                ? "UPDATE menu_satuan SET stok = stok + ? WHERE id_menu = ? AND stok + ? >= 0"
                : "UPDATE menu_satuan SET stok = stok + ? WHERE id_menu = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, idMenuSatuan);
            if (delta < 0) {
                ps.setInt(3, delta);
            }
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null || id <= 0) {
            return false;
        }
        String sql = "DELETE FROM menu WHERE id_menu = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new HananiaBusinessException(
                    "Menu tidak dapat dihapus karena masih digunakan sebagai komponen paket atau tercatat pada pesanan.", e
            );
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState()) || e.getErrorCode() == 1451) {
                throw new HananiaBusinessException(
                        "Menu tidak dapat dihapus karena masih digunakan sebagai komponen paket atau tercatat pada pesanan.", e
                );
            }
            throw new RuntimeException("Gagal menghapus menu: " + e.getMessage(), e);
        }
    }

    private void insertKomponenPaket(Connection conn, int idPaket, List<PaketCateringItem> komponen) throws SQLException {
        if (komponen == null || komponen.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO paket_catering_item (id_paket, id_menu_satuan, jumlah_komponen) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (PaketCateringItem item : komponen) {
                ps.setInt(1, idPaket);
                ps.setInt(2, item.getMenuSatuan().getIdMenu());
                ps.setInt(3, item.getJumlahKomponen());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void loadKomponenPaket(Connection conn, Map<Integer, PaketCatering> paketMap) throws SQLException {
        if (paketMap.isEmpty()) {
            return;
        }
        StringJoiner placeholders = new StringJoiner(", ");
        for (int i = 0; i < paketMap.size(); i++) {
            placeholders.add("?");
        }
        String sql =
                "SELECT pci.id_paket, pci.jumlah_komponen, "
                        + "m.id_menu, m.id_kategori, k.nama_kategori, m.nama, m.deskripsi, "
                        + "m.harga_dasar, m.foto_path, m.tersedia, m.dibuat_pada, m.diubah_pada, "
                        + "ms.satuan, ms.stok "
                        + "FROM paket_catering_item pci "
                        + "JOIN menu_satuan ms ON ms.id_menu = pci.id_menu_satuan "
                        + "JOIN menu m ON m.id_menu = ms.id_menu "
                        + "JOIN kategori_menu k ON k.id_kategori = m.id_kategori "
                        + "WHERE pci.id_paket IN (" + placeholders + ") "
                        + "ORDER BY pci.id_paket ASC, pci.id_menu_satuan ASC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Integer idPaket : paketMap.keySet()) {
                ps.setInt(idx++, idPaket);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idPaket = rs.getInt("id_paket");
                    PaketCatering paket = paketMap.get(idPaket);
                    if (paket == null) {
                        continue;
                    }
                    KategoriMenu kat = new KategoriMenu(rs.getInt("id_kategori"), rs.getString("nama_kategori"));
                    MenuSatuan ms = new MenuSatuan(
                            rs.getInt("id_menu"),
                            rs.getString("nama"),
                            rs.getString("deskripsi"),
                            rs.getDouble("harga_dasar"),
                            rs.getBoolean("tersedia"),
                            kat,
                            rs.getString("foto_path"),
                            rs.getString("satuan"),
                            rs.getInt("stok")
                    );
                    applyTimestamps(rs, ms);
                    paket.tambahMenu(ms, rs.getInt("jumlah_komponen"));
                }
            }
        }
    }

    private Menu mapMenuRow(ResultSet rs) throws SQLException {
        KategoriMenu kategori = new KategoriMenu(rs.getInt("id_kategori"), rs.getString("nama_kategori"));
        String jenis = rs.getString("jenis_menu");
        Menu menu;
        if ("paket".equalsIgnoreCase(jenis)) {
            double diskon = rs.getDouble("diskon_persen");
            int minPorsi = rs.getInt("minimal_porsi");
            if (minPorsi < 1) {
                minPorsi = 1;
            }
            menu = new PaketCatering(
                    rs.getInt("id_menu"),
                    rs.getString("nama"),
                    rs.getString("deskripsi"),
                    rs.getDouble("harga_dasar"),
                    rs.getBoolean("tersedia"),
                    kategori,
                    rs.getString("foto_path"),
                    diskon,
                    minPorsi
            );
        } else {
            String satuan = rs.getString("satuan");
            int stok = rs.getInt("stok");
            menu = new MenuSatuan(
                    rs.getInt("id_menu"),
                    rs.getString("nama"),
                    rs.getString("deskripsi"),
                    rs.getDouble("harga_dasar"),
                    rs.getBoolean("tersedia"),
                    kategori,
                    rs.getString("foto_path"),
                    satuan == null ? "box" : satuan,
                    Math.max(0, stok)
            );
        }
        applyTimestamps(rs, menu);
        return menu;
    }

    private void applyTimestamps(ResultSet rs, Menu menu) throws SQLException {
        Timestamp dibuat = rs.getTimestamp("dibuat_pada");
        Timestamp diubah = rs.getTimestamp("diubah_pada");
        if (dibuat != null) {
            menu.setDibuatPada(dibuat.toLocalDateTime());
        }
        if (diubah != null) {
            menu.setDiubahPada(diubah.toLocalDateTime());
        }
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Abaikan error tambahan saat rollback.
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {
                // Abaikan error tambahan saat menutup koneksi.
            }
        }
    }
}
