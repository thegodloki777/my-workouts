package com.philip.workout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Barbell plate calculator: plates per side for a target total weight. */
public class PlateCalculator {

    private static final double[] PLATES = {25, 20, 15, 10, 5, 2.5, 1.25};

    public static String calculate(double totalKg, double barKg) {
        if (totalKg < barKg) return "המשקל הכולל קטן ממשקל המוט.";
        double perSide = (totalKg - barKg) / 2.0;
        if (perSide == 0) return "רק המוט, בלי פלטות.";
        StringBuilder sb = new StringBuilder();
        sb.append("לכל צד (").append(Ui.fmtWeight(perSide)).append(" ק\"ג):\n");
        double remaining = perSide;
        boolean first = true;
        for (double plate : PLATES) {
            int count = (int) Math.floor(remaining / plate + 1e-9);
            if (count > 0) {
                if (!first) sb.append(" + ");
                String token = Ui.fmtWeight(plate)
                        + (count > 1 ? "×" + count : "");
                sb.append(Ui.ltr(token));
                remaining -= count * plate;
                first = false;
            }
        }
        if (remaining > 0.001) {
            sb.append("\n(נשאר ").append(Ui.fmtWeight(Math.round(remaining * 100) / 100.0))
                    .append(" ק\"ג לצד שאי אפשר להרכיב מהפלטות הסטנדרטיות)");
        }
        return sb.toString();
    }

    public static void show(final Activity a, double prefillTotal) {
        LinearLayout box = Ui.padded(a);
        box.addView(Ui.text(a, "משקל כולל (ק\"ג)", 15, Ui.MUTED));
        final EditText total = Ui.input(a, "למשל 80", true);
        if (prefillTotal > 0) total.setText(Ui.fmtWeight(prefillTotal));
        box.addView(total);
        box.addView(Ui.text(a, "משקל המוט (ק\"ג)", 15, Ui.MUTED));
        final EditText bar = Ui.input(a, "20", true);
        bar.setText("20");
        box.addView(bar);
        final TextView result = Ui.text(a, "", 18, Ui.TEXT);
        result.setPadding(0, Ui.dp(a, 12), 0, 0);
        box.addView(result);

        final AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle("מחשבון פלטות")
                .setView(box)
                .setPositiveButton("חשב", null)
                .setNegativeButton("סגור", null)
                .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override public void onShow(DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new android.view.View.OnClickListener() {
                            @Override public void onClick(android.view.View v) {
                                double t = Ui.parseDouble(total.getText().toString(), 0);
                                double b = Ui.parseDouble(bar.getText().toString(), 20);
                                result.setText(calculate(t, b));
                            }
                        });
                if (prefillTotal > 0) {
                    result.setText(calculate(prefillTotal, 20));
                }
            }
        });
        dialog.show();
    }
}
