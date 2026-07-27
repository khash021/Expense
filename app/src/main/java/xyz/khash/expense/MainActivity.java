package xyz.khash.expense;

import android.annotation.TargetApi;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.text.HtmlCompat;

import com.leinardi.android.speeddial.SpeedDialActionItem;
import com.leinardi.android.speeddial.SpeedDialView;

import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

import io.realm.Realm;
import xyz.khash.expense.base.BaseActivity;
import xyz.khash.expense.model.Constants;
import xyz.khash.expense.model.ExpenseEntity;
import xyz.khash.expense.model.WeekEntity;
import xyz.khash.expense.util.CalculateUtil;
import xyz.khash.expense.util.CommonUtil;
import xyz.khash.expense.util.DateTimeUtil;
import xyz.khash.expense.util.DialogUtil;
import xyz.khash.expense.util.RealmUtil;
import xyz.khash.expense.util.SharedPreferencesUtil;
import xyz.khash.expense.util.ViewUtil;

//TODO: add settings option for password/biometric guard for entry
//TODO: Add a section for non-week related notes (optional category and description and price). with an easy access list and easy edit and swipe to delete
//TODO: potentially add annual categories for quick overview
// TODO: visibility option for expense type (both in the UI and add menu)
// TODO: dynamic addition/deletion of categories????
// Export/import functionality (import has priority)

public class MainActivity extends BaseActivity implements View.OnClickListener,
        SpeedDialView.OnActionSelectedListener, DialogUtil.ShowDeleteDatabaseConfirmationDialog.DeleteDialogListener {

    private SpeedDialView fab;
    private TextView weekTitleText, foodText, alcoholText, weedText, gasText, accommText, gearText,
            otherText, totalText, toolbarText, remainingText, allowanceText;
    private LinearLayout foodContainer, alcoholContainer, weedContainer, gasContainer,
            accommContainer, gearContainer, otherContainer;
    private View overlayView;
    private ImageButton imageButtonClose;
    private ProgressBar progressBarBudget, progressBarLoading;
    private ConstraintLayout mainLayout;
    private boolean isReportMenu = false;
    private HashMap<String, WeekEntity> amountEntityHashMap;

    private int weeklyBudget, weeklyAllowance;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        addShortcut();
        initViews();
        setupFab();
        updateWeeklyLimit();
        updateViews();
    }

    @TargetApi(Build.VERSION_CODES.N_MR1)
    private void addShortcut() {
        ShortcutManager shortcutManager = getSystemService(ShortcutManager.class);

        Intent intent = new Intent(getApplicationContext(), AddNewExpenseActivity.class);
        intent.setAction("tech.khash.expense.addNewExpense");
        intent.putExtra(Constants.ADD_NEW_EXPENSE_APP_SHORTCUT, true);
        ShortcutInfo shortcut = new ShortcutInfo.Builder(this, "add_expense_shortcut")
                .setShortLabel(getString(R.string.app_name).trim())
                .setIcon(Icon.createWithResource(this, R.drawable.ic_shortcut))
                .setIntent(intent)
                .build();

        shortcutManager.setDynamicShortcuts(Arrays.asList(shortcut));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateWeeklyLimit();
        updateViews();
    }

    private void initViews() {
        mainLayout = findViewById(R.id.container_main);
        mainLayout.setOnClickListener(this);

        fab = findViewById(R.id.fab);
        overlayView = findViewById(R.id.fab_overlay);

        imageButtonClose = findViewById(R.id.image_close);
        imageButtonClose.setOnClickListener(this);

        weekTitleText = findViewById(R.id.text_title_date);
        foodText = findViewById(R.id.text_food);
        alcoholText = findViewById(R.id.text_alcohol);
        weedText = findViewById(R.id.text_weed);
        gasText = findViewById(R.id.text_gas);
        accommText = findViewById(R.id.text_accommodation);
        gearText = findViewById(R.id.text_gear);
        otherText = findViewById(R.id.text_other);
        totalText = findViewById(R.id.text_total);
        toolbarText = findViewById(R.id.text_toolbar_report_title);
        remainingText = findViewById(R.id.text_remaining);
        allowanceText = findViewById(R.id.text_allowance);

        foodContainer = findViewById(R.id.container_food);
        alcoholContainer = findViewById(R.id.container_alcohol);
        weedContainer = findViewById(R.id.container_weed);
        gasContainer = findViewById(R.id.container_gas);
        accommContainer = findViewById(R.id.container_accommodation);
        gearContainer = findViewById(R.id.container_gear);
        otherContainer = findViewById(R.id.container_other);

        progressBarBudget = findViewById(R.id.progress_bar_budget);
        progressBarLoading = findViewById(R.id.progress_bar_loading);
    }

    private void setupFab() {
        fab.clearActionItems();

        fab.addActionItem(
                new SpeedDialActionItem.Builder(R.id.fab_create_other, R.drawable.ic_other_white)
                        .setFabBackgroundColor(ContextCompat.getColor(this, R.color.colorAccentQuinary))
                        .setFabImageTintColor(ContextCompat.getColor(this, R.color.white))
                        .setLabel(getString(R.string.expense_type_other))
                        .setLabelClickable(true).create());

        fab.addActionItem(
                new SpeedDialActionItem.Builder(R.id.fab_create_gear, R.drawable.ic_gear_white)
                        .setFabBackgroundColor(ContextCompat.getColor(this, R.color.colorAccentQuinary))
                        .setFabImageTintColor(ContextCompat.getColor(this, R.color.white))
                        .setLabel(getString(R.string.expense_type_gear))
                        .setLabelClickable(true).create());

        fab.addActionItem(
                new SpeedDialActionItem.Builder(R.id.fab_create_accommodation, R.drawable.ic_accomm_white)
                        .setFabBackgroundColor(ContextCompat.getColor(this, R.color.colorAccentQuinary))
                        .setFabImageTintColor(ContextCompat.getColor(this, R.color.white))
                        .setLabel(getString(R.string.expense_type_accommodation))
                        .setLabelClickable(true).create());

        fab.addActionItem(
                new SpeedDialActionItem.Builder(R.id.fab_create_gas, R.drawable.ic_gas_white)
                        .setFabBackgroundColor(ContextCompat.getColor(this, R.color.colorAccentQuinary))
                        .setFabImageTintColor(ContextCompat.getColor(this, R.color.white))
                        .setLabel(getString(R.string.expense_type_gas))
                        .setLabelClickable(true).create());
        fab.addActionItem(
                new SpeedDialActionItem.Builder(R.id.fab_create_weed, R.drawable.ic_weed_white)
                        .setFabBackgroundColor(ContextCompat.getColor(this, R.color.colorAccentQuinary))
                        .setFabImageTintColor(ContextCompat.getColor(this, R.color.white))
                        .setLabel(getString(R.string.expense_type_weed))
                        .setLabelClickable(true).create());

        fab.addActionItem(
                new SpeedDialActionItem.Builder(R.id.fab_create_alcohol, R.drawable.ic_alcohol_white)
                        .setFabBackgroundColor(ContextCompat.getColor(this, R.color.colorAccentQuinary))
                        .setFabImageTintColor(ContextCompat.getColor(this, R.color.white))
                        .setLabel(getString(R.string.expense_type_alcohol))
                        .setLabelClickable(true).create());

        fab.addActionItem(
                new SpeedDialActionItem.Builder(R.id.fab_create_food, R.drawable.ic_food_white)
                        .setFabBackgroundColor(ContextCompat.getColor(this, R.color.colorAccentQuinary))
                        .setFabImageTintColor(ContextCompat.getColor(this, R.color.white))
                        .setLabel(getString(R.string.expense_type_food))
                        .setLabelClickable(true).create());

        overlayView.setOnClickListener(this);
        fab.setOnActionSelectedListener(this);
        fab.setOnChangeListener(new SpeedDialView.OnChangeListener() {
            @Override
            public boolean onMainActionSelected() {
                return false;
            }

            @Override
            public void onToggleChanged(boolean isOpen) {
                if (isOpen) {
                    ViewUtil.fadeInView(overlayView, 300, 0.5f);
                } else {
                    ViewUtil.fadeOutView(overlayView, 300);
                }
            }
        });
    }

    private void updateViews() {
        progressBarLoading.setVisibility(View.VISIBLE);
        clearReportTexts();
        if (CommonUtil.isHashMapEmpty(amountEntityHashMap))
            amountEntityHashMap = new HashMap<>();

        if (!isReportMenu)
            showThisWeekData();
        else
            showLastWeekReport();
        progressBarLoading.setVisibility(View.GONE);
    }

    private void clearReportTexts() {
        foodContainer.setVisibility(View.GONE);
        alcoholContainer.setVisibility(View.GONE);
        weedContainer.setVisibility(View.GONE);
        gasContainer.setVisibility(View.GONE);
        accommContainer.setVisibility(View.GONE);
        otherContainer.setVisibility(View.GONE);
        gearContainer.setVisibility(View.GONE);
    }

    private void showThisWeekData() {
        WeekEntity thisWeekAmountEntity;
        if (amountEntityHashMap.containsKey(Constants.THIS_WEEK_EXPENSE_KEY)) {
            thisWeekAmountEntity = amountEntityHashMap.get(Constants.THIS_WEEK_EXPENSE_KEY);
        } else {
            ArrayList<ExpenseEntity> expenseEntities = RealmUtil.getThisWeekExpensesAll();
            int thisWeek = DateTimeUtil.getWeekOfTheYear();
            String mondayStr = DateTimeUtil.getMondayDateTimeStr();

            thisWeekAmountEntity = new WeekEntity(expenseEntities, thisWeek, mondayStr);
            if (thisWeekAmountEntity == null)
                return;
            else
                amountEntityHashMap.put(Constants.THIS_WEEK_EXPENSE_KEY, thisWeekAmountEntity);
        }

        String title = getString(R.string.main_report_title_date, thisWeekAmountEntity.getWeek(),
                thisWeekAmountEntity.getMondayStr());
        Spanned styledTitle = HtmlCompat.fromHtml(title, HtmlCompat.FROM_HTML_MODE_LEGACY);
        weekTitleText.setText(styledTitle);

        int food = thisWeekAmountEntity.getFood();
        if (food > 0) {
            foodContainer.setVisibility(View.VISIBLE);
            foodText.setText(String.valueOf(food));
        }

        int alcohol = thisWeekAmountEntity.getAlcohol();
        if (alcohol > 0) {
            alcoholContainer.setVisibility(View.VISIBLE);
            alcoholText.setText(String.valueOf(alcohol));
        }

        int weed = thisWeekAmountEntity.getWeed();
        if (weed > 0) {
            weedContainer.setVisibility(View.VISIBLE);
            weedText.setText(String.valueOf(weed));
        }

        int gas = thisWeekAmountEntity.getGas();
        if (gas > 0) {
            gasContainer.setVisibility(View.VISIBLE);
            gasText.setText(String.valueOf(gas));
        }

        int accommodation = thisWeekAmountEntity.getAccommodation();
        if (accommodation > 0) {
            accommContainer.setVisibility(View.VISIBLE);
            accommText.setText(String.valueOf(accommodation));
        }

        int other = thisWeekAmountEntity.getOther();
        if (other > 0) {
            otherContainer.setVisibility(View.VISIBLE);
            otherText.setText(String.valueOf(other));
        }

        int gear = thisWeekAmountEntity.getGear();
        if (gear > 0) {
            gearContainer.setVisibility(View.VISIBLE);
            gearText.setText(String.valueOf(gear));
        }

        int total = thisWeekAmountEntity.getTotal();
        totalText.setText(String.valueOf(total));

        showWeeklyRemaining(thisWeekAmountEntity);

        updateProgressBar(total);

        //TODO: fix this with year change
        //showTotalSavings();
        findViewById(R.id.container_admin_budget).setVisibility(View.GONE);
    }

    private void showTotalSavings() {
        int firstWeek = RealmUtil.getFirstWeekCountInt();
        int currentWeek = DateTimeUtil.getWeekOfTheYear();
        if (currentWeek == -1 || firstWeek == -1)
            return;
        int[] weeks = createWeeksArray(firstWeek, currentWeek);

        int total = 0;
        if (weeks != null && weeks.length > 0) {
            total = CalculateUtil.getWeeksTotal(weeks);
        }

        if (total <= 0)
            return;

        //TODO: remove this hack and fix with saving weekly values in weeks objects at the end of the week with jobScheduler
        int totalAllowance = SharedPreferencesUtil.getWeeklyAllowance(this) * weeks.length;
        //int totalAllowance = (SharedPreferencesUtil.getWeeklyAllowance(this) * 7) + (325 * (weeks.length - 7));


        int totalSavings = totalAllowance - total;

        String savingsStr;
        if (totalSavings > 0) {
            savingsStr = "+ " + CommonUtil.getCommaSeparatedIntStr(totalSavings);
        } else if (totalSavings < 0) {
            savingsStr = "- " + CommonUtil.getCommaSeparatedIntStr(totalSavings);
        } else {
            savingsStr = CommonUtil.getCommaSeparatedIntStr(totalSavings);
        }

        String text = getString(R.string.saving, savingsStr);
        SpannableString spannableString = new SpannableString(text);
        int index = text.indexOf(":");
        spannableString.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), index + 1, text.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        spannableString.setSpan(new AbsoluteSizeSpan(20, true), index + 1, text.length(), 0);
        StyleSpan boldSpan = new StyleSpan(Typeface.BOLD);
        spannableString.setSpan(boldSpan, index + 1, text.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);


        if (totalSavings > 0) {
            spannableString.setSpan(new ForegroundColorSpan(this.getColor(R.color.colorAccentTertiary)),
                    index + 1, text.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (totalSavings < 0) {
            spannableString.setSpan(new ForegroundColorSpan(this.getColor(R.color.red)),
                    index + 1, text.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else {
            spannableString.setSpan(new ForegroundColorSpan(this.getColor(R.color.colorAccentQuinary)),
                    index + 1, text.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }


        TextView totalSavingsText = findViewById(R.id.container_admin_budget);
        totalSavingsText.setVisibility(View.VISIBLE);
        totalSavingsText.setText(spannableString);

    }

    private int[] createWeeksArray(int firstWeek, int lastWeek) {
        int size = lastWeek - firstWeek + 1;
        int[] results = new int[size];
        for (int i = 0; i < size; i++) {
            results[i] = firstWeek;
            firstWeek++;
        }
        return results;
    }

    private void showLastWeekReport() {
        WeekEntity lastWeekAmountEntity;
        if (amountEntityHashMap.containsKey(Constants.LAST_WEEK_EXPENSE_KEY)) {
            lastWeekAmountEntity = amountEntityHashMap.get(Constants.LAST_WEEK_EXPENSE_KEY);
        } else {
            int lastWeek = DateTimeUtil.getWeekOfTheYear() - 1;
            ArrayList<ExpenseEntity> expenseEntities = RealmUtil.getWeekExpensesAll(lastWeek);
            if (CommonUtil.isEmptyList(expenseEntities)) {
                //TODO: move to ViewUtil s
                Toast.makeText(this, getString(R.string.list_empty_error), Toast.LENGTH_SHORT).show();
                return;
            }
            long epoch = expenseEntities.get(0).getEpoch();
            DateTime mondayDateTime = new DateTime(epoch);
            String mondayStr = DateTimeUtil.getMondayDateTimeStr(mondayDateTime);

            lastWeekAmountEntity = new WeekEntity(expenseEntities, lastWeek, mondayStr);
            if (lastWeekAmountEntity == null)
                return;
            else
                amountEntityHashMap.put(Constants.LAST_WEEK_EXPENSE_KEY, lastWeekAmountEntity);
        }

        String title = getString(R.string.main_report_title_date, lastWeekAmountEntity.getWeek(),
                lastWeekAmountEntity.getMondayStr());
        Spanned styledTitle = HtmlCompat.fromHtml(title, HtmlCompat.FROM_HTML_MODE_LEGACY);
        weekTitleText.setText(styledTitle);

        int food = lastWeekAmountEntity.getFood();
        if (food > 0) {
            foodContainer.setVisibility(View.VISIBLE);
            foodText.setText(String.valueOf(food));
        }

        int alcohol = lastWeekAmountEntity.getAlcohol();
        if (alcohol > 0) {
            alcoholContainer.setVisibility(View.VISIBLE);
            alcoholText.setText(String.valueOf(alcohol));
        }

        int weed = lastWeekAmountEntity.getWeed();
        if (weed > 0) {
            weedContainer.setVisibility(View.VISIBLE);
            weedText.setText(String.valueOf(weed));
        }

        int gas = lastWeekAmountEntity.getGas();
        if (gas > 0) {
            gasContainer.setVisibility(View.VISIBLE);
            gasText.setText(String.valueOf(gas));
        }

        int accommodation = lastWeekAmountEntity.getAccommodation();
        if (accommodation > 0) {
            accommContainer.setVisibility(View.VISIBLE);
            accommText.setText(String.valueOf(accommodation));
        }

        int other = lastWeekAmountEntity.getOther();
        if (other > 0) {
            otherContainer.setVisibility(View.VISIBLE);
            otherText.setText(String.valueOf(other));
        }

        int gear = lastWeekAmountEntity.getGear();
        if (gear > 0) {
            gearContainer.setVisibility(View.VISIBLE);
            gearText.setText(String.valueOf(gear));
        }

        int total = lastWeekAmountEntity.getTotal();
        totalText.setText(String.valueOf(total));

        showWeeklyRemaining(lastWeekAmountEntity);

        updateProgressBar(total);
    }

    private void updateProgressBar(int total) {
        int percentTotal = getPercentTotal(total);
        progressBarBudget.setProgressDrawable(ContextCompat.getDrawable(this,
                R.drawable.progress_bar));
        if (percentTotal < 100) {
            progressBarBudget.setProgressDrawable(ContextCompat.getDrawable(this,
                    R.drawable.progress_bar));
            progressBarBudget.setProgress(percentTotal, true);
            progressBarBudget.setSecondaryProgress(100);
        } else {
            progressBarBudget.setProgressDrawable(ContextCompat.getDrawable(this,
                    R.drawable.progress_bar_red));
            progressBarBudget.setProgress(100, true);
        }
    }

    private int getPercentTotal(int total) {
        float perc = (float) (total * 100) / weeklyBudget;
        int percInt = Math.round(perc);
        if (percInt >= 100)
            return 100;
        else
            return percInt;
    }

    private void showWeeklyRemaining(@NonNull WeekEntity entity) {
        int remaining = entity.getBudgetRemaining(this);
        updateTextViewWithColor(remainingText, remaining);

        int allowance = entity.getAllowanceRemaining(this);
        updateTextViewWithColor(allowanceText, allowance);
    }

    private void updateTextViewWithColor(@NonNull TextView textView, @NonNull int remaining) {
        if (remaining < 0) {
            textView.setText(String.valueOf(remaining));
            textView.setTextColor(getColor(R.color.red));
        } else if (remaining > 0) {
            textView.setText("+ " + remaining);
            textView.setTextColor(getColor(R.color.colorAccentTertiary));
        } else {
            textView.setText(String.valueOf(remaining));
            textView.setTextColor(getColor(R.color.colorAccentQuinary));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (isReportMenu) {
            getMenuInflater().inflate(R.menu.menu_report, menu);
            imageButtonClose.setVisibility(View.VISIBLE);
            toolbarText.setVisibility(View.VISIBLE);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        } else {
            getMenuInflater().inflate(R.menu.menu_main, menu);
            imageButtonClose.setVisibility(View.GONE);
            toolbarText.setVisibility(View.GONE);
            getSupportActionBar().setDisplayShowTitleEnabled(true);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            Intent settingsIntent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivityForResult(settingsIntent, Constants.REQUEST_CODE_SETTINMGS);
            return true;
        } else if (id == R.id.action_expense_list) {
            Intent listIntent = new Intent(MainActivity.this, ExpenseListActivity.class);
            startActivityForResult(listIntent, Constants.EXPENSE_LIST_VIEW);
            return true;
        } else if (id == R.id.action_week_list) {
            Intent weekIntent = new Intent(MainActivity.this, WeekListActivity.class);
            startActivity(weekIntent);
            return true;
        } else if (id == R.id.action_delete_all) {
            showDeleteConfirmationDialog();
            return true;
        } else if (id == R.id.action_chart) {
            Intent chartIntent = new Intent(MainActivity.this, ChartActivity.class);
            startActivity(chartIntent);
            return true;
        } else if (id == R.id.action_report_last_week) {
            isReportMenu = true;
            invalidateOptionsMenu();
            updateViews();
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.fab_overlay) {
            closeFab();
        } else if (id == R.id.image_close) {
            closeReportView();
        } else if (id == R.id.container_main) {
            if (isReportMenu)
                closeReportView();
        }
    }

    private void closeReportView() {
        isReportMenu = false;
        invalidateOptionsMenu();
        updateViews();
    }

    @Override
    public boolean onActionSelected(SpeedDialActionItem actionItem) {
        Intent intent = new Intent(this, AddNewExpenseActivity.class);
        int id = actionItem.getId();
        if (id == R.id.fab_create_food) {
            intent.putExtra(Constants.ADD_NEW_EXPENSE_EXTRA_TYPE, ExpenseEntity.FOOD);
        } else if (id == R.id.fab_create_alcohol) {
            intent.putExtra(Constants.ADD_NEW_EXPENSE_EXTRA_TYPE, ExpenseEntity.ALCOHOL);
        } else if (id == R.id.fab_create_weed) {
            intent.putExtra(Constants.ADD_NEW_EXPENSE_EXTRA_TYPE, ExpenseEntity.WEED);
        } else if (id == R.id.fab_create_gas) {
            intent.putExtra(Constants.ADD_NEW_EXPENSE_EXTRA_TYPE, ExpenseEntity.GAS);
        } else if (id == R.id.fab_create_accommodation) {
            intent.putExtra(Constants.ADD_NEW_EXPENSE_EXTRA_TYPE, ExpenseEntity.ACCOMMODATION);
        } else if (id == R.id.fab_create_gear) {
            intent.putExtra(Constants.ADD_NEW_EXPENSE_EXTRA_TYPE, ExpenseEntity.GEAR);
        } else if (id == R.id.fab_create_other) {
            intent.putExtra(Constants.ADD_NEW_EXPENSE_EXTRA_TYPE, ExpenseEntity.OTHER);
        }
        startActivityForResult(intent, Constants.REQUEST_CODE_ADD_NEW_EXPENSE);
        return false;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if ((requestCode == Constants.REQUEST_CODE_ADD_NEW_EXPENSE && resultCode == RESULT_OK) ||
            (requestCode == Constants.EXPENSE_LIST_VIEW && resultCode == RESULT_OK)) {
            amountEntityHashMap.remove(Constants.THIS_WEEK_EXPENSE_KEY);
            updateViews();
        } else if (requestCode == Constants.REQUEST_CODE_SETTINMGS) {
            updateWeeklyLimit();
            updateViews();
        }
    }

    private void showDeleteConfirmationDialog() {
        DialogUtil.ShowDeleteDatabaseConfirmationDialog dialog =
                new DialogUtil.ShowDeleteDatabaseConfirmationDialog(this, this);
    }

    private void deleteAll() {
        RealmUtil.deleteEntireDatabase(new Realm.Transaction.OnSuccess() {
            @Override
            public void onSuccess() {
                CommonUtil.showToastShort(MainActivity.this,
                        getApplicationContext().getString(R.string.delete_all_success_message));
                updateViews();
            }
        }, new Realm.Transaction.OnError() {
            @Override
            public void onError(Throwable error) {
                CommonUtil.showToastShort(MainActivity.this,
                        getApplicationContext().getString(R.string.submission_failure));
            }
        });
    }

    @Override
    public void onDeleteSelected() {
        deleteAll();
    }

    @Override
    public void onCancelSelected() {
        CommonUtil.showToastShort(this, "CANCEL");
    }

    private void showFab() {
        if (fab != null)
            fab.show();
    }

    private void hideFab() {
        if (fab != null)
            fab.hide();
    }

    private void closeFab() {
        if (fab != null && fab.isOpen())
            fab.close();
    }

    @Override
    public void onBackPressed() {
        if (isReportMenu) {
            closeReportView();
            return;
        }
        super.onBackPressed();
    }

    private void updateWeeklyLimit() {
        weeklyBudget = SharedPreferencesUtil.getWeeklyBudget(this);
        weeklyAllowance = SharedPreferencesUtil.getWeeklyAllowance(this);
    }
}
