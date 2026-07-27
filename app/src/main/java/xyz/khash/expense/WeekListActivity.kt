package xyz.khash.expense

import android.os.Bundle
import android.widget.Toast
import androidx.viewpager.widget.ViewPager
import xyz.khash.expense.adapter.WeekPagerAdapter
import xyz.khash.expense.base.BaseActivity
import xyz.khash.expense.model.WeekEntity
import xyz.khash.expense.util.WeekUtil.getAllWeeksAscending
import java.util.*

class WeekListActivity : BaseActivity() {
    //TODO: onclick show the list of expenses in a list dialog
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_week_list_layout)

        val actionBar = supportActionBar
        actionBar?.setDisplayHomeAsUpEnabled(true)

        val weeks: ArrayList<WeekEntity>? = getAllWeeksAscending()
        if (weeks.isNullOrEmpty()) {
            Toast.makeText(this, getString(R.string.list_empty_error), Toast.LENGTH_SHORT).show()
            finish()
        }

        val viewPager = findViewById<ViewPager>(R.id.view_pager)
        val pagerAdapter = WeekPagerAdapter(supportFragmentManager, this, weeks!!)
        viewPager.adapter = pagerAdapter
    }
}