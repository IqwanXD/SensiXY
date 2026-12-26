package ru.floating;

import android.app.Activity;
import android.os.Bundle;
import android.widget.SeekBar;
import android.widget.TextView;

public class AturActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_atur);

        SeekBar sb = findViewById(R.id.sbMc);
        TextView tv = findViewById(R.id.tvMcLevel);

        sb.setMax(100);
        sb.setProgress(50);

        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                int mc = p - 50;
                if (mc < 0) tv.setText("Grafik MC: BURIK (" + mc + "%)");
                else tv.setText("Grafik MC: " + mc + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                int mc = s.getProgress() - 50;
                if (mc > 0) Floating.execMcGraphic(mc);
                else if (mc == 0) Floating.resetMcGraphic();
            }
        });
    }
}