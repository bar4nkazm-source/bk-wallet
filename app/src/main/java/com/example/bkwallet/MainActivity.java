package com.example.bkwallet;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText("BK WALLET");
        tv.setTextSize(24f);
        tv.setPadding(40, 80, 40, 40);
        setContentView(tv);
    }
}
