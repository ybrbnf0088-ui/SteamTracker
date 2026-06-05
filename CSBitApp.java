import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class CSBitApp extends JFrame {

    // --- ЦВЕТОВАЯ ПАЛИТРА ---
    private static final Color BG_BASE = new Color(11, 14, 17);
    private static final Color BG_PANEL = new Color(24, 26, 32);
    private static final Color TEXT_MAIN = new Color(234, 236, 239);
    private static final Color TEXT_MUTED = new Color(132, 142, 156);
    private static final Color ACCENT_BLUE = new Color(41, 98, 255);
    private static final Color ACCENT_ORANGE = new Color(255, 152, 0);
    private static final Color ACCENT_GREEN = new Color(14, 203, 129);
    private static final Color BORDER_COLOR = new Color(43, 49, 57);

    // --- СОСТОЯНИЕ ПРОГРАММЫ ---
    private boolean isPremium = false;
    private String currentUser = null;
    private List<MarketData> currentData = new ArrayList<>();

    // --- ЭЛЕМЕНТЫ ИНТЕРФЕЙСА ---
    private JPanel authPanel, profilePanel, adBanner;
    private JLabel welcomeLabel, roleLabel;
    private JTextField loginField, skinField, startDateField, endDateField, alertField;
    private JPasswordField passField;
    private JButton buyProBtn, downloadBtn, alertBtn;
    
    private CustomChartPanel sellChart, buyChart, volumeChart;

    public CSBitApp() {
        setTitle("CS BIT Pro - Desktop Trading Terminal");
        setSize(1200, 900);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_BASE);
        setLayout(new BorderLayout());

        // 1. ВЕРХНЯЯ ПАНЕЛЬ
        JPanel navbar = new JPanel(new BorderLayout());
        navbar.setBackground(BG_PANEL);
        navbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        navbar.setPreferredSize(new Dimension(getWidth(), 60));

        JLabel logo = new JLabel("  CS BIT");
        logo.setFont(new Font("SansSerif", Font.BOLD, 24));
        logo.setForeground(Color.WHITE);
        navbar.add(logo, BorderLayout.WEST);

        authPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 15));
        authPanel.setBackground(BG_PANEL);
        loginField = createStyledTextField("Логин (admin)", 120);
        passField = new JPasswordField(10);
        passField.setBackground(BG_BASE); passField.setForeground(Color.WHITE);
        JButton loginBtn = createStyledButton("Войти", ACCENT_BLUE);
        loginBtn.addActionListener(e -> login());
        authPanel.add(loginField);
        authPanel.add(passField);
        authPanel.add(loginBtn);

        profilePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        profilePanel.setBackground(BG_PANEL);
        welcomeLabel = new JLabel("");
        welcomeLabel.setForeground(Color.WHITE);
        roleLabel = new JLabel("BASIC");
        roleLabel.setOpaque(true); roleLabel.setBackground(Color.GRAY); roleLabel.setForeground(Color.WHITE);
        
        buyProBtn = createStyledButton("💎 Купить PRO", new Color(252, 213, 53));
        buyProBtn.setForeground(Color.BLACK);
        buyProBtn.addActionListener(e -> showVipModal());
        
        JButton logoutBtn = createStyledButton("Выйти", BORDER_COLOR);
        logoutBtn.addActionListener(e -> logout());
        
        profilePanel.add(welcomeLabel);
        profilePanel.add(roleLabel);
        profilePanel.add(buyProBtn);
        profilePanel.add(logoutBtn);
        profilePanel.setVisible(false);

        JPanel navRight = new JPanel(new CardLayout());
        navRight.add(authPanel, "AUTH");
        navRight.add(profilePanel, "PROFILE");
        navbar.add(navRight, BorderLayout.EAST);
        add(navbar, BorderLayout.NORTH);

        // 2. ЦЕНТРАЛЬНАЯ ПАНЕЛЬ
        JPanel mainContent = new JPanel();
        mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
        mainContent.setBackground(BG_BASE);
        mainContent.setBorder(new EmptyBorder(20, 20, 20, 20));

        adBanner = new JPanel(new BorderLayout());
        adBanner.setBackground(BG_PANEL);
        adBanner.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 2, true));
        adBanner.setMaximumSize(new Dimension(800, 100));
        adBanner.setPreferredSize(new Dimension(800, 100));
        JLabel adText = new JLabel("МЕСТО ДЛЯ ВАШЕЙ РЕКЛАМЫ (GIF/PNG)", SwingConstants.CENTER);
        adText.setForeground(TEXT_MUTED);
        adBanner.add(adText, BorderLayout.CENTER);
        mainContent.add(adBanner);
        mainContent.add(Box.createRigidArea(new Dimension(0, 20)));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        controls.setBackground(BG_PANEL);
        controls.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        skinField = createStyledTextField("AWP | Asiimov (Field-Tested)", 250);
        
        LocalDate today = LocalDate.now();
        startDateField = createStyledTextField(today.minusMonths(1).toString(), 100);
        endDateField = createStyledTextField(today.toString(), 100);
        
        JButton analyzeBtn = createStyledButton("Анализ", ACCENT_BLUE);
        analyzeBtn.addActionListener(e -> fetchDataAndDraw());

        controls.add(new JLabel("Скин:") {{ setForeground(TEXT_MUTED); }}); controls.add(skinField);
        controls.add(new JLabel("С:") {{ setForeground(TEXT_MUTED); }}); controls.add(startDateField);
        controls.add(new JLabel("По:") {{ setForeground(TEXT_MUTED); }}); controls.add(endDateField);
        controls.add(analyzeBtn);
        mainContent.add(controls);
        mainContent.add(Box.createRigidArea(new Dimension(0, 20)));

        sellChart = new CustomChartPanel("Цена Продаж (RUB)", ACCENT_BLUE, false);
        buyChart = new CustomChartPanel("Цена Покупки (Buy Orders)", ACCENT_ORANGE, false);
        volumeChart = new CustomChartPanel("Объем (шт)", ACCENT_GREEN, true);

        mainContent.add(sellChart);
        mainContent.add(Box.createRigidArea(new Dimension(0, 15)));
        mainContent.add(buyChart);
        mainContent.add(Box.createRigidArea(new Dimension(0, 15)));
        mainContent.add(volumeChart);
        mainContent.add(Box.createRigidArea(new Dimension(0, 20)));

        JPanel bottomControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 10));
        bottomControls.setBackground(BG_BASE);
        alertField = createStyledTextField("Целевая цена", 150);
        alertBtn = createStyledButton("Установить Alert", ACCENT_BLUE);
        alertBtn.addActionListener(e -> handleProAction("alert"));
        downloadBtn = createStyledButton("Скачать отчет (CSV)", ACCENT_GREEN);
        downloadBtn.addActionListener(e -> handleProAction("csv"));

        bottomControls.add(alertField);
        bottomControls.add(alertBtn);
        bottomControls.add(downloadBtn);
        mainContent.add(bottomControls);

        JScrollPane scrollPane = new JScrollPane(mainContent);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        fetchDataAndDraw();
    }

    private void login() {
        String user = loginField.getText();
        String pass = new String(passField.getPassword());

        if (user.equals("admin") && pass.equals("123")) {
            currentUser = user; isPremium = true;
        } else if (user.equals("guest") && pass.equals("000")) {
            currentUser = user; isPremium = false;
        } else {
            JOptionPane.showMessageDialog(this, "Неверный логин/пароль!");
            return;
        }

        authPanel.setVisible(false);
        profilePanel.setVisible(true);
        welcomeLabel.setText("Привет, " + currentUser);
        
        if (isPremium) {
            roleLabel.setText(" PRO ");
            roleLabel.setBackground(new Color(252, 213, 53));
            roleLabel.setForeground(Color.BLACK);
            adBanner.setVisible(false);
            buyProBtn.setVisible(false);
        } else {
            roleLabel.setText(" BASIC ");
            roleLabel.setBackground(Color.GRAY);
            roleLabel.setForeground(Color.WHITE);
            adBanner.setVisible(true);
            buyProBtn.setVisible(true);
        }
    }

    private void logout() {
        currentUser = null; isPremium = false;
        authPanel.setVisible(true);
        profilePanel.setVisible(false);
        adBanner.setVisible(true);
    }

    private void handleProAction(String action) {
        if (currentUser == null || !isPremium) {
            showVipModal();
            return;
        }
        if (action.equals("alert")) {
            JOptionPane.showMessageDialog(this, "Уведомление установлено на " + alertField.getText() + " руб.");
        } else if (action.equals("csv")) {
            generateCsv();
        }
    }

    private void showVipModal() {
        JDialog modal = new JDialog(this, "Стать PRO", true);
        modal.setSize(400, 350);
        modal.setLocationRelativeTo(this);
        modal.getContentPane().setBackground(BG_PANEL);
        modal.setLayout(new BoxLayout(modal.getContentPane(), BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Подписка CS BIT PRO", SwingConstants.CENTER);
        title.setForeground(Color.WHITE); title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel features = new JLabel("<html><ul style='color:#EAECEF;'>" +
                "<li>🚫 Отключение рекламы</li>" +
                "<li>📊 Выгрузка отчетов в CSV</li>" +
                "<li>🔔 Установка Push-уведомлений</li></ul></html>");
        features.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel price = new JLabel("39.9 ₽ / месяц");
        price.setForeground(ACCENT_GREEN); price.setFont(new Font("SansSerif", Font.BOLD, 24));
        price.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton buyBtn = createStyledButton("Оплатить Картой", ACCENT_BLUE);
        buyBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        buyBtn.addActionListener(e -> {
            JOptionPane.showMessageDialog(modal, "Оплата успешна! Вы теперь PRO.");
            isPremium = true;
            if (currentUser != null) {
                roleLabel.setText(" PRO ");
                roleLabel.setBackground(new Color(252, 213, 53));
                adBanner.setVisible(false);
                buyProBtn.setVisible(false);
            }
            modal.dispose();
        });

        modal.add(Box.createRigidArea(new Dimension(0, 20)));
        modal.add(title); modal.add(Box.createRigidArea(new Dimension(0, 10)));
        modal.add(features); modal.add(Box.createRigidArea(new Dimension(0, 20)));
        modal.add(price); modal.add(Box.createRigidArea(new Dimension(0, 20)));
        modal.add(buyBtn);
        modal.setVisible(true);
    }

    private void fetchDataAndDraw() {
        currentData.clear();
        LocalDate start = LocalDate.parse(startDateField.getText());
        LocalDate end = LocalDate.parse(endDateField.getText());
        
        double currentSell = 1500.0;
        Random r = new Random();

        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            currentSell = currentSell + (r.nextDouble() * 40 - 20);
            double sell = Math.max(100, currentSell);
            double buy = sell * (0.95 - r.nextDouble() * 0.03);
            int vol = r.nextInt(100) + 10;
            currentData.add(new MarketData(date.toString(), sell, buy, vol));
        }

        sellChart.updateData(currentData, 1);
        buyChart.updateData(currentData, 2);
        volumeChart.updateData(currentData, 3);
    }

    private void generateCsv() {
        File file = new File("CSBIT_Report_" + skinField.getText().replaceAll("[^a-zA-Z0-9]", "") + ".csv");
        try (PrintWriter writer = new PrintWriter(file, StandardCharsets.UTF_8)) {
            writer.write('\ufeff'); // BOM
            writer.println("Дата;Цена Продажи;Цена Покупки;Объем");
            for (MarketData d : currentData) {
                writer.printf("%s;%.2f;%.2f;%d%n", d.date, d.sellPrice, d.buyPrice, d.volume);
            }
            JOptionPane.showMessageDialog(this, "Отчет сохранен:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка записи CSV!");
        }
    }

    private JTextField createStyledTextField(String text, int width) {
        JTextField tf = new JTextField(text);
        tf.setPreferredSize(new Dimension(width, 35));
        tf.setBackground(BG_BASE);
        tf.setForeground(Color.WHITE);
        tf.setCaretColor(Color.WHITE);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)));
        return tf;
    }

    private JButton createStyledButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    class MarketData {
        String date; double sellPrice; double buyPrice; int volume;
        MarketData(String d, double s, double b, int v) { date = d; sellPrice = s; buyPrice = b; volume = v; }
    }

    // =========================================================
    // ОБНОВЛЕННЫЙ ДВИЖОК ОТРИСОВКИ С ОСЯМИ (X и Y)
    // =========================================================
    class CustomChartPanel extends JPanel {
        private String title;
        private Color lineColor;
        private boolean isBarChart;
        private List<Double> values = new ArrayList<>();
        private List<String> dates = new ArrayList<>(); // Теперь мы сохраняем даты для оси X

        public CustomChartPanel(String title, Color color, boolean isBar) {
            this.title = title;
            this.lineColor = color;
            this.isBarChart = isBar;
            setBackground(BG_PANEL);
            setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
            setMinimumSize(new Dimension(800, 250));
            setPreferredSize(new Dimension(800, 250));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));
        }

        public void updateData(List<MarketData> data, int type) {
            values.clear();
            dates.clear();
            for (MarketData md : data) {
                if (type == 1) values.add(md.sellPrice);
                else if (type == 2) values.add(md.buyPrice);
                else values.add((double) md.volume);
                
                // Укорачиваем дату с "2026-05-01" до "01.05" для красоты
                String[] parts = md.date.split("-");
                if (parts.length == 3) {
                    dates.add(parts[2] + "." + parts[1]);
                } else {
                    dates.add(md.date);
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (values.isEmpty()) return;

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            
            // ВАЖНО: Делаем отступы, чтобы текст осей поместился
            int paddingLeft = 65;   // Место слева под значения цены
            int paddingRight = 20;
            int paddingTop = 45;    // Место сверху, чтобы график не налезал на заголовок
            int paddingBottom = 25; // Место снизу под даты

            int chartW = w - paddingLeft - paddingRight;
            int chartH = h - paddingTop - paddingBottom;

            double max = values.stream().mapToDouble(v -> v).max().orElse(1);
            double min = isBarChart ? 0 : values.stream().mapToDouble(v -> v).min().orElse(0);

            // 1. Отрисовка названия графика
            g2.setColor(TEXT_MUTED);
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            g2.drawString(title, paddingLeft, 25);

            // 2. Отрисовка горизонтальной сетки и Значений по Оси Y (Цены)
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            int numGridLines = 5;
            for (int i = 0; i < numGridLines; i++) {
                int y = paddingTop + i * chartH / (numGridLines - 1);
                
                // Рисуем пунктирную или сплошную линию сетки
                g2.setColor(BORDER_COLOR);
                g2.drawLine(paddingLeft, y, w - paddingRight, y);

                // Рисуем текст (цифры) слева
                g2.setColor(TEXT_MUTED);
                double val = max - i * (max - min) / (numGridLines - 1);
                // Если это объемы (BarChart), то числа целые, иначе - с копейками
                String label = isBarChart ? String.valueOf((int)val) : String.format(Locale.US, "%.2f", val);
                g2.drawString(label, 10, y + 4); 
            }

            double xScale = (double) chartW / Math.max(1, values.size() - 1);
            double yScale = (double) chartH / Math.max(0.0001, max - min);

            // 3. Отрисовка Значений по Оси X (Даты внизу)
            g2.setColor(TEXT_MUTED);
            int numDateLabels = Math.min(7, values.size()); // Показывать максимум 7 дат, чтобы не было каши
            for (int i = 0; i < numDateLabels; i++) {
                int index = i * (values.size() - 1) / Math.max(1, numDateLabels - 1);
                if (index >= 0 && index < dates.size()) {
                    int x = paddingLeft + (int) (index * xScale);
                    String dateStr = dates.get(index);
                    // Центрируем текст
                    int strWidth = g2.getFontMetrics().stringWidth(dateStr);
                    g2.drawString(dateStr, x - strWidth / 2, h - 5);
                }
            }

            // 4. Отрисовка самого графика (линии или бары)
            if (isBarChart) {
                int barWidth = Math.max(1, (int) xScale - 2);
                for (int i = 0; i < values.size(); i++) {
                    int x = paddingLeft + (int) (i * xScale) - barWidth / 2;
                    int barHeight = (int) ((values.get(i) - min) * yScale);
                    int y = h - paddingBottom - barHeight;
                    
                    if (i > 0 && values.get(i) >= values.get(i-1)) g2.setColor(ACCENT_GREEN);
                    else g2.setColor(new Color(246, 70, 93));

                    g2.fillRect(x, y, barWidth, barHeight);
                }
            } else {
                Path2D.Double path = new Path2D.Double();
                Path2D.Double fillPath = new Path2D.Double();
                
                path.moveTo(paddingLeft, h - paddingBottom - (values.get(0) - min) * yScale);
                fillPath.moveTo(paddingLeft, h - paddingBottom);
                fillPath.lineTo(paddingLeft, h - paddingBottom - (values.get(0) - min) * yScale);

                for (int i = 1; i < values.size(); i++) {
                    double x = paddingLeft + i * xScale;
                    double y = h - paddingBottom - (values.get(i) - min) * yScale;
                    path.lineTo(x, y);
                    fillPath.lineTo(x, y);
                }
                
                fillPath.lineTo(paddingLeft + (values.size() - 1) * xScale, h - paddingBottom);
                fillPath.closePath();

                g2.setColor(new Color(lineColor.getRed(), lineColor.getGreen(), lineColor.getBlue(), 30));
                g2.fill(fillPath);

                g2.setColor(lineColor);
                g2.setStroke(new BasicStroke(2.5f));
                g2.draw(path);
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new CSBitApp().setVisible(true);
        });
    }
}