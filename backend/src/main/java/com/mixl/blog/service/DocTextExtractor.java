package com.mixl.blog.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/**
 * 文档正文抽取（Tika）：txt/md/pdf/doc/docx → 纯文本
 * 从 OssService 中拆出，职责单一
 *
 * @author Mixl
 */
@Slf4j
@Component
public class DocTextExtractor {

    /**
     * 抽取文档正文
     *
     * @return 纯文本；解析失败返回 null（调用方降级为只附链接）
     */
    public String extract(byte[] data, String ext) {
        if (data == null || data.length == 0) return null;
        try {
            AutoDetectParser parser = new AutoDetectParser();
            BodyContentHandler handler = new BodyContentHandler(-1);
            org.apache.tika.metadata.Metadata meta = new org.apache.tika.metadata.Metadata();
            try (InputStream in = new ByteArrayInputStream(data)) {
                parser.parse(in, handler, meta);
            }
            String text = handler.toString();
            return text == null ? null : text.trim();
        } catch (Exception e) {
            log.warn("文档正文抽取失败（{}）: {}", ext, e.getMessage());
            return null;
        }
    }
}
