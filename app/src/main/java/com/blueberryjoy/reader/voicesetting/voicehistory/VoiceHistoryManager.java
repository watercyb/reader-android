package com.blueberryjoy.reader.voicesetting.voicehistory;

import androidx.annotation.NonNull;

import com.blueberryjoy.reader.settings.ReaderSettings;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class VoiceHistoryManager {
    private static final int MAX_SIZE = 10;
    private final List<VoiceHistoryItem> history = new ArrayList<>();

    public VoiceHistoryManager() {
        load();
    }

    public void add(String engineName, String voiceName) {
        List<VoiceHistoryItem> list = new ArrayList<>();
        list.add(new VoiceHistoryItem(engineName, voiceName));
        for (VoiceHistoryItem item : history) {
            if (!item.getTitle().equals(engineName + ": " + voiceName) && list.size() <= 10)
                list.add(item);
        }
        history.clear();
        history.addAll(list);
        save();
    }

    public boolean remove(int idx) {
        if (idx >= history.size()) return false;
        history.remove(idx);
        save();
        return true;
    }

    @NonNull
    public Deque<VoiceHistoryItem> getHistory() {
        return new ArrayDeque<>(history);
    }

    private void save() {
        JSONArray jsonArray = new JSONArray();
        for (VoiceHistoryItem item : history) {
            JSONObject object = new JSONObject();
            try {
                object.put("engine", item.getEngineName());
                object.put("voice", item.getVoiceName());
                jsonArray.put(object);
            } catch (JSONException ignored) {
            }
        }
        ReaderSettings.saveVoiceHistory(jsonArray.toString());
    }

    private void load() {
        history.clear();
        String json = ReaderSettings.getVoiceHistory();
        try {
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length() && i < MAX_SIZE; i++) {
                try {
                    JSONObject object = jsonArray.getJSONObject(i);
                    history.add(new VoiceHistoryItem(object.getString("engine"), object.getString("voice")));
                } catch (JSONException ignored) {
                }
            }
        } catch (JSONException ignored) {
        }
    }

    @NonNull
    public List<VoiceHistoryItem> getVoiceHistory() {
        return history;
    }
}