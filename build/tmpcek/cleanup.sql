USE db_sinar_mart;

-- Izinkan penghapusan transaksi (trigger melarangnya)
DROP TRIGGER IF EXISTS tg_transaksi_bd;

-- Hapus detail transaksi uji
DELETE FROM detail_transaksi
WHERE transaksi_id IN (
    SELECT id FROM transaksi
    WHERE no_transaksi IN ('TRX-UJI-DB-001','TRX-20261204-0001','TRX-20261204-0002','TRX-20261204-0003')
);

-- Hapus transaksi uji
DELETE FROM transaksi
WHERE no_transaksi IN ('TRX-UJI-DB-001','TRX-20261204-0001','TRX-20261204-0002','TRX-20261204-0003');

-- Hapus shift uji yang tidak direferensikan transaksi lain
-- (shift 6 masih direferensikan 7 transaksi lama, dibiarkan)
DELETE FROM shift WHERE id BETWEEN 7 AND 10;

-- Kembalikan stok ke nilai sebelum pengujian
UPDATE barang SET stok = 27 WHERE kode = 'B001';
UPDATE barang SET stok = 55 WHERE kode = 'B002';

-- Pulihkan trigger
DELIMITER $$
CREATE TRIGGER tg_transaksi_bd BEFORE DELETE ON transaksi FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Transaksi tidak boleh dihapus';
END$$
DELIMITER ;
