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

    public OverlayView(Context c) {
        super(c);
        stroke.setColor(Color.RED);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(4f);
        stroke.setAntiAlias(true);
    }

    public void update(List<Box> newBoxes) {
        boxes.clear();
        boxes.addAll(newBoxes);
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (Box b : boxes) {
            canvas.drawRect(b.x1, b.y1, b.x2, b.y2, stroke);
        }
    }
}
