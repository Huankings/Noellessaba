package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.mood.PlayerMoodTypeApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

public final class WizardMoodTypeHandler {
    private WizardMoodTypeHandler() {}

    public static void init() {
        // resolver 在两端被调用，只读取已同步的生效身份与复活阶段。
        PlayerMoodTypeApi.registerResolver(NoellesRolesCore.id("wizard/moment"), WizardConstants.RULE_PRIORITY, context ->
                context.role() == NoellesRoleRegistry.WIZARD && WizardPlayerComponent.KEY.get(context.player()).isRevived()
                        ? PlayerMoodTypeApi.MoodTypeResult.override(Role.MoodType.FAKE) : PlayerMoodTypeApi.MoodTypeResult.pass());
    }
}
