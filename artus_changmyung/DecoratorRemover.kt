package com.example.artus_changmyung

import com.prolificinteractive.materialcalendarview.MaterialCalendarView

class DecoratorRemover(private val calendarView: MaterialCalendarView) {

    fun removeAllDecorators() {
        calendarView.removeDecorators()
    }
}