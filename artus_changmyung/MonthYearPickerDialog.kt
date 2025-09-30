package com.example.artus_changmyung

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.NumberPicker
import android.widget.TextView
import java.util.Calendar

class MonthYearPickerDialog(context: Context) : Dialog(context) {

    private var listener: ((Int, Int) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.xml.month_year_picker_dialog)

        val yearPicker = findViewById<NumberPicker>(R.id.yearPicker)
        val monthPicker = findViewById<NumberPicker>(R.id.monthPicker)

        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH)

        yearPicker.minValue = currentYear - 10
        yearPicker.maxValue = currentYear + 10
        yearPicker.value = currentYear

        yearPicker.isFocusable = false
        yearPicker.isFocusableInTouchMode = false
        monthPicker.isFocusable = false
        monthPicker.isFocusableInTouchMode = false

        yearPicker.descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS
        monthPicker.descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS

        val months = arrayOf(
            "1월", "2월", "3월", "4월", "5월", "6월",
            "7월", "8월", "9월", "10월", "11월", "12월"
        )
        monthPicker.displayedValues = months
        monthPicker.minValue = 0
        monthPicker.maxValue = months.size - 1
        monthPicker.value = currentMonth

        findViewById<TextView>(R.id.confirmButton).setOnClickListener {
            val year = yearPicker.value
            val month = monthPicker.value - 1
            listener?.invoke(year, month)
            dismiss()
        }
    }

    fun setListener(listener: (Int, Int) -> Unit) {
        this.listener = listener
    }
}