package gr.rf90.qualifier;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import gr.rf90.qualifier.Qualifying.Entry;
import gr.rf90.qualifier.Qualifying.Player;
import gr.rf90.qualifier.Qualifying.PlayerResult;
import gr.rf90.qualifier.Qualifying.Robot;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xff12151b;
    private static final int PANEL = 0xff20252e;
    private static final int FIELD = 0xff141820;
    private static final int LINE = 0xff3d4553;
    private static final int TEXT = 0xfff3f5f8;
    private static final int MUTED = 0xffb1bccb;
    private static final int ACCENT = 0xffffd265;
    private static final int ERROR = 0xffffa8a8;
    private static final int STEEL = 0xffa2aebf;
    private static final int RANK_SIZE = 28;
    private static final int RANK_COLUMN_WIDTH = 46;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final float PLAYER_COLOR_WEIGHT = 1.65f;

    private final int[] counts = new int[Robot.values().length];
    private final boolean[] selected = new boolean[Player.values().length];
    private final String[] mp = new String[selected.length];
    private final String[] check = new String[selected.length];
    private final EditText[] mpFields = new EditText[selected.length];
    private final EditText[] checkFields = new EditText[selected.length];
    private long seed = new Random().nextLong();
    private boolean results;
    private LinearLayout screen;
    private LinearLayout content;
    private TextView formError;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (Build.VERSION.SDK_INT >= 35) {
            getWindow().setDecorFitsSystemWindows(false);
        }
        if (saved != null) {
            System.arraycopy(saved.getIntArray("counts"), 0, counts, 0, counts.length);
            System.arraycopy(saved.getBooleanArray("selected"), 0, selected, 0, selected.length);
            System.arraycopy(saved.getStringArray("mp"), 0, mp, 0, mp.length);
            System.arraycopy(saved.getStringArray("check"), 0, check, 0, check.length);
            seed = saved.getLong("seed");
            results = saved.getBoolean("results");
        } else {
            for (Robot robot : Robot.values()) {
                int count = getPreferences(MODE_PRIVATE).getInt("count_" + robot.name(), 0);
                counts[robot.ordinal()] = Math.max(0, Math.min(count, robot.maxCount()));
            }
        }
        if (results) {
            renderGrid(Qualifying.grid(counts, readPlayers(), seed));
        } else {
            renderSetup();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (!results) {
            rememberInputs();
        }
        out.putIntArray("counts", counts);
        out.putBooleanArray("selected", selected);
        out.putStringArray("mp", mp);
        out.putStringArray("check", check);
        out.putLong("seed", seed);
        out.putBoolean("results", results);
    }

    @Override
    public void onBackPressed() {
        if (results) {
            renderSetup();
        } else {
            super.onBackPressed();
        }
    }

    private void startScreen(String title, String subtitle, int artwork) {
        screen = column();
        screen.setBackgroundColor(BACKGROUND);
        screen.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 35) {
            screen.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                Insets keyboard = insets.getInsets(WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, Math.max(safe.bottom, keyboard.bottom));
                return WindowInsets.CONSUMED;
            });
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setFillViewport(true);
        screen.addView(scroll, new LinearLayout.LayoutParams(MATCH, 0, 1));
        content = column();
        content.setPadding(dp(20), dp(22), dp(20), dp(16));
        scroll.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));

        LinearLayout header = row();
        content.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));
        LinearLayout titles = column();
        header.addView(titles, new LinearLayout.LayoutParams(0, WRAP, 1));

        TextView eyebrow = label(getString(R.string.app_name), 15, ACCENT, true);
        eyebrow.setLetterSpacing(.04f);
        eyebrow.setIncludeFontPadding(false);
        titles.addView(eyebrow, new LinearLayout.LayoutParams(WRAP, WRAP));
        TextView heading = label(title, 32, TEXT, true);
        if (Build.VERSION.SDK_INT >= 28) {
            heading.setAccessibilityHeading(true);
        }
        addWithTop(titles, heading, 5);
        addWithTop(titles, label(subtitle, 14, MUTED, false), 6);
        ImageView illustration = new ImageView(this);
        illustration.setImageResource(artwork);
        illustration.setScaleType(ImageView.ScaleType.FIT_CENTER);
        illustration.setBackground(shape(PANEL, 12, Color.TRANSPARENT));
        illustration.setClipToOutline(true);
        illustration.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(92), dp(92));
        size.leftMargin = dp(14);
        header.addView(illustration, size);
        setContentView(screen);
        screen.requestFocus();
    }

    private void renderSetup() {
        results = false;
        startScreen("Qualifying", "Choose the robots and player colors for this race.", R.drawable.rf90_cover);

        section("01  /  Robots");
        LinearLayout robots = card();
        content.addView(robots, new LinearLayout.LayoutParams(MATCH, WRAP));
        for (Robot robot : Robot.values()) {
            addCounter(robots, robot);
        }

        section("02  /  Players");
        TextView renameHint = label("Long-press a player name to rename or reset it.", 12, MUTED, false);
        renameHint.setPadding(0, 0, 0, dp(8));
        content.addView(renameHint, new LinearLayout.LayoutParams(MATCH, WRAP));
        LinearLayout players = card();
        content.addView(players, new LinearLayout.LayoutParams(MATCH, WRAP));
        addPlayerHeadings(players);
        for (Player player : Player.values()) {
            addPlayer(players, player);
        }
        updatePlayerKeyboardOrder();

        formError = label("", 14, ERROR, false);
        formError.setVisibility(View.GONE);
        formError.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        addWithTop(content, formError, 12);

        LinearLayout actions = footer();
        Button qualify = button("Calculate grid", true);
        actions.addView(qualify, new LinearLayout.LayoutParams(MATCH, WRAP));
        qualify.setOnClickListener(view -> showGrid());
    }

    private void addCounter(LinearLayout parent, Robot robot) {
        int index = robot.ordinal();
        if (index > 0) {
            separator(parent);
        }
        LinearLayout row = row();
        row.setMinimumHeight(dp(55));
        parent.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
        addSwatch(row, robot.color);
        TextView name = label(robot.label, 15, TEXT, true);
        row.addView(name, new LinearLayout.LayoutParams(0, WRAP, 1));
        Button minus = button("−", false);
        Button plus = button("+", false);
        minus.setTextSize(21);
        plus.setTextSize(21);
        minus.setPadding(0, 0, 0, 0);
        plus.setPadding(0, 0, 0, 0);
        minus.setContentDescription("Remove one " + robot.label + " robot");
        plus.setContentDescription("Add one " + robot.label + " robot");
        TextView count = label("", 17, TEXT, true);
        count.setGravity(Gravity.CENTER);
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        row.addView(minus, new LinearLayout.LayoutParams(dp(48), dp(48)));
        row.addView(count, new LinearLayout.LayoutParams(dp(38), WRAP));
        row.addView(plus, new LinearLayout.LayoutParams(dp(48), dp(48)));

        Runnable refresh = () -> {
            count.setText(Integer.toString(counts[index]));
            count.setContentDescription(robot.label + ": " + counts[index]);
            minus.setEnabled(counts[index] > 0);
            plus.setEnabled(counts[index] < robot.maxCount());
        };
        minus.setOnClickListener(view -> {
            changeRobotCount(robot, -1);
            formError.setVisibility(View.GONE);
            refresh.run();
        });
        plus.setOnClickListener(view -> {
            changeRobotCount(robot, 1);
            formError.setVisibility(View.GONE);
            refresh.run();
        });
        refresh.run();
    }

    private void changeRobotCount(Robot robot, int delta) {
        int count = counts[robot.ordinal()] += delta;
        getPreferences(MODE_PRIVATE).edit().putInt("count_" + robot.name(), count).apply();
    }

    private void addPlayerHeadings(LinearLayout parent) {
        LinearLayout headings = row();
        headings.setMinimumHeight(dp(32));
        parent.addView(headings, new LinearLayout.LayoutParams(MATCH, WRAP));
        headings.addView(label("Player", 12, MUTED, true), playerColumn(PLAYER_COLOR_WEIGHT, false));
        for (String title : new String[] {"QF MP", "Check value"}) {
            TextView heading = label(title, 12, MUTED, true);
            heading.setGravity(Gravity.CENTER);
            headings.addView(heading, playerColumn(1, true));
        }
    }

    private void addPlayer(LinearLayout parent, Player player) {
        int index = player.ordinal();
        separator(parent);
        LinearLayout row = row();
        row.setMinimumHeight(dp(56));
        parent.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout color = row();
        row.addView(color, playerColumn(PLAYER_COLOR_WEIGHT, false));
        addSwatch(color, player.color);
        CheckBox enabled = new CheckBox(this);
        enabled.setText(playerName(player));
        enabled.setMaxLines(2);
        enabled.setEllipsize(TextUtils.TruncateAt.END);
        enabled.setTextColor(TEXT);
        enabled.setTextSize(15);
        enabled.setMinHeight(dp(48));
        enabled.setChecked(selected[index]);
        enabled.setButtonTintList(new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_checked}, new int[] {}},
                new int[] {ACCENT, MUTED}));
        color.addView(enabled, new LinearLayout.LayoutParams(0, WRAP, 1));

        EditText mpField = addNumber(row, player, "QF MP", mp[index], true);
        EditText checkField = addNumber(row, player, "Check value", check[index], false);
        mpFields[index] = mpField;
        checkFields[index] = checkField;
        enabled.setOnLongClickListener(view -> {
            renamePlayer(player, enabled);
            return true;
        });
        mpField.setNextFocusForwardId(checkField.getId());
        mpField.setNextFocusRightId(checkField.getId());
        checkField.setNextFocusLeftId(mpField.getId());
        int visibility = selected[index] ? View.VISIBLE : View.INVISIBLE;
        mpField.setVisibility(visibility);
        checkField.setVisibility(visibility);
        enabled.setOnCheckedChangeListener((view, checked) -> {
            selected[index] = checked;
            if (!checked && (mpField.hasFocus() || checkField.hasFocus())) {
                hideKeyboard();
                screen.requestFocus();
            }
            mpField.setVisibility(checked ? View.VISIBLE : View.INVISIBLE);
            checkField.setVisibility(checked ? View.VISIBLE : View.INVISIBLE);
            updatePlayerKeyboardOrder();
            formError.setVisibility(View.GONE);
        });
    }

    private String playerName(Player player) {
        String name = getPreferences(MODE_PRIVATE).getString("player_name_" + player.name(), player.label);
        return name.trim().isEmpty() ? player.label : name;
    }

    private void renamePlayer(Player player, CheckBox label) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setHint(player.label);
        input.setContentDescription("Player name");
        input.setText(playerName(player));
        input.selectAll();
        LinearLayout container = column();
        container.setPadding(dp(20), dp(8), dp(20), 0);
        container.addView(input, new LinearLayout.LayoutParams(MATCH, WRAP));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Rename " + player.label + " player")
                .setView(container)
                .setPositiveButton("Save", null)
                .setNeutralButton("Reset to " + player.label, (view, which) -> {
                    getPreferences(MODE_PRIVATE).edit().remove("player_name_" + player.name()).apply();
                    refreshPlayerName(player, label);
                })
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setOnShowListener(view -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("Enter a player name.");
                return;
            }
            getPreferences(MODE_PRIVATE).edit().putString("player_name_" + player.name(), name).apply();
            refreshPlayerName(player, label);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void refreshPlayerName(Player player, CheckBox label) {
        String name = playerName(player);
        label.setText(name);
        int index = player.ordinal();
        mpFields[index].setContentDescription(name + ", QF MP");
        checkFields[index].setContentDescription(name + ", Check value");
    }

    private void updatePlayerKeyboardOrder() {
        int nextMpId = View.NO_ID;
        for (int i = selected.length - 1; i >= 0; i--) {
            if (selected[i]) {
                checkFields[i].setNextFocusForwardId(nextMpId);
                checkFields[i].setImeOptions(nextMpId == View.NO_ID
                        ? EditorInfo.IME_ACTION_DONE : EditorInfo.IME_ACTION_NEXT);
                nextMpId = mpFields[i].getId();
            }
        }
    }

    private LinearLayout.LayoutParams playerColumn(float weight, boolean separated) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, WRAP, weight);
        if (separated) {
            size.leftMargin = dp(8);
        }
        return size;
    }

    private EditText addNumber(LinearLayout parent, Player player, String name, String value, boolean signed) {
        EditText field = new EditText(this);
        field.setId(View.generateViewId());
        // Drafts are saved by player color in onSaveInstanceState.
        field.setSaveEnabled(false);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | (signed ? InputType.TYPE_NUMBER_FLAG_SIGNED : 0));
        field.setImeOptions(signed ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
        field.setGravity(Gravity.CENTER);
        field.setTextSize(16);
        field.setTextColor(TEXT);
        field.setContentDescription(playerName(player) + ", " + name);
        field.setText(value);
        field.setMinHeight(dp(48));
        field.setPadding(dp(6), dp(9), dp(6), dp(9));
        field.setBackground(shape(FIELD, 9, LINE));
        parent.addView(field, playerColumn(1, true));
        return field;
    }

    private void rememberInputs() {
        for (int i = 0; i < selected.length; i++) {
            mp[i] = mpFields[i].getText().toString().trim();
            check[i] = checkFields[i].getText().toString().trim();
        }
    }

    private List<PlayerResult> readPlayers() {
        List<PlayerResult> players = new ArrayList<>();
        for (Player player : Player.values()) {
            int i = player.ordinal();
            if (!selected[i]) {
                continue;
            }
            int mpValue;
            int checkValue;
            try {
                mpValue = Integer.parseInt(mp[i]);
            } catch (NumberFormatException e) {
                inputError(mpFields[i], "Enter a whole number for QF MP.");
                return null;
            }
            try {
                checkValue = Integer.parseInt(check[i]);
            } catch (NumberFormatException e) {
                inputError(checkFields[i], "Enter a non-negative whole number for Check value.");
                return null;
            }
            if (checkValue < 0) {
                inputError(checkFields[i], "Enter a non-negative whole number for Check value.");
                return null;
            }
            players.add(new PlayerResult(player, playerName(player), mpValue, checkValue));
        }
        return players;
    }

    private void inputError(EditText field, String message) {
        field.requestFocus();
        field.setError(message);
    }

    private void showGrid() {
        rememberInputs();
        List<PlayerResult> players = readPlayers();
        if (players == null) {
            return;
        }
        if (players.isEmpty() && Arrays.stream(counts).sum() == 0) {
            formError.setText("Choose at least one player or robot.");
            formError.setVisibility(View.VISIBLE);
            formError.post(() -> formError.requestRectangleOnScreen(
                    new android.graphics.Rect(0, 0, formError.getWidth(), formError.getHeight())));
            return;
        }
        hideKeyboard();
        renderGrid(Qualifying.grid(counts, players, seed));
    }

    private void renderGrid(List<Entry> entries) {
        results = true;
        startScreen("Starting grid", entries.size() == 1 ? "1 car" : entries.size() + " cars",
                R.drawable.starting_grid_art);
        section("Starting positions");
        LinearLayout grid = column();
        grid.setBackground(shape(PANEL, 12, LINE));
        grid.setClipToOutline(true);
        grid.setPadding(dp(1), dp(1), dp(1), dp(1));
        content.addView(grid, new LinearLayout.LayoutParams(MATCH, WRAP));
        LinearLayout headings = row();
        grid.addView(headings, new LinearLayout.LayoutParams(MATCH, WRAP));
        gridCell(headings, "#", RANK_COLUMN_WIDTH, MUTED, true);
        TextView car = label("Car", 12, MUTED, true);
        headings.addView(car, new LinearLayout.LayoutParams(0, WRAP, 1));
        gridCell(headings, "QF MP", 46, MUTED, true);
        gridCell(headings, "Check value", 65, MUTED, true);
        headings.setMinimumHeight(dp(38));

        int position = 1;
        for (Entry entry : entries) {
            separator(grid);
            LinearLayout row = row();
            row.setMinimumHeight(dp(49));
            boolean blackCar = entry.color() == Robot.SUPER_FAST.color;
            row.setBackground(shape(entry.color(), 0, blackCar ? STEEL : Color.TRANSPARENT));
            grid.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
            int ink = blackCar ? TEXT : BACKGROUND;
            addRankBadge(row, position, entry.color(), blackCar);
            TextView name = label(entry.name(), 14, ink, true);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setCompoundDrawablesWithIntrinsicBounds(null, null, carTypeIcon(entry.robot(), ink), null);
            name.setCompoundDrawablePadding(dp(6));
            FrameLayout carCell = new FrameLayout(this);
            LinearLayout carDetails = column();
            carDetails.setPadding(0, dp(4), 0, dp(4));
            carDetails.addView(name, new LinearLayout.LayoutParams(WRAP, WRAP));
            if (entry.robot()) {
                carDetails.addView(label("Pit " + entry.pit(), 12, ink, false),
                        new LinearLayout.LayoutParams(MATCH, WRAP));
            }
            carCell.addView(carDetails, new FrameLayout.LayoutParams(MATCH, WRAP));
            row.addView(carCell, new LinearLayout.LayoutParams(0, WRAP, 1));
            gridCell(row, Integer.toString(entry.mp()), 46, ink, false);
            gridCell(row, Integer.toString(entry.check()), 65, ink, false);
            row.setContentDescription("Position " + position + ", " + entry.name()
                    + (entry.robot() ? ", robot" : ", player") + ", QF MP " + entry.mp()
                    + ", Check value " + entry.check() + (entry.robot() ? ", Pit " + entry.pit() : ""));
            row.setFocusable(true);
            for (int i = 0; i < row.getChildCount(); i++) {
                row.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            position++;
        }
        LinearLayout legend = row();
        legend.setGravity(Gravity.CENTER);
        addLegendItem(legend, "Robot", true, 0);
        addLegendItem(legend, "Player", false, 16);
        addWithTop(content, legend, 10);

        LinearLayout actions = footer();
        Button edit = button("Edit entries", false);
        actions.addView(edit, new LinearLayout.LayoutParams(0, WRAP, 1));
        edit.setOnClickListener(view -> renderSetup());
        Button next = button("New qualifying", true);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, WRAP, 1);
        size.leftMargin = dp(8);
        actions.addView(next, size);
        next.setOnClickListener(view -> {
            Arrays.fill(selected, false);
            Arrays.fill(mp, null);
            Arrays.fill(check, null);
            seed = new Random().nextLong();
            renderSetup();
        });
    }

    private Drawable carTypeIcon(boolean robot, int ink) {
        Drawable icon = getDrawable(robot ? R.drawable.ic_robot : R.drawable.ic_player).mutate();
        icon.setTint(ink);
        return icon;
    }

    private void addLegendItem(LinearLayout legend, String title, boolean robot, int margin) {
        TextView item = label(title, 12, MUTED, false);
        item.setCompoundDrawablesWithIntrinsicBounds(carTypeIcon(robot, MUTED), null, null, null);
        item.setCompoundDrawablePadding(dp(4));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(WRAP, WRAP);
        size.leftMargin = dp(margin);
        legend.addView(item, size);
    }

    private void addRankBadge(LinearLayout row, int position, int carColor, boolean blackCar) {
        int fill = blackCar ? 0xff373e49 : Color.rgb(
                Math.round(Color.red(carColor) * .42f),
                Math.round(Color.green(carColor) * .42f),
                Math.round(Color.blue(carColor) * .42f));
        TextView badge = label(Integer.toString(position), 14, TEXT, true);
        badge.setGravity(Gravity.CENTER);
        badge.setIncludeFontPadding(false);
        badge.setBackground(shape(fill, 5, Color.TRANSPARENT));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(RANK_SIZE), dp(RANK_SIZE));
        int margin = dp(RANK_COLUMN_WIDTH) - size.width;
        size.leftMargin = margin / 2;
        size.rightMargin = margin - size.leftMargin;
        row.addView(badge, size);
    }

    private void gridCell(LinearLayout row, String text, int width, int color, boolean heading) {
        TextView cell = label(text, heading ? 12 : 14, color, heading);
        cell.setGravity(Gravity.CENTER);
        row.addView(cell, new LinearLayout.LayoutParams(dp(width), WRAP));
    }

    private void hideKeyboard() {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(screen.getWindowToken(), 0);
    }

    private LinearLayout footer() {
        LinearLayout footer = column();
        footer.setPadding(dp(20), dp(9), dp(20), dp(12));
        footer.setElevation(dp(6));
        footer.setBackgroundColor(BACKGROUND);
        screen.addView(footer, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout actions = row();
        footer.addView(actions, new LinearLayout.LayoutParams(MATCH, WRAP));

        String version;
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException("Unable to read the app version.", e);
        }
        String creditPrefix = "A project by ";
        String author = "bgg rattle";
        SpannableString creditText = new SpannableString(creditPrefix + author + " · v" + version);
        int authorEnd = creditPrefix.length() + author.length();
        creditText.setSpan(new ForegroundColorSpan(TEXT), creditPrefix.length(),
                authorEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView credit = label("", 11, MUTED, false);
        credit.setIncludeFontPadding(false);
        credit.setGravity(Gravity.CENTER);
        credit.setText(creditText);
        credit.setContentDescription("A project by bgg rattle. Version " + version);
        addWithTop(footer, credit, 8);
        return actions;
    }

    private void section(String text) {
        TextView section = label(text, 14, ACCENT, true);
        if (Build.VERSION.SDK_INT >= 28) {
            section.setAccessibilityHeading(true);
        }
        section.setPadding(0, 0, 0, dp(8));
        addWithTop(content, section, 21);
    }

    private LinearLayout card() {
        LinearLayout card = column();
        card.setPadding(dp(10), dp(4), dp(10), dp(4));
        card.setBackground(shape(PANEL, 13, LINE));
        return card;
    }

    private void addSwatch(LinearLayout row, int color) {
        View swatch = new View(this);
        swatch.setBackground(shape(color, 4, color == Robot.SUPER_FAST.color ? MUTED : Color.TRANSPARENT));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(13), dp(13));
        size.rightMargin = dp(8);
        row.addView(swatch, size);
    }

    private void separator(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        parent.addView(divider, new LinearLayout.LayoutParams(MATCH, dp(1)));
    }

    private void addWithTop(LinearLayout parent, View child, int margin) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(MATCH, WRAP);
        size.topMargin = dp(margin);
        parent.addView(child, size);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) {
            label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return label;
    }

    private Button button(String text, boolean primary) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(text);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setMinHeight(dp(48));
        button.setPadding(dp(10), dp(6), dp(10), dp(6));
        button.setTextColor(new ColorStateList(
                new int[][] {new int[] {-android.R.attr.state_enabled}, new int[] {}},
                new int[] {0xff8893a3, primary ? BACKGROUND : TEXT}));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x335a6c87),
                shape(primary ? ACCENT : FIELD, 10, primary ? ACCENT : LINE), null));
        button.setStateListAnimator(null);
        return button;
    }

    private GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        if (stroke != Color.TRANSPARENT) {
            drawable.setStroke(dp(1), stroke);
        }
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
