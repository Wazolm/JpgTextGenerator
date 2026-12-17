import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

public class Main {

    // 画布尺寸（4:3）
    private static final int IMG_WIDTH = 1600;
    private static final int IMG_HEIGHT = 1200;
    // 上下左右留白
    private static final int PADDING = 100;

    // 字号（磅）
    private static final float FONT_SIZE_TIME = 88f;  // 时间字号
    private static final float FONT_SIZE_BODY = 48f;  // 正文字号（基准值，超出时会自动缩小）
    // 自动缩小时允许的最小正文字号
    private static final float MIN_BODY_FONT_SIZE = 10f;

    // 字体（自动回退）
    private static final String FONT_NAME = resolveFontName();
    // 正文统一行距倍率
    private static final float BODY_LINE_SPACING = 1.5f;
    // 时间与正文之间的额外间距（以正文行高为基准）
    private static final float GAP_TIME_BODY_FACTOR = 1.0f;
    // JPEG 输出质量
    private static final float JPEG_QUALITY = 0.95f;

    private JFrame frame;
    private JTextArea textArea;

    public Main() {
        frame = new JFrame("JPG 文字图片生成器");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(10, 10));

        textArea = new JTextArea(10, 40);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("输入文字（可手动换行）"));
        frame.add(scrollPane, BorderLayout.CENTER);

        JButton saveButton = new JButton("保存");
        saveButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveImage();
            }
        });

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(saveButton);
        frame.add(buttonPanel, BorderLayout.SOUTH);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /** 选择路径并保存 */
    private void saveImage() {
        String userText = textArea.getText();
        if (userText.trim().isEmpty()) {
            JOptionPane.showMessageDialog(frame, "请输入文字内容。", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String timeStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());

        JFileChooser fileChooser = new JFileChooser();
        String desktopPath = System.getProperty("user.home") + File.separator + "Desktop";
        fileChooser.setCurrentDirectory(new File(desktopPath));
        String defaultFileName = timeStr.replace(":", "-").replace(" ", "_") + ".jpg";
        fileChooser.setSelectedFile(new File(defaultFileName));
        fileChooser.setFileFilter(new FileNameExtensionFilter("JPEG 图片 (*.jpg)", "jpg"));

        int result = fileChooser.showSaveDialog(frame);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File saveFile = fileChooser.getSelectedFile();
        if (!saveFile.getName().toLowerCase().endsWith(".jpg")) {
            saveFile = new File(saveFile.getParent(), saveFile.getName() + ".jpg");
        }

        try {
            BufferedImage image = generateImage(timeStr, userText);
            writeJpeg(image, saveFile);
            JOptionPane.showMessageDialog(frame, "图片已保存至：\n" + saveFile.getAbsolutePath());
            System.exit(0);
        } catch (IOException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(frame, "保存失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 绘制图片 */
    private BufferedImage generateImage(String timeStr, String userText) {
        BufferedImage image = new BufferedImage(IMG_WIDTH, IMG_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        try {
            // 高质量渲染
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

            // 白底黑字
            g2d.setColor(Color.WHITE);
            g2d.fillRect(0, 0, IMG_WIDTH, IMG_HEIGHT);
            g2d.setColor(Color.BLACK);

            Font timeFont = new Font(FONT_NAME, Font.BOLD, Math.round(FONT_SIZE_TIME));
            g2d.setFont(timeFont);
            FontMetrics timeFm = g2d.getFontMetrics();
            int timeLineHeight = timeFm.getHeight();

            int maxTextWidth = IMG_WIDTH - 2 * PADDING;
            int availableHeight = IMG_HEIGHT - 2 * PADDING;

            // === 自动缩放正文字号：逐步减小直到总高度放得下 ===
            float currentSize = FONT_SIZE_BODY;
            Font bodyFont;
            FontMetrics bodyFm;
            List<String> bodyLines;
            int bodyLineHeight;
            int gap;
            int totalHeight;

            while (true) {
                bodyFont = new Font(FONT_NAME, Font.PLAIN, Math.round(currentSize));
                g2d.setFont(bodyFont);
                bodyFm = g2d.getFontMetrics();
                bodyLines = wrapText(userText, bodyFm, maxTextWidth);
                bodyLineHeight = Math.round(bodyFm.getHeight() * BODY_LINE_SPACING);
                gap = Math.round(bodyLineHeight * GAP_TIME_BODY_FACTOR);
                totalHeight = timeLineHeight + gap + bodyLineHeight * bodyLines.size();

                if (totalHeight <= availableHeight || currentSize <= MIN_BODY_FONT_SIZE) {
                    break;
                }
                currentSize = Math.max(MIN_BODY_FONT_SIZE, currentSize - 2f);
            }

            // 垂直居中
            int top = (IMG_HEIGHT - totalHeight) / 2;

            // 绘制时间行
            g2d.setFont(timeFont);
            int timeBaseline = top + (timeLineHeight - timeFm.getHeight()) / 2 + timeFm.getAscent();
            int timeX = (IMG_WIDTH - timeFm.stringWidth(timeStr)) / 2;
            g2d.drawString(timeStr, timeX, timeBaseline);

            // 绘制正文
            g2d.setFont(bodyFont);
            int y = top + timeLineHeight + gap;
            for (String line : bodyLines) {
                int baseline = y + (bodyLineHeight - bodyFm.getHeight()) / 2 + bodyFm.getAscent();
                int x = (IMG_WIDTH - bodyFm.stringWidth(line)) / 2;
                g2d.drawString(line, x, baseline);
                y += bodyLineHeight;
            }
        } finally {
            g2d.dispose();
        }
        return image;
    }

    /** 按手动换行拆分，并对超宽行自动折行 */
    private List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
        List<String> result = new ArrayList<>();
        String[] manual = text.split("\\r?\\n", -1);
        for (String line : manual) {
            if (line.isEmpty()) {
                result.add("");
                continue;
            }
            StringBuilder cur = new StringBuilder();
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (fm.stringWidth(cur.toString() + c) > maxWidth && cur.length() > 0) {
                    result.add(cur.toString());
                    cur.setLength(0);
                }
                cur.append(c);
            }
            if (cur.length() > 0) {
                result.add(cur.toString());
            }
        }
        // 去掉末尾因输入结尾换行产生的空行（中间空行保留）
        while (!result.isEmpty() && result.get(result.size() - 1).isEmpty()) {
            result.remove(result.size() - 1);
        }
        return result;
    }

    /** 以指定质量写出 JPEG */
    private void writeJpeg(BufferedImage image, File file) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(file)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(JPEG_QUALITY);
            }
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
    }

    /** 选择可用的黑体类字体 */
    private static String resolveFontName() {
        String[] candidates = {"SimHei", "黑体", "Microsoft YaHei", "微软雅黑"};
        List<String> available = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String c : candidates) {
            if (available.contains(c)) {
                return c;
            }
        }
        return Font.SANS_SERIF;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main());
    }
}