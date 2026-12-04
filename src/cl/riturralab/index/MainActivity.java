package cl.riturralab.index;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.CheckBox;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.net.URI;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private static final int INK = 0xff152d2b;
    private static final int MUTED = 0xff46635f;
    private final ArrayList<Favorite> favorites = new ArrayList<>();
    private LinearLayout list;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(INK);
        getWindow().setNavigationBarColor(INK);
        load();

        LinearLayout surface = column();
        surface.setBackgroundColor(0xfff1f6f4);
        LinearLayout header = column();
        header.setPadding(dp(20), dp(20), dp(20), dp(16));
        header.setBackgroundColor(INK);
        header.addView(label("My Index", 28, Color.WHITE, true));
        header.addView(label("Tus sitios favoritos", 15, 0xffbceadf, false));
        surface.addView(header);

        LinearLayout body = column();
        body.setPadding(dp(16), dp(10), dp(16), dp(16));
        Button add = new Button(this);
        add.setText("Agregar sitio");
        add.setAllCaps(false);
        add.setOnClickListener(view -> edit(-1));
        body.addView(add, -1, -2);
        ScrollView scroll = new ScrollView(this);
        list = column();
        scroll.addView(list);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        surface.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(surface);
        render();
    }

    private void render() {
        list.removeAllViews();
        if (favorites.isEmpty()) {
            TextView empty = label("Todavía no hay sitios guardados.", 16, MUTED, false);
            empty.setPadding(dp(8), dp(20), 0, 0);
            list.addView(empty);
        }
        for (int index = 0; index < favorites.size(); index++) {
            Favorite favorite = favorites.get(index);
            int position = index;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams card = new LinearLayout.LayoutParams(-1, -2);
            card.topMargin = dp(8);
            list.addView(row, card);

            LinearLayout details = column();
            details.setPadding(dp(14), dp(12), dp(8), dp(12));
            details.addView(label(favorite.title, 18, INK, true));
            TextView address = label(favorite.url, 13, MUTED, false);
            address.setSingleLine();
            address.setEllipsize(android.text.TextUtils.TruncateAt.END);
            details.addView(address);
            details.setFocusable(true);
            details.setOnClickListener(view -> open(favorite));
            row.addView(details, new LinearLayout.LayoutParams(0, -2, 1));

            Button options = new Button(this);
            options.setText("⋮");
            options.setContentDescription("Opciones de " + favorite.title);
            options.setMinWidth(0);
            options.setOnClickListener(view -> new AlertDialog.Builder(this)
                .setTitle(favorite.title)
                .setItems(new String[]{"Editar", "Eliminar"}, (dialog, selection) -> {
                    if (selection == 0) edit(position);
                    else confirmDelete(position);
                }).show());
            row.addView(options, dp(52), dp(52));
        }
    }

    private void open(Favorite favorite) {
        startActivity(new Intent(this, SiteActivity.class)
            .putExtra("url", favorite.url)
            .putExtra("acceptInput", favorite.acceptInput)
            .putExtra("fullscreen", favorite.fullscreen)
            .putExtra("brightness", favorite.brightness));
    }

    private void edit(int position) {
        Favorite original = position < 0 ? null : favorites.get(position);
        LinearLayout fields = column();
        fields.setPadding(dp(22), dp(8), dp(22), 0);
        EditText title = new EditText(this);
        title.setHint("Nombre del sitio");
        title.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setSingleLine(true);
        fields.addView(title);
        EditText address = new EditText(this);
        address.setHint("https://ejemplo.com");
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setSingleLine(true);
        fields.addView(address);
        if (original != null) {
            title.setText(original.title);
            address.setText(original.url);
        }
        Switch input = new Switch(this);
        input.setText("Aceptar input");
        input.setChecked(original == null || original.acceptInput);
        fields.addView(input);

        Switch fullscreen = new Switch(this);
        fullscreen.setText("Modo pantalla completa");
        fullscreen.setChecked(original != null && original.fullscreen);
        fields.addView(fullscreen);

        int brightness = original == null ? -1 : original.brightness;
        TextView brightnessLabel = label("Brillo de pantalla", 16, INK, true);
        brightnessLabel.setPadding(0, dp(14), 0, 0);
        fields.addView(brightnessLabel);
        CheckBox systemBrightness = new CheckBox(this);
        systemBrightness.setText("Usar brillo del sistema");
        systemBrightness.setChecked(brightness < 0);
        fields.addView(systemBrightness);
        TextView brightnessValue = label("", 14, MUTED, false);
        fields.addView(brightnessValue);

        SeekBar level = new SeekBar(this);
        level.setContentDescription("Brillo de pantalla");
        level.setMax(99);
        level.setProgress(brightness < 0 ? 49 : brightness - 1);
        fields.addView(level);
        Runnable refreshBrightness = () -> {
            boolean manual = !systemBrightness.isChecked();
            level.setEnabled(manual);
            brightnessValue.setText(manual ? (level.getProgress() + 1) + " %" : "Sistema");
        };
        systemBrightness.setOnCheckedChangeListener((box, checked) -> refreshBrightness.run());
        level.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                refreshBrightness.run();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        refreshBrightness.run();

        ScrollView scrollingFields = new ScrollView(this);
        scrollingFields.addView(fields);
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle(original == null ? "Agregar sitio" : "Editar sitio")
            .setView(scrollingFields).setPositiveButton("Guardar", null).setNegativeButton("Cancelar", null)
            .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String name = title.getText().toString().trim();
            String url = SiteActivity.normalize(address.getText().toString());
            if (url == null) {
                address.setError("Ingresa una dirección HTTPS válida.");
                return;
            }
            ArrayList<Favorite> updated = new ArrayList<>(favorites);
            int selectedBrightness = systemBrightness.isChecked() ? -1 : level.getProgress() + 1;
            Favorite entry = new Favorite(name.isEmpty() ? URI.create(url).getHost() : name, url,
                input.isChecked(), fullscreen.isChecked(), selectedBrightness);
            if (original == null) updated.add(entry);
            else updated.set(position, entry);
            if (save(updated)) dialog.dismiss();
        });
    }

    private void confirmDelete(int position) {
        new AlertDialog.Builder(this).setTitle("Eliminar favorito")
            .setMessage(favorites.get(position).title)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar", (dialog, button) -> {
                ArrayList<Favorite> updated = new ArrayList<>(favorites);
                updated.remove(position);
                save(updated);
            }).show();
    }

    private void load() {
        String json = getPreferences(MODE_PRIVATE).getString("sites", "[]");
        try {
            JSONArray rows = new JSONArray(json);
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                if (row == null) continue;
                String url = SiteActivity.normalize(row.optString("url"));
                if (url != null) {
                    int brightness = row.optInt("brightness", -1);
                    favorites.add(new Favorite(row.optString("title", url), url,
                        row.optBoolean("acceptInput", true), row.optBoolean("fullscreen", false),
                        brightness >= 1 && brightness <= 100 ? brightness : -1));
                }
            }
        } catch (JSONException error) {
            Toast.makeText(this, "No se pudieron leer los favoritos guardados.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean save(ArrayList<Favorite> updated) {
        try {
            JSONArray output = new JSONArray();
            for (Favorite favorite : updated) {
                output.put(new JSONObject().put("title", favorite.title).put("url", favorite.url)
                    .put("acceptInput", favorite.acceptInput).put("fullscreen", favorite.fullscreen)
                    .put("brightness", favorite.brightness));
            }
            if (getPreferences(MODE_PRIVATE).edit().putString("sites", output.toString()).commit()) {
                favorites.clear();
                favorites.addAll(updated);
                render();
                return true;
            }
        } catch (JSONException ignored) {
            // Keep the current list if serialization fails.
        }
        Toast.makeText(this, "No se pudo guardar el cambio.", Toast.LENGTH_LONG).show();
        return false;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView label(String content, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(content);
        label.setTextColor(color);
        label.setTextSize(size);
        if (bold) label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return label;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class Favorite {
        final String title;
        final String url;

        final boolean acceptInput;
        final boolean fullscreen;
        final int brightness;

        Favorite(String title, String url, boolean acceptInput, boolean fullscreen, int brightness) {
            this.title = title;
            this.url = url;
            this.acceptInput = acceptInput;
            this.fullscreen = fullscreen;
            this.brightness = brightness;
        }
    }
}
