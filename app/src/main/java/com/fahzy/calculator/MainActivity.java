package com.fahzy.calculator;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;

public class MainActivity extends Activity {

    LinearLayout root, buttons;
    TextView expression, result;
    String input = "";

    int bg = Color.rgb(16,16,24);
    int purple = Color.rgb(139,92,246);
    int white = Color.WHITE;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);

        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22,30,22,20);
        root.setBackgroundColor(bg);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("FAHZY CALCULATOR");
        title.setTextColor(purple);
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        expression = new TextView(this);
        expression.setTextColor(0xFF9999AA);
        expression.setTextSize(25);
        expression.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        root.addView(expression, new LinearLayout.LayoutParams(-1,0,1));

        result = new TextView(this);
        result.setText("0");
        result.setTextColor(white);
        result.setTextSize(48);
        result.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        result.setTypeface(null, Typeface.BOLD);
        root.addView(result, new LinearLayout.LayoutParams(-1,0,1));

        buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.VERTICAL);
        root.addView(buttons, new LinearLayout.LayoutParams(-1,0,4));

        String[][] keys = {
            {"AC","DEL","%","÷"},
            {"7","8","9","×"},
            {"4","5","6","-"},
            {"1","2","3","+"},
            {"00","0",".","="}
        };

        for (String[] row : keys) {
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER);
            buttons.addView(line, new LinearLayout.LayoutParams(-1,0,1));

            for (String key : row) {
                Button b = new Button(this);
                b.setText(key);
                b.setTextSize(21);
                b.setAllCaps(false);
                b.setTextColor(
                    key.equals("=") ? white :
                    isOperator(key) || key.equals("AC") ||
                    key.equals("DEL") || key.equals("%")
                    ? 0xFFC4B5FD : white
                );

                GradientDrawable shape = new GradientDrawable();
                shape.setColor(
                    key.equals("=") ? purple :
                    isOperator(key) ? 0xFF292438 :
                    0xFF20202B
                );
                shape.setCornerRadius(28);
                b.setBackground(shape);

                LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(0,-1,1);
                lp.setMargins(5,5,5,5);
                line.addView(b,lp);

                b.setOnClickListener(v -> press(key));
            }
        }
    }

    boolean isOperator(String s) {
        return s.equals("+") || s.equals("-") ||
               s.equals("×") || s.equals("÷");
    }

    void press(String key) {
        if (key.equals("AC")) {
            input = "";
        } else if (key.equals("DEL")) {
            if (!input.isEmpty())
                input = input.substring(0,input.length()-1);
        } else if (key.equals("=")) {
            try {
                double value = new Parser(input).parse();
                input = format(value);
            } catch (Exception e) {
                result.setText("Error");
                expression.setText(input);
                return;
            }
        } else if (key.equals("%")) {
            try {
                double value = new Parser(input).parse() / 100.0;
                input = format(value);
            } catch (Exception e) {
                return;
            }
        } else {
            if (input.length() < 40)
                input += key;
        }

        expression.setText(input);
        result.setText(input.isEmpty() ? "0" : input);
    }

    String format(double n) {
        if (!Double.isFinite(n)) throw new ArithmeticException();
        if (n == Math.floor(n) && Math.abs(n) < 1e15)
            return String.format(Locale.US,"%.0f",n);
        return String.format(Locale.US,"%.8f",n)
                .replaceAll("0+$","")
                .replaceAll("\\.$","");
    }

    // Expression parser
    static class Parser {
        String s;
        int pos = 0;

        Parser(String s) {
            this.s = s.replace("×","*").replace("÷","/");
        }

        double parse() {
            double x = expression();
            if (pos != s.length())
                throw new RuntimeException();
            return x;
        }

        double expression() {
            double x = term();
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '+') {
                    pos++;
                    x += term();
                } else if (c == '-') {
                    pos++;
                    x -= term();
                } else break;
            }
            return x;
        }

        double term() {
            double x = factor();
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '*') {
                    pos++;
                    x *= factor();
                } else if (c == '/') {
                    pos++;
                    double d = factor();
                    if (d == 0) throw new ArithmeticException();
                    x /= d;
                } else break;
            }
            return x;
        }

        double factor() {
            if (pos < s.length() && s.charAt(pos) == '-') {
                pos++;
                return -factor();
            }

            int start = pos;
            while (pos < s.length() &&
                  (Character.isDigit(s.charAt(pos)) ||
                   s.charAt(pos) == '.')) pos++;

            if (start == pos) throw new RuntimeException();

            return Double.parseDouble(s.substring(start,pos));
        }
    }
}
