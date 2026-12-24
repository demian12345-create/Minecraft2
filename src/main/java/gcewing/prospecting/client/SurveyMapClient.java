package gcewing.prospecting.client;

import net.minecraft.client.Minecraft;

import gcewing.prospecting.client.map.SurveyMapScreen;

public final class SurveyMapClient {

    private SurveyMapClient() {}

    public static void open() {
        Minecraft.getInstance().setScreen(new SurveyMapScreen());
    }
}
