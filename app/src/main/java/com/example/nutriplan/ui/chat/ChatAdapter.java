package com.example.nutriplan.ui.chat;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.nutriplan.R;
import com.example.nutriplan.data.remote.dto.ChatMessage;

import java.util.List;

/**
 * Custom ArrayAdapter for the chat bubbles (layout item_chat_message.xml).
 * User messages: on the right, green bubble. Assistant: on the left, white bubble.
 */
public class ChatAdapter extends ArrayAdapter<ChatMessage> {

    public ChatAdapter(@NonNull Context context, @NonNull List<ChatMessage> messages) {
        super(context, R.layout.item_chat_message, messages);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_chat_message, parent, false);
        }
        ChatMessage message = getItem(position);
        LinearLayout row = (LinearLayout) convertView;
        TextView tvBubble = convertView.findViewById(R.id.tvBubble);

        if (message != null) {
            tvBubble.setText(message.content);
            if (message.isFromUser()) {
                row.setGravity(Gravity.END);
                tvBubble.setBackgroundResource(R.drawable.bg_bubble_user);
                tvBubble.setTextColor(ContextCompat.getColor(getContext(), R.color.white));
            } else {
                row.setGravity(Gravity.START);
                tvBubble.setBackgroundResource(R.drawable.bg_bubble_assistant);
                tvBubble.setTextColor(ContextCompat.getColor(getContext(), R.color.on_surface));
            }
        }
        return convertView;
    }
}
