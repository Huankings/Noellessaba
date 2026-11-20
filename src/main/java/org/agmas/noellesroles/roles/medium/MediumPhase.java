package org.agmas.noellesroles.roles.medium;

/** 会话只由服务端驱动，客户端使用阶段渲染提示和过滤输入。 */
public enum MediumPhase {
    IDLE, INVITED, TRANSITION, POSSESSED;

    public boolean attached() {
        return this == TRANSITION || this == POSSESSED;
    }
}
