package com.sewabayi.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AturanTest {

    @Test
    public void rentangBertabrakanTanpaHariKembali() {
        assertTrue(Aturan.bertabrakan("2026-12-01", "2026-12-04", "2026-12-03", "2026-12-06"));
        // Barang kembali tgl 4, pesanan lain mulai tgl 4: tidak bertabrakan.
        assertFalse(Aturan.bertabrakan("2026-12-01", "2026-12-04", "2026-12-04", "2026-12-06"));
    }

    @Test
    public void stokDihitungPerTanggal() {
        // Total 3 unit; 2 unit dipakai 1-4 Des.
        String[] m = {"2026-12-01"};
        String[] k = {"2026-12-04"};
        int[] j = {2};
        assertEquals(1, Aturan.tersedia(3, "2026-12-02", "2026-12-03", m, k, j));
        assertEquals(3, Aturan.tersedia(3, "2026-12-04", "2026-12-06", m, k, j));
        // Rentang yang menyentuh hari terpakai hanya punya sisa 1 unit.
        assertEquals(1, Aturan.tersedia(3, "2026-12-03", "2026-12-08", m, k, j));
    }

    @Test
    public void pemakaianTidakDijumlahBilaTidakBersamaan() {
        // Dua pemesanan 1 unit berurutan, bukan bersamaan: puncak tetap 1.
        String[] m = {"2026-12-01", "2026-12-03"};
        String[] k = {"2026-12-03", "2026-12-05"};
        int[] j = {1, 1};
        assertEquals(1, Aturan.puncakPemakaian("2026-12-01", "2026-12-05", m, k, j));
        assertEquals(1, Aturan.tersedia(2, "2026-12-01", "2026-12-05", m, k, j));
    }

    @Test
    public void dendaKeterlambatan() {
        assertEquals(0, Aturan.hariTelat("2026-12-04", "2026-12-04"));
        assertEquals(0, Aturan.hariTelat("2026-12-04", "2026-12-02"));
        assertEquals(3, Aturan.hariTelat("2026-12-04", "2026-12-07"));
        // 20% x tarif harian 50.000 x 3 hari
        assertEquals(30000, Aturan.dendaTelat(50000, 3));
        assertEquals(0, Aturan.dendaTelat(50000, 0));
    }

    @Test
    public void validasiNomorHp() {
        assertTrue(Aturan.nomorHpValid("0812-3456-7890"));
        assertTrue(Aturan.nomorHpValid("+62 812 3456 7890"));
        assertFalse(Aturan.nomorHpValid("12345"));
        assertFalse(Aturan.nomorHpValid("08123abc789"));
        assertFalse(Aturan.nomorHpValid(""));
    }

    @Test
    public void kataSandiBersaltDanKompatibelHashLama() {
        String h1 = Aturan.hashSandi("rahasia1");
        String h2 = Aturan.hashSandi("rahasia1");
        assertFalse(h1.equals(h2)); // salt berbeda
        assertTrue(Aturan.cocokSandi("rahasia1", h1));
        assertFalse(Aturan.cocokSandi("salah", h1));
        assertFalse(Aturan.perluUpgrade(h1));

        // SHA-256 tanpa salt dari "admin123" (hash lama di database v1-v4)
        String lama = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        assertTrue(Aturan.perluUpgrade(lama));
        assertTrue(Aturan.cocokSandi("admin123", lama));
        assertFalse(Aturan.cocokSandi("admin124", lama));
    }
}
