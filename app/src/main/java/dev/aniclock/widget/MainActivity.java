package dev.aniclock.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.res.Resources;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * Resources.getSystem().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        root.setFitsSystemWindows(true);

        TextView t = new TextView(this);
        t.setTextSize(16);
        t.setText("AniClock Widget\n\nВиджет с цифрами AniClock. Добавьте его на рабочий стол кнопкой ниже "
                + "или через меню виджетов лаунчера. Размер меняется как у любого виджета: "
                + "зажмите виджет и потяните за рамку. Остальные настройки доступны через «Изменить» у виджета.\n\n"
                + "Из-за ограничений Android виджет обновляется раз в минуту.");
        root.addView(t);

        Button add = new Button(this);
        add.setText("Добавить виджет на рабочий стол");
        add.setOnClickListener(v -> {
            AppWidgetManager m = AppWidgetManager.getInstance(this);
            if (m.isRequestPinAppWidgetSupported()) {
                m.requestPinAppWidget(new ComponentName(this, ClockWidgetProvider.class), null, null);
            } else {
                t.append("\n\nЛаунчер не поддерживает быстрое добавление: откройте меню виджетов и найдите «AniClock».");
            }
        });
        root.addView(add);
        setContentView(root);
    }
}
