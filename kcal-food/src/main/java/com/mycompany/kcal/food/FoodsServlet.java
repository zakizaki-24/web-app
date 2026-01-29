package com.mycompany.kcal.food;

import java.io.*;
import java.sql.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet(name = "FoodsServlet", urlPatterns = {"/foods"}, loadOnStartup = 1) 
public class FoodsServlet extends HttpServlet {

    private String dbPath;

    @Override
    public void init() {
        // Retrieve the absolute path for the foods.db file within the deployment
        dbPath = getServletContext().getRealPath("/foods.db");
        
        System.out.println("--- DB PATH RESOLUTION ---");
        System.out.println("FoodDB path: " + dbPath);
        
        // --- CRITICAL CHECK: Ensure DB file exists in source folder ---
        File dbFile = new File(dbPath);
        if (!dbFile.exists()) {
             System.err.println("FATAL ERROR: The foods.db file was NOT found at the deployed location: " + dbPath);
             System.err.println("Please ensure foods.db is in src/main/webapp and contains data.");
        }
        
        try {
            // Load the SQLite Driver
            Class.forName("org.sqlite.JDBC");
            
        } catch (ClassNotFoundException e) {
            System.err.println("FATAL ERROR: SQLite JDBC Driver not found!");
            e.printStackTrace();
        }
        
        System.out.println("--- END DB PATH RESOLUTION ---");
    }
    
    // NOTE: The initDatabase() and getInitialInsertSQL() methods are now REMOVED.
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        // Set content type to XML
        response.setContentType("application/xml");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        String category = request.getParameter("category");

        String sql = "SELECT name, category, kcal, protein, notes FROM foods";
        if (category != null && !category.trim().isEmpty() && !"All".equalsIgnoreCase(category)) {
            sql += " WHERE category = ?";
        }

        // Start XML output
        out.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        out.println("<foods>");

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (category != null && !category.trim().isEmpty() && !"All".equalsIgnoreCase(category)) {
                ps.setString(1, category);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String name = escapeXml(rs.getString("name"));
                String cat = escapeXml(rs.getString("category"));
                int kcal = rs.getInt("kcal");
                double protein = rs.getDouble("protein");
                String notes = escapeXml(rs.getString("notes") != null ? rs.getString("notes") : "");

                // Output data as XML tags
                out.println("<food>");
                out.println("<name>" + name + "</name>");
                out.println("<category>" + cat + "</category>");
                out.println("<kcal>" + kcal + "</kcal>");
                out.println("<protein>" + String.format("%.1f", protein) + "</protein>");
                out.println("<notes>" + notes + "</notes>");
                out.println("</food>");
            }

        } catch (SQLException e) {
            System.err.println("SQL Query Error (Database read failed): " + e.getMessage());
            e.printStackTrace();
            // Output XML error tag
            out.println("<error>Database read error: " + escapeXml(e.getMessage()) + "</error>");
        }

        out.println("</foods>");
    }

    // Helper to safely escape characters for XML output
    private String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}