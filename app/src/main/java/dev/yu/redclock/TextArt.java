package dev.yu.redclock;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.DisplayMetrics;
import android.util.TypedValue;

/**
 * Desenha a coluna de texto do widget (dia da semana, horario, risco e data) num bitmap.
 *
 * O launcher infla o RemoteViews num contexto restrito, e nele o TextView ignora fontes de
 * res/font; a unica forma de mostrar a Cormorant na tela inicial e entregar o texto ja desenhado.
 * O bitmap e ALPHA_8 (1 byte por pixel): a cor branca vem do filtro aplicado no ImageView.
 */
final class TextArt {

    // tamanhos em sp; o horario encolhe ate caber, como o autosize do TextView
    static final float WEEKDAY_SP = 16f;
    static final float WORDS_MAX_SP = 27f, WORDS_MIN_SP = 11f;
    static final float DIGITS_MAX_SP = 52f, DIGITS_MIN_SP = 18f;
    static final float DATE_SP = 17f;

    // opacidade de cada parte sobre o branco
    private static final int A_WEEKDAY = 0xB8, A_TIME = 0xFF, A_SEPARATOR = 0x73, A_DATE = 0xCC;

    private static Typeface typeface;

    private TextArt() {}

    static final class Spec {
        String weekday;      // null = nao mostra
        String time;
        boolean words;       // por extenso (ate 3 linhas) ou algarismos (1 linha)
        boolean separator;
        String date;         // null = nao mostra
    }

    static Bitmap render(Context context, Spec s, int widthPx, int heightPx) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        widthPx = Math.max(1, widthPx);
        heightPx = Math.max(1, heightPx);

        TextPaint wd = paint(context, sp(dm, WEEKDAY_SP), A_WEEKDAY);
        TextPaint dt = paint(context, sp(dm, DATE_SP), A_DATE);
        TextPaint tp = paint(context, 0f, A_TIME);

        // o bloco e centrado pelo desenho das letras (do topo das maiusculas a linha de base),
        // nao pela caixa da fonte; assim ele fica no meio do relogio. Descendentes ficam de fora.
        float wdCap = capHeight(wd, "H"), dtCap = capHeight(dt, "H");
        float gapWeekday = dp(dm, 9), gapLine = dp(dm, 8), lineH = dp(dm, 1);
        float margin = dp(dm, 9);

        float fixed = 0f;
        if (s.weekday != null) fixed += wdCap + gapWeekday;
        if (s.date != null) fixed += lineH + gapLine + dtCap;
        float room = heightPx - 2 * margin - fixed;

        StaticLayout layout = null;
        float timeInk, below;                 // altura do horario e espaco ate o risco
        if (s.words) {
            layout = fitWords(tp, s.time, widthPx, room, dm);
            timeInk = wordsInk(layout, tp);
            below = tp.descent() + dp(dm, 2);  // o risco passa abaixo do "q" e do "g"
        } else {
            fitLine(tp, s.time, widthPx, room - dp(dm, 7), dm);
            timeInk = capHeight(tp, "0");
            below = dp(dm, 7);
        }
        if (s.date == null) below = 0f;

        float total = fixed + timeInk + below;
        float y = (heightPx - total) / 2f;    // topo do bloco

        Bitmap bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ALPHA_8);
        Canvas c = new Canvas(bmp);

        if (s.weekday != null) {
            y += wdCap;
            c.drawText(ellipsize(wd, s.weekday, widthPx), 0, y, wd);
            y += gapWeekday;
        }

        float timeWidth;
        if (layout != null) {
            // a primeira linha de base fica a altura das maiusculas abaixo do topo
            float top = y + capHeight(tp, "H") - layout.getLineBaseline(0);
            c.save();
            c.translate(0, top);
            layout.draw(c);
            c.restore();
            timeWidth = 0f;
            for (int i = 0; i < layout.getLineCount(); i++) {
                timeWidth = Math.max(timeWidth, layout.getLineWidth(i));
            }
        } else {
            c.drawText(s.time, 0, y + timeInk, tp);
            timeWidth = tp.measureText(s.time);
        }
        y += timeInk;

        if (s.date != null) {
            String date = ellipsize(dt, s.date, widthPx);
            y += below;
            if (s.separator) {
                // risco branco suave que se apaga para a direita
                float end = Math.min(widthPx, Math.max(timeWidth, dt.measureText(date)) + dp(dm, 18));
                Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
                line.setShader(new LinearGradient(0, 0, end, 0,
                        new int[]{A_SEPARATOR << 24, A_SEPARATOR << 24, 0},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                c.drawRect(0, y, end, y + lineH, line);
            }
            y += lineH + gapLine + dtCap;
            c.drawText(date, 0, y, dt);
        }
        return bmp;
    }

    /** Maior tamanho em que o texto cabe numa linha, com as maiusculas ate {@code room}. */
    private static void fitLine(TextPaint p, String text, int width, float room, DisplayMetrics dm) {
        for (float s = DIGITS_MAX_SP; ; s -= 1f) {
            p.setTextSize(sp(dm, s));
            if (s <= DIGITS_MIN_SP
                    || (p.measureText(text) <= width && capHeight(p, "0") <= room)) return;
        }
    }

    /** Maior tamanho em que o extenso cabe em ate 3 linhas, sem quebrar palavra. */
    private static StaticLayout fitWords(TextPaint p, String text, int width, float room,
                                         DisplayMetrics dm) {
        String[] words = text.split(" ");
        for (float s = WORDS_MAX_SP; ; s -= 1f) {
            p.setTextSize(sp(dm, s));
            boolean wordsFit = true;
            for (String w : words) {
                if (p.measureText(w) > width) { wordsFit = false; break; }
            }
            StaticLayout l = StaticLayout.Builder.obtain(text, 0, text.length(), p, width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .setLineSpacing(0f, 0.88f)
                    .build();
            boolean fits = wordsFit && l.getLineCount() <= 3
                    && wordsInk(l, p) + p.descent() <= room;
            if (fits || s <= WORDS_MIN_SP) return l;
        }
    }

    /** Do topo das maiusculas da 1a linha a linha de base da ultima. */
    private static float wordsInk(StaticLayout l, TextPaint p) {
        return capHeight(p, "H") + l.getLineBaseline(l.getLineCount() - 1) - l.getLineBaseline(0);
    }

    private static float capHeight(Paint p, String ref) {
        Rect r = new Rect();
        p.getTextBounds(ref, 0, ref.length(), r);
        return -r.top;
    }

    private static TextPaint paint(Context context, float sizePx, int alpha) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(typeface(context));
        p.setFontVariationSettings("'wght' 500");
        p.setFontFeatureSettings("'lnum'");   // algarismos alinhados: o 3 e o 9 nao descem
        p.setTextSize(sizePx);
        p.setAlpha(alpha);
        return p;
    }

    private static Typeface typeface(Context context) {
        if (typeface == null) {
            try {
                typeface = context.getResources().getFont(R.font.cormorant_garamond_italic);
            } catch (RuntimeException e) {
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC);
            }
        }
        return typeface;
    }

    private static String ellipsize(TextPaint p, String text, int width) {
        return android.text.TextUtils.ellipsize(text, p, width,
                android.text.TextUtils.TruncateAt.END).toString();
    }

    private static float sp(DisplayMetrics dm, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, dm);
    }

    private static float dp(DisplayMetrics dm, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, dm);
    }
}
