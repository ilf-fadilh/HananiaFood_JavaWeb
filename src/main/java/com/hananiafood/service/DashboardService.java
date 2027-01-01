package com.hananiafood.service;

import com.hananiafood.dao.LaporanDAO;
import com.hananiafood.model.DashboardRingkasan;

/**
 * Layanan ringkasan KPI dan antrean operasional untuk dashboard administrator.
 */
public class DashboardService {

    private final LaporanDAO laporanDAO;

    public DashboardService() {
        this.laporanDAO = new LaporanDAO();
    }

    public DashboardRingkasan getRingkasanAdmin() {
        return laporanDAO.getDashboardRingkasan();
    }

    public int[] getSidebarAntrean() {
        return laporanDAO.getAdminSidebarCounts();
    }
}
