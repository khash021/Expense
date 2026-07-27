package xyz.khash.expense;

import android.app.Application;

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
    }

    private void initializeRealm() {
        Realm.init(this);
        RealmUtil.setDefaultRealmConfiguration();
    }
}
