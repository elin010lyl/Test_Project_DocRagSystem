package cn.xxx.doc_rag_system.parser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

/**
 * .docx 解析（Apache POI XWPF，FR-知识库-01）。
 * - 标题段落（样式名含 heading/标题，或样式 id 为 1~9 的内置样式）更新当前定位；
 * - 普通段落累积为块；表格按"单元格 | 单元格"拼成文本块；
 * - 无标题样式的历史文档退化为"正文-N段"定位，不影响检索。
 */
public class DocxParser {

    public List<SegmentSplitter.Block> parse(Path file) throws IOException {
        List<SegmentSplitter.Block> blocks = new ArrayList<>();
        try (InputStream in = Files.newInputStream(file);
             XWPFDocument doc = new XWPFDocument(in)) {
            String heading = null;
            StringBuilder paragraph = new StringBuilder();

            for (IBodyElement el : doc.getBodyElements()) {
                if (el instanceof XWPFParagraph p) {
                    String text = p.getText() == null ? "" : p.getText().trim();
                    if (isHeading(p)) {
                        flush(blocks, heading, paragraph);
                        if (!text.isEmpty()) {
                            heading = text;
                        }
                    } else if (text.isEmpty()) {
                        flush(blocks, heading, paragraph);
                    } else {
                        if (paragraph.length() > 0) {
                            paragraph.append('\n');
                        }
                        paragraph.append(text);
                    }
                } else if (el instanceof XWPFTable table) {
                    flush(blocks, heading, paragraph);
                    String tableText = tableText(table);
                    if (!tableText.isBlank()) {
                        blocks.add(new SegmentSplitter.Block(heading == null ? "正文" : heading, tableText));
                    }
                }
            }
            flush(blocks, heading, paragraph);
        }
        return blocks;
    }

    private void flush(List<SegmentSplitter.Block> blocks, String heading, StringBuilder paragraph) {
        if (paragraph.length() == 0) {
            return;
        }
        blocks.add(new SegmentSplitter.Block(heading == null ? "正文" : heading, paragraph.toString()));
        paragraph.setLength(0);
    }

    /** 标题识别：样式名含 heading/标题；或样式 id 为 1~9（中文 Word 内置标题样式 id 常为数字） */
    private boolean isHeading(XWPFParagraph p) {
        String styleId = p.getStyle();
        if (styleId == null || styleId.isBlank()) {
            return false;
        }
        if (styleId.matches("[1-9]")) {
            return true;
        }
        String lower = styleId.toLowerCase();
        if (lower.contains("heading")) {
            return true;
        }
        try {
            String name = p.getDocument().getStyles().getStyle(styleId).getName();
            return name != null && (name.toLowerCase().contains("heading") || name.contains("标题"));
        } catch (Exception e) {
            return false;
        }
    }

    private String tableText(XWPFTable table) {
        StringBuilder sb = new StringBuilder();
        for (XWPFTableRow row : table.getRows()) {
            List<String> cells = new ArrayList<>();
            for (XWPFTableCell cell : row.getTableCells()) {
                String t = cell.getText() == null ? "" : cell.getText().replace('\n', ' ').trim();
                cells.add(t);
            }
            sb.append(String.join(" | ", cells)).append('\n');
        }
        return sb.toString().trim();
    }
}
