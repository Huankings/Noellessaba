package org.agmas.noellesroles.roles.pikachu;

import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.replay.ReplayGenerator;
import dev.doctor4t.wathe.record.replay.ReplayRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesDeathReasons;
import org.agmas.noellesroles.registry.NoellesEventIds;

import java.util.UUID;

public final class PikachuReplay {
    private PikachuReplay() {}

    public static void register() {
        for (PikachuSkill skill : PikachuSkill.values()) {
            ReplayRegistry.registerSkillFormatter(skill.replayId(), (event, match, world) -> {
                NbtCompound data = event.data();
                // Wathe 的白色方括号格式可渲染序列化文字组件。技能只提供名称，不需要注册物品。
                NbtCompound label = new NbtCompound();
                label.putString("item_name", Text.Serialization.toJsonString(skill.text(), world.getRegistryManager()));
                // 只给伏特位图字形加白色样式，保留纹理原色。费用数字继续继承 Wathe 的回放颜色。
                Text cost = Text.literal(Integer.toString(data.getInt("cost")))
                        .append(Text.literal(PikachuConstants.VOLT_ICON).formatted(Formatting.WHITE));
                return Text.translatable("replay.skill.noellesroles.pikachu",
                        player(data, "actor", match), ReplayGenerator.formatItemName(label, world), cost);
            });
        }

        ReplayRegistry.registerDeathReasonFormatter(NoellesDeathReasons.LIGHTNING_ATTACK, (event, match, world) ->
                Text.translatable("replay.death.noellesroles.lightning_attack",
                        player(event.data(), "target", match), player(event.data(), "actor", match), PikachuSkill.ATTACK.text()));
        registerEffect(PikachuSkill.STUN, false);
        registerEffect(PikachuSkill.STUN, true);
        registerEffect(PikachuSkill.SEEK, false);
        registerEffect(PikachuSkill.SEEK, true);
    }

    private static void registerEffect(PikachuSkill skill, boolean ended) {
        ReplayRegistry.registerGlobalEventFormatter(effectId(skill, ended), (event, match, world) -> {
            Text source = player(event.data(), "actor", match);
            Text target = player(event.data(), "target", match);
            if (ended) {
                return Text.translatable("replay.global.noellesroles.pikachu_effect_end", source, target, skill.text());
            }
            String key = skill == PikachuSkill.STUN ? "pikachu_stunned" : "pikachu_found";
            return Text.translatable("replay.global.noellesroles." + key, target, source, skill.text());
        });
    }

    static void cast(ServerPlayerEntity caster, PikachuSkill skill) {
        NbtCompound data = new NbtCompound();
        data.putInt("cost", skill.cost());
        GameRecordManager.recordSkillUse(caster, skill.replayId(), null, data);
    }

    static void effect(ServerPlayerEntity target, UUID caster, PikachuSkill skill, boolean ended) {
        NbtCompound data = new NbtCompound();
        data.putUuid("actor", caster);
        data.putUuid("target", target.getUuid());
        // 效果到期时施法者可能已经退出；正常的 Wathe 身份时间线仍可从 UUID 解析历史名字和职业。
        GameRecordManager.recordGlobalEvent(target.getServerWorld(), effectId(skill, ended), null, data);
    }

    private static Identifier effectId(PikachuSkill skill, boolean ended) {
        return skill == PikachuSkill.STUN
                ? (ended ? NoellesEventIds.PIKACHU_STUN_END : NoellesEventIds.PIKACHU_STUN_HIT)
                : (ended ? NoellesEventIds.PIKACHU_SEEK_END : NoellesEventIds.PIKACHU_SEEK_HIT);
    }

    private static Text player(NbtCompound data, String field, GameRecordManager.MatchRecord match) {
        return data.containsUuid(field)
                ? ReplayGenerator.formatPlayerName(data.getUuid(field), ReplayGenerator.getPlayerInfoCache(match))
                : Text.translatable("replay.noellesroles.pikachu_unknown_player");
    }
}
