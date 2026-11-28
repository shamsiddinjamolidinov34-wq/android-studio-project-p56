package uz.musiqa.piyanino;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PianoView extends View {

    public interface OnNoteListener {
        void onNoteDown(String noteName, int midiNote);
        void onNoteUp(int midiNote);
    }

    private static class Key {
        RectF rect;
        int midiOffset;
        boolean isBlack;
        String solfegeName;
        String letterName;

        Key(RectF rect, int midiOffset, boolean isBlack, String solfegeName, String letterName) {
            this.rect = rect;
            this.midiOffset = midiOffset;
            this.isBlack = isBlack;
            this.solfegeName = solfegeName;
            this.letterName = letterName;
        }
    }

    private final List<Key> whiteKeys = new ArrayList<>();
    private final List<Key> blackKeys = new ArrayList<>();
    private final Set<Integer> pressedKeys = new HashSet<>();
    private final SparseIntArray pointerToKeyIndex = new SparseIntArray();

    private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whitePressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blackPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whiteTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blackTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int baseOctave = 4;
    private boolean useSolfege = true;
    private OnNoteListener listener;

    private static final String[] WHITE_SOLFEGE = {"Do", "Re", "Mi", "Fa", "Sol", "Lya", "Si"};
    private static final String[] WHITE_LETTERS = {"C", "D", "E", "F", "G", "A", "B"};
    private static final int[] WHITE_OFFSETS = {0, 2, 4, 5, 7, 9, 11};

    private static final String[] BLACK_SOLFEGE = {"Do#", "Re#", "Fa#", "Sol#", "Lya#"};
    private static final String[] BLACK_LETTERS = {"C#", "D#", "F#", "G#", "A#"};
    private static final int[] BLACK_OFFSETS = {1, 3, 6, 8, 10};
    private static final int[] BLACK_WHITE_POS = {0, 1, 3, 4, 5};

    public PianoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        whitePaint.setColor(Color.parseColor("#FAFAFA"));
        whitePressedPaint.setColor(Color.parseColor("#D6EAF8"));

        blackPaint.setColor(Color.parseColor("#181818"));
        blackPressedPaint.setColor(Color.parseColor("#4A69BD"));

        borderPaint.setColor(Color.parseColor("#333333"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);

        whiteTextPaint.setColor(Color.parseColor("#333333"));
        whiteTextPaint.setTextSize(34f);
        whiteTextPaint.setTextAlign(Paint.Align.CENTER);

        blackTextPaint.setColor(Color.parseColor("#E0E0E0"));
        blackTextPaint.setTextSize(24f);
        blackTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setOnNoteListener(OnNoteListener listener) {
        this.listener = listener;
    }

    public void setBaseOctave(int octave) {
        this.baseOctave = Math.max(2, Math.min(6, octave));
        invalidate();
    }

    public int getBaseOctave() {
        return baseOctave;
    }

    public void toggleLabelMode() {
        useSolfege = !useSolfege;
        invalidate();
    }

    public boolean isUseSolfege() {
        return useSolfege;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        buildKeys(w, h);
    }

    private void buildKeys(int width, int height) {
        whiteKeys.clear();
        blackKeys.clear();

        int numOctaves = 2;
        int totalWhite = numOctaves * 7;
        float whiteWidth = (float) width / totalWhite;
        float blackWidth = whiteWidth * 0.62f;
        float blackHeight = height * 0.60f;

        for (int oct = 0; oct < numOctaves; oct++) {
            for (int i = 0; i < 7; i++) {
                int index = oct * 7 + i;
                float left = index * whiteWidth;
                float right = left + whiteWidth;
                RectF rect = new RectF(left, 0, right, height);
                int offset = oct * 12 + WHITE_OFFSETS[i];
                whiteKeys.add(new Key(rect, offset, false, WHITE_SOLFEGE[i], WHITE_LETTERS[i]));
            }

            for (int i = 0; i < 5; i++) {
                int whiteIndex = oct * 7 + BLACK_WHITE_POS[i];
                float center = (whiteIndex + 1) * whiteWidth;
                float left = center - (blackWidth / 2f);
                float right = center + (blackWidth / 2f);
                RectF rect = new RectF(left, 0, right, blackHeight);
                int offset = oct * 12 + BLACK_OFFSETS[i];
                blackKeys.add(new Key(rect, offset, true, BLACK_SOLFEGE[i], BLACK_LETTERS[i]));
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        for (int i = 0; i < whiteKeys.size(); i++) {
            Key k = whiteKeys.get(i);
            Paint p = pressedKeys.contains(i) ? whitePressedPaint : whitePaint;
            canvas.drawRoundRect(k.rect, 10f, 10f, p);
            canvas.drawRoundRect(k.rect, 10f, 10f, borderPaint);

            String label = useSolfege ? k.solfegeName : k.letterName;
            int octNum = baseOctave + (k.midiOffset / 12);
            canvas.drawText(label + octNum, k.rect.centerX(), k.rect.bottom - 36f, whiteTextPaint);
        }

        for (int i = 0; i < blackKeys.size(); i++) {
            Key k = blackKeys.get(i);
            int keyId = 100 + i;
            Paint p = pressedKeys.contains(keyId) ? blackPressedPaint : blackPaint;
            canvas.drawRoundRect(k.rect, 8f, 8f, p);
            canvas.drawRoundRect(k.rect, 8f, 8f, borderPaint);

            String label = useSolfege ? k.solfegeName : k.letterName;
            canvas.drawText(label, k.rect.centerX(), k.rect.bottom - 24f, blackTextPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int pointerIndex = event.getActionIndex();
        int pointerId = event.getPointerId(pointerIndex);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                float x = event.getX(pointerIndex);
                float y = event.getY(pointerIndex);
                int keyId = findKeyAt(x, y);
                if (keyId != -1) {
                    pointerToKeyIndex.put(pointerId, keyId);
                    if (!pressedKeys.contains(keyId)) {
                        pressedKeys.add(keyId);
                        triggerDown(keyId);
                        invalidate();
                    }
                }
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                for (int i = 0; i < event.getPointerCount(); i++) {
                    int pId = event.getPointerId(i);
                    float x = event.getX(i);
                    float y = event.getY(i);
                    int newKeyId = findKeyAt(x, y);
                    int oldKeyId = pointerToKeyIndex.get(pId, -1);

                    if (newKeyId != oldKeyId) {
                        if (oldKeyId != -1) {
                            pressedKeys.remove(oldKeyId);
                            triggerUp(oldKeyId);
                        }
                        if (newKeyId != -1) {
                            pointerToKeyIndex.put(pId, newKeyId);
                            pressedKeys.add(newKeyId);
                            triggerDown(newKeyId);
                        } else {
                            pointerToKeyIndex.delete(pId);
                        }
                        invalidate();
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL: {
                int oldKeyId = pointerToKeyIndex.get(pointerId, -1);
                if (oldKeyId != -1) {
                    pressedKeys.remove(oldKeyId);
                    pointerToKeyIndex.delete(pointerId);
                    triggerUp(oldKeyId);
                    invalidate();
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    for (Integer kId : new HashSet<>(pressedKeys)) {
                        triggerUp(kId);
                    }
                    pressedKeys.clear();
                    pointerToKeyIndex.clear();
                    invalidate();
                }
                break;
            }
        }
        return true;
    }

    private int findKeyAt(float x, float y) {
        for (int i = 0; i < blackKeys.size(); i++) {
            if (blackKeys.get(i).rect.contains(x, y)) {
                return 100 + i;
            }
        }
        for (int i = 0; i < whiteKeys.size(); i++) {
            if (whiteKeys.get(i).rect.contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    private int getMidiForKey(int keyId) {
        Key key = (keyId >= 100) ? blackKeys.get(keyId - 100) : whiteKeys.get(keyId);
        return (baseOctave + 1) * 12 + key.midiOffset;
    }

    private void triggerDown(int keyId) {
        Key key = (keyId >= 100) ? blackKeys.get(keyId - 100) : whiteKeys.get(keyId);
        int midiNote = getMidiForKey(keyId);
        int octNum = baseOctave + (key.midiOffset / 12);
        String name = (useSolfege ? key.solfegeName : key.letterName) + octNum;
        if (listener != null) {
            listener.onNoteDown(name, midiNote);
        }
    }

    private void triggerUp(int keyId) {
        if (listener != null) {
            listener.onNoteUp(getMidiForKey(keyId));
        }
    }
}
