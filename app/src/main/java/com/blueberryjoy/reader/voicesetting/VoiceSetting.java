package com.blueberryjoy.reader.voicesetting;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.blueberryjoy.reader.R;
import com.blueberryjoy.reader.main.utils.ReaderController;
import com.blueberryjoy.reader.settings.ReaderSettings;
import com.blueberryjoy.reader.utils.TextToSpeechManager;
import com.blueberryjoy.reader.utils.GlobalTipDialog;
import com.blueberryjoy.reader.utils.Message;
import com.blueberryjoy.reader.voicesetting.voicedialog.VoicePickerDialog;
import com.blueberryjoy.reader.voicesetting.voicehistory.VoiceHistoryManager;
import com.blueberryjoy.reader.voicesetting.voicehistory.VoiceHistoryRecyclerViewAdapter;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;

import java.util.List;

import kotlin.Unit;

public class VoiceSetting extends AppCompatActivity {
    private TextView textViewVoice;
    private Spinner spinnerEngine;
    private TextView sample;
    private TextView textSpeed;
    private SeekBar seekbarSpeed;
    private TextView textPitch;
    private SeekBar seekbarPitch;
    private RecyclerView recyclerView;
    private VoiceHistoryManager voiceHistoryManager;
    private VoiceHistoryRecyclerViewAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_voicesetting);
        View adView = findViewById(R.id.adView);
        View scrollView = findViewById(R.id.scrollView);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            boolean imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime()) || ime.bottom > 0;
            adView.setVisibility(imeVisible ? View.GONE : View.VISIBLE);
            ViewGroup.MarginLayoutParams scrollParams = (ViewGroup.MarginLayoutParams) scrollView.getLayoutParams();
            int imeMargin = Math.max(0, ime.bottom - systemBars.bottom);
            if (scrollParams.bottomMargin != imeMargin) {
                scrollParams.bottomMargin = imeMargin;
                scrollView.setLayoutParams(scrollParams);
            }
            return insets;
        });

        ReaderController.canPlay(false);

        initializeViewsAndClasses();
        initializeSpinnerEngine();
        initializeSimple();
        initializeSlider();
        initializeRecyclerView();
        initializeAd();
        showTips();
    }

    @Override
    public boolean dispatchTouchEvent(@NonNull MotionEvent ev) {
        if (sample.isFocused()) {
            int x = (int) ev.getRawX();
            int y = (int) ev.getRawY();
            Rect rect = new Rect();
            sample.getGlobalVisibleRect(rect);
            if (!rect.contains(x, y)) sample.clearFocus();
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public void onDestroy() {
        TextToSpeechManager.stop(true);
        ReaderController.canPlay(true);
        super.onDestroy();
    }

    private void updateTextViewVoice() {
        textViewVoice.setText(TextToSpeechManager.getVoice());
    }

    private void initializeSpinnerEngine() {
        List<String> engineList = TextToSpeechManager.getEngineList();
        if (engineList.isEmpty()) {
            AlertDialog.Builder alertDialogBuilder = new AlertDialog.Builder(VoiceSetting.this);
            alertDialogBuilder.setTitle(getString(R.string.error_title_no_tts)).setMessage(getText(R.string.error_text_no_tts)).setCancelable(false).setPositiveButton(getString(R.string.button_close), (dialog, id) -> finish());
            AlertDialog alertDialog = alertDialogBuilder.create();
            alertDialog.show();
        }
        ArrayAdapter<String> arrayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, engineList);
        arrayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerEngine.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                TextToSpeechManager.setEngine((success) -> updateTextViewVoice(), (int) id);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spinnerEngine.setAdapter(arrayAdapter);
        spinnerEngine.setSelection(TextToSpeechManager.getTTSEngineIdx());
    }

    private void initializeViewsAndClasses() {
        textViewVoice = findViewById(R.id.textViewVoice);
        spinnerEngine = findViewById(R.id.spinnerEngine);
        sample = findViewById(R.id.textViewSample);
        textSpeed = findViewById(R.id.textSpeed);
        seekbarSpeed = findViewById(R.id.seekbarSpeed);
        textPitch = findViewById(R.id.textPitch);
        seekbarPitch = findViewById(R.id.seekbarPitch);
        recyclerView = findViewById(R.id.recyclerView);

        textViewVoice.setText(TextToSpeechManager.getVoice());
        textViewVoice.setOnClickListener(v -> dialogShow());

        voiceHistoryManager = new VoiceHistoryManager();

        voiceHistoryManager.add(ReaderSettings.getTTSEngine(),ReaderSettings.getVoiceName());
    }

    private void initializeSimple() {
        Bundle extras = getIntent().getExtras();
        if (extras != null) sample.setText(extras.getString("textSample", ""));

        sample.addTextChangedListener(new TextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void afterTextChanged(@NonNull Editable s) {
                for (int i = s.length() - 1; i >= 0; i--) {
                    if (s.charAt(i) == '\n') {
                        s.delete(i, i + 1);
                        sample.clearFocus();
                    }
                }
            }
        });

        sample.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(sample, 0);
            } else {
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(sample.getWindowToken(), 0);
            }
        });
    }

    private void initializeAd() {
        AdView adView = findViewById(R.id.adView);
        adView.setAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError adError) {
                Message.logErr("Ad failed to load: " + adError.getMessage());
            }
        });
        adView.loadAd(new AdRequest.Builder().build());
    }

    private void initializeSlider() {
        int speed = (int) (ReaderSettings.getSpeed() * 20);
        int pitch = (int) (ReaderSettings.getPitch() * 20);
        if (speed < 2 || speed > 60) {
            speed = 20;
            ReaderSettings.saveSpeed((float) speed / 20);
        }
        if (pitch < 2 || pitch > 40) {
            pitch = 20;
            ReaderSettings.savePitch((float) pitch / 20);
        }
        seekbarSpeed.setProgress(speed - 1);
        seekbarPitch.setProgress(pitch - 1);
        textSpeed.setText(getString(R.string.voice_setting_slider_speed, (float) speed / 20));
        textPitch.setText(getString(R.string.voice_setting_slider_pitch, (float) pitch / 20));

        seekbarSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float speed = ((float) (progress + 2)) / 20;
                textSpeed.setText(getString(R.string.voice_setting_slider_speed, speed));
                TextToSpeechManager.setSpeed(speed);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        seekbarPitch.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float pitch = ((float) (progress + 2)) / 20;
                textPitch.setText(getString(R.string.voice_setting_slider_pitch, pitch));
                TextToSpeechManager.setPitch(pitch);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
    }

    private void showTips() {
        View[] views = {spinnerEngine, sample, textViewVoice};
        int[] ids = {7, 8, 9};
        int[] xs = {0, 0, 0};
        int[] ys = {128, 128, 128};
        int[] gravities = {Gravity.TOP | Gravity.END, Gravity.BOTTOM | Gravity.START, Gravity.TOP | Gravity.END};
        String[] contents = {getString(R.string.tip_choose_engine), getString(R.string.tip_input_text), getString(R.string.tip_choose_voice)};
        GlobalTipDialog.show(VoiceSetting.this, views, contents, ids, xs, ys, gravities, 0, true);
    }

    @SuppressLint("NotifyDataSetChanged")
    private void dialogShow() {
        VoicePickerDialog.show(this, idx -> {
            String voice = TextToSpeechManager.setVoice(idx);
            textViewVoice.setText(voice);
            String textSample = sample.getText().length() > 0 ? sample.getText().toString() : getString(R.string.voice_setting_text_hint);
            TextToSpeechManager.speakSystem(textSample);
            String engine = TextToSpeechManager.getEngine();
            assert engine != null;
            if (!engine.isEmpty()) {
                voiceHistoryManager.add(engine, voice);
                adapter.notifyDataSetChanged();
                updateHistoryRecyclerViewSize();
            }
        }, () -> {
            adapter.notifyDataSetChanged();
            return Unit.INSTANCE;
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void initializeRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new VoiceHistoryRecyclerViewAdapter(voiceHistoryManager.getVoiceHistory(), (item, position) -> TextToSpeechManager.updateEngineAndVoice(item.getEngineName(), item.getVoiceName(), (success) -> {
            if (success) {
                voiceHistoryManager.add(item.getEngineName(), item.getVoiceName());
                adapter.notifyDataSetChanged();

                spinnerEngine.setSelection(TextToSpeechManager.getTTSEngineIdx());

                String voice = TextToSpeechManager.getVoice();
                textViewVoice.setText(voice);
                String textSample = sample.getText().length() > 0 ? sample.getText().toString() : getString(R.string.voice_setting_text_hint);
                TextToSpeechManager.speakSystem(textSample);
            } else {
                Message.toastErr(getString(R.string.voice_setting_unable_change_voice));
            }
        }));
        recyclerView.setAdapter(adapter);
        recyclerView.setNestedScrollingEnabled(true);
        updateHistoryRecyclerViewSize();

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {

                int position = viewHolder.getBindingAdapterPosition();

                if (position != RecyclerView.NO_POSITION) {
                    if (voiceHistoryManager.remove(position)) {
                        adapter.notifyItemRemoved(position);
                        updateHistoryRecyclerViewSize();
                    }
                }
            }
        });

        itemTouchHelper.attachToRecyclerView(recyclerView);
    }

    private void updateHistoryRecyclerViewSize() {
        int itemCount = adapter.getItemCount();
        recyclerView.setVisibility(itemCount == 0 ? View.GONE : View.VISIBLE);

        ViewGroup.LayoutParams layoutParams = recyclerView.getLayoutParams();
        int rowCount = Math.min(itemCount, 4);
        layoutParams.height = Math.round(64 * getResources().getDisplayMetrics().density * rowCount);
        recyclerView.setLayoutParams(layoutParams);
    }
}
