package com.mixl.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 上传文件记录表 file_upload
 *
 * @author Mixl
 */
@Data
@TableName("file_upload")
public class FileUpload {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String originalName;

    private String storedName;

    /** 访问路径 /uploads/... */
    private String path;

    private Long size;

    private String ext;

    private LocalDateTime createdAt;
}
