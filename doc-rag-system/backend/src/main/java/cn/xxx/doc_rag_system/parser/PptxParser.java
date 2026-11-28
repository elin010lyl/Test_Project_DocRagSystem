package cn.xxx.doc_rag_system.parser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextShape;

/**
 * .pptx 解析（Apache POI XSLF，FR-知识库-01 补充支持）。
 * 每页一个块：定位 = "第N页·标题"（无标题则"第N页"），文本为各占位符文本行拼接。
 */
public class PptxParser {

    public List<SegmentSplitter.Block> parse(Path file) throws IOException {
        List<SegmentSplitter.Block> blocks = new ArrayList<>();
        try (InputStream in = Files.newInputStream(file);
             XMLSlideShow ppt = new XMLSlideShow(in)) {
            int index = 1;
            for (XSLFSlide slide : ppt.getSlides()) {
                StringBuilder text = new StringBuilder();
                for (XSLFShape shape : slide.getShapes()) {
                    if (shape instanceof XSLFTextShape ts) {
                        String t = ts.getText();
                        if (t != null && !t.isBlank()) {
                            for (String line : t.split("\r?\n")) {
                                String trimmed = line.trim();
                                if (!trimmed.isEmpty()) {
                                    if (text.length() > 0) {
                                        text.append('\n');
                                    }
                                    text.append(trimmed);
                                }
                            }
                        }
                    }
                }
                if (text.length() > 0) {
                    String title = slide.getTitle();
                    title = title == null || title.isBlank() ? "" : "·" + title.trim();
                    blocks.add(new SegmentSplitter.Block("第" + index + "页" + title, text.toString()));
                }
                index++;
            }
        }
        return blocks;
    }
}
