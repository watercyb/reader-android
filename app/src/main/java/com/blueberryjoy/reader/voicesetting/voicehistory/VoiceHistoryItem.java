package com.blueberryjoy.reader.voicesetting.voicehistory;

import androidx.annotation.NonNull;

public class VoiceHistoryItem {
    private final String engineName;
    private final String voiceName;
    @NonNull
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

    @NonNull
    public String getTitle() {
        return title;
    }
}