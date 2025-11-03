package controlador;

import vista.ventana;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class ControladorNuevo {

    private ventana vista;
    private List<modelo.persona> contactos = new ArrayList<>(); // Lista interna de objetos persona

    public ControladorNuevo(ventana vista) {
        this.vista = vista;
    }

    public void inicializar() {
        // --- Atajos de teclado Ctrl+1 y Ctrl+2 para cambiar de pestaña ---
        InputMap im = vista.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = vista.getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_1, KeyEvent.CTRL_DOWN_MASK), "tab1");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_2, KeyEvent.CTRL_DOWN_MASK), "tab2");
        am.put("tab1", new AbstractAction() { public void actionPerformed(ActionEvent e) { vista.tabbedPane.setSelectedIndex(0); }});
        am.put("tab2", new AbstractAction() { public void actionPerformed(ActionEvent e) { vista.tabbedPane.setSelectedIndex(1); }});

        // --- Eventos de botones ---
        vista.btn_add.addActionListener(e -> agregarContacto());
        vista.cmbFiltrarCat.addActionListener(e -> filtrarCategoria());
        vista.btnImportar.addActionListener(e -> importarContactos());
        vista.btnExportar.addActionListener(e -> exportarCSV());

        // --- Evento para buscar contactos en la lista ---
        vista.txt_buscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrarLista(); }
            public void removeUpdate(DocumentEvent e) { filtrarLista(); }
            public void changedUpdate(DocumentEvent e) { filtrarLista(); }
        });

        // --- Inicializar menú contextual en la tabla ---
        inicializarMenuContextual();
    }

    // --- Menú contextual con clic derecho ---
    private void inicializarMenuContextual() {
        vista.tablaContactos.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (e.isPopupTrigger()) {
                    vista.menuTabla.show(e.getComponent(), e.getX(), e.getY());
                }
            }
            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                if (e.isPopupTrigger()) {
                    vista.menuTabla.show(e.getComponent(), e.getX(), e.getY());
                }
            }
        });
    }

    // --- Agregar contacto ---
    private void agregarContacto() {
        String nombre = vista.txt_nombres.getText();
        String telefono = vista.txt_telefono.getText();
        String email = vista.txt_email.getText();
        String categoria = (String) vista.cmb_categoria.getSelectedItem();
        boolean favorito = vista.chb_favorito.isSelected();

        if(nombre.isEmpty() || telefono.isEmpty() || email.isEmpty() || "Elija una Categoria".equals(categoria)) {
            JOptionPane.showMessageDialog(vista, "Todos los campos deben ser llenados y debe seleccionar una categoría");
            return;
        }

        // Crear objeto persona
        modelo.persona p = new modelo.persona(nombre, telefono, email, categoria, favorito);
        contactos.add(p); // Guardar en la lista interna

        // Actualizar JList visual (alineado)
        DefaultListModel<String> modelList = new DefaultListModel<>();
        for(modelo.persona c : contactos) {
            modelList.addElement(c.formatoLista());
        }
        vista.lst_contactos.setModel(modelList);

        // Limpiar campos
        vista.txt_nombres.setText("");
        vista.txt_telefono.setText("");
        vista.txt_email.setText("");
        vista.cmb_categoria.setSelectedIndex(0);
        vista.chb_favorito.setSelected(false);
    }

    // --- Filtrar contactos en la lista por búsqueda ---
    private void filtrarLista() {
        String texto = vista.txt_buscar.getText().toLowerCase();
        DefaultListModel<String> model = new DefaultListModel<>();
        for(modelo.persona c : contactos) {
            if(c.formatoLista().toLowerCase().contains(texto))
                model.addElement(c.formatoLista());
        }
        vista.lst_contactos.setModel(model);
    }

    // --- Filtrar tabla por categoría ---
    private void filtrarCategoria() {
        String cat = (String) vista.cmbFiltrarCat.getSelectedItem();
        if ("Todos".equals(cat)) {
            ((javax.swing.table.TableRowSorter<?>) vista.tablaContactos.getRowSorter()).setRowFilter(null);
        } else {
            ((javax.swing.table.TableRowSorter<?>) vista.tablaContactos.getRowSorter())
                    .setRowFilter(RowFilter.regexFilter(cat, 3));
        }
    }

    // --- Importar contactos desde la lista a la tabla ---
    private void importarContactos() {
        vista.modeloTabla.setRowCount(0); // limpiar tabla
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                int total = contactos.size();
                for (int i = 0; i < total; i++) {
                    modelo.persona p = contactos.get(i);
                    String[] fila = {p.getNombre(), p.getTelefono(), p.getEmail(), p.getCategoria(), p.isFavorito() ? "Sí" : "No"};
                    vista.modeloTabla.addRow(fila);
                    int progreso = (i + 1) * 100 / total;
                    setProgress(progreso);
                    Thread.sleep(50); // Simula proceso largo
                }
                return null;
            }
            @Override
            protected void done() {
                vista.progressBar.setValue(100);
                JOptionPane.showMessageDialog(null, "Datos importados correctamente");
            }
        };
        worker.addPropertyChangeListener(evt -> {
            if ("progress".equals(evt.getPropertyName())) {
                vista.progressBar.setValue((Integer) evt.getNewValue());
            }
        });
        worker.execute();
    }

    // --- Exportar tabla a CSV ---
    private void exportarCSV() {
        JFileChooser fileChooser = new JFileChooser();
        if (fileChooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (PrintWriter pw = new PrintWriter(file)) {
                for (int i = 0; i < vista.modeloTabla.getRowCount(); i++) {
                    StringBuilder sb = new StringBuilder();
                    for (int j = 0; j < vista.modeloTabla.getColumnCount(); j++) {
                        sb.append(vista.modeloTabla.getValueAt(i, j));
                        if (j < vista.modeloTabla.getColumnCount() - 1) sb.append(",");
                    }
                    pw.println(sb.toString());
                }
                JOptionPane.showMessageDialog(null, "Archivo CSV exportado correctamente.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null, "Error al exportar CSV: " + ex.getMessage());
            }
        }
    }

    // --- Cambiar pestaña ---
    public void cambiarPestana(int indice) {
        vista.tabbedPane.setSelectedIndex(indice);
    }
}
