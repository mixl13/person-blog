package com.mixl.blog.service.agent;

import com.mixl.blog.prompt.SystemPrompts;
import com.mixl.blog.tools.ArticleManageTools;
import com.mixl.blog.tools.ArticleQueryTools;
import com.mixl.blog.tools.TimeTools;
import com.mixl.blog.util.UserRoles;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 对话装配工厂：按身份（博主 / 体验用户）产出工具集
 * 系统提示词文本见 prompt.SystemPrompts
 *
 * @author Mixl
 */
@Component
@RequiredArgsConstructor
public class ChatPromptFactory {

    private final UserRoles userRoles;
    private final ArticleQueryTools articleQueryTools;
    private final ArticleManageTools articleManageTools;
    private final TimeTools timeTools;

    /** System Prompt（人设）：按是否博主分支，文案统一在 SystemPrompts */
    public String systemPrompt(boolean isOwner) {
        return SystemPrompts.byRole(isOwner);
    }

    /** 按身份挂载工具：博主=查询+管理+时间；其他人=查询+时间（增删改仅博主） */
    public Object[] toolsFor(Long userId) {
        return userRoles.isOwner(userId)
                ? new Object[]{articleQueryTools, articleManageTools, timeTools}
                : new Object[]{articleQueryTools, timeTools};
    }

    /** 是否博主（便捷方法，转发 UserRoles） */
    public boolean isOwner(Long userId) {
        return userRoles.isOwner(userId);
    }
}
