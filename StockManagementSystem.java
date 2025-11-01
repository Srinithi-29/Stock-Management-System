import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import javax.swing.table.DefaultTableModel;

public class StockManagementSystem {

    private JFrame frame;
    private JTextField txtProductIdBilling, txtQuantityBilling, txtProductIdStock, txtReceivedQuantity;
    private JTable tableBilling, tableStockUpdate;
    private JTextArea txtSalesReport;
    private JFormattedTextField txtStartDate, txtEndDate;
    private Connection con;

    public StockManagementSystem() {
        try {
            con = getConnection();

            frame = new JFrame("Stock Management System");
            frame.setBounds(100, 100, 800, 600); 
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());

            
            frame.getContentPane().setBackground(new Color(240, 240, 240)); 

            JTabbedPane tabbedPane = new JTabbedPane(JTabbedPane.TOP);
            frame.getContentPane().add(tabbedPane, BorderLayout.CENTER);

            JPanel billingPanel = createBillingPanel();
            tabbedPane.addTab("Billing", null, billingPanel, null);

            JPanel stockUpdatePanel = createStockUpdatePanel();
            tabbedPane.addTab("Stock Update", null, stockUpdatePanel, null);

            JPanel salesReportPanel = createSalesReportPanel();
            tabbedPane.addTab("Sales Report", null, salesReportPanel, null);

            frame.setVisible(true);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(frame, "Error connecting to the database: " + e.getMessage());
        }
    }

    private JPanel createBillingPanel() {
        JPanel billingPanel = new JPanel(new BorderLayout());
        billingPanel.setBackground(new Color(255, 255, 255));

        JPanel inputPanel = new JPanel(new FlowLayout());
        inputPanel.setBackground(new Color(245, 245, 245));
        
        txtProductIdBilling = new JTextField(10);
        txtQuantityBilling = new JTextField(10);

        inputPanel.add(new JLabel("Product ID:"));
        inputPanel.add(txtProductIdBilling);
        inputPanel.add(new JLabel("Quantity:"));
        inputPanel.add(txtQuantityBilling);
        
        JButton btnAddProduct = new JButton("Add Product");
        btnAddProduct.setBackground(new Color(0, 123, 255)); 
        btnAddProduct.setForeground(Color.WHITE); 
        inputPanel.add(btnAddProduct);

        tableBilling = new JTable(new DefaultTableModel(new Object[]{"Product ID", "Quantity", "Price", "Total"}, 0));
        tableBilling.setBackground(new Color(255, 255, 255));
        tableBilling.setForeground(new Color(0, 0, 0)); 
        tableBilling.setSelectionBackground(new Color(0, 123, 255)); 
        JScrollPane tableScrollPane = new JScrollPane(tableBilling);

        JButton btnGenerateBill = new JButton("Generate Bill");
        btnGenerateBill.setBackground(new Color(0, 123, 255));
        btnGenerateBill.setForeground(Color.WHITE); 

        billingPanel.add(inputPanel, BorderLayout.NORTH);
        billingPanel.add(tableScrollPane, BorderLayout.CENTER);
        billingPanel.add(btnGenerateBill, BorderLayout.SOUTH);

        btnAddProduct.addActionListener(e -> {
            try {
                int productId = validateInteger(txtProductIdBilling.getText(), "Product ID");
                int quantity = validateInteger(txtQuantityBilling.getText(), "Quantity");
                addProductToTable(productId, quantity);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage());
            }
        });

        btnGenerateBill.addActionListener(e -> {
            try {
                generateBillForAllProducts();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage());
            }
        });

        return billingPanel;
    }

    private void addProductToTable(int productId, int quantity) {
        try {
            String query = "SELECT price, quantity FROM products WHERE product_id = ?";
            PreparedStatement stmt = con.prepareStatement(query);
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double price = rs.getDouble("price");
                int stock = rs.getInt("quantity");

                if (stock >= quantity) {
                   
                    double total = price * quantity;
                   
                    DefaultTableModel model = (DefaultTableModel) tableBilling.getModel();
                    model.addRow(new Object[]{productId, quantity, price, total});
                                     
                    txtProductIdBilling.setText("");
                    txtQuantityBilling.setText("");
                } else {
                    JOptionPane.showMessageDialog(frame, "Not enough stock available.");
                }
            } else {
                JOptionPane.showMessageDialog(frame, "Product not found.");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(frame, "Error adding product to the table: " + e.getMessage());
        }
    }

    private void generateBillForAllProducts() {
        try {
            DefaultTableModel model = (DefaultTableModel) tableBilling.getModel();
            double totalAmount = 0;

            for (int row = 0; row < model.getRowCount(); row++) {
                int productId = (int) model.getValueAt(row, 0);
                int quantity = (int) model.getValueAt(row, 1);
                double price = (double) model.getValueAt(row, 2);
                totalAmount += (price * quantity);
               
                updateProductStock(productId, quantity);

                String insertSaleQuery = "INSERT INTO sales (product_id, quantity_sold, total_amount, sale_date) VALUES (?, ?, ?, NOW())";
                PreparedStatement insertSaleStmt = con.prepareStatement(insertSaleQuery);
                insertSaleStmt.setInt(1, productId);
                insertSaleStmt.setInt(2, quantity);
                insertSaleStmt.setDouble(3, price * quantity);
                insertSaleStmt.executeUpdate();
            }

            JOptionPane.showMessageDialog(frame, "Bill generated successfully! Total Amount: " + totalAmount);
            clearBillingTable();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(frame, "Error generating bill: " + e.getMessage());
        }
    }

    private void clearBillingTable() {
        DefaultTableModel model = (DefaultTableModel) tableBilling.getModel();
        model.setRowCount(0);
    }

    private void updateProductStock(int productId, int quantitySold) throws SQLException {
        String updateStockQuery = "UPDATE products SET quantity = quantity - ? WHERE product_id = ?";
        PreparedStatement stmt = con.prepareStatement(updateStockQuery);
        stmt.setInt(1, quantitySold);
        stmt.setInt(2, productId);
        stmt.executeUpdate();
    }

    private JPanel createStockUpdatePanel() {
        JPanel stockUpdatePanel = new JPanel(new BorderLayout());
        stockUpdatePanel.setBackground(new Color(255, 255, 255));

      
        JPanel inputPanel = new JPanel(new FlowLayout());
        inputPanel.setBackground(new Color(245, 245, 245)); 
        
        txtProductIdStock = new JTextField(10);
        txtReceivedQuantity = new JTextField(10);

        inputPanel.add(new JLabel("Product ID:"));
        inputPanel.add(txtProductIdStock);
        inputPanel.add(new JLabel("Received Quantity:"));
        inputPanel.add(txtReceivedQuantity);

        JButton btnAddToStock = new JButton("Add to Stock");
        btnAddToStock.setBackground(new Color(40, 167, 69)); 
        btnAddToStock.setForeground(Color.WHITE); 
        inputPanel.add(btnAddToStock);

       
        tableStockUpdate = new JTable(new DefaultTableModel(new Object[]{"Product ID", "Product Name", "Received Quantity", "Price", "Total"}, 0));
        tableStockUpdate.setBackground(new Color(255, 255, 255)); 
        tableStockUpdate.setForeground(new Color(0, 0, 0));
        tableStockUpdate.setSelectionBackground(new Color(0, 123, 255));
        JScrollPane tableScrollPane = new JScrollPane(tableStockUpdate);

        
        JButton btnUpdateStock = new JButton("Update Stock in Database");
        btnUpdateStock.setBackground(new Color(40, 167, 69)); 
        btnUpdateStock.setForeground(Color.WHITE);
        
        stockUpdatePanel.add(inputPanel, BorderLayout.NORTH);
        stockUpdatePanel.add(tableScrollPane, BorderLayout.CENTER);
        stockUpdatePanel.add(btnUpdateStock, BorderLayout.SOUTH);

       
        btnAddToStock.addActionListener(e -> {
            try {
                int productId = validateInteger(txtProductIdStock.getText(), "Product ID");
                int receivedQuantity = validateInteger(txtReceivedQuantity.getText(), "Received Quantity");

               
                addProductToStockTable(productId, receivedQuantity);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage());
            }
        });

       
        btnUpdateStock.addActionListener(e -> {
            try {
                updateStockInDatabase();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(frame, "Error updating stock: " + ex.getMessage());
            }
        });

        return stockUpdatePanel;
    }

    private void addProductToStockTable(int productId, int receivedQuantity) {
        try {
           
            String query = "SELECT name, price FROM products WHERE product_id = ?";
            PreparedStatement stmt = con.prepareStatement(query);
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String productName = rs.getString("name");
                double price = rs.getDouble("price");
                double total = receivedQuantity * price;

               
                DefaultTableModel model = (DefaultTableModel) tableStockUpdate.getModel();
                model.addRow(new Object[]{productId, productName, receivedQuantity, price, total});

               
                txtProductIdStock.setText("");
                txtReceivedQuantity.setText("");
            } else {
                JOptionPane.showMessageDialog(frame, "Product not found.");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(frame, "Error fetching product details: " + e.getMessage());
        }
    }

    private void updateStockInDatabase() throws SQLException {
        DefaultTableModel model = (DefaultTableModel) tableStockUpdate.getModel();

        
        for (int row = 0; row < model.getRowCount(); row++) {
            int productId = (int) model.getValueAt(row, 0);
            int quantityReceived = (int) model.getValueAt(row, 2);

           
            String updateStockQuery = "UPDATE products SET quantity = quantity + ? WHERE product_id = ?";
            PreparedStatement stmt = con.prepareStatement(updateStockQuery);
            stmt.setInt(1, quantityReceived);
            stmt.setInt(2, productId);
            stmt.executeUpdate();

            
            String insertStockUpdateQuery = "INSERT INTO stock_updates (product_id, quantity_received, update_date) VALUES (?, ?, NOW())";
            PreparedStatement insertStmt = con.prepareStatement(insertStockUpdateQuery);
            insertStmt.setInt(1, productId);
            insertStmt.setInt(2, quantityReceived);
            insertStmt.executeUpdate();
        }

       
        JOptionPane.showMessageDialog(frame, "Stock updated successfully!");
        clearStockUpdateTable(); 
    }

    private void clearStockUpdateTable() {
        DefaultTableModel model = (DefaultTableModel) tableStockUpdate.getModel();
        model.setRowCount(0);  
    }

    private JPanel createSalesReportPanel() {
        JPanel salesReportPanel = new JPanel(new BorderLayout());
        salesReportPanel.setBackground(new Color(255, 255, 255)); 

        JPanel filterPanel = new JPanel(new FlowLayout());
        filterPanel.setBackground(new Color(245, 245, 245)); 
        
        filterPanel.add(new JLabel("Start Date (YYYY-MM-DD):"));
        txtStartDate = new JFormattedTextField(LocalDate.now().toString());
        txtStartDate.setColumns(10);
        filterPanel.add(txtStartDate);

        filterPanel.add(new JLabel("End Date (YYYY-MM-DD):"));
        txtEndDate = new JFormattedTextField(LocalDate.now().toString());
        txtEndDate.setColumns(10);
        filterPanel.add(txtEndDate);

        JButton btnGenerateReport = new JButton("Generate Report");
        btnGenerateReport.setBackground(new Color(255, 193, 7)); 
        btnGenerateReport.setForeground(Color.WHITE); 
        filterPanel.add(btnGenerateReport);
        
        txtSalesReport = new JTextArea();
        txtSalesReport.setEditable(false);
        txtSalesReport.setBackground(new Color(255, 255, 255)); 
        txtSalesReport.setForeground(new Color(0, 0, 0));
        JScrollPane reportScrollPane = new JScrollPane(txtSalesReport);
        
        salesReportPanel.add(filterPanel, BorderLayout.NORTH);
        salesReportPanel.add(reportScrollPane, BorderLayout.CENTER);

        btnGenerateReport.addActionListener(e -> generateSalesReport());

        return salesReportPanel;
    }

    private void generateSalesReport() {
        try {
            String startDate = txtStartDate.getText();
            String endDate = txtEndDate.getText();

            String query = "SELECT product_id, SUM(quantity_sold) AS total_quantity, SUM(total_amount) AS total_sales " +
                    "FROM sales WHERE sale_date BETWEEN ? AND ? GROUP BY product_id";
            PreparedStatement stmt = con.prepareStatement(query);
            stmt.setString(1, startDate);
            stmt.setString(2, endDate);
            ResultSet rs = stmt.executeQuery();

            StringBuilder report = new StringBuilder();
            while (rs.next()) {
                int productId = rs.getInt("product_id");
                int totalQuantity = rs.getInt("total_quantity");
                double totalSales = rs.getDouble("total_sales");
                report.append("Product ID: ").append(productId)
                        .append(" | Total Quantity Sold: ").append(totalQuantity)
                        .append(" | Total Sales: ").append(totalSales).append("\n");
            }

            txtSalesReport.setText(report.toString());
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(frame, "Error generating sales report: " + e.getMessage());
        }
    }

    private Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection("jdbc:mysql://localhost:3306/your_database", "root", "");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver not found", e);
        }
    }

    private int validateInteger(String value, String fieldName) throws Exception {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new Exception(fieldName + " must be a valid integer.");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(StockManagementSystem::new);
    }
}
