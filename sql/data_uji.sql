-- Data uji Sinar Mart sesuai data dari guru.
-- Jalankan SETELAH struktur 10 tabel dibuat dan SEBELUM trigger/procedure
-- dibuat, agar stok tidak ikut terpotong oleh trigger detail transaksi.
-- Nama basis data guru adalah `sinar_mart`; aplikasi desktop memakai
-- `db_sinar_mart`, jadi baris USE di bawah disesuaikan.

USE db_sinar_mart;

INSERT INTO pengguna (id, nama, username, password_hash, peran) VALUES
 (1, 'Pemilik', 'pemilik', SHA2('uji12345', 256), 'pemilik'),
 (2, 'Rina', 'rina', SHA2('uji12345', 256), 'kasir'),
 (3, 'Admin Gudang', 'admin_gudang', SHA2('uji12345', 256), 'admin_gudang');

INSERT INTO barang (kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum) VALUES
 ('B001', 'Beras 5 kg', 'Sembako', 'kantong', 62000, 68000, 40, 10),
 ('B002', 'Minyak 1 L', 'Sembako', 'botol', 16000, 18000, 60, 15),
 ('B003', 'Teh Botol', 'Minuman', 'botol', 3800, 5000, 120, 24),
 ('B004', 'Air Mineral 600 ml', 'Minuman', 'botol', 2000, 3000, 10, 24),
 ('B005', 'Gula 1 kg', 'Sembako', 'kantong', 14000, 16000, 8, 12);

INSERT INTO pemasok (id, nama, kontak) VALUES
 (1, 'CV Tirta Makmur', '0812-0000-0001');

INSERT INTO penerimaan (id, no_faktur, pemasok_id, tanggal, status_verifikasi,
        status_bayar, jatuh_tempo, dibuat_oleh, diverifikasi_oleh) VALUES
 (1, 'FKT-20261205-001', 1, '2026-12-05', 'menunggu', 'utang',
  '2026-12-19', 3, NULL);

INSERT INTO detail_penerimaan (id, penerimaan_id, kode_barang, jumlah_faktur,
        jumlah_baik, jumlah_rusak, catatan) VALUES
 (1, 1, 'B004', 24, 22, 2, '2 botol penyok');

INSERT INTO shift (id, kasir_id, waktu_buka, waktu_tutup, modal_awal,
        uang_fisik, selisih, terkunci, catatan_klarifikasi) VALUES
 (1, 2, '2026-12-05 07:00:00', NULL, 200000, NULL, NULL, 0,
  'Catatan laci: "ambil Rp5.000" tanpa waktu, tujuan, dan persetujuan pemilik');

INSERT INTO transaksi (id, no_transaksi, kunci_idempoten, shift_id, waktu,
        subtotal, diskon, total, metode_bayar, nominal_bayar, kembalian,
        status) VALUES
 (1, 'TRX-20261205-0007', 'KUNCI-RINA-0007', 1, '2026-12-05 09:41:00',
  119000, 5950, 113050, 'tunai', 120000, 6950, 'lunas'),
 (2, 'TRX-20261205-0008', NULL, 1, '2026-12-05 09:42:00',
  119000, 5950, 113050, 'tunai', 120000, 6950, 'lunas');

INSERT INTO detail_transaksi (transaksi_id, kode_barang, jumlah, harga_satuan,
        harga_beli) VALUES
 (1, 'B001', 1, 68000, 62000), (1, 'B002', 2, 18000, 16000),
 (1, 'B003', 3, 5000, 3800),
 (2, 'B001', 1, 68000, 62000), (2, 'B002', 2, 18000, 16000),
 (2, 'B003', 3, 5000, 3800);

INSERT INTO retur (id, no_retur, transaksi_id, kode_barang, jumlah, alasan,
        tindakan, layak_jual, status, disetujui_oleh) VALUES
 (1, 'RTR-20261206-0001', 1, 'B003', 1, 'Botol bocor', 'uang_kembali',
  0, 'menunggu', NULL);
