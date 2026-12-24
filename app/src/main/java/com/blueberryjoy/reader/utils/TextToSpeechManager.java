package com.blueberryjoy.reader.utils;

import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.blueberryjoy.reader.App;
import com.blueberryjoy.reader.main.message.MessageReader;
import com.blueberryjoy.reader.main.message.MessageSender;
import com.blueberryjoy.reader.main.utils.ContentText;
import com.blueberryjoy.reader.main.utils.ContentTextNew;
import com.blueberryjoy.reader.settings.ReaderSettings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class TextToSpeechManager {
    @Nullable
    private static TextToSpeech tts;
    private static final List<String> engineList = new ArrayList<>();
    private static final List<Voice> voiceList = new ArrayList<>();
    private static UtteranceProgressListener utteranceProgressListener;
    public static final String UTTERANCE_SYSTEM = "utterance_system";
    public static final String UTTERANCE_TEXT = "utterance_text";
    private static boolean isSystemTTS = false;
    private static final HashMap<String, String> voiceNames = new HashMap<>();

    //Initialized from ReaderForeground.
    public static void initial(@NonNull OnUtteranceProgressListener onUtteranceProgressListener) {
        TextToSpeechManager.utteranceProgressListener = new UtteranceProgressListener() {
            @Override
            public void onDone(@NonNull String utteranceId) {
                onUtteranceProgressListener.onDone(utteranceId);
                if (utteranceId.equals(UTTERANCE_SYSTEM)) isSystemTTS = false;
            }

            @Override
            public void onError(@NonNull String utteranceId) {
                if (utteranceId.equals(UTTERANCE_SYSTEM)) isSystemTTS = false;
            }

            @Override
            public void onStart(@NonNull String utteranceId) {
                isSystemTTS = utteranceId.equals(UTTERANCE_SYSTEM);
            }
        };

        voiceNames.clear();

        initializeTTSEngine();
        initializeTTS();
    }

    public static void initializeTTSEngine() {
        engineList.clear();
        TextToSpeech tts = new TextToSpeech(App.Companion.getAppContext(), null);
        for (TextToSpeech.EngineInfo engines : tts.getEngines()) {
            if (engines.name.equals("com.google.android.tts")) {
                engineList.add(0, engines.name);
            } else {
                engineList.add(engines.name);
            }
        }
        tts.shutdown();
    }

    public static void setSpeed(float voiceSpeed) {
        assert tts != null;
        tts.setSpeechRate(voiceSpeed);
        ReaderSettings.saveSpeed(voiceSpeed);
    }

    public static void setPitch(float voicePitch) {
        assert tts != null;
        tts.setPitch(voicePitch);
        ReaderSettings.savePitch(voicePitch);
    }

    public static void setVoiceList() {
        if (tts != null) {
            tts.setSpeechRate(ReaderSettings.getSpeed());
            tts.setPitch(ReaderSettings.getPitch());
            voiceList.clear();
            voiceList.addAll(tts.getVoices());
            String voiceName = ReaderSettings.getVoiceName();
            for (Voice voice : voiceList) {
                if (voice.getName().equals(voiceName)) {
                    tts.setVoice(voice);
                    voiceNames.put(ReaderSettings.getTTSEngine(), voice.getName());
                }
            }
        }
    }

    public static String setVoice(int idx) {
        if (tts == null || idx < 0 || idx >= voiceList.size()) return "";
        Voice voice = voiceList.get(idx);
        tts.setVoice(voice);
        voiceNames.put(ReaderSettings.getTTSEngine(), voice.getName());
        ReaderSettings.saveVoice(tts.getVoice().getName());
        return tts.getVoice().getName();
    }

    private static void setVoice(@NonNull String prefix) {
        if (tts == null || voiceList.isEmpty()) return;
        for (Voice voice : voiceList) {
            if (voice.getName().startsWith(prefix)) {
                tts.setVoice(voice);
                voiceNames.put(ReaderSettings.getTTSEngine(), voice.getName());
                ReaderSettings.saveVoice(tts.getVoice().getName());
                return;
            }
        }
        Voice voice = voiceList.get(0);
        tts.setVoice(voice);
        voiceNames.put(ReaderSettings.getTTSEngine(), voice.getName());
        ReaderSettings.saveVoice(tts.getVoice().getName());
    }

    @NonNull
    public static List<Voice> getVoiceList() {
        return voiceList;
    }

    public static int getTTSEngineIdx() {
        for (int i = 0; i < engineList.size(); i++) {
            if (engineList.get(i).equals(ReaderSettings.getTTSEngine())) return i;
        }
        return -1;
    }

    public static boolean speak(String str) {
        if (tts == null) return false;
        str = ContentTextNew.compressRepeatsRegex(str);
        Message.log(str);
        if (tts.isSpeaking()) {
            tts.speak(str, TextToSpeech.QUEUE_ADD, null, UTTERANCE_TEXT);
        } else {
            tts.speak(str, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_TEXT);
        }
        return true;
    }

    public static void speakSystem(String str) {
        if (tts == null) return;
        tts.speak(str, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_SYSTEM);
    }

    public static void stop(boolean force) {
        if (tts != null && (!isSystemTTS || force)) tts.stop();
    }

    public static void setTTSListener() {
        assert tts != null;
        tts.setOnUtteranceProgressListener(utteranceProgressListener);
    }

    public static boolean isTTSNull() {
        return tts == null;
    }

    @NonNull
    public static List<String> getEngineList() {
        initializeTTSEngine();
        if (engineList.isEmpty()) {
            engineList.add("default_tts_engine");
        }
        return engineList;
    }

    public static boolean isEngineListEmpty() {
        return engineList.isEmpty();
    }

    public static void setEngine(@NonNull OnTTSInitializedListener onTTSInitializedListener, int idx) {
        String engine = engineList.get(idx);
        if (!engine.equals(ReaderSettings.TTSEngine) && !engine.isEmpty()) {
            if (tts != null) tts.shutdown();
            tts = new TextToSpeech(App.Companion.getAppContext(), state -> {
                if (state == TextToSpeech.SUCCESS) {
                    TextToSpeechManager.setVoiceList();
                    ReaderSettings.saveEngine(engine);
                    String name = voiceNames.getOrDefault(engine, "en");
                    assert name != null;
                    setVoice(name);
                    setTTSListener();
                    onTTSInitializedListener.onTTSInitialized(true);
                }
            }, engine);
        }
    }

    public static void initializeTTS() {
        if (TextToSpeechManager.isEngineListEmpty())
            MessageSender.sendMessage(new MessageReader(MessageReader.ACTION_ERROR, MessageReader.ACTION_ERROR_TTS));
        if (tts != null) tts.shutdown();
        tts = new TextToSpeech(App.Companion.getAppContext(), state -> {
            if (state == TextToSpeech.SUCCESS) {
                if (TextToSpeechManager.isTTSNull()) {
                    MessageSender.sendMessage(new MessageReader(MessageReader.ACTION_ERROR, MessageReader.ACTION_ERROR_TTS));
                    return;
                }
                TextToSpeechManager.setVoiceList();
                setTTSListener();
            }
        }, ReaderSettings.getTTSEngine());
    }

    public static void shutdown() {
        if (tts != null) tts.shutdown();
    }

    public static String getVoice() {
        if (tts != null) return tts.getVoice().getName();
        return "";
    }

    @Nullable
    public static String getEngine() {
        if (tts == null || engineList.isEmpty()) return "";
        return ReaderSettings.getTTSEngine();
    }

    public interface OnTTSInitializedListener {
        void onTTSInitialized(boolean success);
    }

    public interface OnUtteranceProgressListener {
        void onDone(String utteranceId);
    }

    public static void updateEngineAndVoice(@NonNull String engineName, @NonNull String voiceName, @NonNull OnTTSInitializedListener onTTSInitializedListener) {
        boolean hasEngine = false;
        for (String item : engineList) {
            if (engineName.equals(item)) {
                hasEngine = true;
                break;
            }
        }
        if (!hasEngine) {
            onTTSInitializedListener.onTTSInitialized(false);
            return;
        }

        var ref = new Object() {
            @Nullable
            TextToSpeech tts = null;
        };
        ref.tts = new TextToSpeech(App.Companion.getAppContext(), state -> {
            if (state == TextToSpeech.SUCCESS && ref.tts != null) {
                Voice voice = null;
                for (Voice v : ref.tts.getVoices()) {
                    if (v.getName().equals(voiceName)) {
                        voice = v;
                        break;
                    }
                }
                if (voice == null) {
                    onTTSInitializedListener.onTTSInitialized(false);
                    return;
                }

                if (tts != null) tts.shutdown();
                tts = new TextToSpeech(App.Companion.getAppContext(), st -> {
                    if (st == TextToSpeech.SUCCESS) {
                        TextToSpeechManager.setVoiceList();
                        ReaderSettings.saveEngine(engineName);
                        setVoice(voiceName);
                        setTTSListener();
                        onTTSInitializedListener.onTTSInitialized(true);
                    } else {
                        onTTSInitializedListener.onTTSInitialized(false);
                    }
                }, engineName);
            } else {
                onTTSInitializedListener.onTTSInitialized(false);
            }
        }, engineName);
    }
}
