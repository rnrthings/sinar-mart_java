-- Perubahan P1: nomor referensi transaksi dan tabel permintaan harga.
-- Aman dijalankan berulang.

USE db_sinar_mart;

ALTER TABLE transaksi
    ADD COLUMN IF NOT EXISTS nomor_referensi VARCHAR(100) DEFAULT NULL
    AFTER referensi;

CREATE TABLE IF NOT EXISTS permintaan_harga (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    kode_barang VARCHAR(30) NOT NULL,
    harga_beli DECIMAL(15, 2) NOT NULL,
    harga_jual_lama DECIMAL(15, 2) NOT NULL,
    harga_jual_baru DECIMAL(15, 2) NOT NULL,
    diajukan_oleh BIGINT UNSIGNED NOT NULL,
    alasan VARCHAR(255) DEFAULT NULL,
    status ENUM('menunggu', 'disetujui', 'ditolak')
        NOT NULL DEFAULT 'menunggu',
    disetujui_oleh BIGINT UNSIGNED DEFAULT NULL,
    dibuat_pada DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ph_barang FOREIGN KEY (kode_barang)
        REFERENCES barang (kode),
    CONSTRAINT fk_ph_diajukan FOREIGN KEY (diajukan_oleh)
        REFERENCES pengguna (id),
    CONSTRAINT fk_ph_disetujui FOREIGN KEY (disetujui_oleh)
        REFERENCES pengguna (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
