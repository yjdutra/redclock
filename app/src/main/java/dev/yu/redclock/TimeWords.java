package dev.yu.redclock;

import java.util.Locale;

/** Horario escrito por extenso, em portugues ou ingles. */
final class TimeWords {

    private TimeWords() {}

    // ------------------------------------------------------------- portugues
    private static final String[] PT = {
            "zero", "um", "dois", "três", "quatro", "cinco", "seis", "sete", "oito", "nove",
            "dez", "onze", "doze", "treze", "catorze", "quinze", "dezesseis", "dezessete",
            "dezoito", "dezenove"
    };
    private static final String[] PT_TENS = {"vinte", "trinta", "quarenta", "cinquenta"};

    private static String pt(int n, boolean feminine) {
        if (n < 20) {
            if (feminine && n == 1) return "uma";
            if (feminine && n == 2) return "duas";
            return PT[n];
        }
        String tens = PT_TENS[n / 10 - 2];
        int rest = n % 10;
        return rest == 0 ? tens : tens + " e " + pt(rest, feminine);
    }

    private static String ptPeriod(int hour24) {
        if (hour24 >= 1 && hour24 <= 4) return " da madrugada";
        if (hour24 >= 5 && hour24 <= 11) return " da manhã";
        if (hour24 >= 13 && hour24 <= 18) return " da tarde";
        if (hour24 >= 19) return " da noite";
        return "";
    }

    private static String portuguese(int hour24, int minute, boolean use24) {
        if (use24) {
            String base = hour24 == 0 ? "meia-noite" : pt(hour24, true);
            if (minute == 0) {
                if (hour24 == 0) return "meia-noite";
                if (hour24 == 12) return "meio-dia";
                return base + (hour24 == 1 ? " hora" : " horas");
            }
            return base + " e " + (minute == 30 ? "meia" : pt(minute, false));
        }

        int h12 = hour24 % 12;
        if (h12 == 0) h12 = 12;
        boolean pivot = hour24 == 0 || hour24 == 12;
        String base = hour24 == 0 ? "meia-noite" : hour24 == 12 ? "meio-dia" : pt(h12, true);

        if (minute == 0) {
            if (pivot) return base;
            return base + (h12 == 1 ? " hora" : " horas") + ptPeriod(hour24);
        }
        String m = minute == 30 ? "meia" : pt(minute, false);
        return base + " e " + m + (pivot ? "" : ptPeriod(hour24));
    }

    // ---------------------------------------------------------------- ingles
    private static final String[] EN = {
            "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
            "seventeen", "eighteen", "nineteen"
    };
    private static final String[] EN_TENS = {"twenty", "thirty", "forty", "fifty"};

    private static String en(int n) {
        if (n < 20) return EN[n];
        String tens = EN_TENS[n / 10 - 2];
        int rest = n % 10;
        return rest == 0 ? tens : tens + "-" + EN[rest];
    }

    private static String enPeriod(int hour24) {
        if (hour24 >= 1 && hour24 <= 4) return " at night";
        if (hour24 >= 5 && hour24 <= 11) return " in the morning";
        if (hour24 >= 13 && hour24 <= 17) return " in the afternoon";
        if (hour24 >= 18) return " in the evening";
        return "";
    }

    private static String english(int hour24, int minute, boolean use24) {
        if (use24) {
            if (hour24 == 0 && minute == 0) return "midnight";
            if (hour24 == 12 && minute == 0) return "noon";
            if (minute == 0) return en(hour24) + " o'clock";
            return en(hour24) + " " + (minute < 10 ? "oh " + EN[minute] : en(minute));
        }

        int h12 = hour24 % 12;
        if (h12 == 0) h12 = 12;
        boolean pivot = hour24 == 0 || hour24 == 12;
        String base = hour24 == 0 ? "midnight" : hour24 == 12 ? "noon" : en(h12);

        if (minute == 0) {
            if (pivot) return base;
            return base + " o'clock" + enPeriod(hour24);
        }
        if (minute == 30) {
            return pivot ? "half past " + base : "half past " + base + enPeriod(hour24);
        }
        String m = minute < 10 ? "oh " + EN[minute] : en(minute);
        return base + " " + m + (pivot ? "" : enPeriod(hour24));
    }

    // ----------------------------------------------------------------- saida
    static String format(Locale locale, int hour24, int minute, boolean use24) {
        String lang = locale == null ? "pt" : locale.getLanguage();
        if ("pt".equals(lang)) return portuguese(hour24, minute, use24);
        return english(hour24, minute, use24);
    }
}
