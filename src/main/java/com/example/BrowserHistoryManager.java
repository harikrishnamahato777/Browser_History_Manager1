package com.example;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.PrintWriter;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Stack;
import okhttp3.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class BrowserHistoryManager extends JFrame {

    // Doubly linked list node
    class Node {
        String url;
        String time;
        Node prev, next;
        Node(String url) { this.url = url; this.time = LocalDateTime.now().toString(); }
    }

    Node head = null, current = null;
    Stack<String> backStack = new Stack<>();
    Stack<String> forwardStack = new Stack<>();
    HashMap<String, Integer> visitCount = new HashMap<>();

    JTextField urlField = new JTextField(25);
    JTextArea historyArea = new JTextArea(15, 30);

    JButton visitBtn = new JButton("Visit");
    JButton backBtn = new JButton("Back");
    JButton forwardBtn = new JButton("Forward");
    JButton showHistoryBtn = new JButton("Show History");
    JButton deleteUrlBtn = new JButton("Delete URL");
    JButton exportBtn = new JButton("Export CSV");
    JButton analyticsBtn = new JButton("Analytics");
    JButton themeBtn = new JButton("Dark Mode");

    boolean darkMode = false;

    private static final String VT_API_KEY = "156140675fb4ee35cd24e65cd14948a8cf9b6a3088eb2a1dd167350e380d3d28";

    public BrowserHistoryManager() {
        setTitle("Browser History Manager");
        setSize(1200, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        topPanel.add(urlField);
        topPanel.add(visitBtn);
        topPanel.add(backBtn);
        topPanel.add(forwardBtn);
        topPanel.add(showHistoryBtn);
        topPanel.add(deleteUrlBtn);
        topPanel.add(exportBtn);
        topPanel.add(analyticsBtn);
        topPanel.add(themeBtn);

        historyArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(historyArea);

        add(topPanel, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        // Button actions
        visitBtn.addActionListener(e -> visitPage());
        backBtn.addActionListener(e -> goBack());
        forwardBtn.addActionListener(e -> goForward());
        showHistoryBtn.addActionListener(e -> showHistory());
        deleteUrlBtn.addActionListener(e -> deleteUrl());
        exportBtn.addActionListener(e -> exportCSV());
        analyticsBtn.addActionListener(e -> showAnalytics());
        themeBtn.addActionListener(e -> toggleTheme(topPanel));

        setShortcuts(topPanel);
        applyLightTheme(topPanel);
        setVisible(true);
    }

    private void setShortcuts(JPanel panel) {
        urlField.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_L, KeyEvent.CTRL_DOWN_MASK), "focusUrl");
        urlField.getActionMap().put("focusUrl", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { urlField.requestFocus(); }
        });
        historyArea.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_E, KeyEvent.CTRL_DOWN_MASK), "exportCsv");
        historyArea.getActionMap().put("exportCsv", new AbstractAction() { public void actionPerformed(ActionEvent e) { exportCSV(); }});
        historyArea.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_A, KeyEvent.CTRL_DOWN_MASK), "analytics");
        historyArea.getActionMap().put("analytics", new AbstractAction() { public void actionPerformed(ActionEvent e) { showAnalytics(); }});
        historyArea.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_D, KeyEvent.CTRL_DOWN_MASK), "toggleTheme");
        historyArea.getActionMap().put("toggleTheme", new AbstractAction() { public void actionPerformed(ActionEvent e) { toggleTheme(panel); }});
    }

    private void visitPage() {
        String url = urlField.getText().trim();
        if (url.isEmpty()) return;
        if (!url.startsWith("http")) url = "https://" + url;

        // VirusTotal check
        if (!isUrlSafeVirusTotal(url)) {
            JOptionPane.showMessageDialog(this, "⚠ Malicious URL detected!", "Security Alert", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (current != null) backStack.push(current.url);
        forwardStack.clear();

        visitCount.put(url, visitCount.getOrDefault(url, 0) + 1);
        Node node = new Node(url);
        if (head == null) head = current = node;
        else {
            current.next = node;
            node.prev = current;
            current = node;
        }

        updateHistory();
        openBrowser(url);
        urlField.setText("");
    }

    private void goBack() {
        if (current != null && current.prev != null) {
            forwardStack.push(current.url);
            current = current.prev;
            urlField.setText(current.url);
            updateHistory();
            openBrowser(current.url);
        } else JOptionPane.showMessageDialog(this, "No more back history.");
    }

    private void goForward() {
        if (!forwardStack.isEmpty()) {
            String forwardUrl = forwardStack.pop();
            backStack.push(current.url);
            current = findNode(forwardUrl);
            if (current != null) {
                urlField.setText(current.url);
                updateHistory();
                openBrowser(current.url);
            }
        } else JOptionPane.showMessageDialog(this, "No more forward history.");
    }

    private Node findNode(String url) {
        Node temp = head;
        while (temp != null) {
            if (temp.url.equals(url)) return temp;
            temp = temp.next;
        }
        return null;
    }

    private void showHistory() {
        historyArea.setText("");
        Node temp = head;
        while (temp != null) {
            historyArea.append(temp.url + " | " + temp.time + " | Visits: " + visitCount.get(temp.url) + "\n");
            temp = temp.next;
        }
    }

    private void deleteUrl() {
        String url = urlField.getText().trim();
        if (url.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter URL to delete."); return; }

        Node node = findNode(url);
        if (node != null) {
            if (node.prev != null) node.prev.next = node.next;
            else head = node.next;
            if (node.next != null) node.next.prev = node.prev;
            if (current == node) current = node.prev != null ? node.prev : node.next;
            backStack.remove(url); forwardStack.remove(url);
            visitCount.remove(url);
            JOptionPane.showMessageDialog(this, "Deleted: " + url);
            updateHistory();
        } else JOptionPane.showMessageDialog(this, "URL not found.");
    }

    private void updateHistory() {
        showHistory();
    }

    private void exportCSV() {
        try {
            String path = System.getProperty("user.home") + "\\Desktop\\history.csv";
            PrintWriter pw = new PrintWriter(path);
            pw.println("URL,Timestamp,VisitCount");
            Node temp = head;
            while (temp != null) {
                pw.println(temp.url + "," + temp.time + "," + visitCount.get(temp.url));
                temp = temp.next;
            }
            pw.close();
            JOptionPane.showMessageDialog(this, "Exported to Desktop as history.csv");
        } catch (Exception e) { JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage()); }
    }

    private void showAnalytics() {
        StringBuilder sb = new StringBuilder("Most Visited Sites\n\n");
        for (Map.Entry<String, Integer> e : visitCount.entrySet()) sb.append(e.getKey()).append(" → ").append(e.getValue()).append("\n");
        JOptionPane.showMessageDialog(this, sb.toString());
    }

    private void toggleTheme(JPanel panel) {
        if (darkMode) { applyLightTheme(panel); themeBtn.setText("Dark Mode"); }
        else { applyDarkTheme(panel); themeBtn.setText("Light Mode"); }
        darkMode = !darkMode;
    }

    private void applyLightTheme(JPanel panel) {
        panel.setBackground(Color.WHITE); historyArea.setBackground(Color.WHITE); historyArea.setForeground(Color.BLACK);
        urlField.setBackground(Color.WHITE); urlField.setForeground(Color.BLACK);
    }

    private void applyDarkTheme(JPanel panel) {
        Color darkBg = new Color(45, 45, 45);
        panel.setBackground(darkBg); historyArea.setBackground(darkBg); historyArea.setForeground(Color.WHITE);
        urlField.setBackground(Color.DARK_GRAY); urlField.setForeground(Color.WHITE);
    }

    private void openBrowser(String url) {
        try { Desktop.getDesktop().browse(new URI(url)); } catch (Exception ignored) {}
    }

    // VirusTotal URL check
    private boolean isUrlSafeVirusTotal(String url) {
        try {
            OkHttpClient client = new OkHttpClient();
            MediaType mediaType = MediaType.parse("application/x-www-form-urlencoded");
            RequestBody body = RequestBody.create(mediaType, "url=" + url);
            Request request = new Request.Builder()
                    .url("https://www.virustotal.com/api/v3/urls")
                    .post(body)
                    .addHeader("x-apikey", VT_API_KEY)
                    .addHeader("accept", "application/json")
                    .build();
            Response response = client.newCall(request).execute();
            String responseBody = response.body().string();
            JsonObject json = JsonParser.parseString(responseBody).getAsJsonObject();
            String analysisId = json.getAsJsonObject("data").get("id").getAsString();

            boolean ready = false;
            JsonObject resultJson = null;
            while (!ready) {
                Request getRequest = new Request.Builder()
                        .url("https://www.virustotal.com/api/v3/analyses/" + analysisId)
                        .addHeader("x-apikey", VT_API_KEY)
                        .addHeader("accept", "application/json")
                        .build();
                Response getResponse = client.newCall(getRequest).execute();
                String getBody = getResponse.body().string();
                resultJson = JsonParser.parseString(getBody).getAsJsonObject();
                String status = resultJson.getAsJsonObject("data").getAsJsonObject("attributes").get("status").getAsString();
                if (status.equals("completed")) ready = true;
                else Thread.sleep(5000);
            }

            JsonObject stats = resultJson.getAsJsonObject("data").getAsJsonObject("attributes").getAsJsonObject("stats");
            int malicious = stats.get("malicious").getAsInt();
            return malicious == 0;
        } catch (Exception e) { e.printStackTrace(); return true; }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(BrowserHistoryManager::new);
    }
}
