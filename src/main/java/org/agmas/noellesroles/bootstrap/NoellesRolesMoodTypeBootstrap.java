package org.agmas.noellesroles.bootstrap;

import org.agmas.noellesroles.roles.wizard.WizardMoodTypeHandler;

/**
 * Wathe PlayerMoodTypeApi 的分类注册入口。
 *
 * <p>这里只编排各职业/词条 handler 的 init()，不集中编写职业判断。后续真实心情与假心情转换规则
 * 放在 roles/&lt;role&gt;/&lt;RoleName&gt;MoodTypeHandler 或 modifiers/&lt;modifier&gt;/*MoodTypeHandler。
 * handler 在通用初始化注册 resolver，判断条件必须来自两端都已同步的职业/词条/组件状态。
 * 绝境逢生期间的假心情由魔法少女自己的 handler 处理。</p>
 */
public final class NoellesRolesMoodTypeBootstrap {
    private NoellesRolesMoodTypeBootstrap() {
    }

    public static void init() {
        WizardMoodTypeHandler.init();
    }
}
