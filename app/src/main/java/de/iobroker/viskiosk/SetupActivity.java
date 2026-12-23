package de.iobroker.viskiosk;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class SetupActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        EditText host = findViewById(R.id.host);
        EditText apiPort = findViewById(R.id.api_port);
        Button save = findViewById(R.id.save);

        host.setText(Prefs.host(this));
        apiPort.setText(String.valueOf(Prefs.apiPort(this)));

        save.setOnClickListener(v -> {
            String nextHost = host.getText().toString().trim()
                    .replace("http://", "")
                    .replace("https://", "");
            if (nextHost.contains("/")) {
                nextHost = nextHost.substring(0, nextHost.indexOf('/'));
            }
            if (nextHost.contains(":")) {
                nextHost = nextHost.substring(0, nextHost.indexOf(':'));
            }
            if (nextHost.isEmpty()) {
                Toast.makeText(this, R.string.setup_host_missing, Toast.LENGTH_LONG).show();
                return;
            }

            int nextPort;
            try {
                nextPort = Integer.parseInt(apiPort.getText().toString().trim());
            } catch (NumberFormatException e) {
                nextPort = Prefs.DEFAULT_API_PORT;
            }
            if (nextPort < 1 || nextPort > 65535) {
                nextPort = Prefs.DEFAULT_API_PORT;
            }

            Prefs.saveConnection(this, nextHost, nextPort);
            setResult(RESULT_OK);
            finish();
        });
    }
}
