package xyz.khash.expense;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

import io.realm.Realm;
import xyz.khash.expense.util.RealmUtil;

public class ExpenseApplication extends Application {

    public ExpenseApplication() {
        super();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        initializeRealm();
        applyTheme();
    }

    private void initializeRealm() {
        Realm.init(this);
        RealmUtil.setDefaultRealmConfiguration();
    }

    private void applyTheme() {
        String theme = PreferenceManager.getDefaultSharedPreferences(this)
                .getString(getString(R.string.settings_theme_key), "system");
        switch (theme) {
            case "light":
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case "dark":
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
}
