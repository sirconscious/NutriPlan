package com.example.nutriplan.ui.chat;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.data.AssistantRepository;
import com.example.nutriplan.data.ChatHistoryRepository;
import com.example.nutriplan.data.DataCallback;
import com.example.nutriplan.data.JournalRepository;
import com.example.nutriplan.data.ProfileRepository;
import com.example.nutriplan.data.model.DailyTarget;
import com.example.nutriplan.data.model.JournalDay;
import com.example.nutriplan.data.model.UserProfile;
import com.example.nutriplan.data.remote.dto.ChatMessage;
import com.example.nutriplan.util.DateUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * AI nutrition assistant chat.
 * The user's profile and today's journal are sent as context,
 * so the answers are personal ("you have 800 kcal left today...").
 * The conversation is saved in Firestore (ChatHistoryRepository), so it is
 * still there next time. "New conversation" deletes it.
 */
public class ChatActivity extends AppCompatActivity {

    private EditText etMessage;
    private Button btnSend;
    private TextView tvTyping;
    private ListView lvChat;

    private final List<ChatMessage> messages = new ArrayList<>();
    private ChatAdapter adapter;
    private final AssistantRepository assistant = new AssistantRepository();
    private final ChatHistoryRepository history = new ChatHistoryRepository();

    // Text about the user, filled when the profile and journal are loaded
    private String userContext = "";
    private UserProfile profile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        tvTyping = findViewById(R.id.tvTyping);
        lvChat = findViewById(R.id.lvChat);

        adapter = new ChatAdapter(this, messages);
        lvChat.setAdapter(adapter);

        // Welcome message first, then the saved conversation from Firestore
        showWelcome();
        loadHistory();

        Button btnNewChat = findViewById(R.id.btnNewChat);
        btnNewChat.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.chat_new_title)
                .setMessage(R.string.chat_new_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> clearConversation())
                .setNegativeButton(R.string.cancel, null)
                .show());

        btnSend.setOnClickListener(v -> send());
        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                send();
                return true;
            }
            return false;
        });

        if (!AssistantRepository.hasApiKey()) {
            Toast.makeText(this, R.string.chat_no_key, Toast.LENGTH_LONG).show();
        }

        loadUserContext();
    }

    private void send() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        if (!AssistantRepository.hasApiKey()) {
            Toast.makeText(this, R.string.chat_no_key, Toast.LENGTH_LONG).show();
            return;
        }

        etMessage.setText("");
        ChatMessage question = new ChatMessage(ChatMessage.ROLE_USER, text);
        addMessage(question);
        history.saveMessage(question);
        setTyping(true);

        assistant.ask(messages, userContext, new DataCallback<String>() {
            // Called on a background thread -> runOnUiThread
            @Override
            public void onSuccess(String answer) {
                runOnUiThread(() -> {
                    setTyping(false);
                    ChatMessage reply = new ChatMessage(ChatMessage.ROLE_ASSISTANT, answer);
                    addMessage(reply);
                    history.saveMessage(reply);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setTyping(false);
                    Toast.makeText(ChatActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    /** The welcome message is only shown, it is not saved in Firestore. */
    private void showWelcome() {
        messages.clear();
        addMessage(new ChatMessage(ChatMessage.ROLE_ASSISTANT, getString(R.string.chat_welcome)));
    }

    private void loadHistory() {
        history.loadMessages(new DataCallback<List<ChatMessage>>() {
            @Override
            public void onSuccess(List<ChatMessage> saved) {
                // Keep the messages typed while loading (if any), put the saved ones before them
                List<ChatMessage> typedMeanwhile = new ArrayList<>(messages.subList(1, messages.size()));
                showWelcome();
                messages.addAll(saved);
                messages.addAll(typedMeanwhile);
                adapter.notifyDataSetChanged();
                lvChat.setSelection(messages.size() - 1);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ChatActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void clearConversation() {
        history.clearAll(new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                showWelcome();
                Toast.makeText(ChatActivity.this, R.string.chat_cleared, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ChatActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void addMessage(ChatMessage message) {
        messages.add(message);
        adapter.notifyDataSetChanged();
        lvChat.setSelection(messages.size() - 1); // scroll to the last message
    }

    private void setTyping(boolean typing) {
        tvTyping.setVisibility(typing ? View.VISIBLE : View.GONE);
        btnSend.setEnabled(!typing);
    }

    // ---------------------------------------------------------------------
    // Context for the AI: profile + today's journal
    // ---------------------------------------------------------------------

    private void loadUserContext() {
        new ProfileRepository().loadProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile loaded) {
                profile = loaded;
                new JournalRepository().loadDay(DateUtils.today(), new DataCallback<JournalDay>() {
                    @Override
                    public void onSuccess(JournalDay day) {
                        userContext = buildContext(profile, day);
                    }

                    @Override
                    public void onError(String message) {
                        userContext = buildContext(profile, null);
                    }
                });
            }

            @Override
            public void onError(String message) {
                userContext = ""; // the chat still works, just less personal
            }
        });
    }

    /** Short English text the AI can read, e.g. "Goal: Lose weight. Daily target: 2100 kcal..." */
    private String buildContext(UserProfile p, JournalDay today) {
        StringBuilder sb = new StringBuilder();
        if (p != null) {
            sb.append(String.format(Locale.US, "Gender: %s, age %d, height %.0f cm, weight %.1f kg.\n",
                    p.getGender(), p.getAge(), p.getHeightCm(), p.getWeightKg()));
            if (p.getActivityLevel() != null) {
                sb.append("Activity: ").append(p.getActivityLevel().getLabel()).append(".\n");
            }
            if (p.getGoal() != null) {
                sb.append("Goal: ").append(p.getGoal().getLabel()).append(".\n");
            }
            DailyTarget t = p.getDailyTarget();
            if (t != null) {
                sb.append(String.format(Locale.US,
                        "Daily target: %d kcal, protein %d g, carbs %d g, fat %d g.\n",
                        t.getCalories(), t.getProteinGrams(), t.getCarbsGrams(), t.getFatGrams()));
            }
            if (p.getAllergies() != null && !p.getAllergies().isEmpty()) {
                sb.append("Allergies: ").append(TextUtils.join(", ", p.getAllergies())).append(".\n");
            } else {
                sb.append("Allergies: none.\n");
            }
        }
        if (today != null) {
            sb.append(String.format(Locale.US,
                    "Eaten today: %.0f kcal, protein %.0f g, carbs %.0f g, fat %.0f g.\n",
                    today.getTotalCalories(), today.getTotalProteins(),
                    today.getTotalCarbohydrates(), today.getTotalFat()));
            if (p != null && p.getDailyTarget() != null) {
                sb.append(String.format(Locale.US, "Calories left today: %.0f kcal.\n",
                        p.getDailyTarget().getCalories() - today.getTotalCalories()));
            }
        }
        return sb.toString();
    }
}
