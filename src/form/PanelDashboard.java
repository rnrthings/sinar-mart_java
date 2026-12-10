package form;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Kerangka dashboard: papan menu di kiri (dengan kotak pencarian) dan
 * daftar tab modul di tengah. Satu modul = satu tab dan satu entri papan
 * menu, dengan label dan urutan yang sama.
 */
class PanelDashboard extends JPanel {

    private static final int LEBAR_PAPAN = 230;

    private final JTabbedPane tabTampilan = new JTabbedPane();
    private final DefaultListModel<String> modelMenu =
        new DefaultListModel<>();
    /** Isi yang tampil di daftar; disamarkan saat pencarian. */
    private final DefaultListModel<String> modelTampilan =
        new DefaultListModel<>();
    private final JList<String> papanMenu = new JList<>(modelTampilan);
    private final JTextField kotakPencarian = new JTextField(12);
    private final JButton tombolKeluar = new JButton("Keluar");
    /** Aksi tombol Keluar; diisi tiap dashboard. */
    private Runnable aksiKeluar = () -> System.exit(0);

    PanelDashboard() {
        super(new BorderLayout(0, 0));

        JLabel judul = new JLabel("MODUL");
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 13f));
        judul.setBorder(new EmptyBorder(10, 12, 0, 8));

        kotakPencarian.setToolTipText("Cari modul");
        tambahSaring(kotakPencarian);

        JPanel kolomPapan = new JPanel(new BorderLayout(0, 6));
        kolomPapan.setBorder(new EmptyBorder(0, 10, 10, 0));
        kolomPapan.setPreferredSize(new Dimension(LEBAR_PAPAN, 0));
        kolomPapan.add(judul, BorderLayout.NORTH);
        kolomPapan.add(kotakPencarian, BorderLayout.CENTER);

        papanMenu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        papanMenu.setFixedCellHeight(30);
        papanMenu.setBorder(new EmptyBorder(0, 0, 0, 0));
        papanMenu.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            pilihModul(judulAsli(papanMenu.getSelectedValue()));
        });

        // Memilih tab langsung memperbarui baris yang disorot di papan menu.
        tabTampilan.addChangeListener(e -> {
            int indeks = tabTampilan.getSelectedIndex();
            if (indeks < 0 || indeks >= modelTampilan.size()) {
                return;
            }
            String tampilan = modelTampilan.get(indeks);
            // Lewati entri kosong (hasil saring) agar baris tak cocok
            // tidak ikut disorot saat tab diklik.
            if (tampilan.isEmpty()) {
                return;
            }
            // Lewati bila baris yang disorot sudah tepat (misalnya saat
            // pilihModul memanggil setSelectedIndex dari sisi menu).
            if (papanMenu.getSelectedIndex() == indeks) {
                return;
            }
            papanMenu.setSelectedIndex(indeks);
        });

        JScrollPane gulungPapan = new JScrollPane(papanMenu);
        gulungPapan.setBorder(null);
        gulungPapan.getVerticalScrollBar()
            .setUnitIncrement(16);
        kolomPapan.add(gulungPapan, BorderLayout.CENTER);

        tombolKeluar.addActionListener(e -> aksiKeluar.run());
        JPanel bawahPapan = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        bawahPapan.setOpaque(false);
        bawahPapan.add(tombolKeluar);
        kolomPapan.add(bawahPapan, BorderLayout.SOUTH);

        add(kolomPapan, BorderLayout.WEST);
        tabTampilan.setBorder(new EmptyBorder(0, 8, 0, 0));
        add(tabTampilan, BorderLayout.CENTER);
    }

    private void tambahSaring(JTextField kotak) {
        kotak.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                saring(kotak.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                saring(kotak.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                saring(kotak.getText());
            }
        });
    }

    /**
     * Menyaring papan menu. Nama asli tetap di model; yang disamarkan
     * hanya tampilannya, sehingga bisa ditampilkan lagi dengan
     * mengosongkan kotak. Modul terakhir yang cocok langsung dipilih
     * dan tabnya dibuka.
     */
    private void saring(String teks) {
        String pola = teks == null ? "" : teks.trim().toLowerCase();
        int terakhir = -1;

        for (int i = 0; i < modelMenu.size(); i++) {
            boolean cocok = modelMenu.get(i).toLowerCase().contains(pola);
            if (cocok) {
                terakhir = i;
            }
            modelTampilan.set(i, cocok ? modelMenu.get(i) : "");
        }

        if (pola.isEmpty()) {
            for (int i = 0; i < modelMenu.size(); i++) {
                modelTampilan.set(i, modelMenu.get(i));
            }
            papanMenu.setSelectedIndex(0);
            tabTampilan.setSelectedIndex(0);
            return;
        }

        if (terakhir >= 0) {
            papanMenu.setSelectedIndex(terakhir);
            tabTampilan.setSelectedIndex(terakhir);
        } else {
            papanMenu.clearSelection();
        }
    }

    /**
     * Menambah modul: satu tab tampilan dan satu entri papan menu,
     * dengan label yang sama di keduanya.
     */
    protected void tambahModul(String label, JComponent isi) {
        modelMenu.addElement(label);
        modelTampilan.addElement(label);
        tabTampilan.addTab(label, isi);
    }

    /**
     * Nama asli modul untuk tampilan yang sedang dipilih. Saat tidak
     * ada pencarian, tampilan sama dengan nama asli.
     */
    private String judulAsli(String tampilan) {
        if (tampilan == null) {
            return null;
        }
        for (int i = 0; i < modelMenu.size(); i++) {
            if (modelMenu.get(i).equals(tampilan)) {
                return modelMenu.get(i);
            }
        }
        return tampilan;
    }

    /**
     * Memilih modul lewat papan menu: tab dan daftar menu selalu
     * sinkron. Dipakai tombol aksi dan listener papan menu.
     */
    void pilihModul(String label) {
        if (label == null) {
            return;
        }

        for (int i = 0; i < modelMenu.size(); i++) {
            if (label.equals(modelMenu.get(i))) {
                tabTampilan.setSelectedIndex(i);
                papanMenu.setSelectedIndex(i);
                return;
            }
        }
    }

    /**
     * Menyetel aksi tombol Keluar. Dipakai tiap dashboard untuk menutup
     * jendela, membersihkan sesi, dan kembali ke halaman login.
     */
    public void setAksiKeluar(Runnable aksi) {
        if (aksi != null) {
            aksiKeluar = aksi;
        }
    }

    /** Menyajikan tombol aksi dalam baris tombol yang rapi. */
    protected JPanel panelTombol(java.util.List<JButton> tombol) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        for (JButton tombolButton : tombol) {
            panel.add(tombolButton);
        }
        return panel;
    }

    /** Membuat tombol dengan aksi. */
    protected JButton tombol(String teks, Runnable aksi) {
        JButton tombol = new JButton(teks);
        tombol.addActionListener(e -> aksi.run());
        return tombol;
    }
}