package cn.xxx.doc_rag_system.parser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown 解析（FR-知识库-01）：按行识别标题层级与空行分段。
 * 标题行（# ~ ######）更新当前定位；空行分隔段落；其余行累积为段落文本。
 */
public class MdParser {

    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.*?)\\s*#*\\s*$");

    public List<SegmentSplitter.Block> parse(Path file) throws IOException {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        List<SegmentSplitter.Block> blocks = new ArrayList<>();
        String heading = null;
        StringBuilder paragraph = new StringBuilder();

        for (String line : content.split("\r?\n")) {
            Matcher m = HEADING.matcher(line.trim());
            if (m.matches()) {
                flush(blocks, heading, paragraph);
                heading = m.group(2).trim();
                continue;
            }
            if (line.trim().startsWith("```")) { // 围栏代码块边界行本身不进正文
                continue;
            }
            if (line.isBlank()) {
                flush(blocks, heading, paragraph);
            } else {
                if (paragraph.length() > 0) {
                    paragraph.append('\n');
                }
                paragraph.append(line.trim());
            }
        }
        flush(blocks, heading, paragraph);
        return blocks;
    }

    private void flush(List<SegmentSplitter.Block> blocks, String heading, StringBuilder paragraph) {
        if (paragraph.length() == 0) {
            return;
        }
        blocks.add(new SegmentSplitter.Block(heading == null || heading.isBlank() ? "正文" : heading,
                paragraph.toString()));
        paragraph.setLength(0);
    }
}
