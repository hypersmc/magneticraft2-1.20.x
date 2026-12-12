package com.magneticraft2.common.utils;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * @author JumpWatch on 06-01-2024
 * @Project mgc2-1.20
* @version 1.0.0
 */
public class Magneticraft2ConfigServer {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final General GENERAL = new General(BUILDER);
    public static class General {
        public final ForgeConfigSpec.ConfigValue<Boolean> DevMode;
        public final ForgeConfigSpec.BooleanValue PollutionEmissions;
        public final ForgeConfigSpec.BooleanValue PollutionExposure;
        public final ForgeConfigSpec.BooleanValue PollutionWear;
        General(ForgeConfigSpec.Builder builder){
            builder.push("Server configuration for Magneticraft2");
            DevMode = builder
                    .comment("Dev mode for the mod. This enables functions that are not intended for the normal end user like debug output from most things in the mod.")
                    .translation("magneticraft2.devmode.config")
                    .define("Dev mode", false);
            PollutionEmissions = builder.comment("Existing industrial processes emit chunk pollution when operating.")
                    .define("Pollution machine emissions", true);
            PollutionExposure = builder.comment("Survival players accumulate exposure in polluted surface air.")
                    .define("Pollution player exposure", true);
            PollutionWear = builder.comment("Heavy airborne contamination accelerates exposed sifter mesh wear.")
                    .define("Pollution component wear", true);
            builder.pop();
        }
    }
    public static final ForgeConfigSpec SPEC = BUILDER.build();
}
