package org.cat.express.wyspiaexpress.voicechat;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatClientApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientVoicechatInitializationEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.jetbrains.annotations.Nullable;

public final class LoversVoicePlugin implements VoicechatPlugin {
    private static volatile VoicechatClientApi clientApi;

    @Override
    public String getPluginId() {
        return WyspiaExpress.MOD_ID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(ClientVoicechatInitializationEvent.class, event -> clientApi = event.getVoicechat());
    }

    @Nullable
    public static Group getClientGroup() {
        var api = clientApi;
        return api == null ? null : api.getGroup();
    }
}
