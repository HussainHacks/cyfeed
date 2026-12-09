package com.example.androidexample;
import android.net.Uri;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chat Acitivity is the group chat feature for my websocket
 * It connects to the backend chat server with a WebSocket
 */
public class ChatActivity extends AppCompatActivity {
    /**
     * What this does basically is gives us the websocket server aka Adress
     */
    private static final String CHAT_BASE= "ws://coms-3090-028.class.las.iastate.edu:8080/chat/";

    /**
     * What this does is basically lists the message bubbles
     */
    private LinearLayout chatContainer;
    /**
     * This allows the user to scroll up and down on the message list
     */
    private ScrollView chatScroll;
    /**
     * The box where you can type into it
     */
    private EditText chatInput;
    /**
     * This is the title at the very top
     */
    private TextView chatTitle;

    /**
     * This actually runs and syncs the websocket
     */
    private WebSocketClient client;

    /**
     * This is where you put Who you are aka our name, and then the group chat your in
     */
    private String myName ="";
    private String groupId = "";

    /**
     * This is where it puts time of the message (had to look this command up
     */
    private static final Pattern LINE = Pattern.compile("^(?:\\[[^\\]]*\\]\\s*)?([^:\\[\\]]{1,40}):\\s*(.*)$", Pattern.DOTALL);

    /**
     * This is the command line that runs when the main screen opens for the chat
     *
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        AppInsets.apply(this);

        chatContainer = findViewById(R.id.chat_container);
        chatScroll = findViewById(R.id.chat_scroll);
        chatInput = findViewById(R.id.chat_input);
        chatTitle = findViewById(R.id.chat_title);
        Button sendButton = findViewById(R.id.chat_send_button);
        Button backButton = findViewById(R.id.chat_back_button);

        //Back button (its to close the screen)
        backButton.setOnClickListener(v -> finish());
        //The send Button, it sends a message to whoever on other side
        sendButton.setOnClickListener(v -> sendMessage());

        int userId = getIntent().getIntExtra("userId", -1);
        // If My Groups sent a group and a name, connect straight away. Otherwise show the pop-up.
        String passedGroup = getIntent().getStringExtra("groupId");
        String passedName = getIntent().getStringExtra("username");
        if (passedGroup != null && passedName != null) {
            groupId = passedGroup;
            myName = passedName;
            connect();
        } else {
            askForGroupAndName("User" + (userId == -1 ? "" : userId));
        }
    }

    // Shows a small pop up asking which group to join and name you could use
    private void askForGroupAndName(String defaultName){
        Context ctx = this;
        //Build the pop up contents, basically shows its output
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20*getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);

        //Box 1 it shows the group number
        EditText groupInput = new EditText(ctx);
        groupInput.setHint("Group ID (example: 1)");
        groupInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        groupInput.setText("1");
        box.addView(groupInput);

        // Box 2: the name you want to chat as
        EditText nameInput = new EditText(ctx);
        nameInput.setHint("Your name");
        nameInput.setText(defaultName);
        box.addView(nameInput);

        // Show the pop-up with Connect and Cancel buttons
        new AlertDialog.Builder(ctx)
                .setTitle("Join a chat group")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Connect", (d, w) -> {
                    groupId = groupInput.getText().toString().trim();
                    myName = nameInput.getText().toString().trim();
                    // Don't allow empty boxes
                    if (groupId.isEmpty() || myName.isEmpty()) {
                        Toast.makeText(ctx, "Enter a group and a name", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    connect();   // open the line to the server
                })
                .setNegativeButton("Cancel", (d, w) -> finish())
                .show();
    }
    //Opens the Websocket connection to the chat server
    private void connect(){
        chatTitle.setText("Group " + groupId + "." + myName);
        try {
            //The full adress
            URI uri = new URI(CHAT_BASE + groupId + "/" + Uri.encode(myName));
            client = new WebSocketClient(uri){
                // Runs when the connection opens successfully
                @Override
                public void onOpen(ServerHandshake handshake) {
                    runOnUiThread(() -> addSystem("Connected to group " + groupId));
                }

                // Runs every time the server sends us a message
                @Override
                public void onMessage(String message) {
                    // Screen changes must happen on the main thread
                    runOnUiThread(() -> showIncoming(message));
                }

                // Runs when the connection closes
                @Override
                public void onClose(int code, String reason, boolean remote) {
                    runOnUiThread(() -> addSystem("Disconnected"));
                }

                // Runs if something goes wrong (like the server is off or VPN is off)
                @Override
                public void onError(Exception ex) {
                    runOnUiThread(() -> addSystem("Connection error: " + ex.getMessage()));
                }
            };
            client.connect();   // start connecting
        } catch (Exception e) {
            addSystem("Bad address: " + e.getMessage());
        }
    }
    // Sends the typed text to the server
    private void sendMessage() {
        String text = chatInput.getText().toString().trim();
        if (text.isEmpty()) return;   // nothing typed, do nothing

        // Make sure the connection is open first
        if (client == null || !client.isOpen()) {
            Toast.makeText(this, "Not connected yet", Toast.LENGTH_SHORT).show();
            return;
        }

        // The server sends every message back to the whole group, including us,
        // so the bubble is added when it comes back (not here).
        // Tip: starting with @Name sends a private message to that person.
        client.send(text);
        chatInput.setText("");   // clear the box
    }

    // Decides which kind of bubble an incoming message should be
    private void showIncoming(String message) {
        // Messages like "[System]: Mo has left the chat" are small grey notes
        if (message.startsWith("[System]")) {
            String body = message.substring("[System]".length()).replaceFirst("^:\\s*", "");
            addSystem(body);
            return;
        }

        // Try to split "Name: message"
        Matcher m = LINE.matcher(message);
        if (m.matches()) {
            String sender = m.group(1).trim();
            String body = m.group(2);
            if (sender.equalsIgnoreCase(myName)) {
                addSent(body);              // it's mine, so show it on the right
            } else {
                addReceived(sender, body);  // someone else, so show it on the left
            }
        } else {
            // Could not split it, so just show the whole text on the left
            addReceived("", message);
        }
    }

    // Gives the current time, like "3:45 PM"
    private String now() {
        return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
    }

    // Adds MY message bubble (red, on the right)
    private void addSent(String text) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_message_sent, chatContainer, false);
        ((TextView) row.findViewById(R.id.msg_text)).setText(text);
        ((TextView) row.findViewById(R.id.msg_time)).setText(now());
        chatContainer.addView(row);
        scrollToBottom();
    }

    // Adds SOMEONE ELSE'S message bubble (white, on the left, with their name)
    private void addReceived(String sender, String text) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_message_received, chatContainer, false);
        TextView senderView = row.findViewById(R.id.msg_sender);
        senderView.setText(sender);
        // Hide the name line if we don't have a name
        senderView.setVisibility(sender.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) row.findViewById(R.id.msg_text)).setText(text);
        ((TextView) row.findViewById(R.id.msg_time)).setText(now());
        chatContainer.addView(row);
        scrollToBottom();
    }

    // Adds a small grey note in the middle (like "Connected" or "Mo has left")
    private void addSystem(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12);
        t.setTextColor(0xFF8A7E73);
        t.setGravity(Gravity.CENTER);
        int p = (int) (6 * getResources().getDisplayMetrics().density);
        t.setPadding(0, p, 0, p);
        chatContainer.addView(t);
        scrollToBottom();
    }

    // Scrolls down so the newest message is always visible
    private void scrollToBottom() {
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    // Runs when the screen closes: hang up the phone line
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (client != null) client.close();
    }
}


