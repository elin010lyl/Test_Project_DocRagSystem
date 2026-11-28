package cn.xxx.doc_rag_system.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * 分段器：把解析出的文本块（含定位）切成 ~500 字符的片段，相邻片段重叠 ~50 字符。
 * - 不跨块合并：片段不跨越标题/页边界，保证 location 精确（设计书 5.4 doc_segment.location）；
 * - 超长块按句末标点切分，块内相邻片段保留 overlap 字符上下文；
 * - location 命名：单段 = 块定位；多段 = "定位-1段/-2段"（对齐设计示例"4.1节""第3章-2段"）。
 * 参数 targetLen/overlap 为调参项（M6 分段策略对比的入口）。
 */
public final class SegmentSplitter {

    static final int TARGET_LEN = 500;
    static final int OVERLAP = 50;
    /** location 列 VARCHAR(100) */
    private static final int LOCATION_MAX = 100;

    /** 解析中间块：定位（标题/页码）+ 块内文本 */
    public record Block(String location, String text) {
    }

    private SegmentSplitter() {
    }

    public static List<ParsedSegment> split(List<Block> blocks) {
        return split(blocks, TARGET_LEN, OVERLAP);
    }

    public static List<ParsedSegment> split(List<Block> blocks, int targetLen, int overlap) {
        List<ParsedSegment> out = new ArrayList<>();
        int seq = 1;
        for (Block block : blocks) {
            List<String> parts = splitBlock(block.text(), targetLen, overlap);
            for (int i = 0; i < parts.size(); i++) {
                String location = parts.size() == 1
                        ? block.location()
                        : block.location() + "-" + (i + 1) + "段";
                String content = parts.get(i);
                out.add(new ParsedSegment(seq++, truncate(location), content, content.length()));
            }
        }
        return out;
    }

    /** 块内切分：短块直接用；长块按句末标点累积到 targetLen，相邻片段带 overlap 重叠 */
    private static List<String> splitBlock(String text, int targetLen, int overlap) {
        List<String> out = new ArrayList<>();
        if (text.length() <= targetLen) {
            if (!text.isBlank()) {
                out.add(text);
            }
            return out;
        }
        List<String> sentences = splitSentences(text, targetLen);
        StringBuilder cur = new StringBuilder();
        for (String sentence : sentences) {
            if (cur.length() + sentence.length() > targetLen && cur.length() > 0) {
                out.add(cur.toString());
                String tail = cur.substring(Math.max(0, cur.length() - overlap));
                cur = new StringBuilder(tail);
            }
            cur.append(sentence);
        }
        if (cur.length() > 0) {
            out.add(cur.toString());
        }
        return out;
    }

    /** 按句末标点（。！？；!?;\n）粗分句；单句超长再按 targetLen 硬切 */
    private static List<String> splitSentences(String text, int targetLen) {
        List<String> sentences = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean boundary = "。！？；!?;\n".indexOf(c) >= 0;
            if (boundary || i - start + 1 >= targetLen) {
                String s = text.substring(start, i + 1).trim();
                if (!s.isEmpty()) {
                    sentences.add(s);
                }
                start = i + 1;
            }
        }
        if (start < text.length()) {
            String s = text.substring(start).trim();
            if (!s.isEmpty()) {
                sentences.add(s);
            }
        }
        return sentences;
    }

    private static String truncate(String location) {
        return location.length() <= LOCATION_MAX ? location : location.substring(0, LOCATION_MAX - 1) + "…";
    }
}
