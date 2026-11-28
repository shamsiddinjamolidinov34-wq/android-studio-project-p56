package uz.musiqa.piyanino;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private SoundGenerator soundGenerator;
    private PianoView pianoView;
    private TextView tvNoteDisplay;
    private TextView tvOctave;

    private Button btnPiano;
    private Button btnAccordion;
    private Button btnViolin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        setContentView(R.layout.activity_main);

        soundGenerator = new SoundGenerator();
        pianoView = findViewById(R.id.pianoView);
        tvNoteDisplay = findViewById(R.id.tvNoteDisplay);
        tvOctave = findViewById(R.id.tvOctave);

        btnPiano = findViewById(R.id.btnPiano);
        btnAccordion = findViewById(R.id.btnAccordion);
        btnViolin = findViewById(R.id.btnViolin);

        Button btnOctaveDown = findViewById(R.id.btnOctaveDown);
        Button btnOctaveUp = findViewById(R.id.btnOctaveUp);
        Button btnToggleLabels = findViewById(R.id.btnToggleLabels);

        pianoView.setOnNoteListener(new PianoView.OnNoteListener() {
            @Override
            public void onNoteDown(String noteName, int midiNote) {
                tvNoteDisplay.setText("Nota: " + noteName);
                soundGenerator.startNote(midiNote);
            }

            @Override
            public void onNoteUp(int midiNote) {
                soundGenerator.stopNote(midiNote);
            }
        });

        btnPiano.setOnClickListener(v -> selectInstrument(Instrument.PIANO));
        btnAccordion.setOnClickListener(v -> selectInstrument(Instrument.ACCORDION));
        btnViolin.setOnClickListener(v -> selectInstrument(Instrument.VIOLIN));

        btnOctaveDown.setOnClickListener(v -> {
            soundGenerator.stopAll();
            pianoView.setBaseOctave(pianoView.getBaseOctave() - 1);
            tvOctave.setText("Okt: " + pianoView.getBaseOctave());
        });

        btnOctaveUp.setOnClickListener(v -> {
            soundGenerator.stopAll();
            pianoView.setBaseOctave(pianoView.getBaseOctave() + 1);
            tvOctave.setText("Okt: " + pianoView.getBaseOctave());
        });

        btnToggleLabels.setOnClickListener(v -> {
            pianoView.toggleLabelMode();
            btnToggleLabels.setText(pianoView.isUseSolfege() ? "Do-Re-Mi" : "C-D-E");
        });
    }

    private void selectInstrument(Instrument instrument) {
        soundGenerator.setInstrument(instrument);
        updateButtonStyles(instrument);
    }

    private void updateButtonStyles(Instrument active) {
        styleButton(btnPiano, active == Instrument.PIANO);
        styleButton(btnAccordion, active == Instrument.ACCORDION);
        styleButton(btnViolin, active == Instrument.VIOLIN);
    }

    private void styleButton(Button btn, boolean isSelected) {
        if (isSelected) {
            btn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#D4AF37")));
            btn.setTextColor(Color.parseColor("#111111"));
        } else {
            btn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#3D3D3D")));
            btn.setTextColor(Color.parseColor("#FFFFFF"));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        soundGenerator.stopAll();
    }
}
