/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.devexmatchapp;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.util.Vector;

public class DevexMatchApp {
    // Database
    private static final String DB_URL = "jdbc:mysql://localhost:3306/devexmatch?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    private static Connection conn;
    private static Long currentUserId;
    private static String currentRole;

    // UI Components
    private static JFrame mainFrame;
    private static CardLayout cardLayout;
    private static JPanel mainContentPanel, sidebarPanel;
    private static JButton btnProfile, btnBrowse, btnRequests, btnLogout;
    private static JTextField bioField, skillsField, projectsField, emailField, githubField, portfolioFileField;
    private static JLabel portfolioLabel, profileStatus;
    private static JLabel searchResultsLabel; 
    private static JTable devTable, requestsTable;
    private static DefaultTableModel tableModel, requestsModel;
    private static JTextField searchField;
    private static TableRowSorter<DefaultTableModel> sorter;
    private static JTable clientRequestsTable;
    private static DefaultTableModel clientRequestsModel;
    private static JButton activeSidebarButton = null;
    private static JLabel panelHeader;

    // Colors & Styling
    private static final Color TOP_GRADIENT = new Color(20, 30, 60);
    private static final Color BOTTOM_GRADIENT = new Color(10, 15, 35);
    private static final Color SIDEBAR_BG = new Color(18, 22, 40);
    private static final Color BUTTON_COLOR = new Color(0, 120, 220);
    private static final Color ACCENT_COLOR = new Color(80, 170, 255);

    public static void main(String[] args) {
        try {
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
            showLoginFrame();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null,
                "Database connection failed!\n" + e.getMessage(),
                "Connection Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    // ========== Password Hashing ==========
    private static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) { throw new RuntimeException(e); }
    }

    // ========== Role-Specific ID ==========
    private static int getRoleSpecificId(long userId, String role) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM users WHERE role=? AND id<=?");
            ps.setString(1, role);
            ps.setLong(2, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ignored) {}
        return -1;
    }
    private static int getRoleSpecificId() { return getRoleSpecificId(currentUserId, currentRole); }

    private static String getLoggedInUserName() {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT full_name FROM users WHERE id=?");
            ps.setLong(1, currentUserId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("full_name");
        } catch (SQLException ignored) {}
        return "(User)";
    }

    // ========== Gradient Panel Helper ==========
    private static JPanel createGradientPanel(Color top, Color bottom) {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                int w = getWidth(), h = getHeight();
                GradientPaint gp = new GradientPaint(0, 0, top, 0, h, bottom);
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, w, h);
            }
        };
    }
    private static void updateHeader(String cardName) {
    switch (cardName) {
        case "HOME":
            panelHeader.setText("About DevexMatch");
            break;
        case "PROFILE":
            panelHeader.setText("My Profile");
            break;
        case "BROWSE":
            panelHeader.setText("Browse Developers");
            break;
        case "REQUESTS":
            panelHeader.setText("View Requests");
            break;
        case "CLIENT_REQUESTS":
            panelHeader.setText("Sent Requests");
            break;
        default:
            panelHeader.setText("DevexMatch");
            break;
    }
}

    // ========== LOGIN FRAME (bigger + logo) ==========
    private static void showLoginFrame() {
    JFrame frame = new JFrame("DevexMatch - Login");
    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    frame.setSize(550, 450);
    frame.setMinimumSize(new Dimension(420, 400));  

    JPanel mainPanel = createGradientPanel(TOP_GRADIENT, BOTTOM_GRADIENT);
    mainPanel.setLayout(new GridBagLayout());
        // Logo
        JPanel logoPanel = new JPanel();
        logoPanel.setOpaque(false);
        logoPanel.setLayout(new BoxLayout(logoPanel, BoxLayout.Y_AXIS));
        JLabel logoLabel = new JLabel("DevexMatch");
        logoLabel.setFont(new Font("SansSerif", Font.BOLD, 36));
        logoLabel.setForeground(Color.WHITE);
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subLabel = new JLabel("Developer & Hiring Platform");
        subLabel.setFont(new Font("SansSerif", Font.ITALIC, 15));
        subLabel.setForeground(new Color(180, 200, 255));
        subLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoPanel.add(logoLabel);
        logoPanel.add(Box.createVerticalStrut(5));
        logoPanel.add(subLabel);
        logoPanel.add(Box.createVerticalStrut(15));

        // Form
        JPanel formPanel = new JPanel();
        formPanel.setOpaque(false);
        formPanel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        
        JTextField userField = new JTextField(18);
        JPasswordField passField = new JPasswordField(18);
        userField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        passField.setFont(new Font("SansSerif", Font.PLAIN, 16));

        JLabel userLbl = new JLabel("Username:"); userLbl.setForeground(Color.WHITE); userLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        JLabel passLbl = new JLabel("Password:"); passLbl.setForeground(Color.WHITE); passLbl.setFont(new Font("SansSerif", Font.BOLD, 14));

        JButton loginBtn = createColoredButton("Login");
        JButton regBtn = createColoredButton("Create New Account");
        JButton forgotBtn = createColoredButton("Forgot Password?");
        JLabel status = new JLabel(""); status.setForeground(Color.ORANGE); status.setHorizontalAlignment(SwingConstants.CENTER);

        gbc.gridx = 0; gbc.gridy = 0; formPanel.add(userLbl, gbc);
        gbc.gridx = 1; formPanel.add(userField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; formPanel.add(passLbl, gbc);
        gbc.gridx = 1; formPanel.add(passField, gbc);
        gbc.gridy = 2; gbc.gridwidth = 2; formPanel.add(loginBtn, gbc);
        gbc.gridy = 3; formPanel.add(regBtn, gbc);
        gbc.gridy = 4; formPanel.add(forgotBtn, gbc);
        gbc.gridy = 5; formPanel.add(status, gbc);

        GridBagConstraints mainGbc = new GridBagConstraints();
            mainGbc.gridx = 0;
            mainGbc.insets = new Insets(10, 10, 10, 10);
            mainGbc.fill = GridBagConstraints.BOTH;  
            mainGbc.weighty = 0.0;
            mainGbc.gridy = 0;
            mainPanel.add(logoPanel, mainGbc);

            mainGbc.gridy = 1;
            mainGbc.weighty = 1.0;   
            mainPanel.add(formPanel, mainGbc);

           frame.add(mainPanel);
           frame.setLocationRelativeTo(null);
           frame.setVisible(true);

        loginBtn.addActionListener(e -> {
            String user = userField.getText().trim();
            String pass = new String(passField.getPassword());
            try {
                PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, full_name, role FROM users WHERE username=? AND password=?");
                ps.setString(1, user);
                ps.setString(2, hashPassword(pass));
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    currentUserId = rs.getLong("id");
                    currentRole = rs.getString("role");
                    frame.dispose();
                    showDashboard();
                } else {
                    status.setText("Invalid username or password");
                }
            } catch (SQLException ex) {
                status.setText("Database error: " + ex.getMessage());
            }
        });
        regBtn.addActionListener(e -> { frame.dispose(); showRegisterFrame(); });
        forgotBtn.addActionListener(e -> showForgotPasswordDialog(frame));
    }

    // ========== REGISTER FRAME (bigger + @gmail.com check) ==========
    private static void showRegisterFrame() {
        JFrame frame = new JFrame("DevexMatch - Register");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(580, 600);
        frame.setLayout(new BorderLayout());

        JPanel mainPanel = createGradientPanel(TOP_GRADIENT, BOTTOM_GRADIENT);
        mainPanel.setLayout(new GridBagLayout());

        JPanel logoPanel = new JPanel();
        logoPanel.setOpaque(false);
        logoPanel.setLayout(new BoxLayout(logoPanel, BoxLayout.Y_AXIS));
        JLabel logoLabel = new JLabel("DevexMatch"); logoLabel.setFont(new Font("SansSerif", Font.BOLD, 32)); logoLabel.setForeground(Color.WHITE); logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subLabel = new JLabel("Create your free account"); subLabel.setFont(new Font("SansSerif", Font.ITALIC, 14)); subLabel.setForeground(new Color(180, 200, 255)); subLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoPanel.add(logoLabel); logoPanel.add(Box.createVerticalStrut(5)); logoPanel.add(subLabel); logoPanel.add(Box.createVerticalStrut(15));

          JPanel formPanel = new JPanel();
          formPanel.setOpaque(false);
          formPanel.setLayout(new GridBagLayout());
          GridBagConstraints gbc = new GridBagConstraints();
          gbc.insets = new Insets(8, 8, 8, 8);
          gbc.fill = GridBagConstraints.HORIZONTAL;
          gbc.weightx = 1.0;
          
        JTextField userField = new JTextField(15); JPasswordField passField = new JPasswordField(15);
        JTextField nameField = new JTextField(15); JTextField emailField = new JTextField(15);
        JComboBox<String> roleBox = new JComboBox<>(new String[]{"DEVELOPER", "CLIENT"});
        JLabel[] labels = {new JLabel("Username:"), new JLabel("Password:"), new JLabel("Full Name:"), new JLabel("Email:"), new JLabel("Role:")};
        for (JLabel lbl : labels) { lbl.setForeground(Color.WHITE); lbl.setFont(new Font("SansSerif", Font.BOLD, 13)); }
        JTextField[] fields = {userField, passField, nameField, emailField};
        for (JTextField f : fields) f.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JButton regBtn = createColoredButton("Register");
        JButton backBtn = createColoredButton("Back to Login");
        JLabel status = new JLabel(""); status.setForeground(Color.ORANGE); status.setHorizontalAlignment(SwingConstants.CENTER);

        gbc.gridx = 0; gbc.gridy = 0; formPanel.add(labels[0], gbc);
        gbc.gridx = 1; formPanel.add(userField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; formPanel.add(labels[1], gbc);
        gbc.gridx = 1; formPanel.add(passField, gbc);
        gbc.gridx = 0; gbc.gridy = 2; formPanel.add(labels[2], gbc);
        gbc.gridx = 1; formPanel.add(nameField, gbc);
        gbc.gridx = 0; gbc.gridy = 3; formPanel.add(labels[3], gbc);
        gbc.gridx = 1; formPanel.add(emailField, gbc);
        gbc.gridx = 0; gbc.gridy = 4; formPanel.add(labels[4], gbc);
        gbc.gridx = 1; formPanel.add(roleBox, gbc);
        gbc.gridy = 5; gbc.gridwidth = 2; formPanel.add(regBtn, gbc);
        gbc.gridy = 6; formPanel.add(backBtn, gbc);
        gbc.gridy = 7; formPanel.add(status, gbc);

        GridBagConstraints mainGbc = new GridBagConstraints();
        mainGbc.gridx = 0; mainGbc.gridy = 0; mainGbc.insets = new Insets(10, 10, 10, 10);
        mainPanel.add(logoPanel, mainGbc);
        mainGbc.gridy = 1; mainPanel.add(Box.createVerticalStrut(10), mainGbc);
        mainGbc.gridy = 2; mainPanel.add(formPanel, mainGbc);

        frame.add(mainPanel);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        regBtn.addActionListener(e -> {
            String user = userField.getText().trim();
            String pass = new String(passField.getPassword());
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();
            String role = (String) roleBox.getSelectedItem();
            if (user.isEmpty() || pass.isEmpty() || name.isEmpty() || email.isEmpty()) {
                status.setText("All fields are required"); return;
            }
            if (!email.endsWith("@gmail.com")) {
                status.setText("Email must end with @gmail.com"); return;
            }
            if (!email.equals(email.toLowerCase())) {
                status.setText("Email must be all lowercase letters"); return;
            }
            try {
                PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO users (username, password, full_name, email, role) VALUES (?,?,?,?,?)");
                ps.setString(1, user);
                ps.setString(2, hashPassword(pass));
                ps.setString(3, name);
                ps.setString(4, email);
                ps.setString(5, role);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(frame, "Registration successful!");
                frame.dispose();
                showLoginFrame();
            } catch (SQLException ex) {
                if (ex.getMessage().contains("Duplicate")) status.setText("Username already taken");
                else status.setText("Error: " + ex.getMessage());
            }
        });
        backBtn.addActionListener(e -> { frame.dispose(); showLoginFrame(); });
    }

    // ========== FORGOT PASSWORD (bigger + @gmail.com check) ==========
    private static void showForgotPasswordDialog(JFrame parent) {
        JDialog dlg = new JDialog(parent, "Reset Password", true);
        dlg.setSize(500, 320);
        dlg.setLayout(new BorderLayout());

        JPanel mainPanel = createGradientPanel(TOP_GRADIENT, BOTTOM_GRADIENT);
        mainPanel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(10, 15, 10, 15); gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel logoLabel = new JLabel("Forgot Password?"); logoLabel.setFont(new Font("SansSerif", Font.BOLD, 22)); logoLabel.setForeground(Color.WHITE); logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        JTextField userField = new JTextField(15); JTextField emailField = new JTextField(15);
        userField.setFont(new Font("SansSerif", Font.PLAIN, 16)); emailField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        JLabel userLbl = new JLabel("Username:"); userLbl.setForeground(Color.WHITE);
        JLabel emailLbl = new JLabel("Email:"); emailLbl.setForeground(Color.WHITE);
        JButton verifyBtn = createColoredButton("Verify & Set New Password");
        JLabel status = new JLabel(""); status.setForeground(Color.ORANGE);

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; mainPanel.add(logoLabel, gbc);
        gbc.gridy = 1; gbc.gridwidth = 1; mainPanel.add(userLbl, gbc);
        gbc.gridx = 1; mainPanel.add(userField, gbc);
        gbc.gridx = 0; gbc.gridy = 2; mainPanel.add(emailLbl, gbc);
        gbc.gridx = 1; mainPanel.add(emailField, gbc);
        gbc.gridy = 3; gbc.gridwidth = 2; mainPanel.add(verifyBtn, gbc);
        gbc.gridy = 4; mainPanel.add(status, gbc);

        verifyBtn.addActionListener(e -> {
            String username = userField.getText().trim();
            String email = emailField.getText().trim();
            if (username.isEmpty() || email.isEmpty()) { status.setText("Please fill both fields."); return; }
            if (!email.endsWith("@gmail.com")) { status.setText("Email must end with @gmail.com"); return; }
            if (!email.equals(email.toLowerCase())) { status.setText("Email must be all lowercase letters"); return; }
            try {
                PreparedStatement ps = conn.prepareStatement("SELECT id FROM users WHERE username=? AND email=?");
                ps.setString(1, username);
                ps.setString(2, email);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    String newPass = JOptionPane.showInputDialog(dlg, "Enter your new password:", "New Password", JOptionPane.QUESTION_MESSAGE);
                    if (newPass != null && !newPass.trim().isEmpty()) {
                        String hashed = hashPassword(newPass.trim());
                        PreparedStatement update = conn.prepareStatement("UPDATE users SET password=? WHERE username=?");
                        update.setString(1, hashed);
                        update.setString(2, username);
                        update.executeUpdate();
                        JOptionPane.showMessageDialog(dlg, "Password updated successfully. Please login.");
                        dlg.dispose();
                    } else {
                        status.setText("Password cannot be empty.");
                    }
                } else {
                    status.setText("No matching username and email found.");
                }
            } catch (SQLException ex) {
                status.setText("Database error: " + ex.getMessage());
            }
        });

        dlg.add(mainPanel);
        dlg.setLocationRelativeTo(parent);
        dlg.setVisible(true);
    }

    // ========== Styled Button ==========
    private static JButton createColoredButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(BUTTON_COLOR);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 15));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(ACCENT_COLOR); }
            public void mouseExited(MouseEvent e) { btn.setBackground(BUTTON_COLOR); }
        });
        return btn;
    }

    // ========== DASHBOARD ==========
   private static void showDashboard() {
    mainFrame = new JFrame("DevexMatch – Developer & Client Portal");
    mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    mainFrame.setSize(980, 700);
    mainFrame.setMinimumSize(new Dimension(800, 500));

    // ----- Navbar -----
    JMenuBar menuBar = new JMenuBar();
    menuBar.setBackground(SIDEBAR_BG);
    menuBar.setLayout(new BoxLayout(menuBar, BoxLayout.X_AXIS));
    JPanel logoBarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    logoBarPanel.setOpaque(false);
    JLabel logoIcon = new JLabel("♦"); logoIcon.setFont(new Font("SansSerif", Font.BOLD, 22)); logoIcon.setForeground(Color.ORANGE);
    JLabel titleLabel = new JLabel(" DevexMatch"); titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18)); titleLabel.setForeground(Color.WHITE);
    logoBarPanel.add(logoIcon); logoBarPanel.add(titleLabel);
    menuBar.add(logoBarPanel);
    JMenu fileMenu = new JMenu("File"); fileMenu.setForeground(Color.WHITE);
    JMenuItem exitItem = new JMenuItem("Exit"); exitItem.addActionListener(e -> System.exit(0));
    fileMenu.add(exitItem);
    JMenu helpMenu = new JMenu("Help"); helpMenu.setForeground(Color.WHITE);
    JMenuItem aboutItem = new JMenuItem("About");
    aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(mainFrame, "DevexMatch v1.0\nFind expert developers or showcase your work."));
    helpMenu.add(aboutItem);
    menuBar.add(fileMenu); menuBar.add(helpMenu);
    mainFrame.setJMenuBar(menuBar);

    // ----- Sidebar -----
    sidebarPanel = new JPanel();
    sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
    sidebarPanel.setBackground(SIDEBAR_BG);
    sidebarPanel.setPreferredSize(new Dimension(200, 0));

    String fullName = getLoggedInUserName();
    int roleSeq = getRoleSpecificId();
    String roleText = currentRole.equals("DEVELOPER") ? "Developer" : "Client";
    JLabel userInfoLabel = new JLabel("<html><center><font color='white'>" + fullName + "</font><br><font color='lightgray'>" + roleText + " #" + roleSeq + "</font></center></html>");
    userInfoLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
    userInfoLabel.setHorizontalAlignment(SwingConstants.CENTER);
    userInfoLabel.setBorder(BorderFactory.createEmptyBorder(15, 5, 15, 5));
    sidebarPanel.add(userInfoLabel);
    sidebarPanel.add(Box.createVerticalStrut(20));

    // Sidebar buttons
    JButton btnHome = createSidebarButton("Home");
    sidebarPanel.add(btnHome);
    sidebarPanel.add(Box.createVerticalStrut(8));
    btnProfile = createSidebarButton("My Profile");
    btnBrowse = createSidebarButton("Browse Developers");
    btnRequests = createSidebarButton("View Requests");
    btnLogout = createSidebarButton("Logout");
    sidebarPanel.add(btnProfile); sidebarPanel.add(Box.createVerticalStrut(8));
    sidebarPanel.add(btnBrowse); sidebarPanel.add(Box.createVerticalStrut(8));
    sidebarPanel.add(btnRequests); sidebarPanel.add(Box.createVerticalStrut(8));
    sidebarPanel.add(btnLogout);

    // ========== SHARED HEADER  ==========
    panelHeader = new JLabel("About DevexMatch", SwingConstants.CENTER);
    panelHeader.setFont(new Font("SansSerif", Font.BOLD, 24));
    panelHeader.setForeground(new Color(0, 80, 160));
    panelHeader.setBorder(BorderFactory.createEmptyBorder(15, 0, 10, 0));

    // ========== MAIN CONTENT with BorderLayout (Header + Cards) ==========
    mainContentPanel = createGradientPanel(new Color(230, 240, 255), new Color(200, 220, 240));
    mainContentPanel.setLayout(new BorderLayout());
    mainContentPanel.add(panelHeader, BorderLayout.NORTH);

    // Cards panel (using CardLayout)
    cardLayout = new CardLayout();
    JPanel cardsPanel = new JPanel(cardLayout);
    cardsPanel.setOpaque(false);
    cardsPanel.add(createHomePanel(), "HOME");
    cardsPanel.add(createProfilePanel(), "PROFILE");
    cardsPanel.add(createBrowsePanel(), "BROWSE");
    cardsPanel.add(createRequestsPanel(), "REQUESTS");
    cardsPanel.add(createClientRequestsPanel(), "CLIENT_REQUESTS");
    mainContentPanel.add(cardsPanel, BorderLayout.CENTER);

    // ========== Sidebar actions ==========
    btnHome.addActionListener(e -> {
        cardLayout.show(cardsPanel, "HOME");
        setActiveSidebarButton(btnHome);
        updateHeader("HOME");
    });

    btnProfile.addActionListener(e -> {
        cardLayout.show(cardsPanel, "PROFILE");
        setActiveSidebarButton(btnProfile);
        updateHeader("PROFILE");
        loadDeveloperProfile();
    });

    btnBrowse.addActionListener(e -> {
        cardLayout.show(cardsPanel, "BROWSE");
        setActiveSidebarButton(btnBrowse);
        updateHeader("BROWSE");
        loadBrowseTable();
    });

    // Default for Developer (View Requests) – later overwritten for Client
    btnRequests.addActionListener(e -> {
        cardLayout.show(cardsPanel, "REQUESTS");
        setActiveSidebarButton(btnRequests);
        updateHeader("REQUESTS");
        loadDeveloperRequests();
    });

    btnLogout.addActionListener(e -> { mainFrame.dispose(); showLoginFrame(); });

    // ========== Role-specific adjustments ==========
    if ("DEVELOPER".equals(currentRole)) {
        btnBrowse.setVisible(false);
        btnRequests.setVisible(true);
        cardLayout.show(cardsPanel, "HOME");
        updateHeader("HOME");
        setActiveSidebarButton(btnHome);
    } else {
        // ===== CLIENT =====
        btnProfile.setVisible(false);
        btnRequests.setVisible(true);
        btnRequests.setText("Sent Requests");

        // Remove old listener safely
        ActionListener[] listeners = btnRequests.getActionListeners();
        if (listeners.length > 0) {
            btnRequests.removeActionListener(listeners[0]);
        }

        // Add new listener with HIGHLIGHT
        btnRequests.addActionListener(e -> {
            cardLayout.show(cardsPanel, "CLIENT_REQUESTS");
            setActiveSidebarButton(btnRequests);   // ይሄ ለ "Sent Requests" ያደምቀዋል
            updateHeader("CLIENT_REQUESTS");
            loadClientRequests();
        });

        cardLayout.show(cardsPanel, "HOME");
        updateHeader("HOME");
        setActiveSidebarButton(btnHome);
    }

    mainFrame.add(sidebarPanel, BorderLayout.WEST);
    mainFrame.add(mainContentPanel, BorderLayout.CENTER);
    mainFrame.setVisible(true);
}

    private static JButton createSidebarButton(String text) {
    JButton btn = new JButton(text);
    btn.setForeground(Color.WHITE);
    btn.setBackground(SIDEBAR_BG.darker());
    btn.setFocusPainted(false);
    btn.setFont(new Font("SansSerif", Font.BOLD, 13));
    btn.setMaximumSize(new Dimension(180, 38));
    btn.setAlignmentX(Component.CENTER_ALIGNMENT);
    btn.setBorder(BorderFactory.createLineBorder(ACCENT_COLOR));
    btn.addMouseListener(new MouseAdapter() {
        public void mouseEntered(MouseEvent e) {
            btn.setBackground(ACCENT_COLOR);
        }
        public void mouseExited(MouseEvent e) {
           
            if (btn == activeSidebarButton) {
                btn.setBackground(ACCENT_COLOR);
            } else {
                btn.setBackground(SIDEBAR_BG.darker());
            }
        }
    });
    return btn;
}
    private static void setActiveSidebarButton(JButton btn) {
    if (activeSidebarButton != null) {
        activeSidebarButton.setBackground(SIDEBAR_BG.darker());
    }
    activeSidebarButton = btn;
    btn.setBackground(ACCENT_COLOR);
}

    // ========== PROFILE PANEL ==========
    private static JPanel createProfilePanel() {
        JPanel pan = new JPanel(new GridBagLayout());
        pan.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(8, 8, 8, 8);

        bioField = new JTextField(20);
        skillsField = new JTextField(20);
        projectsField = new JTextField(20);
        emailField = new JTextField(20);
        githubField = new JTextField(20);
        portfolioFileField = new JTextField(20);
        portfolioFileField.setEditable(false);
        JButton chooseFileBtn = new JButton("Choose File...");
        chooseFileBtn.setBackground(ACCENT_COLOR);
        chooseFileBtn.setForeground(Color.WHITE);
        JButton saveBtn = createColoredButton("Save Profile");
        portfolioLabel = new JLabel("No file selected");
        portfolioLabel.setForeground(Color.GRAY);
        profileStatus = new JLabel("");

        JLabel[] labels = {
            new JLabel("Bio:"), new JLabel("Skills:"), new JLabel("Projects:"),
            new JLabel("Contact Email:"), new JLabel("GitHub:"), new JLabel("Portfolio File:")
        };
        for (JLabel lbl : labels) lbl.setFont(new Font("SansSerif", Font.BOLD, 14));

        g.gridx=0; g.gridy=0; pan.add(labels[0], g);
        g.gridx=1; pan.add(bioField, g);
        g.gridx=0; g.gridy=1; pan.add(labels[1], g);
        g.gridx=1; pan.add(skillsField, g);
        g.gridx=0; g.gridy=2; pan.add(labels[2], g);
        g.gridx=1; pan.add(projectsField, g);
        g.gridx=0; g.gridy=3; pan.add(labels[3], g);
        g.gridx=1; pan.add(emailField, g);
        g.gridx=0; g.gridy=4; pan.add(labels[4], g);
        g.gridx=1; pan.add(githubField, g);
        g.gridx=0; g.gridy=5; pan.add(labels[5], g);
        g.gridx=1; pan.add(portfolioFileField, g);
        g.gridx=2; pan.add(chooseFileBtn, g);
        g.gridx=1; g.gridy=6; pan.add(portfolioLabel, g);
        g.gridy=7; g.gridwidth=3; pan.add(saveBtn, g);
        g.gridy=8; pan.add(profileStatus, g);

        chooseFileBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(mainFrame) == JFileChooser.APPROVE_OPTION) {
                File file = fc.getSelectedFile();
                portfolioFileField.setText(file.getAbsolutePath());
                portfolioLabel.setText("Selected: " + file.getName());
            }
        });
        saveBtn.addActionListener(e -> saveProfile());
        return pan;
    }

    private static void loadDeveloperProfile() {
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM developer_profiles WHERE user_id=?");
            ps.setLong(1, currentUserId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                bioField.setText(rs.getString("bio"));
                skillsField.setText(rs.getString("skills"));
                projectsField.setText(rs.getString("projects"));
                emailField.setText(rs.getString("contact_email"));
                githubField.setText(rs.getString("github_url"));
                String pf = rs.getString("portfolio_file");
                if (pf != null && !pf.isEmpty()) {
                    portfolioFileField.setText(pf);
                    portfolioLabel.setText("Current: " + new File(pf).getName());
                } else {
                    portfolioFileField.setText("");
                    portfolioLabel.setText("No file uploaded");
                }
            } else {
                bioField.setText(""); skillsField.setText(""); projectsField.setText("");
                emailField.setText(""); githubField.setText(""); portfolioFileField.setText("");
                portfolioLabel.setText("No file selected");
            }
        } catch (SQLException e) { profileStatus.setText("Error loading profile"); }
    }

    private static void saveProfile() {
        try {
            String file = portfolioFileField.getText().trim();
            PreparedStatement check = conn.prepareStatement("SELECT id FROM developer_profiles WHERE user_id=?");
            check.setLong(1, currentUserId);
            ResultSet rs = check.executeQuery();
            if (rs.next()) {
                PreparedStatement upd = conn.prepareStatement(
                    "UPDATE developer_profiles SET bio=?, skills=?, projects=?, contact_email=?, github_url=?, portfolio_file=? WHERE user_id=?");
                upd.setString(1, bioField.getText());
                upd.setString(2, skillsField.getText());
                upd.setString(3, projectsField.getText());
                upd.setString(4, emailField.getText());
                upd.setString(5, githubField.getText());
                upd.setString(6, file.isEmpty() ? null : file);
                upd.setLong(7, currentUserId);
                upd.executeUpdate();
            } else {
                PreparedStatement ins = conn.prepareStatement(
                    "INSERT INTO developer_profiles (user_id, bio, skills, projects, contact_email, github_url, portfolio_file) VALUES (?,?,?,?,?,?,?)");
                ins.setLong(1, currentUserId);
                ins.setString(2, bioField.getText());
                ins.setString(3, skillsField.getText());
                ins.setString(4, projectsField.getText());
                ins.setString(5, emailField.getText());
                ins.setString(6, githubField.getText());
                ins.setString(7, file.isEmpty() ? null : file);
                ins.executeUpdate();
            }
            profileStatus.setText("Profile saved!");
        } catch (SQLException e) { profileStatus.setText("Error: " + e.getMessage()); }
    }

    // ========== BROWSE PANEL ==========
private static JPanel createBrowsePanel() {
    JPanel pan = new JPanel(new BorderLayout());
    pan.setBackground(Color.WHITE);

    // ---- Top panel: Search + Back to All + Counter ----
    JPanel topPanel = new JPanel();
    topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
    topPanel.setBackground(Color.WHITE);

    // Row 1: Search field & buttons
    JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
    searchRow.setBackground(Color.WHITE);
    searchField = new JTextField(20);
    searchField.setFont(new Font("SansSerif", Font.PLAIN, 14));
    JButton searchBtn = createColoredButton("Search");
    JButton backBtn = new JButton("← Back to All");
    backBtn.setBackground(new Color(180, 180, 180));
    backBtn.setForeground(Color.BLACK);
    backBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
    backBtn.setFocusPainted(false);

    searchRow.add(new JLabel("Search:"));
    searchRow.add(searchField);
    searchRow.add(searchBtn);
    searchRow.add(backBtn);
    topPanel.add(searchRow);

    // Row 2: Results counter
    searchResultsLabel = new JLabel("");  // Initially empty
    searchResultsLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
    searchResultsLabel.setForeground(Color.DARK_GRAY);
    JPanel counterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    counterPanel.setBackground(Color.WHITE);
    counterPanel.add(searchResultsLabel);
    topPanel.add(counterPanel);

    pan.add(topPanel, BorderLayout.NORTH);

    // ---- Table ----
    String[] cols = {"Dev #", "Name", "Skills", "Email", "GlobalID"};
    tableModel = new DefaultTableModel(cols, 0) {
        public boolean isCellEditable(int row, int col) { return false; }
    };
    devTable = new JTable(tableModel);
    devTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
    devTable.getColumnModel().getColumn(4).setMinWidth(0);
    devTable.getColumnModel().getColumn(4).setMaxWidth(0);
    devTable.getColumnModel().getColumn(4).setWidth(0);
    pan.add(new JScrollPane(devTable), BorderLayout.CENTER);

    sorter = new TableRowSorter<>(tableModel);
    devTable.setRowSorter(sorter);

    // ---- Search action ----
    searchBtn.addActionListener(e -> filterTable());
    searchField.addActionListener(e -> filterTable());

    // ---- Back to All action ----
    backBtn.addActionListener(e -> {
        searchField.setText("");          // clear search field
        sorter.setRowFilter(null);        // remove filter
        updateSearchCounter();            // update label (will show "All developers: X")
    });

    // ---- View Full Profile button (bottom) ----
    JButton viewBtn = createColoredButton("View Full Profile");
    viewBtn.addActionListener(e -> {
        int sel = devTable.getSelectedRow();
        if (sel == -1) {
            JOptionPane.showMessageDialog(mainFrame, "Select a developer");
            return;
        }
        int modelRow = devTable.convertRowIndexToModel(sel);
        long devId = (long) tableModel.getValueAt(modelRow, 4);
        showDeveloperDetailDialog(devId);
        // After dialog closes, the table is still filtered – no reload needed
    });
    JPanel bot = new JPanel();
    bot.setBackground(Color.WHITE);
    bot.add(viewBtn);
    pan.add(bot, BorderLayout.SOUTH);

    return pan;
}



   private static void filterTable() {
    String text = searchField.getText().trim();
    if (text.isEmpty()) {
        sorter.setRowFilter(null);
    } else {
        sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text, 1, 2));
    }
    updateSearchCounter();   // refresh the label
}
   private static void loadBrowseTable() {
    tableModel.setRowCount(0);
    try {
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(
            "SELECT u.id, u.full_name, dp.skills, dp.contact_email " +
            "FROM users u LEFT JOIN developer_profiles dp ON u.id=dp.user_id " +
            "WHERE u.role='DEVELOPER' ORDER BY u.id");
        while (rs.next()) {
            long id = rs.getLong("id");
            int devNum = getRoleSpecificId(id, "DEVELOPER");

          
            String skills = rs.getString("skills");
            if (skills == null || skills.trim().isEmpty()) {
                skills = "N/A";
            }
            String email = rs.getString("contact_email");
            if (email == null || email.trim().isEmpty()) {
                email = "N/A";
            }

            Vector<Object> row = new Vector<>();
            row.add(devNum);
            row.add(rs.getString("full_name"));
            row.add(skills);
            row.add(email);
            row.add(id);
            tableModel.addRow(row);
        }
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(mainFrame, "Failed to load developers");
    }
    
    String currentFilter = searchField.getText().trim();
    if (!currentFilter.isEmpty()) {
        sorter.setRowFilter(RowFilter.regexFilter("(?i)" + currentFilter, 1, 2));
    } else {
        sorter.setRowFilter(null);
    }
    updateSearchCounter();
}
   
   private static void updateSearchCounter() {
    if (searchResultsLabel == null) return; // safety

    int total = tableModel.getRowCount(); // all rows in model (before filtering)
    String filterText = searchField.getText().trim();

    if (filterText.isEmpty()) {
        searchResultsLabel.setText("All developers: " + total);
    } else {
        // Get count of visible rows (after filter)
        int visible = devTable.getRowCount(); // only visible rows
        searchResultsLabel.setText(visible + " developers found for \"" + filterText + "\"");
    }
}

    // ========== HIRE REQUEST ==========
   private static void showDeveloperDetailDialog(long devId) {
    try {
        PreparedStatement ps = conn.prepareStatement(
            "SELECT u.full_name, dp.bio, dp.skills, dp.projects, dp.contact_email, dp.github_url, dp.portfolio_file " +
            "FROM users u LEFT JOIN developer_profiles dp ON u.id=dp.user_id WHERE u.id=?");
        ps.setLong(1, devId);
        ResultSet rs = ps.executeQuery();

       
        if (!rs.next() || rs.getString("bio") == null && rs.getString("skills") == null) {
            JOptionPane.showMessageDialog(mainFrame,
                "This developer has not completed a profile yet.\nAsk them to set up their portfolio.",
                "No Profile", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int devNum = getRoleSpecificId(devId, "DEVELOPER");
        StringBuilder info = new StringBuilder();
        info.append("Developer #").append(devNum)
            .append("\nName: ").append(rs.getString("full_name"))
            .append("\n\nBio:\n").append(rs.getString("bio"))
            .append("\n\nSkills: ").append(rs.getString("skills"))
            .append("\n\nProjects: ").append(rs.getString("projects"))
            .append("\n\nEmail: ").append(rs.getString("contact_email"));

        // GitHub 
        String github = rs.getString("github_url");
        if (github != null && !github.trim().isEmpty()) {
            info.append("\n\nGitHub: ").append(github);
        } else {
            info.append("\n\nGitHub: Not provided");
        }

        // Portfolio File 
        String portfolio = rs.getString("portfolio_file");
        if (portfolio != null && !portfolio.trim().isEmpty()) {
            info.append("\n\nPortfolio File: ").append(portfolio);
        } else {
            info.append("\n\nPortfolio File: Not uploaded");
        }

        
        JTextArea area = new JTextArea(info.toString());
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(500, 300));

        JButton hireBtn = createColoredButton("Send Hire Request");
        JPanel pan = new JPanel(new BorderLayout());
        pan.add(sp, BorderLayout.CENTER);
        JPanel btns = new JPanel();
        btns.add(hireBtn);
        pan.add(btns, BorderLayout.SOUTH);

        JDialog dlg = new JDialog(mainFrame, "Developer Profile", true);
        dlg.setContentPane(pan);
        dlg.pack();
        dlg.setSize(550, 400);
        dlg.setLocationRelativeTo(mainFrame);

        hireBtn.addActionListener(e -> {
            String msg = JOptionPane.showInputDialog(dlg,
                "Enter a short message to the developer:",
                "Hire Request", JOptionPane.PLAIN_MESSAGE);
            if (msg != null && !msg.trim().isEmpty()) {
                
                int emailChoice = JOptionPane.showConfirmDialog(dlg,
                    "Do you also want to notify the developer via email?",
                    "Send Email", JOptionPane.YES_NO_OPTION);
                boolean sendEmail = (emailChoice == JOptionPane.YES_OPTION);
                sendHireRequest(devId, msg.trim(), sendEmail);
                JOptionPane.showMessageDialog(dlg,
                    "Your hire request has been sent!",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
                dlg.dispose();
            }
        });
        dlg.setVisible(true);
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(mainFrame, "Error: " + e.getMessage());
    }
}

   private static void sendHireRequest(long devId, String message, boolean sendEmail) {
    try {
        PreparedStatement ps = conn.prepareStatement(
            "INSERT INTO hire_requests (client_id, developer_id, message, send_email) VALUES (?, ?, ?, ?)");
        ps.setLong(1, currentUserId);
        ps.setLong(2, devId);
        ps.setString(3, message);
        ps.setInt(4, sendEmail ? 1 : 0);
        ps.executeUpdate();
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(mainFrame, "Failed to send hire request: " + e.getMessage());
    }
}
    // ========== REQUESTS PANEL ==========
    private static JPanel createRequestsPanel() {
    JPanel pan = new JPanel(new BorderLayout());
    pan.setBackground(Color.WHITE);
    String[] cols = {"ID", "Client #", "Client Name", "Message", "Sent At", "Your Reply", "Actions"};

    
    requestsModel = new DefaultTableModel(cols, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    requestsTable = new JTable(requestsModel);
    requestsTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
    pan.add(new JScrollPane(requestsTable), BorderLayout.CENTER);

   
    JButton refreshBtn = createColoredButton("Refresh");
    refreshBtn.addActionListener(e -> loadDeveloperRequests());

    JButton replyBtn = createColoredButton("Reply to Selected");
    replyBtn.addActionListener(e -> replyToRequest());

   
    JPanel bot = new JPanel();
    bot.setBackground(Color.WHITE);
    bot.add(refreshBtn);
    bot.add(replyBtn);
    pan.add(bot, BorderLayout.SOUTH);

    return pan;
}
    private static void replyToRequest() {
    int sel = requestsTable.getSelectedRow();
    if (sel == -1) {
        JOptionPane.showMessageDialog(mainFrame, "Select a request to reply");
        return;
    }
    int modelRow = requestsTable.convertRowIndexToModel(sel);
    long requestId = (long) requestsModel.getValueAt(modelRow, 0);
    String reply = JOptionPane.showInputDialog(mainFrame,
        "Enter your reply message:", "Developer Reply",
        JOptionPane.PLAIN_MESSAGE);
    if (reply != null && !reply.trim().isEmpty()) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "UPDATE hire_requests SET response = ?, responded_at = NOW() WHERE id = ?");
            ps.setString(1, reply.trim());
            ps.setLong(2, requestId);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(mainFrame, "Reply sent successfully!");
            loadDeveloperRequests(); // refresh table
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(mainFrame,
                "Failed to save reply: " + e.getMessage());
        }
    }
}
    
    // ========== HOME PANEL (System Description) ==========
private static JPanel createHomePanel() {
    JPanel pan = new JPanel(new BorderLayout());
    pan.setBackground(Color.WHITE);

    
    String description = "Welcome to DevexMatch!\n\n" +
        "DevexMatch is a Freelance Developer Portfolio & Hiring Platform.\n" +
        "It connects skilled software developers with clients who need projects built.\n\n" +
        "? For Developers:\n" +
        "   • Create your professional profile (skills, projects, GitHub, portfolio file)\n" +
        "   • Get discovered by clients and receive hire requests\n" +
        "   • Manage your profile and view incoming requests\n\n" +
        "? For Clients:\n" +
        "   • Browse developer profiles and filter by skills\n" +
        "   • View full portfolio details and send hire requests\n" +
        "   • Find the perfect developer for your project\n\n" +
        "Start by navigating using the sidebar menu!";

    JTextArea descArea = new JTextArea(description);
    descArea.setFont(new Font("SansSerif", Font.PLAIN, 16));
    descArea.setForeground(new Color(50, 50, 50));
    descArea.setEditable(false);
    descArea.setLineWrap(true);
    descArea.setWrapStyleWord(true);
    descArea.setBackground(Color.WHITE);
    descArea.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

    pan.add(descArea, BorderLayout.CENTER);

   
    JLabel title = new JLabel("About DevexMatch", SwingConstants.CENTER);
    title.setFont(new Font("SansSerif", Font.BOLD, 24));
    title.setForeground(new Color(0, 80, 160));
    title.setBorder(BorderFactory.createEmptyBorder(15, 0, 10, 0));
    pan.add(title, BorderLayout.NORTH);

    return pan;
}

  private static void loadDeveloperRequests() {
    requestsModel.setRowCount(0);
    try {
        PreparedStatement ps = conn.prepareStatement(
            "SELECT h.id, h.client_id, u.full_name, h.message, h.created_at, h.response " +
            "FROM hire_requests h JOIN users u ON h.client_id=u.id " +
            "WHERE h.developer_id=? ORDER BY h.created_at DESC");
        ps.setLong(1, currentUserId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            long cid = rs.getLong("client_id");
            int cnum = getRoleSpecificId(cid, "CLIENT");
            Vector<Object> row = new Vector<>();
            row.add(rs.getLong("id"));
            row.add(cnum);
            row.add(rs.getString("full_name"));
            row.add(rs.getString("message"));
            row.add(rs.getTimestamp("created_at").toString());
            String response = rs.getString("response");
            row.add(response != null ? response : "(no reply)");
            row.add(""); 
            requestsModel.addRow(row);
        }
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(mainFrame, "Failed to load requests: " + e.getMessage());
    }
}
  
  private static JPanel createClientRequestsPanel() {
    JPanel pan = new JPanel(new BorderLayout());
    pan.setBackground(Color.WHITE);

    String[] cols = {"ID", "Dev #", "Dev Name", "Your Message", "Dev Reply", "Sent At"};
    //  isCellEditable false
    clientRequestsModel = new DefaultTableModel(cols, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    clientRequestsTable = new JTable(clientRequestsModel);
    clientRequestsTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
    pan.add(new JScrollPane(clientRequestsTable), BorderLayout.CENTER);

    JButton refreshBtn = createColoredButton("Refresh");
    refreshBtn.addActionListener(e -> loadClientRequests());
    JPanel bot = new JPanel();
    bot.setBackground(Color.WHITE);
    bot.add(refreshBtn);
    pan.add(bot, BorderLayout.SOUTH);

    return pan;
}
  private static void loadClientRequests() {
    clientRequestsModel.setRowCount(0);
    try {
        PreparedStatement ps = conn.prepareStatement(
            "SELECT h.id, h.developer_id, u.full_name, h.message, h.response, h.created_at " +
            "FROM hire_requests h JOIN users u ON h.developer_id = u.id " +
            "WHERE h.client_id = ? ORDER BY h.created_at DESC");
        ps.setLong(1, currentUserId);
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            long devId = rs.getLong("developer_id");
            int devNum = getRoleSpecificId(devId, "DEVELOPER");
            Vector<Object> row = new Vector<>();
            row.add(rs.getLong("id"));
            row.add(devNum);
            row.add(rs.getString("full_name"));
            row.add(rs.getString("message"));
            String reply = rs.getString("response");
            row.add(reply != null ? reply : "(no reply)");
            row.add(rs.getTimestamp("created_at").toString());
            clientRequestsModel.addRow(row);
        }
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(mainFrame,
            "Failed to load sent requests: " + e.getMessage());
    }
}

}