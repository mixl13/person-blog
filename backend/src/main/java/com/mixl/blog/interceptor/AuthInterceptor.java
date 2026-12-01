package com.mixl.blog.interceptor;

import com.mixl.blog.common.OwnerOnly;
import com.mixl.blog.util.TokenUtil;
import com.mixl.blog.util.UserRoles;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器
 * 放行规则：
 *  1) OPTIONS 预检
 *  2) POST /api/auth/login
 *  3) 白名单路径的 GET 请求（文章浏览、统计、配置、体验状态等公开读接口）
 *  4) POST /api/agent/chat(/stream) 对话接口 Token 可选：无 token / token 失效按游客（体验模式）放行
 *  其余（POST/PUT/DELETE 及非白名单路径）一律校验 Token
 * 权限规则：
 *  标注 @OwnerOnly 的写接口仅博主（username = mixl）可操作，其他人返回 403（判定见 UserRoles）
 *
 * @author Mixl
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate stringRedisTemplate;
    private final UserRoles userRoles;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        String method = request.getMethod();

        // 登录接口无条件放行
        if ("/api/auth/login".equals(path)) {
            return true;
        }

        // 公开 GET：浏览类接口无需登录（写操作即使同路径也必须登录）
        // 放行前顺带解析身份：trial 等公开接口需要识别是否博主（否则登录用户也会被判成游客）
        if ("GET".equalsIgnoreCase(method) && isPublicGet(path)) {
            resolveUserIdQuietly(request);
            return true;
        }

        // AGENT 对话：体验模式，Token 可选——无 token / token 失效都按游客放行（userId 属性不设置）
        // 有效 token 则正常解析 userId；会话 CRUD、附件上传仍走下方强制登录校验
        if (isAgentChat(path)) {
            resolveUserIdQuietly(request);
            return true;
        }

        String token = TokenUtil.extract(request.getHeader("Authorization"));
        if (token == null) {
            writeUnauthorized(response, "缺少 Token");
            return false;
        }

        String userIdStr = stringRedisTemplate.opsForValue().get(TokenUtil.cacheKey(token));
        if (userIdStr == null) {
            writeUnauthorized(response, "登录已过期");
            return false;
        }

        Long userId = Long.valueOf(userIdStr);
        request.setAttribute(TokenUtil.USER_ID_ATTR, userId);

        // @OwnerOnly：仅博主可操作的写接口（判定统一走 UserRoles）
        if (handler instanceof HandlerMethod method1) {
            boolean ownerOnly = method1.getMethodAnnotation(OwnerOnly.class) != null
                    || method1.getBeanType().getAnnotation(OwnerOnly.class) != null;
            if (ownerOnly && !userRoles.isOwner(userId)) {
                writeForbidden(response, "您的权限不足，仅博主 Mixl 可进行该操作");
                return false;
            }
        }
        return true;
    }

    /** 尽力解析 Token 身份写入请求属性：无 token / 失效则不设置（按游客），绝不抛错 */
    private void resolveUserIdQuietly(HttpServletRequest request) {
        String token = TokenUtil.extract(request.getHeader("Authorization"));
        if (token == null) {
            return;
        }
        try {
            String uid = stringRedisTemplate.opsForValue().get(TokenUtil.cacheKey(token));
            if (uid != null) {
                request.setAttribute(TokenUtil.USER_ID_ATTR, Long.valueOf(uid));
            }
        } catch (Exception ignored) {
            // Redis 异常按游客处理
        }
    }

    /** AGENT 对话路径（体验模式可无 Token） */
    private boolean isAgentChat(String path) {
        return "/api/agent/chat".equals(path) || "/api/agent/chat/stream".equals(path);
    }

    /** 公开只读路径 */
    private boolean isPublicGet(String path) {
        return path.equals("/api/articles")
                || path.startsWith("/api/articles/")      // /latest /archive /{id}
                || path.equals("/api/categories")
                || path.equals("/api/tags")
                || path.equals("/api/stats")
                || path.equals("/api/profile")
                || path.equals("/api/profile/timeline")
                || path.equals("/api/plans")
                || path.equals("/api/works")                 // 作品画廊列表（公开浏览）
                || path.equals("/api/agent/trial");       // 体验状态查询（游客可调）
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String body = "{\"code\":401,\"message\":\"" + message + "\",\"data\":null}";
        response.getWriter().write(body);
    }

    private void writeForbidden(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String body = "{\"code\":403,\"message\":\"" + message + "\",\"data\":null}";
        response.getWriter().write(body);
    }
}
