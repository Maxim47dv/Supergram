package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.SupergramConstellation;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.Random;
import static org.telegram.messenger.AndroidUtilities.dp;

/** Offline toys. No timer, animation loop, device identifiers, or persisted progress. */
public final class SupergramSecretEasterEgg {
    private static final String[] NAMES = {"Искра", "Луна", "Комета"};
    private static final String[] SKY = {
        "Сегодня на орбите ясно. Бумажному самолётику разрешён взлёт.",
        "Над Островом туман. Из него торчит единственный кончик закладки.",
        "Метеосводка от Plumpy: осадки в виде идей. Бери блокнот.",
        "На Луне штиль. Даже точка в конце предложения зависла в невесомости.",
        "Замечена редкая комета. Вместо хвоста у неё черновик сообщения.",
        "Ветер восточный. Облако из трёх точек всё ещё набирает ответ."
    };

    private SupergramSecretEasterEgg() {}

    public static void show(BaseFragment parent) {
        if (parent == null || parent.getParentActivity() == null) return;
        Context c = parent.getParentActivity();
        parent.showDialog(new AlertDialog.Builder(c).setTitle("Пасхалки Supergram")
                .setItems(new String[]{"Зажги созвездие", "Облачный прогноз"}, (d, i) -> {
                    if (parent.getParentActivity() == null) return;
                    Random r = new Random();
                    if (i == 0) play(parent, SupergramConstellation.start(r));
                    else forecast(parent, r.nextInt(SKY.length), r);
                }).setNegativeButton("Закрыть", null).create());
    }

    private static void forecast(BaseFragment p, int index, Random r) {
        if (p.getParentActivity() == null) return;
        p.showDialog(new AlertDialog.Builder(p.getParentActivity()).setTitle("Облачный прогноз")
                .setMessage(SKY[index]).setPositiveButton("Ещё прогноз", (d, i) ->
                    forecast(p, (index + 1 + r.nextInt(SKY.length - 1)) % SKY.length, r))
                .setNegativeButton("Закрыть", null).create());
    }

    private static Button button(Context c, String text) {
        Button b = new Button(c);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        b.setMinHeight(dp(48));
        b.setBackground(SupergramViews.ripple(10));
        return b;
    }

    private static void play(BaseFragment p, SupergramConstellation game) {
        if (p.getParentActivity() == null) return;
        Context c = p.getParentActivity();
        LinearLayout box = SupergramViews.column(c);
        box.setPadding(dp(20), 0, dp(20), dp(8));
        TextView status = SupergramViews.label(c, "", 16,
                Theme.getColor(Theme.key_dialogTextBlack), false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        box.addView(status);
        Button[] stars = new Button[3];
        for (int i = 0; i < stars.length; i++) {
            stars[i] = button(c, "");
            box.addView(stars[i], -1, -2);
        }
        Button hint = button(c, "Подсказка");
        box.addView(hint, -1, -2);
        Runnable render = () -> {
            for (int i = 0; i < stars.length; i++) {
                String state = game.lit(i) ? "горит" : "не горит";
                stars[i].setText((game.lit(i) ? "★  " : "☆  ") + NAMES[i] + ": " + state);
                stars[i].setContentDescription(NAMES[i] + ": " + state);
                stars[i].setEnabled(!game.solved());
            }
            hint.setEnabled(!game.solved());
            status.setText(game.solved()
                    ? "Все три маяка горят! Бумажный самолётик нашёл дорогу домой. Ходов: " + game.turns()
                    : "Ходов: " + game.turns());
        };
        for (int i = 0; i < stars.length; i++) {
            final int star = i;
            stars[i].setOnClickListener(v -> { game.press(star); render.run(); });
        }
        hint.setOnClickListener(v -> {
            int i = game.hint();
            if (i != -1) status.setText("Ходов: " + game.turns() + ". Следующий маяк: " + NAMES[i] + ".");
        });
        render.run();
        p.showDialog(new AlertDialog.Builder(c).setTitle("Зажги созвездие")
                .setMessage("Зажги все три маяка. Нажатие переключает выбранный маяк и его ближайших соседей. Времени сколько угодно.")
                .setView(box).setPositiveButton("Новая игра", (d, i) ->
                    play(p, SupergramConstellation.start(new Random())))
                .setNegativeButton("Закрыть", null).create());
    }
}
