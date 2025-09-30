package com.example.artus_changmyung

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class MyCanvasView(context: Context, attrs: AttributeSet) : View(context, attrs) {
    private val paint = Paint()
    private val dataPoints = ArrayList<Pair<String, Float>>() // Pair를 사용하여 날짜와 값 저장

    // ReceivedData 값을 저장할 변수
    private var receivedData: Float = 0f

    init {
        paint.color = Color.rgb(58, 107, 193)
        paint.strokeWidth = 5f
        paint.textSize = 50f // 텍스트 크기 설정
    }

    fun addDataPoint(date: String, value: Float) {
        dataPoints.add(Pair(date, value))
        invalidate() // 그래프 다시 그리기
    }

    fun setReceivedData(data: Float) {
        receivedData = data
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 배경을 회색으로 칠하기
        canvas.drawColor(Color.rgb(217, 217, 217))

        if (dataPoints.size < 2) {
            return
        }

        val yStep = height.toFloat() / 360 // Y 스텝 범위 변경 (0~360)

        // x축 눈금 그리기
        val xStep = width.toFloat() / (dataPoints.size - 1)
        for (i in 0 until dataPoints.size) {
            val x = i * xStep
            canvas.drawCircle(x, height.toFloat(), 5f, paint) // x축 눈금을 점으로 표시
            canvas.drawText(dataPoints[i].first, x - 10, height.toFloat() + 40, paint)
        }

        // ReceivedData를 점선으로 표시
        val yValue = height - receivedData * yStep
        canvas.drawLine(0f, yValue, width.toFloat(), yValue, paint)

        // 현재 날짜 표시
        val dateFormat = SimpleDateFormat("MM월dd일", Locale.getDefault())
        val currentDate = dateFormat.format(Date())
        canvas.drawText(currentDate, width / 2f - 100, height.toFloat() + 80, paint)
    }
}