package com.mixl.blog.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 仅博主（sys_user.username = mixl）可操作的写接口。
 * 标注在 Controller 方法上，由 AuthInterceptor 统一校验，
 * 非博主访问返回 403「您的权限不足」。
 *
 * @author Mixl
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface OwnerOnly {
}
