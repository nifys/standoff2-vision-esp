package com.example.esp;

import android.content.Context;
import android.graphics.Bitmap;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.support.common.FileUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public class Detector {
    private static final int SIZE = 640;
    private static final float CONF_TH = 0.30f;
    private static final float IOU_TH  = 0.45f;

    private final Interpreter interp;

    public Detector(Context ctx) throws Exception {
        interp = new Interpreter(FileUtil.loadMappedFile(ctx, "yolov8n_float16.tflite"));
    }

    public List<OverlayView.Box> detect(Bitmap src) {
        int sw = src.getWidth();
        int sh = src.getHeight();

        Bitmap resized = Bitmap.createScaledBitmap(src, SIZE, SIZE, true);

        ByteBuffer input = ByteBuffer.allocateDirect(1 * SIZE * SIZE * 3 * 4)
                .order(ByteOrder.nativeOrder());
        int[] px = new int[SIZE * SIZE];
        resized.getPixels(px, 0, SIZE, 0, 0, SIZE, SIZE);
        for (int p : px) {
            input.putFloat(((p >> 16) & 0xFF) / 255f);
            input.putFloat(((p >> 8)  & 0xFF) / 255f);
            input.putFloat(( p        & 0xFF) / 255f);
        }
        input.rewind();

        float[][][] out = new float[1][84][8400];
        interp.run(input, out);

        float scaleX = (float) sw / SIZE;
        float scaleY = (float) sh / SIZE;

        List<OverlayView.Box> boxes = new ArrayList<>();
        int minSide = Math.min(sw, sh);
        float minBox = minSide * 0.03f;
        float maxBox = minSide * 0.60f;

        for (int i = 0; i < 8400; i++) {
            float best = 0f;
            int cls = -1;
            for (int c = 4; c < 84; c++) {
                float v = out[0][c][i];
                if (v > best) { best = v; cls = c - 4; }
            }
            if (cls != 0 || best < CONF_TH) continue;

            float cx = out[0][0][i] * scaleX;
            float cy = out[0][1][i] * scaleY;
            float w  = out[0][2][i] * scaleX;
            float h  = out[0][3][i] * scaleY;

            float side = Math.max(w, h);
            if (side < minBox || side > maxBox) continue;

            float ar = w / Math.max(1f, h);
            if (ar < 0.25f || ar > 1.2f) continue;

            OverlayView.Box b = new OverlayView.Box();
            b.x1 = cx - w / 2f;
            b.y1 = cy - h / 2f;
            b.x2 = cx + w / 2f;
            b.y2 = cy + h / 2f;
            b.conf = best;
            boxes.add(b);
        }

        return nms(boxes, IOU_TH);
    }

    private List<OverlayView.Box> nms(List<OverlayView.Box> in, float iouTh) {
        in.sort((a, b) -> Float.compare(b.conf, a.conf));
        List<OverlayView.Box> out = new ArrayList<>();
        for (OverlayView.Box b : in) {
            boolean keep = true;
            for (OverlayView.Box o : out) {
                if (iou(b, o) > iouTh) { keep = false; break; }
            }
            if (keep) out.add(b);
        }
        return out;
    }

    private float iou(OverlayView.Box a, OverlayView.Box b) {
        float x1 = Math.max(a.x1, b.x1), y1 = Math.max(a.y1, b.y1);
        float x2 = Math.min(a.x2, b.x2), y2 = Math.min(a.y2, b.y2);
        float iw = Math.max(0, x2 - x1), ih = Math.max(0, y2 - y1);
        float inter = iw * ih;
        float ua = (a.x2 - a.x1) * (a.y2 - a.y1)
                 + (b.x2 - b.x1) * (b.y2 - b.y1) - inter;
        return inter / Math.max(1e-6f, ua);
    }
}
