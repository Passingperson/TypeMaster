package com.typemaster;

import javax.swing.*;
import javax.swing.text.*;
import javax.swing.event.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.List;
import javax.swing.Timer;

public class TypingTutor extends JFrame {
    // UI Components
    private JTextPane originalTextPane;
    private JTextPane inputTextPane;
    private JLabel statusLabel;
    private JRadioButton practiceMode;
    private JRadioButton timedMode;
    private JSpinner timeSpinner;
    private JButton loadFileButton;
    private JButton randomWebButton;
    private JButton retryButton;
    private JButton nextButton;

    // Data
    private String currentOriginal = "";
    private Instant startTime;
    private Timer countdownTimer;
    private int remainingSeconds;
    private boolean isTimedModeActive = false;
    private boolean inputEnabled = true;
    private Timer statsUpdateTimer;

    // 高亮延迟更新标志
    private boolean highlightUpdatePending = false;

    private static final Font TEXT_FONT = new Font("Monospaced", Font.PLAIN, 16);
    private static final Color BG_COLOR = new Color(248, 248, 255);
    private static final Color PANEL_BG = new Color(240, 248, 255);
    private static final Color BUTTON_COLOR = new Color(70, 130, 180);

    // 内置本地名言库
    private static final List<String> LOCAL_QUOTES = Arrays.asList(
            "The only way to do great work is to love what you do. —— Steve Jobs",
            "生活就像一盒巧克力，你永远不知道你会得到什么。 —— 《阿甘正传》",
            "To be or not to be, that is the question. —— Shakespeare",
            "学而不思则罔，思而不学则殆。 —— 孔子",
            "Stay hungry, stay foolish. —— Steve Jobs",
            "失败乃成功之母。",
            "Code is poetry. —— Unknown",
            "行胜于言。 —— 清华大学校风",
            "The future belongs to those who believe in the beauty of their dreams. —— Eleanor Roosevelt",
            "千里之行，始于足下。 —— 老子",
            "Java is to JavaScript what car is to carpet. —— Chris Heilmann",
            "Practice makes perfect.",
            "不要等待机会，而要创造机会。",
            "Keep calm and code on.",
            "知识就是力量。 —— 培根",
            "Simplicity is the soul of efficiency. —— Austin Freeman",
            "所谓天才，不过是每天积累成才。",
            "The best time to plant a tree was 20 years ago. The second best time is now.",
            "纸上得来终觉浅，绝知此事要躬行。 —— 陆游",
            "Talk is cheap. Show me the code. —— Linus Torvalds"
    );
    private static final Random RANDOM = new Random();

    public TypingTutor() {
        System.out.println("1. 开始构造");
        initLookAndFeel();
        System.out.println("2. 外观设置完成");
        initComponents();
        System.out.println("3. 组件初始化完成");
        setOriginalText(getRandomLocalQuote());
        System.out.println("4. 设置初始文案完成");
        setVisible(true);
    }

    private void initLookAndFeel() {
        try {
            // 使用跨平台的 Metal 外观，避免系统外观覆盖按钮颜色
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            // 可选：设置 Metal 主题为 Ocean（默认）
        } catch (Exception e) {
            e.printStackTrace();
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private void initComponents() {
        setTitle("TypeMaster - 打字练习器");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 750);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_COLOR);
        setLayout(new BorderLayout(15, 15));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        topPanel.setOpaque(false);
        loadFileButton = createStyledButton("📁 导入文件 (.txt)");
        randomWebButton = createStyledButton("🌐 随机名言");
        topPanel.add(loadFileButton);
        topPanel.add(randomWebButton);

        practiceMode = new JRadioButton("练习模式 (不限时)", true);
        timedMode = new JRadioButton("限时模式");
        practiceMode.setBackground(null);
        timedMode.setBackground(null);
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(practiceMode);
        modeGroup.add(timedMode);
        timeSpinner = new JSpinner(new SpinnerNumberModel(60, 10, 600, 5));
        timeSpinner.setPreferredSize(new Dimension(70, 28));
        timeSpinner.setEnabled(false);
        topPanel.add(practiceMode);
        topPanel.add(timedMode);
        topPanel.add(new JLabel("倒计时(秒):"));
        topPanel.add(timeSpinner);

        retryButton = createStyledButton("🔄 重试");
        nextButton = createStyledButton("⏩ 下一段");
        topPanel.add(retryButton);
        topPanel.add(nextButton);

        add(topPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridLayout(2, 1, 15, 15));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        originalTextPane = createTextPane();
        originalTextPane.setEditable(false);
        originalTextPane.setBackground(new Color(245, 245, 220));
        JScrollPane originalScroll = new JScrollPane(originalTextPane);
        originalScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 130, 180), 2),
                "📄 原文", TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 14), new Color(70, 130, 180)));

        inputTextPane = createTextPane();
        inputTextPane.setBackground(Color.WHITE);
        // 文档监听器（延迟更新高亮，防止卡顿和光标问题）
        inputTextPane.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { scheduleHighlightUpdate(); }
            @Override public void removeUpdate(DocumentEvent e) { scheduleHighlightUpdate(); }
            @Override public void changedUpdate(DocumentEvent e) { scheduleHighlightUpdate(); }
        });
        inputTextPane.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!inputEnabled) return;
                if (startTime == null && !isTimedModeActive && practiceMode.isSelected()) {
                    startTime = Instant.now();
                    startStatusUpdateTimer();
                }
                if (timedMode.isSelected() && countdownTimer == null && remainingSeconds > 0) {
                    startCountdown();
                }
            }
        });

        JScrollPane inputScroll = new JScrollPane(inputTextPane);
        inputScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 130, 180), 2),
                "✍️ 输入区（错误字符显示红色）", TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 14), new Color(70, 130, 180)));

        centerPanel.add(originalScroll);
        centerPanel.add(inputScroll);
        add(centerPanel, BorderLayout.CENTER);

        statusLabel = new JLabel("✨ 就绪，请选择文案开始练习 ✨", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 14));
        statusLabel.setForeground(new Color(60, 60, 60));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(statusLabel, BorderLayout.SOUTH);

        // 事件绑定
        loadFileButton.addActionListener(e -> loadFromFile());
        randomWebButton.addActionListener(e -> loadRandomFromWebWithFallback());
        retryButton.addActionListener(e -> retryCurrent());
        nextButton.addActionListener(e -> loadNext());
        practiceMode.addActionListener(e -> {
            timeSpinner.setEnabled(false);
            stopTimer();
            resetTimerState();
            enableInput(true);
        });
        timedMode.addActionListener(e -> {
            timeSpinner.setEnabled(true);
            remainingSeconds = (int) timeSpinner.getValue();
            stopTimer();
            resetTimerState();
            enableInput(true);
        });
    }

    private void scheduleHighlightUpdate() {
        if (highlightUpdatePending) return;
        highlightUpdatePending = true;
        SwingUtilities.invokeLater(() -> {
            highlightUpdatePending = false;
            updateHighlightsAndStats();
        });
    }

    private JTextPane createTextPane() {
        JTextPane pane = new JTextPane();
        pane.setFont(TEXT_FONT);
        pane.setMargin(new Insets(10, 10, 10, 10));
        return pane;
    }

    private JButton createStyledButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        // 强制背景和前景
        button.setBackground(BUTTON_COLOR);
        button.setForeground(Color.WHITE);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        // 取消某些 L&F 的特殊按钮类型
        button.putClientProperty("JButton.buttonType", null);
        // 边框
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(50, 100, 150), 1),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // 悬停效果
        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBackground(new Color(100, 150, 200));
            }
            public void mouseExited(MouseEvent e) {
                button.setBackground(BUTTON_COLOR);
            }
        });
        return button;
    }

    private void stopTimer() {
        if (countdownTimer != null) { countdownTimer.stop(); countdownTimer = null; }
        if (statsUpdateTimer != null) { statsUpdateTimer.stop(); statsUpdateTimer = null; }
    }

    private void setOriginalText(String text) {
        currentOriginal = text == null ? "" : text;
        originalTextPane.setText(currentOriginal);
        inputTextPane.setText("");
        stopTimer();
        resetTimerState();
        if (timedMode.isSelected()) {
            remainingSeconds = (int) timeSpinner.getValue();
            isTimedModeActive = false;
        } else {
            startTime = null;
        }
        enableInput(true);
        updateStatusMessage("✅ 新文案已加载，开始打字吧！");
        updateHighlightsAndStats();
    }

    private void resetTimerState() {
        startTime = null;
        isTimedModeActive = false;
        if (statsUpdateTimer != null) {
            statsUpdateTimer.stop();
            statsUpdateTimer = null;
        }
    }

    private void startStatusUpdateTimer() {
        if (statsUpdateTimer != null) statsUpdateTimer.stop();
        statsUpdateTimer = new Timer(1000, e -> updateStatsOnly());
        statsUpdateTimer.start();
    }

    private void updateStatsOnly() { updateStatusMessage(computeStats()); }

    private void startCountdown() {
        if (countdownTimer != null) return;
        isTimedModeActive = true;
        countdownTimer = new Timer(1000, e -> {
            if (!inputEnabled || remainingSeconds <= 0) {
                if (remainingSeconds <= 0) {
                    countdownTimer.stop();
                    countdownTimer = null;
                    inputEnabled = false;
                    inputTextPane.setEditable(false);
                    updateStatusMessage("⏰ 时间到！练习结束。点击「重试」继续");
                }
                return;
            }
            remainingSeconds--;
            updateStatusMessage(computeStats());
            if (remainingSeconds == 0) {
                countdownTimer.stop();
                countdownTimer = null;
                inputEnabled = false;
                inputTextPane.setEditable(false);
                updateStatusMessage("⏰ 时间到！练习结束。");
            }
        });
        countdownTimer.start();
    }

    private void enableInput(boolean enable) {
        inputEnabled = enable;
        inputTextPane.setEditable(enable);
        inputTextPane.setBackground(enable ? Color.WHITE : new Color(240, 240, 240));
    }

    private String computeStats() {
        if (currentOriginal.isEmpty()) return "请先加载原文";
        String input = inputTextPane.getText();
        int correct = countCorrectChars(input, currentOriginal);
        int totalOriginal = currentOriginal.length();
        double accuracy = totalOriginal == 0 ? 0 : (correct * 100.0 / totalOriginal);

        long usedSeconds = 0;
        if (practiceMode.isSelected() && startTime != null) {
            usedSeconds = Duration.between(startTime, Instant.now()).getSeconds();
        } else if (timedMode.isSelected() && isTimedModeActive) {
            usedSeconds = ((int) timeSpinner.getValue()) - remainingSeconds;
            if (usedSeconds < 0) usedSeconds = 0;
        }

        int speed = 0;
        if (usedSeconds > 0) speed = (int) (correct * 60.0 / usedSeconds);

        String modeInfo = practiceMode.isSelected() ?
                String.format("⏱️ 用时: %d 秒", usedSeconds) :
                String.format("⏳ 剩余: %d 秒", remainingSeconds);
        return String.format("🎯 正确率: %.1f%%  |  %s  |  🚀 速度: %d 字符/分钟  (✔️ %d / %d)",
                accuracy, modeInfo, speed, correct, totalOriginal);
    }

    public static int countCorrectChars(String input, String original) {
        if (input == null || original == null) return 0;
        int len = Math.min(input.length(), original.length());
        int correct = 0;
        for (int i = 0; i < len; i++) {
            if (input.charAt(i) == original.charAt(i)) correct++;
        }
        return correct;
    }

    private void updateHighlightsAndStats() {
        if (currentOriginal.isEmpty()) return;
        String input = inputTextPane.getText();
        StyledDocument doc = inputTextPane.getStyledDocument();

        Style defaultStyle = inputTextPane.getStyle("default");
        if (defaultStyle == null) {
            defaultStyle = inputTextPane.addStyle("default", null);
            StyleConstants.setForeground(defaultStyle, Color.BLACK);
        }
        Style errorStyle = inputTextPane.getStyle("error");
        if (errorStyle == null) {
            errorStyle = inputTextPane.addStyle("error", null);
            StyleConstants.setForeground(errorStyle, Color.RED);
        }

        try {
            int docLength = doc.getLength();
            int minLen = Math.min(input.length(), currentOriginal.length());

            if (docLength > 0) {
                doc.setCharacterAttributes(0, docLength, defaultStyle, false);
            }

            for (int i = 0; i < minLen; i++) {
                if (input.charAt(i) != currentOriginal.charAt(i)) {
                    if (i < docLength) {
                        doc.setCharacterAttributes(i, 1, errorStyle, false);
                    }
                }
            }
            if (input.length() > currentOriginal.length() && currentOriginal.length() < docLength) {
                int start = currentOriginal.length();
                int length = docLength - start;
                if (length > 0) {
                    doc.setCharacterAttributes(start, length, errorStyle, false);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        updateStatusMessage(computeStats());
    }

    private void updateStatusMessage(String msg) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(msg));
    }

    private void loadFromFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("文本文件", "txt"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                if (content.startsWith("\uFEFF")) content = content.substring(1);
                setOriginalText(content);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "读取文件失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadRandomFromWebWithFallback() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    return fetchQuoteFromNetwork();
                } catch (Exception e) {
                    return null;
                }
            }
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                String quote;
                try {
                    quote = get();
                    if (quote == null || quote.isEmpty()) throw new Exception();
                } catch (Exception e) {
                    quote = getRandomLocalQuote();
                    updateStatusMessage("⚠️ 网络不可用，已使用本地名言库");
                }
                setOriginalText(quote);
            }
        }.execute();
    }

    private String fetchQuoteFromNetwork() throws Exception {
        URL url = new URI("https://api.quotable.io/random").toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        conn.setRequestProperty("User-Agent", "TypeMaster/1.0");
        if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) throw new IOException("HTTP error");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder json = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) json.append(line);
            return parseQuoteFromJson(json.toString());
        } finally {
            conn.disconnect();
        }
    }

    private String parseQuoteFromJson(String json) {
        String content = extractJsonString(json, "content");
        String author = extractJsonString(json, "author");
        if (content == null) return getRandomLocalQuote();
        return content + " —— " + (author == null ? "Unknown" : author);
    }

    private String extractJsonString(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start == -1) return null;
        start += search.length();
        int end = json.indexOf("\"", start);
        if (end == -1) return null;
        return json.substring(start, end).replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private String getRandomLocalQuote() {
        return LOCAL_QUOTES.get(RANDOM.nextInt(LOCAL_QUOTES.size()));
    }

    private void retryCurrent() {
        inputTextPane.setText("");
        stopTimer();
        resetTimerState();
        if (timedMode.isSelected()) {
            remainingSeconds = (int) timeSpinner.getValue();
            isTimedModeActive = false;
        }
        enableInput(true);
        updateStatusMessage("🔄 已重试，重新开始练习");
    }

    private void loadNext() {
        int choice = JOptionPane.showOptionDialog(this,
                "选择新文案来源", "下一段",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, new Object[]{"🌐 随机名言（网络）", "📁 从文件导入"}, "🌐 随机名言（网络）");
        if (choice == 0) loadRandomFromWebWithFallback();
        else if (choice == 1) loadFromFile();
    }

    public static void main(String[] args) {
        System.out.println("main方法已启动 - 启动打字器");
        SwingUtilities.invokeLater(() -> {
            try {
                new TypingTutor();
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "启动失败: " + e.getMessage());
            }
        });
    }
}