package com.example.giftcodemod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("giftcodemod")
public class GiftCodeMod {
    public static final String MODID = "giftcodemod";

    public GiftCodeMod() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        GiftCodeCommands.register(event.getDispatcher());
    }
}