package com.magneticraft2.common.utils;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * @author JumpWatch on 06-01-2024
 * @Project mgc2-1.20
* @version 1.0.0
 */
public class Magneticraft2ConfigClient {

    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final General GENERAL = new General(BUILDER);
    public static class General {
        public final ForgeConfigSpec.ConfigValue<Boolean> DevMode;
        public final ForgeConfigSpec.ConfigValue<Boolean> blueprintmakerrenderer;
        public final ForgeConfigSpec.ConfigValue<Boolean> livingMainMenu;
        public final ForgeConfigSpec.IntValue pollutionGraphics;
        General(ForgeConfigSpec.Builder builder){
            builder.push("Client configuration for Magneticraft2");
            builder.comment("We are mostly going to have settings for rendering of blocks and such.");
            DevMode = builder
                    .comment("Dev mode for the mod. This enables functions that are not intended for the normal end user like debug output from most things in the mod.")
                    .translation("magneticraft2.devmode.config")
                    .define("Dev mode", false);
            blueprintmakerrenderer = builder
                    .comment("This is where you can decide if you want to have the Blueprint Maker block renderer the 2 block positions on top of it. ")
                    .comment("Default: true")
                    .translation("magneticraft2.blueprintmaker.config")
                    .define("blueprintmaker", true);
            livingMainMenu = builder
                    .comment("Experimental real-world title menu. Requires a deliberately prepared saves/magneticraft2_menu_source world. Off by default while unverified.")
                    .define("Living Main Menu (experimental)", false);
            pollutionGraphics = builder
                    .comment("Pollution visuals: 0 = off, 1 = low (quarter resolution), 2 = medium (third resolution), 3 = high (half resolution). Custom atmosphere only; vanilla fog and server simulation are unaffected.")
                    .defineInRange("Pollution graphics", 3, 0, 3);
            builder.pop();
        }
    }
    public static final ForgeConfigSpec SPEC = BUILDER.build();
}
