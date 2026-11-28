package cn.xxx.doc_rag_system.parser;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 解析门面（MOD-03）：按 file_format 分发到对应解析器并统一分段。
 * 白名单已在上传侧校验（B0102），此处兜底拒绝未知格式。
 */
@Component
public class DocumentParser {

    private final MdParser mdParser = new MdParser();
    private final DocxParser docxParser = new DocxParser();
    private final PptxParser pptxParser = new PptxParser();

    public List<ParsedSegment> parse(Path file, String format) throws IOException {
        List<SegmentSplitter.Block> blocks = switch (format) {
            case "md" -> mdParser.parse(file);
            case "docx" -> docxParser.parse(file);
            case "pptx" -> pptxParser.parse(file);
            default -> throw new IOException("不支持的文件格式：" + format);
        };
        return SegmentSplitter.split(blocks);
    }
}
