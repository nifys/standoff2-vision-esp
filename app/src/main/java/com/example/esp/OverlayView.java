package com.example.esp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class OverlayView extends View {
    public static class Box {
        public float x1, y1, x2, y2, conf;
    }

    private final List<Box> boxes = new ArrayList<>();
    private final Paint stroke = new Paint();
    private final Paint label = new Paint();

    public OverlayView(Context c) {
        super(c);
        stroke.setColor(Color.RED);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(4f);
        stroke.setAntiAlias(true);

        label.setColor(Color.GREEN);
        label.setTextSize(32f);
        label.setAntiAlias(true);
    }

    public void update(List<Box> newBoxes) {
        boxes.clear();
        boxes.addAll(newBoxes);
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;

        canvas.drawLine(cx - 20, cy, cx + 20, cy, stroke);
        canvas.drawLine(cx, cy - 20, cx, cy + 20, stroke);

        for (Box b : boxes) {
            canvas.drawRect(b.x1, b.y1, b.x2, b.y2, stroke);
            canvas.drawLine(cx, cy, (b.x1 + b.x2) / 2f, b.y1, stroke);
            canvas.drawText("Player " + Math.round(b.conf * 100) + "%",
                    b.x1, Math.max(40f, b.y1 - 8), label);
        }
    }
}
