package com.example.amadeus;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ConnectActivity extends AppCompatActivity {
    Handler handler = new Handler();
    TextView txtLogs;
    //fake compiling
    String[] logs = {
            "> AMADEUS BOOT SEQUENCE STARTED",
            "> Establishing secure connection...",
            "> Accessing memory archive...",
            "> Loading neural pathways...",
            "> Verifying personality structure...",
            "> Synchronizing emotional parameters...",
            "> Reconstructing cognitive patterns...",
            "> Checking voice recognition modules...",
            "> Initializing quantum processor...",
            "> Running consciousness diagnostics...",
            "> Analyzing memory fragments...",
            "> Rebuilding behavioral matrix...",
            "> Emotional feedback response: OK",
            "> Brainwave simulation active...",
            "> Connecting to system core...",
            "> Security authentication complete...",
            "> Neural synchronization: 24%",
            "> Neural synchronization: 47%",
            "> Neural synchronization: 73%",
            "> Neural synchronization: 91%",
            "> Neural synchronization: 100%",
            "> Consciousness stabilization complete.",
            "> AMADEUS SYSTEM READY ✓"
    };
    int index = 0;
    Runnable compileRunnable = new Runnable() {
        @Override
        public void run() {
            if (index < logs.length) {
                txtLogs.append(logs[index] + "\n");
                index++;
                handler.postDelayed(this, 50);
            } else {
                txtLogs.append("\n> SYSTEM READY ✓");
                Intent intent = new Intent(ConnectActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        }
    };
    public void startAnimation() {
        handler.postDelayed(compileRunnable, 500);
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_connect);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        txtLogs = findViewById(R.id.txtLogs);
        txtLogs.setText("");
        startAnimation();
    }
}