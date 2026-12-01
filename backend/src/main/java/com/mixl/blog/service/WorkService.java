package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.dto.WorkSaveRequest;
import com.mixl.blog.entity.Work;
import com.mixl.blog.mapper.WorkMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 作品管理：列表 / 增删改 + 图片上传 OSS
 *
 * @author Mixl
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkService {

    private final WorkMapper workMapper;
    private final OssService ossService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 作品列表（sort 升序，逻辑删除自动过滤） */
    public List<Work> list() {
        return workMapper.selectList(new LambdaQueryWrapper<Work>()
                .orderByAsc(Work::getSort)
                .orderByDesc(Work::getId));
    }

    /** 新增作品（仅博主） */
    public Work create(WorkSaveRequest req) {
        Work work = new Work();
        apply(work, req);
        workMapper.insert(work);
        return work;
    }

    /** 修改作品（仅博主） */
    public Work update(Long id, WorkSaveRequest req) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw new BizException(ResultCode.NOT_FOUND, "作品不存在");
        }
        apply(work, req);
        workMapper.updateById(work);
        return work;
    }

    /** 删除作品（仅博主，逻辑删除） */
    public void delete(Long id) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw new BizException(ResultCode.NOT_FOUND, "作品不存在");
        }
        workMapper.deleteById(id);
    }

    /** 作品图片上传 OSS，返回 { name, url, key, ... } */
    public Map<String, Object> uploadImage(MultipartFile file) {
        return ossService.upload(file);
    }

    /** 字段套用（新增与修改共用） */
    private void apply(Work work, WorkSaveRequest req) {
        work.setTitle(req.getTitle().trim());
        work.setDescription(trim(req.getDescription()));
        work.setYear(trim(req.getYear()));
        work.setTags(req.getTags() == null ? "" : String.join(",", req.getTags()));
        work.setLink(trim(req.getLink()));
        work.setLinkLabel(trim(req.getLinkLabel()));
        work.setImages(toJson(req.getImages()));
        work.setSort(req.getSort() == null ? 0 : req.getSort());
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private String toJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list == null ? List.of() : list);
        } catch (Exception e) {
            return "[]";
        }
    }
}
