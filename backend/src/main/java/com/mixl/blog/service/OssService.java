package com.mixl.blog.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectListing;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.OSSObjectSummary;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.ResultCode;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 阿里云 OSS 文件上传 / 下载（文档正文抽取见 DocTextExtractor）
 *
 * @author Mixl
 */
@Slf4j
@Service
public class OssService {

    private static final DateTimeFormatter DIR_FMT = DateTimeFormatter.ofPattern("yyyy/MM");

    @Value("${aliyun.oss.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.oss.access-key-secret}")
    private String accessKeySecret;

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.bucket}")
    private String bucket;

    @Value("${blog.upload-allow-exts}")
    private String allowExts;

    @Value("${blog.upload-max-size-mb}")
    private long maxSizeMb;

    private OSS client;

    @PostConstruct
    public void init() {
        client = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
    }

    @PreDestroy
    public void destroy() {
        if (client != null) {
            client.shutdown();
        }
    }

    /**
     * 上传文件到 OSS
     *
     * @return { name, url, key, size, ext }
     */
    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件为空");
        }

        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = extOf(original);
        if (!isAllowed(ext)) {
            throw new BizException(ResultCode.BAD_REQUEST, "不支持的文件类型：" + ext);
        }
        long maxSize = maxSizeMb * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件超过 " + maxSizeMb + "MB 限制");
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String key = "agent/" + LocalDateTime.now().format(DIR_FMT) + "/" + storedName;

        try {
            ObjectMetadata meta = new ObjectMetadata();
            meta.setContentLength(file.getSize());
            meta.setContentType(guessContentType(ext));
            meta.setContentDisposition("inline; filename=\"" + original + "\"");

            client.putObject(bucket, key, file.getInputStream(), meta);
        } catch (IOException e) {
            log.error("OSS 上传失败", e);
            throw new BizException(ResultCode.SERVER_ERROR, "文件上传失败，请重试");
        } catch (Exception e) {
            log.error("OSS 上传异常", e);
            throw new BizException(ResultCode.SERVER_ERROR, "OSS 服务异常，请稍后重试");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("name", original);
        data.put("key", key);
        data.put("size", file.getSize());
        data.put("ext", ext);
        // 签名 URL（10 年有效）：不依赖 bucket 公共读设置
        data.put("url", signedUrl(key));
        return data;
    }

    /** 生成 10 年有效期的签名访问 URL */
    public String signedUrl(String key) {
        Date expiration = new Date(System.currentTimeMillis() + 10L * 365 * 24 * 3600 * 1000);
        return client.generatePresignedUrl(bucket, key, expiration).toString();
    }

    /** 删除 OSS 对象（对象不存在视为成功，幂等） */
    public void delete(String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        try {
            client.deleteObject(bucket, key);
        } catch (Exception e) {
            log.error("OSS 删除失败: {}", key, e);
            throw new BizException(ResultCode.SERVER_ERROR, "OSS 文件删除失败，请重试");
        }
    }

    /**
     * 覆盖上传：用新内容替换同 key 的既有对象（OSS 层面的"改"）
     *
     * @param key 已存在对象的存储 key
     * @return { size, ext }
     */
    public Map<String, Object> replace(String key, MultipartFile file, String ext) {
        if (key == null || key.isBlank()) {
            throw new BizException(ResultCode.BAD_REQUEST, "对象 key 不能为空");
        }
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件为空");
        }
        try {
            ObjectMetadata meta = new ObjectMetadata();
            meta.setContentLength(file.getSize());
            meta.setContentType(guessContentType(ext));
            client.putObject(bucket, key, file.getInputStream(), meta);
        } catch (IOException e) {
            log.error("OSS 覆盖上传失败: {}", key, e);
            throw new BizException(ResultCode.SERVER_ERROR, "文件替换失败，请重试");
        } catch (Exception e) {
            log.error("OSS 覆盖上传异常: {}", key, e);
            throw new BizException(ResultCode.SERVER_ERROR, "OSS 服务异常，请稍后重试");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("size", file.getSize());
        data.put("ext", ext);
        return data;
    }

    /**
     * 列举 OSS 对象（OSS 层面的"查"，与数据库记录独立，可用于对账）
     *
     * @param prefix key 前缀，空则默认 agent/
     * @return [{ key, size, time }]
     */
    public List<Map<String, Object>> list(String prefix) {
        String p = (prefix == null || prefix.isBlank()) ? "agent/" : prefix;
        try {
            ObjectListing listing = client.listObjects(bucket, p);
            List<Map<String, Object>> result = new ArrayList<>();
            for (OSSObjectSummary s : listing.getObjectSummaries()) {
                Map<String, Object> m = new HashMap<>();
                m.put("key", s.getKey());
                m.put("size", s.getSize());
                m.put("time", s.getLastModified() == null
                        ? ""
                        : new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(s.getLastModified()));
                result.add(m);
            }
            return result;
        } catch (Exception e) {
            log.error("OSS 列举失败: prefix={}", p, e);
            throw new BizException(ResultCode.SERVER_ERROR, "OSS 文件列表获取失败，请重试");
        }
    }

    /**
     * 下载附件原始字节（用于文档正文解析）
     *
     * @param maxBytes 最大下载字节数，超出返回 null（不解析）
     */
    public byte[] fetchBytes(String url, int maxBytes) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(15000);
            conn.setInstanceFollowRedirects(true);
            int len = conn.getContentLength();
            if (len > maxBytes) {
                log.info("附件过大（{}B > {}B），跳过内容解析", len, maxBytes);
                return null;
            }
            try (InputStream in = conn.getInputStream();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int total = 0;
                int n;
                while ((n = in.read(buf)) != -1) {
                    total += n;
                    if (total > maxBytes) {
                        return null;
                    }
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            }
        } catch (IOException e) {
            log.warn("附件下载失败: {}", e.getMessage());
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private boolean isAllowed(String ext) {
        if (ext.isEmpty()) return false;
        for (String a : allowExts.split(",")) {
            if (a.trim().equalsIgnoreCase(ext)) return true;
        }
        return false;
    }

    private String extOf(String name) {
        int i = name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    private String guessContentType(String ext) {
        switch (ext) {
            case "txt": return "text/plain; charset=utf-8";
            case "md": return "text/markdown; charset=utf-8";
            case "jpg": case "jpeg": return "image/jpeg";
            case "png": return "image/png";
            case "gif": return "image/gif";
            case "webp": return "image/webp";
            case "pdf": return "application/pdf";
            case "doc": return "application/msword";
            case "docx": return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default: return "application/octet-stream";
        }
    }
}
