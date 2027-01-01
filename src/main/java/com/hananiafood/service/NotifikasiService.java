package com.hananiafood.service;

import com.hananiafood.dao.NotifikasiDAO;
import com.hananiafood.dao.PenggunaDAO;
import com.hananiafood.model.Admin;
import com.hananiafood.model.Notifiable;
import com.hananiafood.model.Notifikasi;

import java.util.List;

/**
 * Layanan bisnis untuk pengiriman, pembacaan, dan penandaan notifikasi in-app.
 * Mendukung pemanggilan best-effort agar tidak menggagalkan transaksi utama.
 */
public class NotifikasiService {

    private final NotifikasiDAO notifikasiDAO;
    private final PenggunaDAO penggunaDAO;

    public NotifikasiService() {
        this.notifikasiDAO = new NotifikasiDAO();
        this.penggunaDAO = new PenggunaDAO();
    }

    public Notifikasi kirimNotifikasi(Notifiable penerima, String judul, String pesan,
                                      String kategori, String tautan) {
        if (penerima == null || penerima.getIdPengguna() <= 0) {
            return null;
        }
        return kirimNotifikasi(penerima.getIdPengguna(), judul, pesan, kategori, tautan);
    }

    public Notifikasi kirimNotifikasi(int idPengguna, String judul, String pesan,
                                      String kategori, String tautan) {
        if (idPengguna <= 0) {
            return null;
        }
        Notifikasi notifikasi = new Notifikasi(idPengguna, judul, pesan, kategori, tautan);
        notifikasiDAO.save(notifikasi);
        return notifikasi;
    }

    public void kirimKeSemuaAdmin(String judul, String pesan, String kategori, String tautan) {
        List<Admin> admins = penggunaDAO.findAllAdminAktif();
        for (Admin admin : admins) {
            kirimNotifikasi(admin, judul, pesan, kategori, tautan);
        }
    }

    public void kirimAman(int idPengguna, String judul, String pesan, String kategori, String tautan) {
        try {
            kirimNotifikasi(idPengguna, judul, pesan, kategori, tautan);
        } catch (RuntimeException ignored) {
            // Best-effort: kegagalan notifikasi tidak membatalkan transaksi bisnis utama.
        }
    }

    public void kirimKeSemuaAdminAman(String judul, String pesan, String kategori, String tautan) {
        try {
            kirimKeSemuaAdmin(judul, pesan, kategori, tautan);
        } catch (RuntimeException ignored) {
            // Best-effort: kegagalan notifikasi tidak membatalkan transaksi bisnis utama.
        }
    }

    public List<Notifikasi> daftarNotifikasi(int idPengguna, int limit) {
        return notifikasiDAO.findByPengguna(idPengguna, limit);
    }

    public int hitungBelumDibaca(int idPengguna) {
        return notifikasiDAO.countUnreadByPengguna(idPengguna);
    }

    /**
     * Menandai satu notifikasi sebagai dibaca hanya jika dimiliki oleh idPengguna terkait.
     */
    public boolean tandaiDibaca(int idNotifikasi, int idPengguna) {
        return notifikasiDAO.markAsRead(idNotifikasi, idPengguna);
    }

    public int tandaiSemuaDibaca(int idPengguna) {
        return notifikasiDAO.markAllAsRead(idPengguna);
    }
}
