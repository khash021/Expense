package xyz.khash.expense;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.ActionBar;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import io.realm.Realm;
import xyz.khash.expense.adapter.ExpenseEntityRecyclerAdapter;
import xyz.khash.expense.base.BaseActivity;
import xyz.khash.expense.model.Constants;
import xyz.khash.expense.model.ExpenseEntity;
import xyz.khash.expense.util.CommonUtil;
import xyz.khash.expense.util.DialogUtil;
import xyz.khash.expense.util.RealmUtil;

//TODO: add separator for week
//TODO paginate
// TODO: swipe to delete (with undo in snack) - clicking will open in edit mode
//TODO: filters? (type, date, amount, week, etc)
public class ExpenseListActivity extends BaseActivity implements ExpenseEntityRecyclerAdapter.ListClickListener {

    private ArrayList<ExpenseEntity> expenseEntities;
    private ExpenseEntityRecyclerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_list);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null)
            actionBar.setDisplayHomeAsUpEnabled(true);

        expenseEntities = RealmUtil.getAllExpensesDescending();

        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        adapter = new ExpenseEntityRecyclerAdapter(this,
                expenseEntities, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this, RecyclerView.VERTICAL,
                false));
        DividerItemDecoration decoration = new DividerItemDecoration(recyclerView.getContext(),
                DividerItemDecoration.VERTICAL);
        recyclerView.setAdapter(adapter);
        recyclerView.addItemDecoration(decoration);
    }

    @Override
    protected void onResume() {
        super.onResume();
    }

    @Override
    public void onExpenseListClick(int position) {
        try {
            ExpenseEntity expenseEntity = expenseEntities.get(position);
            long epoch = expenseEntity.getEpoch();
            //TODO: go to edit
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onExpenseListLongClick(int position) {
        try {
            ExpenseEntity expenseEntity = expenseEntities.get(position);
            final long epoch = expenseEntity.getEpoch();
            DialogUtil.showExpenseDeleteEditDialog(this, new DialogUtil.ExpenseListDialogListener() {
                @Override
                public void onEditSelected() {
                    Intent editIntent = new Intent(ExpenseListActivity.this, AddNewExpenseActivity.class);
                    editIntent.putExtra(Constants.EDIT_EXPENSE_EXTRA_EPOCH, epoch);
                    startActivity(editIntent);
                }

                @Override
                public void onDeleteSelected() {
                    DialogUtil.showSingleExpenseDeleteConfirmationDialog(ExpenseListActivity.this,
                            new DialogUtil.DeleteDialogListener() {
                        @Override
                        public void onDeleteSelected() {
                            RealmUtil.deleteSingleExpenseEpoch(epoch, new Realm.Transaction.OnSuccess() {
                                @Override
                                public void onSuccess() {
                                    CommonUtil.showToastShort(getApplicationContext(), "Deleted");
                                    setResult(RESULT_OK);
                                    finish();
                                }
                            }, new Realm.Transaction.OnError() {
                                @Override
                                public void onError(Throwable error) {
                                    CommonUtil.showToastShort(getApplicationContext(), "Unexpected error occurred, please try again later");
                                }
                            });
                        }

                        @Override
                        public void onCancelSelected() {
                            CommonUtil.showToastShort(getApplicationContext(), "Cancel");
                        }
                    });
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
