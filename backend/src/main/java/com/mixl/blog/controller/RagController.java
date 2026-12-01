package com.mixl.blog.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.OwnerOnly;
import com.mixl.blog.common.Result;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.entity.FileUpload;
import com.mixl.blog.mapper.FileUploadMapper;
import com.mixl.blog.service.OssService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * RAG 知识库接口：上传文件的增删改查
 * 增：复用 /api/agent/upload（OSS 上传 + file_upload 登记）
 * 查/改/删：本控制器（全部仅博主）
 *
 * @author Mixl
 */
@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
public class RagController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final FileUploadMapper fileUploadMapper;
    private final OssService ossService;

    /**
     * 知识库已上传文件列表（仅博主，倒序最多 100 条）
     */
    @OwnerOnly
    @GetMapping("/files")
    public Result<List<Map<String, Object>>> files() {
        List<FileUpload> rows = fileUploadMapper.selectList(
                new LambdaQueryWrapper<FileUpload>()
                        .orderByDesc(FileUpload::getId)
                        .last("LIMIT 100"));
        return Result.ok(toVos(rows));
    }

    /**
     * 重命名文件（仅博主）
     * 只改展示名与 ext，OSS 对象（uuid 存储名）不动；后缀必须与原类型一致，换类型请重新上传
     */
    @OwnerOnly
    @PutMapping("/files/{id}")
    public Result<Map<String, Object>> rename(@PathVariable Long id,
                                              @RequestBody(required = false) Map<String, String> body) {
        String name = body == null ? null : body.get("name");
        if (name == null || name.isBlank()) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件名不能为空");
        }
        name = name.trim();
        if (name.length() > 120) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件名过长（最多 120 字符）");
        }

        FileUpload f = fileUploadMapper.selectById(id);
        if (f == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件不存在或已删除");
        }

        // 后缀校验：新名必须保留原类型（大小写不敏感）
        String oldExt = f.getExt() == null ? "" : f.getExt().toLowerCase(Locale.ROOT);
        if (!oldExt.isEmpty()) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (!lower.endsWith("." + oldExt)) {
                throw new BizException(ResultCode.BAD_REQUEST,
                        "不支持修改文件类型（原类型 ." + oldExt + "），如需更换请重新上传");
            }
        }

        f.setOriginalName(name);
        fileUploadMapper.updateById(f);
        return Result.ok(toVo(f));
    }

    /**
     * 删除文件（仅博主）：OSS 对象 + file_upload 记录一并删除
     */
    @OwnerOnly
    @DeleteMapping("/files/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        FileUpload f = fileUploadMapper.selectById(id);
        if (f == null) {
            // 幂等：已不存在直接成功
            return Result.ok();
        }
        // 先删 OSS 对象（失败会抛错，记录保留可重试），再删记录
        ossService.delete(f.getStoredName());
        fileUploadMapper.deleteById(id);
        return Result.ok();
    }

    /**
     * 替换文件内容（仅博主）：OSS 同 key 覆盖上传 + 更新记录
     * 新文件后缀必须与原类型一致
     */
    @OwnerOnly
    @PutMapping(value = "/files/{id}/content", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Map<String, Object>> replaceContent(
            @PathVariable Long id,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        FileUpload f = fileUploadMapper.selectById(id);
        if (f == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件不存在或已删除");
        }
        String original = file.getOriginalFilename() == null ? f.getOriginalName() : file.getOriginalFilename();
        String newExt = extOf(original);
        String oldExt = f.getExt() == null ? "" : f.getExt().toLowerCase(Locale.ROOT);
        if (!oldExt.isEmpty() && !oldExt.equals(newExt)) {
            throw new BizException(ResultCode.BAD_REQUEST,
                    "不支持替换为不同类型文件（原类型 ." + oldExt + "），如需更换请删除后重新上传");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new BizException(ResultCode.BAD_REQUEST, "文件超过 10MB 限制");
        }

        // OSS 同 key 覆盖（失败抛错，记录不变）
        ossService.replace(f.getStoredName(), file, oldExt.isEmpty() ? newExt : oldExt);

        f.setOriginalName(original);
        f.setSize(file.getSize());
        fileUploadMapper.updateById(f);
        return Result.ok(toVo(f));
    }

    /**
     * OSS 对象存储列表（仅博主）：直接列举 bucket 内对象，与数据库记录独立，可用于对账
     */
    @OwnerOnly
    @GetMapping("/oss/files")
    public Result<List<Map<String, Object>>> ossFiles(
            @RequestParam(required = false) String prefix) {
        return Result.ok(ossService.list(prefix));
    }

    // ---------- 内部 ----------

    private String extOf(String name) {
        int i = name == null ? -1 : name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    private List<Map<String, Object>> toVos(List<FileUpload> rows) {
        List<Map<String, Object>> list = new ArrayList<>(rows.size());
        for (FileUpload f : rows) {
            list.add(toVo(f));
        }
        return list;
    }

    private Map<String, Object> toVo(FileUpload f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("name", f.getOriginalName());
        m.put("size", f.getSize());
        m.put("ext", f.getExt());
        m.put("url", f.getPath());
        m.put("time", f.getCreatedAt() == null ? "" : f.getCreatedAt().format(TIME_FMT));
        return m;
    }
}
