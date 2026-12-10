-- Skema pendukung P2 (pengadaan) dan verifikasi penerimaan.
-- Aman dijalankan berulang.

CREATE TABLE IF NOT EXISTS pesanan_pembelian (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    no_po VARCHAR(50) NOT NULL UNIQUE,
    pemasok_id BIGINT UNSIGNED NOT NULL,
    status ENUM('menunggu_penerimaan', 'diterima')
        NOT NULL DEFAULT 'menunggu_penerimaan',
    dibuat_oleh BIGINT UNSIGNED NOT NULL,
    dibuat_pada DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_po_pemasok FOREIGN KEY (pemasok_id) REFERENCES pemasok (id),
    CONSTRAINT fk_po_pengguna FOREIGN KEY (dibuat_oleh) REFERENCES pengguna (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS detail_pesanan (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    pesanan_id BIGINT UNSIGNED NOT NULL,
    kode_barang VARCHAR(30) NOT NULL,
    jumlah INT NOT NULL,
    UNIQUE KEY uq_detail_pesanan (pesanan_id, kode_barang),
    CONSTRAINT fk_dp_pesanan FOREIGN KEY (pesanan_id)
        REFERENCES pesanan_pembelian (id),
    CONSTRAINT fk_dp_barang FOREIGN KEY (kode_barang)
        REFERENCES barang (kode)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pembayaran_pengadaan (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    penerimaan_id BIGINT UNSIGNED NOT NULL,
    metode ENUM('tunai', 'utang') NOT NULL,
    jumlah DECIMAL(15, 2) NOT NULL,
    jatuh_tempo DATE DEFAULT NULL,
    status ENUM('belum_lunas', 'lunas') NOT NULL DEFAULT 'belum_lunas',
    dibayar_pada DATETIME DEFAULT NULL,
    dicatat_oleh BIGINT UNSIGNED NOT NULL,
    CONSTRAINT fk_bp_penerimaan FOREIGN KEY (penerimaan_id)
        REFERENCES penerimaan (id),
    CONSTRAINT fk_bp_pengguna FOREIGN KEY (dicatat_oleh) REFERENCES pengguna (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

ALTER TABLE penerimaan
    ADD COLUMN IF NOT EXISTS pesanan_id BIGINT UNSIGNED DEFAULT NULL;

ALTER TABLE detail_penerimaan
    ADD COLUMN IF NOT EXISTS klaim_pemasok TINYINT(1) NOT NULL DEFAULT 0;

