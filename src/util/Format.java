package util;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Pembantu format angka rupiah dan tanggal transaksi.
 */
public final class Format {

    private Format() {
    }

    /** Angka tanpa "Rp", contoh: 113.050 */
    public static String angka(double nominal) {

        NumberFormat format = NumberFormat.getNumberInstance(
            Locale.forLanguageTag("id-ID")
        );

        format.setMaximumFractionDigits(0);
        format.setMinimumFractionDigits(0);

        return format.format(nominal);
    }

    /** Angka dengan "Rp", contoh: Rp 113.050 */
    public static String rupiah(double nominal) {
        return "Rp " + angka(nominal);
    }
}
