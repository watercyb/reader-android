package com.blueberryjoy.reader.voicesetting.voicehistory;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.blueberryjoy.reader.R;
import com.blueberryjoy.reader.utils.Message;

import java.util.List;

public class VoiceHistoryRecyclerViewAdapter extends RecyclerView.Adapter<VoiceHistoryRecyclerViewAdapter.ViewHolder> {
    private final List<VoiceHistoryItem> items;
    private final ItemClickListener itemClickListener;

    public VoiceHistoryRecyclerViewAdapter(List<VoiceHistoryItem> items, ItemClickListener itemClickListener) {
        this.items = items;
        this.itemClickListener = itemClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.recyclerview_voicesetting_history_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        VoiceHistoryItem item = items.get(position);
        holder.bind(item);
        holder.itemView.setOnClickListener(v -> {
            if (itemClickListener != null) {
                itemClickListener.onClick(item, holder.getBindingAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView voiceName;
        private final TextView engineName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            voiceName = itemView.findViewById(R.id.voiceName);
            engineName = itemView.findViewById(R.id.engineName);
        }

        void bind(VoiceHistoryItem item) {
            voiceName.setText(item.getVoiceName());
            engineName.setText(item.getEngineName());
        }
    }

    public interface ItemClickListener {
        void onClick(VoiceHistoryItem item, int position);
    }
}
