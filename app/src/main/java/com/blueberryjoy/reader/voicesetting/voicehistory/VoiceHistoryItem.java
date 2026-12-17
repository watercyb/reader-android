package com.blueberryjoy.reader.voicesetting.voicehistory;

public class VoiceHistoryItem {
    private final String engineName;
    private final String voiceName;
    private final String title;

    public VoiceHistoryItem(String engineName, String voiceName) {
        this.engineName = engineName;
        this.voiceName = voiceName;
        title = engineName + ": " + voiceName;
    }

    public String getEngineName() {
        return engineName;
    }

    public String getVoiceName() {
        return voiceName;
    }

    public String getTitle() {
        return title;
    }
}