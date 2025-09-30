package com.example.artus_changmyung

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import com.prolificinteractive.materialcalendarview.OnDateSelectedListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.Timer
import java.util.TimerTask

// 운동각 측정 기록 화면( 어깨 )===================================================================================================================

data class ExerciseTimeData(
    val time: String,
    val motion: String,
    val mode: String
)

class MyValueFormatter : ValueFormatter() {
    override fun getFormattedValue(value: Float): String {
        return value.toInt().toString()
    }
}

class MainActivity5 : ComponentActivity() {
    // Exer_Report_Cnt = 0( 어깨 ), Exer_Report_Cnt = 1( 팔꿈치 ), Exer_Report_Cnt = 2( 무릎 ), Exer_Report_Cnt = 4( 손목 ), Exer_Report_Cnt = 8( 발목 )
    private var Exer_Report_Cnt = 0

    private var real_upper_limit_angle:Int = 0
    private var real_lower_limit_angle:Int = 0
    private var up_lower_limit_angle_fg:Int = 0

    private var timer = Timer()

    private var Start_exercise_degree_measure_report_delete = 0

    private var dateCnt = 0

    private var finish_fg = 0

    var save_upper_limit_angle : Int = 0
    var save_lower_limit_angle : Int = 0

    // 데이터를 읽어와서 Ble_Data 객체에 할당하는 함수
    private fun assignDataToBleData(data: ByteArray): BluetoothService.Ble_Data {
        // 바이트 배열을 문자열로 변환하여 사용할 수도 있습니다.
        val currentAngle = data[0].toUByte()

        val upperAngle = data[1].toUByte()
        val lowerAngle = data[2].toUByte()
        val stopTime = data[3].toUByte()
        val motion = data[4].toUByte()

        val mode = data[5].toUByte()
        val velocityMode = data[6].toUByte()
        val exercTimeAndExercNum = data[7].toUByte()
        val upperLimitAngle = data[8].toUByte()

        val lowerLimitAngle = data[9].toUByte()
        val remainTimeAndCnt = data[10].toUByte()
        val specialangle = data[11].toUByte()
        val repeatnum = data[12].toUByte()

        val exerctime = data[13].toUByte()
        val exercnum = data[14].toUByte()
        val exerstate = data[15].toUByte()

        // 각 속성에 해당하는 값을 가지고 Ble_Data 객체 생성하여 반환
        val bleData = BluetoothService.Ble_Data(
            current_angle = currentAngle,

            upper_angle = upperAngle,
            lower_angle = lowerAngle,
            stop_time = stopTime,
            motion = motion,

            mode = mode,
            velocity_mode = velocityMode,
            exerc_time_and_exercnum = exercTimeAndExercNum,
            upper_limit_angle = upperLimitAngle,

            lower_limit_angle = lowerLimitAngle,
            remain_time_and_cnt = remainTimeAndCnt,
            special_angle = specialangle,
            repeat_num = repeatnum,

            exerc_time = exerctime,
            exerc_num = exercnum,
            exer_state = exerstate
        )
        // Ble_Data 객체를 Log로 출력
        Log.d("어깨 운동각 측정 화면에서의 데이터", bleData.toString())

        val real_saved_Date = getSavedDateFromSharedPreferences() // 운동각 측정기록화면이 켜진상태에서 날짜가 바뀌었을때 운동각 측정기록 화면 종료( 버그 방지 용 )
        val currentDate_2 = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        if(real_saved_Date != currentDate_2){
            if(finish_fg == 0) {
                finish_fg++
                // 액티비티가 종료될 때 브로드캐스트 리시버 해제
                unregisterReceiver(broadcastReceiver)
                unregisterReceiver(Motion_Type_broadcastReceiver)
                // 액티비티가 종료될 때 타이머 중지
                timer.cancel()
                finish()
            }
        }

        /*if (bleData.lower_limit_angle.toInt() > 180) { // 하한각 조정
            bleData.lower_limit_angle = (bleData.lower_limit_angle.toInt() - 256).toUByte()
        }*/

        real_upper_limit_angle = bleData.upper_limit_angle.toInt() - 50
        real_lower_limit_angle = bleData.lower_limit_angle.toInt() - 70

        /*if (bleData.lower_limit_angle.toInt() > 180) { // 하한각 조정
            real_lower_limit_angle = bleData.lower_limit_angle.toInt() - 256
        } else {
            real_lower_limit_angle = bleData.lower_limit_angle.toInt()
        }*/

        if(bleData.exer_state.toInt() == 2) { // 측정 완료 신호가 온다면
            up_lower_limit_angle_fg = 1
        }

        return bleData
    }

    private lateinit var sharedPreferences5: SharedPreferences
    private val SELECTED_DATE_KEY = "selected_date"

    // DecoratorRemover 인스턴스 생성
    private lateinit var decoratorRemover: DecoratorRemover

    private var exercise_degree_measure_report_delete : Int = 0

    private lateinit var gestureDetector: GestureDetector

    // 10개의 현재 시간 값을 저장할 배열 선언( 3650개 = 10년 )
    private val timeArray = Array(3650) { Array(10) { "" } }

    // 10개의 현재 상한각 값을 저장할 배열 선언( 1825개 = 5년 동안의 상한각 데이터 )
    private val Up_data_Array = Array(3650) { Array(10) { "" } }

    // 10개의 현재 하한각 값을 저장할 배열 선언( 1825개 = 5년 동안의 하한각 데이터 )
    private val Down_data_Array  = Array(3650) { Array(10) { "" } }

    // 운동 기록 데이터가 저장된 날짜의 일수(그래프 아래에 표시)
    private val dateArray = Array(3650) { Array(50) { "" } }

    // 배열 인덱스를 관리할 변수 선언
    private var date_currentIndex = 0
    private var currentIndex = 0

    // 기록된 날짜와 해당 날짜의 인덱스를 저장하는 HashMap
    private val dateIndexMap = hashMapOf<CalendarDay, Int>()

    // 기록된 날짜와 해당 날짜의 인덱스를 저장하는 HashMap
    private val dateCntIndexMap = hashMapOf<CalendarDay, Int>()

    private var index = 0 // 저장된 인덱스 값

    private var date_flag : Int = 0

    private var savedIndex: Int ?= 0

    private var saveddateCnt: Int ?= 0

    private lateinit var lineChartBlue: LineChart

    private var index_Array = MutableList(3650) { 0 }

    private var index_Array_0 = 0

    private var index_Array_1 = 0

    private var index_Array_2 = 0

    private var index_flag = 0

    private var cnt_flag = 0

    private var real_cnt_flag = 0

    private var index_Array_minus = 0

    private var cal_currentYear = 0

    private var cal_currentMonth = 0

    private var lastReceivedData_5: Float ?= null

    private var lastReceivedData: String? = null

    private val dataErrorReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null && intent.action == "BluetoothDataError") {
                val BluetoothDataError = intent.getStringExtra("errorMessage")

                if (BluetoothDataError != null && BluetoothDataError != lastReceivedData) {
                    lastReceivedData = BluetoothDataError

                    blu_connet_o.visibility = View.GONE
                    blu_connet_x.visibility = View.VISIBLE

                    Log.d("BluetoothDataError는", "$BluetoothDataError")

                    // 여기서 다이얼로그 표시 로직을 수행
                    // 예: AlertDialog를 사용하여 오류 메시지를 표시
                    val dialog = Dialog(context!!)
                    dialog.setContentView(R.xml.custom_dialog_2)
                    dialog.setCancelable(false)

                    // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                    val confirmButton = dialog.findViewById<Button>(R.id.confirmButton)

                    // 확인 버튼 클릭 이벤트 설정
                    confirmButton.setOnClickListener {
                        // 확인 버튼 클릭 시 수행할 동작 추가
                        finish()
                        val intent = Intent(context, MainActivity3::class.java)
                        startActivity(intent)
                        dialog.dismiss()
                    }

                    dialog.show()
                }
            }
        }
    }

    // 서비스로 부터 운동 종료 신호를 받아 운동 기록 데이터를 기록한다는 브로드캐스트 부분
    private var lastReceivedData_exer_report: String? = null

    private val Exer_Report_Receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null && intent.action == "Exer_Report_Fg") {
                val Exer_Report_Fg = intent.getStringExtra("Exer_Report")

                Log.d("운동각 측정 기록 중2", "$Exer_Report_Fg")

                if(Exer_Report_Fg == "2" && Exer_Report_Fg != lastReceivedData_exer_report) {
                    lastReceivedData_exer_report = Exer_Report_Fg

                    Log.d("운동각 측정 기록 중3", "$Exer_Report_Fg")

                    up_lower_limit_angle_fg = 1
                }
            }
        }
    }

    // 운동화면에서 블루투스 연결여부 변수
    private lateinit var blu_connet_o : ImageView
    private lateinit var blu_connet_x : ImageView

    // BroadcastReceiver에서 데이터 수신 처리
    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null && intent.action == "receivedData_flag") {
                val receivedData = intent.getByteArrayExtra("receivedData")

                // 수신된 데이터 처리
                if (receivedData != null) {
                    // 데이터 처리 작업 수행
                    Log.d("서비스로부터 받아온 데이터", receivedData.contentToString())
                    assignDataToBleData(receivedData)
                    blu_connet_o.visibility = View.VISIBLE
                    blu_connet_x.visibility = View.GONE
                }
            }
        }
    }

    // BroadcastReceiver에서 데이터 수신 처리
    private val Motion_Type_broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null && intent.action == "Motion_Type") {
                val motionType = intent.getStringExtra("MotionType")
                // 수신된 데이터 처리
                if (motionType != null) {
                    // 데이터 처리 작업 수행
                    Log.d("Motion_Type_Service로 부터 수신된 데이터", motionType)

                    // 데이터 파싱
                    val regex = "shoulder_exer=(\\d+), elbow_exer=(\\d+), knee_exer=(\\d+), wrist_exer=(\\d+), ankle_exer=(\\d+)".toRegex()
                    val matchResult = regex.find(motionType)
                    if (matchResult != null) {
                        val (shoulderExer, elbowExer, kneeExer, wristExer, ankleExer) = matchResult.destructured

                        if(shoulderExer == "1"){
                            Exer_Report_Cnt = 0 // 어깨
                        }else if(elbowExer == "1"){
                            Exer_Report_Cnt = 1 // 팔꿈치
                        }else if(kneeExer == "1"){
                            Exer_Report_Cnt = 2 // 무릎
                        }else if(wristExer == "1"){
                            Exer_Report_Cnt = 4 // 손목
                        }else if(ankleExer == "1"){
                            Exer_Report_Cnt = 8 // 발목
                        }

                        Log.d("Exer_Report_Cnt는","$Exer_Report_Cnt")
                    }
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.xml.activity_main5)

        // 꺾은선 그래프 초기화
        lineChartBlue = findViewById(R.id.lineChartBlue)

        val real_saved_Date = getSavedDateFromSharedPreferences()
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        // findViewById로 블루투스 연결 여부 이미지 초기화
        blu_connet_o = findViewById<ImageView>(R.id.blu_connet_o)
        blu_connet_x = findViewById<ImageView>(R.id.blu_connet_x)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // BroadcastReceiver 등록
            val filter = IntentFilter("BluetoothDataError")
            registerReceiver(dataErrorReceiver, filter, Context.RECEIVER_EXPORTED)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter = IntentFilter("receivedData_flag") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(broadcastReceiver, intentFilter, Context.RECEIVER_EXPORTED)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val Exer_Report_Filter = IntentFilter("Exer_Report_Fg") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Exer_Report_Receiver, Exer_Report_Filter, Context.RECEIVER_EXPORTED)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter_motion_type = IntentFilter("Motion_Type") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Motion_Type_broadcastReceiver, intentFilter_motion_type, Context.RECEIVER_EXPORTED)
        } else {
            // BroadcastReceiver 등록
            val filter = IntentFilter("BluetoothDataError")
            registerReceiver(dataErrorReceiver, filter)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter = IntentFilter("receivedData_flag") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(broadcastReceiver, intentFilter)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val Exer_Report_Filter = IntentFilter("Exer_Report_Fg") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Exer_Report_Receiver, Exer_Report_Filter)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter_motion_type = IntentFilter("Motion_Type") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Motion_Type_broadcastReceiver, intentFilter_motion_type)
        }

        Log.d("저장된 날짜는 : ", "$real_saved_Date")
        Log.d("현재 날짜는 : ", "$currentDate")

        if (real_saved_Date != currentDate) {
            // 저장된 날짜와 현재 날짜가 다르면 index를 1 증가시킴
            restoreIndexFromSharedPreferences()
            if(real_saved_Date != null) {
                index++
            }
            saveIndexToSharedPreferences()
            currentIndex = 0
            saveCurrentIndexToSharedPreferences()
            saveCurrentDateToSharedPreferences() // 새로운 현재 날짜 저장
        }

        // onCreate() 메서드에서 restoreCurrentIndexFromSharedPreferences() 함수 호출
        restoreCurrentIndexFromSharedPreferences()

        // onCreate()에서 dateIndexMap 값을 복원하는 함수 호출
        restoreDateIndexMapFromSharedPreferences()

        // onCreate()에서 dateCntMap 값을 복원하는 함수 호출
        restoreDateCntMapFromSharedPreferences()

        restoreIndexFromSharedPreferences()

        restoreDateCurrentIndexFromSharedPreferences()

        restoreIndex_flag_FromSharedPreferences()

        restorecnt_flag_FromSharedPreferences()

        restoreArrayFromSharedPreferences_index_Array()

        loadDateArrayFromSharedPreferences()
        // 배열 데이터를 복원하여 이전 데이터를 유지
        restoreArrayFromSharedPreferences()
        restoreArrayFromSharedPreferences_Up()
        restoreArrayFromSharedPreferences_Down()

        restore_dateCnt_FromSharedPreferences()

        Log.d("index의 값은", "$index 입니다.")

        // real_saved_Date에서 년도와 달을 추출
        val savedCalendar = Calendar.getInstance()
        if (real_saved_Date != null){
            savedCalendar.time = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(real_saved_Date)
        }

        val savedYear = savedCalendar.get(Calendar.YEAR)
        val savedMonth = savedCalendar.get(Calendar.MONTH) + 1
        val savedDay = savedCalendar.get(Calendar.DAY_OF_MONTH)

        // currentDate에서 년도와 달을 추출
        val currentCalendar = Calendar.getInstance()
        currentCalendar.time = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(currentDate)

        // 아래 라인을 수정해야 합니다.
        val currentYear = currentCalendar.get(Calendar.YEAR)
        val currentMonth = currentCalendar.get(Calendar.MONTH) + 1 // Calendar.MONTH는 0부터 시작하므로 1을 더해줍니다.
        val currentDay = currentCalendar.get(Calendar.DAY_OF_MONTH)

        Log.d("저장된 달, 현재 달","$savedMonth,$currentMonth")
        Log.d("저장된 일수, 현재 일수","$savedDay,$currentDay")

        cal_currentYear = currentYear
        cal_currentMonth = currentMonth

        Log.d("저장된 날짜의 년 월은 : ", "$savedYear-$savedMonth")
        Log.d("현재 날짜는의 년 월은 : ", "$currentYear-$currentMonth")

        // 날짜 비교
        if (savedYear == currentYear) { // 현재 날짜의 년과 저장된 날짜의 년이 같으면
            if (currentMonth != savedMonth) {
                index_flag++
            }
        }else{
            index_flag++
        }

        Log.d("index_flag의 값은", "$index_flag 입니다.")

        saveIndex_flag_ToSharedPreferences()

        cnt_flag = index_flag
        savecnt_flag_ToSharedPreferences()

        Log.d("cnt_flag의 값은", "$cnt_flag 입니다.")

        real_cnt_flag = cnt_flag

        Log.d("real_cnt_flag의 값은", "$real_cnt_flag 입니다.")

        // index_Array의 크기가 0이거나 설정하려는 인덱스가 유효하지 않으면 크기를 조정하고 값 설정
        /*if (index_Array.isEmpty()) {
            index_Array.add(index)
        } else {
            // 유효한 인덱스인지 확인
            if (index_flag >= 0 && index_flag < index_Array.size) {
                index_Array[index_flag] = index
            } else {
                // 유효하지 않은 인덱스에 대한 처리 또는 예외 처리
                // 예: index_Array에 새로운 값을 추가하거나, 다른 방식으로 처리
            }
        }*/

        //불러오는 부분 저장
        if (savedYear == currentYear) {
            if (savedMonth != currentMonth) {// 저장된 달과 현재 달이 다르다면 date_cnt를 0으로 만들고 일수가 다를때 마다 date_cnt를 증가. 저장된 달과 현재 달이 같다면 date_cnt++ 시킴
                dateCnt = 0
                save_dateCnt_ToSharedPreferences()// dateCnt 저장하는 부분
            } else if (savedMonth == currentMonth && savedDay != currentDay) {
                dateCnt++
                save_dateCnt_ToSharedPreferences()// dateCnt 저장하는 부분
            }
        }else if(savedYear != currentYear){
            dateCnt = 0
            save_dateCnt_ToSharedPreferences()// dateCnt 저장하는 부분
        }

        Log.d("현재 dateCnt값은","$dateCnt")

        // index_Array의 크기가 1이면 크기를 조정하고 값 추가
        if (index_Array.size >= 0) {
            index_Array[index_flag] = index
        }

        saveArrayToSharedPreferences_index_Array()

        index_Array_0 = index_Array[0]

        index_Array_1 = index_Array[1]

        index_Array_2 = index_Array[2]

        index_Array_minus = index_Array[1] - index_Array[0]

        Log.d("index_Array_0의 값은", "$index_Array_0 입니다.")

        Log.d("index_Array_1의 값은", "$index_Array_1 입니다.")

        Log.d("index_Array_2의 값은", "$index_Array_2 입니다.")

        Log.d("빼기값은","$index_Array_minus 입니다.")

        //Log.d("index_Array_1의 값은", "$index_Array_1 입니다.")

        // 꺾은선 그래프에 데이터 추가
        addChartData()

        savedIndex = index

        saveddateCnt = dateCnt

        var calendar: MaterialCalendarView = findViewById(R.id.exercise_measure_report_shoulder_calendar)

        sharedPreferences5 = getSharedPreferences("MyPrefs", MODE_PRIVATE)
        val savedDateString = sharedPreferences5.getString(SELECTED_DATE_KEY, null)
        val savedDate = savedDateString?.let { CalendarDay.from(parseDate(it)) }
        savedDate?.let { calendar.setDateSelected(it, true) }

        // GestureDetector 초기화
        gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onLongPress(e: MotionEvent) {
                super.onLongPress(e)
                val selectedDate: CalendarDay = calendar.selectedDate ?: return
                showDateAndTimeDialog(selectedDate)
            }
        })

        // MaterialCalendarView에 대한 Touch 이벤트 처리
        calendar.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            return@setOnTouchListener true // 이벤트 소비를 명시적으로 설정
        }

        decoratorRemover = DecoratorRemover(calendar) // 여기서 calendarView는 해당되는 MaterialCalendarView 인스턴스입니다.

        val home_btn: Button = findViewById(R.id.home_btn)
        val exercise_information_btn: Button = findViewById(R.id.exercise_information_btn)
        val exersise_degree_measure_report_btn: Button = findViewById(R.id.exersise_degree_measure_report_btn)
        val exersise_report_image_btn: Button = findViewById(R.id.exersise_report_image_btn)

        val exercise_degree_measure_report_delete = intent?.getIntExtra("exercise_degree_measure_report_delete", 0)

        Log.d("삭제 데이터는 : ","$exercise_degree_measure_report_delete")

        if(exercise_degree_measure_report_delete == 1)
        {
            this.exercise_degree_measure_report_delete = 0

            for (i in dateArray.indices) {
                for (j in dateArray[i].indices) {
                    dateArray[i][j] = ""
                }
            }
            saveDateArrayToSharedPreferences() // 저장

            dateCnt = 0
            save_dateCnt_ToSharedPreferences()// dateCnt 저장하는 부분

            val intent_5 = Intent(this, MainActivity5::class.java)
            startActivity(intent_5)

            //DecoratorRemover 클래스의 removeAllDecorators() 메서드를 사용하여 데코레이터 제거
            decoratorRemover.removeAllDecorators()

            // SharedPreferences에 저장된 데이터 제거
            sharedPreferences5.edit().remove(SELECTED_DATE_KEY).apply()
            sharedPreferences5.edit().remove("selected_dates").apply()

            // 기존에 추가된 데코레이터도 제거
            calendar.removeDecorators()

            calendar.addDecorators(
                SundayDecorator(),SaturdayDecorator()
            )

            calendar.setSelectedDate(CalendarDay.today())

            calendar.addDecorator(TodayDecorator())

            // 배열 값 초기화
            for (i in timeArray.indices) {
                for (j in timeArray[i].indices) {
                    timeArray[i][j] = ""
                }
            }

            // 상한각 배열 값 초기화
            for (i in Up_data_Array.indices) {
                for (j in Up_data_Array[i].indices) {
                    Up_data_Array[i][j] = ""
                }
            }

            // 하한각 값 초기화
            for (i in Down_data_Array .indices) {
                for (j in Down_data_Array [i].indices) {
                    Down_data_Array [i][j] = ""
                }
            }

            saveArrayToSharedPreferences()
            saveArrayToSharedPreferences_Up()
            saveArrayToSharedPreferences_Down()

            // currentIndex 초기화
            currentIndex = 0
            saveCurrentIndexToSharedPreferences()

            clearDateIndexMap()

            clearDateCntMap()

            index = 0
            saveIndexToSharedPreferences()

            date_currentIndex = 0
            saveDateCurrentIndexToSharedPreferences()

            index_flag = 0
            saveIndex_flag_ToSharedPreferences()

            cnt_flag = 0
            savecnt_flag_ToSharedPreferences()

            for (i in index_Array.indices) {
                index_Array[i] = 0
            }
            saveArrayToSharedPreferences_index_Array()

            finish()

            addChartData()
        }

        home_btn.setOnClickListener {
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "홈 화면", Toast.LENGTH_SHORT).show()
            val intent_2 = Intent(this, MainActivity2::class.java)
            startActivity(intent_2)
            finish()
        }

        exercise_information_btn.setOnClickListener {
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "운동 정보 화면", Toast.LENGTH_SHORT).show()
            val intent_4 = Intent(this, MainActivity4::class.java)
            startActivity(intent_4)
            finish()
        }

        exersise_degree_measure_report_btn.setOnClickListener {
        }

        exersise_report_image_btn.setOnClickListener { v: View? ->
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "운동 기록 화면", Toast.LENGTH_SHORT).show()
            if(Exer_Report_Cnt == 0) { // 어깨 운동 기록 화면
                val intent_6 = Intent(this, MainActivity6::class.java)
                startActivity(intent_6)
                finish()
            }else if(Exer_Report_Cnt == 1) { // 팔꿈치 운동 기록 화면
                val intent_8 = Intent(this, MainActivity8::class.java)
                startActivity(intent_8)
                finish()
            }else if(Exer_Report_Cnt == 2) { // 무릎 운동 기록 화면
                val intent_10 = Intent(this, MainActivity10::class.java)
                startActivity(intent_10)
                finish()
            }else if(Exer_Report_Cnt == 4) { // 손목 운동 기록 화면
                val intent_12 = Intent(this, MainActivity12::class.java)
                startActivity(intent_12)
                finish()
            }else if(Exer_Report_Cnt == 8) { // 발목 운동 기록 화면
                val intent_14 = Intent(this, MainActivity14::class.java)
                startActivity(intent_14)
                finish()
            }
        }

        calendar.addDecorators(
            SundayDecorator(),SaturdayDecorator()
        )

        calendar.setSelectedDate(CalendarDay.today())

        calendar.addDecorator(TodayDecorator())

        calendar.setOnTitleClickListener {
            showMonthYearPickerDialog()
        }

        val sharedPreferencesKey5 = "selected_dates"
        val previouslySelectedDatesString = sharedPreferences5.getString(sharedPreferencesKey5, null)
        val previouslySelectedDates = previouslySelectedDatesString?.split(",")?.mapNotNull { dateString ->
            parseDate(dateString)?.let { CalendarDay.from(it) }
        }?.toHashSet() ?: hashSetOf()

        fun onDateSelected(widget: MaterialCalendarView, date: CalendarDay, selected: Boolean) {
            if(up_lower_limit_angle_fg == 1) {

                up_lower_limit_angle_fg = 0

                // real_upper_limit_angle값과 real_lower_limit_angle값 저장
                // 측정 상한각, 측정 하한각 데이터 저장
                saveUpperToSharedPreferences()
                saveLowerToSharedPreferences()

                // 현재 선택된 날짜가 오늘인지 확인
                val isToday = date == CalendarDay.today()

                Log.d("현재 날짜는 ", "$isToday")
                Log.d("데이트는", "$date")
                Log.d("측정 상한각과 측정 하한각은", "$real_upper_limit_angle, $real_lower_limit_angle")

                if (isToday) {
                    val selectedDates = previouslySelectedDates ?: hashSetOf()
                    selectedDates.add(date)
                    calendar.addDecorator(EventDecorator(selectedDates))

                    // dateArray에 현재 날짜의 일수만 저장
                    val dayOfMonth = date.day
                    dateArray[real_cnt_flag][dateCnt] = dayOfMonth.toString() // real_cnt_flag는 달이 다르면 +1, dateCnt는 달이 다르면 0 달이 같고 일수가 다르면 +1
                    Log.d("현재 날짜의 일수", "dateArray[$real_cnt_flag][$dateCnt] = $dayOfMonth")
                    saveDateArrayToSharedPreferences() // 저장

                    // 현재 시간 값을 배열에 문자열로 저장하고 다음 인덱스로 이동
                    val currentTimeString = SimpleDateFormat(
                        "HH시 mm분",
                        Locale.getDefault()
                    ).format(Calendar.getInstance().time)
                    timeArray[index][currentIndex] = currentTimeString
                    Up_data_Array[index][currentIndex] = real_upper_limit_angle.toString()
                    Down_data_Array[index][currentIndex] = real_lower_limit_angle.toString()
                    saveArrayToSharedPreferences()
                    saveArrayToSharedPreferences_Up()
                    saveArrayToSharedPreferences_Down()
                    currentIndex = (currentIndex + 1) % 10 // 인덱스를 순환하도록 설정
                    // currentIndex 값 저장
                    saveCurrentIndexToSharedPreferences()

                    val datesString = selectedDates.joinToString(",") { formatDate(it.date) }
                    sharedPreferences5.edit().putString(sharedPreferencesKey5, datesString)
                        .apply()
                    addChartData()
                }

                Log.d("currentIndex의 값은", "$currentIndex 입니다.")
                Log.d("index의 값은", "$index 입니다.")

                // 현재 날짜가 Map에 있는지 확인하고 값을 가져옴
                savedIndex = dateIndexMap[date]
                Log.d("현재 날짜가 Map에 있는지 확인", "$savedIndex")

                // 현재 dateCnt가 Map에 있는지 확인하고 값을 가져옴
                saveddateCnt = dateCntIndexMap[date]
                Log.d("현재 dateCnt가 Map에 있는지 확인", "$saveddateCnt")

                // 만약 저장된 인덱스 값이 없다면 새로운 날짜이므로 인덱스 값을 저장하고 로그에 출력
                if (savedIndex == null && saveddateCnt == null) {
                    if (isToday) {
                        savedIndex = index
                        dateIndexMap[date] = index
                        Log.d("날짜 저장", "$date 에는 $index 가 저장되었습니다.")
                        saveIndexToSharedPreferences()
                        saveDateIndexMapToSharedPreferences()
                        Log.d("date_currentIndex의 값은", "$date_currentIndex 입니다.")
                        saveddateCnt = dateCnt
                        dateCntIndexMap[date] = dateCnt
                        Log.d("dateCnt 저장", "$date 에는 $dateCnt 가 저장되었습니다.")
                        saveDateCntMapToSharedPreferences()

                    } else {
                        savedIndex = 100000000
                        dateIndexMap[date] = 100000000
                        Log.d("오늘이 아닌 날짜에 저장한 값", "$date 에는 $100000000 가 지정되었습니다.")
                        Log.d("date_currentIndex의 값은", "$date_currentIndex 입니다.")
                        saveddateCnt = 100000000
                        dateCntIndexMap[date] = 100000000
                        Log.d("오늘이 아닌 날짜에 저장한 dateCnt값", "$date 에는 $100000000 가 지정되었습니다.")
                    }
                } else {
                    // 이미 저장된 인덱스 값이 있다면 해당 날짜에 저장된 인덱스 값을 로그에 출력
                    Log.d("이미 날짜에 저장된 값이 있습니다.", "$date 에 저장된 값은 $savedIndex 입니다.")
                    Log.d("date_currentIndex의 값은", "$date_currentIndex 입니다.")
                    Log.d("이미 날짜에 저장된 dateCnt값이 있습니다.", "$date 에 저장된 값은 $saveddateCnt 입니다.")
                }
            }
        }

        val timerTask = object : TimerTask() {
            override fun run() {
                // 현재 날짜
                val today = CalendarDay.today()

                // onDateSelected 메서드 호출
                runOnUiThread {
                    // 현재 날짜의 년, 월, 일이 모두 같은지 확인
                    val currentDate = CalendarDay.today()
                    if (today.year == currentDate.year && today.month == currentDate.month && today.day == currentDate.day) {
                        // onDateSelected 메서드 호출
                        onDateSelected(calendar, today, true)
                    }

                    val real_saved_Date = getSavedDateFromSharedPreferences() // 운동각 측정기록화면이 켜진상태에서 날짜가 바뀌었을때 운동각 측정기록 화면 종료( 버그 방지 용 )
                    val currentDate_2 = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

                    if(real_saved_Date != currentDate_2){
                        if(finish_fg == 0) {
                            finish_fg++
                            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
                            unregisterReceiver(broadcastReceiver)
                            unregisterReceiver(Motion_Type_broadcastReceiver)
                            // 액티비티가 종료될 때 타이머 중지
                            timer.cancel()
                            finish()
                        }
                    }
                }
            }
        }

        // 타이머 시작 (1초마다 실행)
        timer.scheduleAtFixedRate(timerTask, 0, 100)

        calendar.setOnDateChangedListener(object : OnDateSelectedListener {
            override fun onDateSelected(widget: MaterialCalendarView, date: CalendarDay, selected: Boolean) {

                // 현재 선택된 날짜가 오늘인지 확인
                val isToday = date == CalendarDay.today()

                // 현재 날짜가 Map에 있는지 확인하고 값을 가져옴
                savedIndex = dateIndexMap[date]

                // 현재 dateCnt가 Map에 있는지 확인하고 값을 가져옴
                saveddateCnt = dateCntIndexMap[date]

                // 만약 저장된 인덱스 값이 없다면 새로운 날짜이므로 인덱스 값을 저장하고 로그에 출력
                if (savedIndex == null && saveddateCnt == null) {
                    if(isToday) {
                        savedIndex = index
                        dateIndexMap[date] = index
                        Log.d("날짜 저장", "$date 에는 $index 가 저장되었습니다.")
                        saveIndexToSharedPreferences()
                        saveDateIndexMapToSharedPreferences()
                        Log.d("date_currentIndex의 값은", "$date_currentIndex 입니다.")
                        saveddateCnt = dateCnt
                        dateCntIndexMap[date] = dateCnt
                        Log.d("날짜 저장", "$date 에는 $dateCnt 가 저장되었습니다.")
                        saveDateCntMapToSharedPreferences()
                    }else{
                        savedIndex = 100000000
                        dateIndexMap[date] = 100000000
                        Log.d("오늘이 아닌 날짜에 저장한 값", "$date 에는 $100000000 가 지정되었습니다.")
                        Log.d("date_currentIndex의 값은", "$date_currentIndex 입니다.")
                        saveddateCnt = 100000000
                        dateCntIndexMap[date] = 100000000
                    }
                }else {
                    // 이미 저장된 인덱스 값이 있다면 해당 날짜에 저장된 인덱스 값을 로그에 출력
                    Log.d("이미 날짜에 저장된 값이 있습니다.", "$date 에 저장된 값은 $savedIndex 입니다.")
                    Log.d("date_currentIndex의 값은", "$date_currentIndex 입니다.")
                    Log.d("이미 날짜에 저장된 dateCnt 값이 있습니다.", "$date 에 저장된 값은 $saveddateCnt 입니다.")
                }
            }
        })

        // 이전에 저장된 날짜가 있으면 해당 날짜에 데코레이터를 추가
        previouslySelectedDates?.let {
            calendar.addDecorator(EventDecorator(it))
        }

        val todayYear = Calendar.getInstance().get(Calendar.YEAR)
        val todayMonth = Calendar.getInstance().get(Calendar.MONTH)
        val (today_startDate, today_endDate) = getStartAndEndDatesForMonth(todayYear, todayMonth)

        //val dateTextView = findViewById<TextView>(R.id.dateTextView)
        //dateTextView.text = "$today_startDate ~ $today_endDate"

        calendar.setOnMonthChangedListener { widget, date ->
            restorecnt_flag_FromSharedPreferences()

            val year = date.year
            val month = date.month
            val (startDate, endDate) = getStartAndEndDatesForMonth(year, month)
            //val dateTextView = findViewById<TextView>(R.id.dateTextView)
            //dateTextView.text = "$startDate ~ $endDate"

            if(year-cal_currentYear == 0) {
                cnt_flag = (month - cal_currentMonth +1) + index_flag
                Log.d("날짜 변경으로 바뀐 cnt_flag의 값은1", "$cnt_flag 입니다.")
            }else if((year-cal_currentYear > 0 || year-cal_currentYear < 0)) {
                cnt_flag = (year - cal_currentYear) * 12 + (month - cal_currentMonth + 1) + index_flag
                Log.d("날짜 변경으로 바뀐 cnt_flag의 값은2", "$cnt_flag 입니다.")
            }

            Log.d("현재 index 값은 이거입니다 : ","$index")
            Log.d("index_flag의 값은", "$index_flag 입니다.")

            addChartData()
        }
    }

    fun getStartAndEndDatesForMonth(year: Int, month: Int): Pair<String, String> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        val dateFormat = SimpleDateFormat("MM.dd", Locale.getDefault())
        val startDate = dateFormat.format(calendar.time)
        val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        calendar.set(Calendar.DAY_OF_MONTH, maxDay)
        val endDate = dateFormat.format(calendar.time)
        return Pair(startDate, endDate)
    }

    private fun formatDate(date: Date): String {
        val calendar = Calendar.getInstance()
        calendar.time = date
        return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.MONTH)}-${calendar.get(Calendar.DAY_OF_MONTH)}"
    }

    private fun parseDate(dateString: String): Date? {
        return try {
            val parts = dateString.split("-")
            if (parts.size != 3) return null
            val year = parts[0].toInt()
            val month = parts[1].toInt() // Calendar의 월은 0부터 시작합니다.
            val day = parts[2].toInt()
            val calendar = Calendar.getInstance()
            calendar.set(year, month, day)
            calendar.time
        } catch (e: Exception) {
            null
        }
    }

    private fun showMonthYearPickerDialog() {
        val dialog = MonthYearPickerDialog(this)
        dialog.setListener { year, month ->
            val selectedDate = CalendarDay.from(year, month + 1, 1)

            var calendar: MaterialCalendarView = findViewById(R.id.exercise_measure_report_shoulder_calendar)
            calendar.setCurrentDate(selectedDate, true)
            // 데코레이터 새로고침이나 선택 시 필요한 UI 업데이트를 처리해야 할 수 있습니다.
        }
        dialog.show()
    }

    private fun showDateAndTimeDialog(selectedDate: CalendarDay) {
        val real_savedIndex = savedIndex ?: index
        if(real_savedIndex != 100000000) {
            val dialog = Dialog(this)
            dialog.setContentView(R.xml.date_click_2_second_dialog_shoulder)
            dialog.setCancelable(false)

            val exerciseDegreeMeasureDate =
                dialog.findViewById<TextView>(R.id.exercise_degree_measure_date)

            // 선택된 날짜를 exerciseDegreeMeasureDate TextView에 설정
            val selectedDateString =
                SimpleDateFormat("yyyy년 MM월 dd일", Locale.getDefault()).format(selectedDate.date)
            exerciseDegreeMeasureDate.text = selectedDateString

            var exercise_measure_report_shoulder_Button_1 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_1)
            var exercise_measure_report_shoulder_Button_2 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_2)
            var exercise_measure_report_shoulder_Button_3 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_3)
            var exercise_measure_report_shoulder_Button_4 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_4)
            var exercise_measure_report_shoulder_Button_5 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_5)
            var exercise_measure_report_shoulder_Button_6 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_6)
            var exercise_measure_report_shoulder_Button_7 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_7)
            var exercise_measure_report_shoulder_Button_8 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_8)
            var exercise_measure_report_shoulder_Button_9 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_9)
            var exercise_measure_report_shoulder_Button_10 =
                dialog.findViewById<TextView>(R.id.exercise_measure_report_shoulder_Button_10)
            //val currentTimeString = SimpleDateFormat("HH시 mm분", Locale.getDefault()).format(Calendar.getInstance().time)

            //date_flag = savedIndex - 1

            Log.d("savedIndex는 : ", "$savedIndex")


            if (real_savedIndex >= 0 && real_savedIndex < timeArray.size) {
                // ExerciseTimeData 객체 생성
                val exerciseDataList = mutableListOf<ExerciseTimeData>()

                for (i in 0 until 10) {
                    val time = timeArray[real_savedIndex][i]
                    val upData = Up_data_Array[real_savedIndex][i]
                    val downData = Down_data_Array[real_savedIndex][i]

                    exerciseDataList.add(ExerciseTimeData(time, upData, downData,))
                }

                // 정렬
                exerciseDataList.sortWith(Comparator { o1, o2 ->
                    if (o1.time.isEmpty() && o2.time.isNotEmpty()) {
                        1 // o1이 빈 문자열이면 o1을 가장 뒤로 이동
                    } else if (o1.time.isNotEmpty() && o2.time.isEmpty()) {
                        -1 // o2가 빈 문자열이면 o2를 가장 뒤로 이동
                    } else {
                        o1.time.compareTo(o2.time) // 일반적인 비교
                    }
                })

                // 정렬된 데이터로 다시 할당
                for (i in 0 until 10) {
                    timeArray[real_savedIndex][i] = exerciseDataList[i].time
                    Up_data_Array[real_savedIndex][i] = exerciseDataList[i].motion
                    Down_data_Array[real_savedIndex][i] = exerciseDataList[i].mode
                    saveArrayToSharedPreferences()
                    saveArrayToSharedPreferences_Up()
                    saveArrayToSharedPreferences_Down()
                }

                val sortedArray_0 = timeArray[real_savedIndex][0]

                Log.d("sortedArray[0]는","$sortedArray_0")

                val sortedArray_1 = timeArray[real_savedIndex][1]

                Log.d("sortedArray[1]는","$sortedArray_1")

                val sortedArray_2 = timeArray[real_savedIndex][2]

                Log.d("sortedArray[2]는","$sortedArray_2")

                val sortedArray_3 = timeArray[real_savedIndex][3]

                Log.d("sortedArray[3]는","$sortedArray_3")

                val sortedArray_4 = timeArray[real_savedIndex][4]

                Log.d("sortedArray[4]는","$sortedArray_4")

                val sortedArray_5 = timeArray[real_savedIndex][5]

                Log.d("sortedArray[5]는","$sortedArray_5")

                val sortedArray_6 = timeArray[real_savedIndex][6]

                Log.d("sortedArray[6]는","$sortedArray_6")

                val sortedArray_7 = timeArray[real_savedIndex][7]

                Log.d("sortedArray[7]는","$sortedArray_7")

                val sortedArray_8 = timeArray[real_savedIndex][8]

                Log.d("sortedArray[8]는","$sortedArray_8")

                val sortedArray_9 = timeArray[real_savedIndex][9]

                Log.d("sortedArray[9]는","$sortedArray_9")

                exercise_measure_report_shoulder_Button_1.text = sortedArray_0
                exercise_measure_report_shoulder_Button_2.text = sortedArray_1
                exercise_measure_report_shoulder_Button_3.text = sortedArray_2
                exercise_measure_report_shoulder_Button_4.text = sortedArray_3
                exercise_measure_report_shoulder_Button_5.text = sortedArray_4
                exercise_measure_report_shoulder_Button_6.text = sortedArray_5
                exercise_measure_report_shoulder_Button_7.text = sortedArray_6
                exercise_measure_report_shoulder_Button_8.text = sortedArray_7
                exercise_measure_report_shoulder_Button_9.text = sortedArray_8
                exercise_measure_report_shoulder_Button_10.text = sortedArray_9

            }

            exercise_measure_report_shoulder_Button_1.setOnClickListener {

                if (timeArray[real_savedIndex][0] != "") {
                    dialog.dismiss()

                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_1.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][0]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][0]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {

                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][0] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][0] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][0] = ""

                            // dateCnt -1감소
                            //dateCnt -= 1
                            //save_dateCnt_ToSharedPreferences()// dateCnt 저장하는 부분

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 0

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            if(timeArray[real_savedIndex][0] == "" && timeArray[real_savedIndex][1] == "") {
                                val sharedPreferencesKey5 = "selected_dates"
                                val previouslySelectedDatesString = sharedPreferences5.getString(sharedPreferencesKey5, null)
                                val previouslySelectedDates = previouslySelectedDatesString?.split(",")?.map { dateString ->
                                    CalendarDay.from(parseDate(dateString))
                                }?.toHashSet()


                                val selectedDates = previouslySelectedDates ?: hashSetOf()
                                selectedDates.remove(selectedDate)

                                val datesString =
                                    selectedDates.joinToString(",") { formatDate(it.date) }
                                sharedPreferences5.edit()
                                    .putString(sharedPreferencesKey5, datesString)
                                    .apply()

                                for(t in timeArray.indices){
                                    if(timeArray[t][0] == ""){
                                        // SharedPreferences에 저장된 데이터 제거
                                        sharedPreferences5.edit().remove(SELECTED_DATE_KEY).apply()
                                    }
                                }

                                // 그래프 밑 날짜(일수) 데이터 삭제( 그달의 날짜 데이터 삭제 )
                                dateArray[cnt_flag][saveddateCnt!!] = ""

                                saveDateArrayToSharedPreferences()

                                finish()
                                val intent_5 = Intent(this, MainActivity5::class.java)
                                startActivity(intent_5)
                            }

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_2.setOnClickListener {
                if (timeArray[real_savedIndex][1] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_2.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][1]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][1]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][1] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][1] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][1] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 1

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_3.setOnClickListener {
                if (timeArray[real_savedIndex][2] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_3.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][2]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][2]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][2] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][2] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][2] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 2

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_4.setOnClickListener {
                if (timeArray[real_savedIndex][3] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_4.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][3]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][3]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][3] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][3] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][3] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 3

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_5.setOnClickListener {
                if (timeArray[real_savedIndex][4] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_5.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][4]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][4]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][4] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][4] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][4] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 4

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_6.setOnClickListener {
                if (timeArray[real_savedIndex][5] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_6.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][5]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][5]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][5] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][5] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][5] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 5

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_7.setOnClickListener {
                if (timeArray[real_savedIndex][6] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_7.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][6]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][6]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][6] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][6] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][6] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 6

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_8.setOnClickListener {
                if (timeArray[real_savedIndex][7] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_8.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][7]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][7]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][7] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][7] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][7] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 7

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_9.setOnClickListener {
                if (timeArray[real_savedIndex][8] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_9.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][8]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][8]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][8] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][8] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][8] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 8

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            exercise_measure_report_shoulder_Button_10.setOnClickListener {
                if (timeArray[real_savedIndex][9] != "") {
                    dialog.dismiss()
                    // 예를 들어, 다른 팝업을 생성하고 표시하는 코드입니다.
                    val anotherDialog_shoulder = Dialog(this)
                    anotherDialog_shoulder.setContentView(R.xml.another_popup_shoulder)
                    anotherDialog_shoulder.setCancelable(false)

                    val another_exercise_degree_measure_date =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_date)
                    val another_exercise_degree_measure_time =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.another_exercise_degree_measure_time)

                    another_exercise_degree_measure_date.text = selectedDateString
                    another_exercise_degree_measure_time.text =
                        exercise_measure_report_shoulder_Button_10.text

                    // 새 팝업을 표시합니다.
                    anotherDialog_shoulder.show()

                    val measure_up_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_up_degree_data)

                    val measure_down_degree_data =
                        anotherDialog_shoulder.findViewById<TextView>(R.id.measure_down_degree_data)

                    if (real_savedIndex >= 0 && real_savedIndex < Up_data_Array.size) {
                        measure_up_degree_data.text = Up_data_Array[real_savedIndex][9]
                    }

                    if (real_savedIndex >= 0 && real_savedIndex < Down_data_Array.size) {
                        measure_down_degree_data.text = Down_data_Array[real_savedIndex][9]
                    }

                    val another_yesButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_yesButton)
                    another_yesButton.setOnClickListener {
                        anotherDialog_shoulder.dismiss()
                    }

                    val another_deleteButton =
                        anotherDialog_shoulder.findViewById<Button>(R.id.another_deleteButton)
                    another_deleteButton.setOnClickListener {
                        // 여기서 다이얼로그 표시 로직을 수행
                        val dialog = Dialog(this)
                        dialog.setContentView(R.xml.measure_degree_data_delete_dialog) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                        dialog.setCancelable(false)

                        Log.d("real_savedIndex는 : ", "$real_savedIndex")

                        // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                        val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                        // 삭제 버튼 클릭 이벤트 설정
                        yesButton.setOnClickListener {
                            anotherDialog_shoulder.dismiss()
                            dialog.dismiss()

                            // timeArray에서 값을 초기화
                            timeArray[real_savedIndex][9] = ""

                            // 상한각 값 초기화
                            Up_data_Array[real_savedIndex][9] = ""

                            // 하한각 값 초기화
                            Down_data_Array[real_savedIndex][9] = ""

                            saveArrayToSharedPreferences()
                            saveArrayToSharedPreferences_Up()
                            saveArrayToSharedPreferences_Down()

                            // currentIndex 갱신
                            currentIndex = 9

                            saveCurrentIndexToSharedPreferences()

                            Toast.makeText(this, "데이터를 삭제하였습니다.", Toast.LENGTH_SHORT).show()

                            addChartData()
                        }

                        val noButton = dialog.findViewById<Button>(R.id.noButton)
                        // 아니요 버튼 클릭 이벤트 설정
                        noButton.setOnClickListener {
                            dialog.dismiss()
                        }

                        dialog.show()
                    }
                }
            }

            val noButton = dialog.findViewById<Button>(R.id.noButton)
            noButton.setOnClickListener {
                dialog.dismiss()
            }

            dialog.show()
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        ev?.let { gestureDetector.onTouchEvent(it) }
        return super.dispatchTouchEvent(ev)
    }

    // 배열을 SharedPreferences에 저장하는 함수
    private fun saveArrayToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()

        val jsonArray = JSONArray()
        for (i in 0..index) {
            val innerArray = JSONArray()
            for (j in timeArray[i].indices) {
                innerArray.put(timeArray[i][j])
            }
            jsonArray.put(innerArray)
        }

        editor.putString("timeArray", jsonArray.toString())
        editor.apply()
    }

    // 상한각 배열을 SharedPreferences에 저장하는 함수
    private fun saveArrayToSharedPreferences_Up() {
        val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()

        val jsonArray = JSONArray()
        for (i in 0..index) {
            val innerArray = JSONArray()
            for (j in Up_data_Array[i].indices) {
                innerArray.put(Up_data_Array[i][j])
            }
            jsonArray.put(innerArray)
        }

        editor.putString("Up_data_Array", jsonArray.toString())
        editor.apply()
    }

    // 하한각 배열을 SharedPreferences에 저장하는 함수
    private fun saveArrayToSharedPreferences_Down() {
        val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()

        val jsonArray = JSONArray()
        for (i in 0..index) {
            val innerArray = JSONArray()
            for (j in Down_data_Array[i].indices) {
                innerArray.put(Down_data_Array[i][j])
            }
            jsonArray.put(innerArray)
        }

        editor.putString("Down_data_Array", jsonArray.toString())
        editor.apply()
    }

    // index_Array 배열을 SharedPreferences에 저장하는 함수
    private fun saveArrayToSharedPreferences_index_Array() {
        val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()

        // index_Array가 null이면 초기화
        if (index_Array == null) {
            index_Array = mutableListOf()
        }

        val jsonArray = JSONArray()
        for (i in index_Array!!.indices) {
            jsonArray.put(index_Array!![i])
        }

        editor.putString("index_Array", jsonArray.toString())
        editor.apply()
    }


    // SharedPreferences에서 배열 데이터를 복원하는 함수
    private fun restoreArrayFromSharedPreferences() {
            val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)

            val defaultValue = JSONArray().toString()
            val jsonArrayString = sharedPreferences5.getString("timeArray", defaultValue)
            val jsonArray = JSONArray(jsonArrayString)

            for (i in 0..index) {
                val innerArray = jsonArray.optJSONArray(i)
                if (innerArray != null) {
                    for (j in 0 until innerArray.length()) {
                        timeArray[i][j] = innerArray.optString(j, "")
                    }
                }
            }
    }

    // SharedPreferences에서 상한각 배열 데이터를 복원하는 함수
    private fun restoreArrayFromSharedPreferences_Up() {
            val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)

            val defaultValue = JSONArray().toString()
            val jsonArrayString = sharedPreferences5.getString("Up_data_Array", defaultValue)
            val jsonArray = JSONArray(jsonArrayString)

            for (i in 0..index) {
                val innerArray = jsonArray.optJSONArray(i)
                if (innerArray != null) {
                    for (j in 0 until innerArray.length()) {
                        Up_data_Array[i][j] = innerArray.optString(j, "")
                    }
                }
            }
    }

    // SharedPreferences에서 하한각 배열 데이터를 복원하는 함수
    private fun restoreArrayFromSharedPreferences_Down() {
        val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)

        val defaultValue = JSONArray().toString()
        val jsonArrayString = sharedPreferences5.getString("Down_data_Array", defaultValue)
        val jsonArray = JSONArray(jsonArrayString)

        for (i in 0..index) {
            val innerArray = jsonArray.optJSONArray(i)
            if (innerArray != null) {
                for (j in 0 until innerArray.length()) {
                    Down_data_Array[i][j] = innerArray.optString(j, "")
                }
            }
        }
    }

    private fun restoreArrayFromSharedPreferences_index_Array() {
        val sharedPreferences5 = getSharedPreferences("MyArrayPrefs", MODE_PRIVATE)
        val jsonString = sharedPreferences5.getString("index_Array", "")

        if (jsonString.isNullOrEmpty()) return

        val jsonArray = JSONArray(jsonString)

        // index_Array의 크기를 조정하고 값 설정
        if (index_Array.isEmpty() || jsonArray.length() > index_Array.size) {
            // index_Array 크기를 jsonArray에 맞게 조정
            index_Array.clear()
            for (i in 0 until jsonArray.length()) {
                index_Array.add(0) // 초기값 0으로 설정
            }
        }

        for (i in 0 until jsonArray.length()) {
            val indexValue = jsonArray.getInt(i)
            index_Array[i] = indexValue
        }
    }

    private fun saveDateArrayToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyDateArrayPrefs5", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()

        val jsonArray = JSONArray()
        for (i in 0..index) {
            val innerArray = JSONArray()
            for (j in dateArray[i].indices) {
                innerArray.put(dateArray[i][j])
            }
            jsonArray.put(innerArray)
        }

        editor.putString("dateArray5", jsonArray.toString())
        editor.apply()
    }

    private fun loadDateArrayFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyDateArrayPrefs5", MODE_PRIVATE)

        val defaultValue = JSONArray().toString()
        val jsonArrayString = sharedPreferences5.getString("dateArray5", defaultValue)
        val jsonArray = JSONArray(jsonArrayString)

        for (i in 0..index) {
            val innerArray = jsonArray.optJSONArray(i)
            if (innerArray != null) {
                for (j in 0 until innerArray.length()) {
                    dateArray[i][j] = innerArray.optString(j, "")
                }
            }
        }
    }

    // currentIndex 값을 SharedPreferences에 저장하는 함수
    private fun saveCurrentIndexToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("currentIndex", currentIndex)
        editor.apply()
    }

    // SharedPreferences에서 currentIndex 값을 복원하는 함수
    private fun restoreCurrentIndexFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyPrefs", MODE_PRIVATE)
        currentIndex = sharedPreferences5.getInt("currentIndex", 0)
    }

    // dateIndexMap을 SharedPreferences에 저장하는 함수
    private fun saveDateIndexMapToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyDateIndexMapPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()

        val jsonArray = JSONArray()
        dateIndexMap.forEach { (key, value) ->
            val jsonObject = JSONObject()
            jsonObject.put("date", formatDate(key.date))
            jsonObject.put("index", value)
            jsonArray.put(jsonObject)
        }

        editor.putString("dateIndexMap", jsonArray.toString())
        editor.apply()
    }

    // SharedPreferences에서 dateIndexMap 값을 복원하는 함수
    private fun restoreDateIndexMapFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyDateIndexMapPrefs", MODE_PRIVATE)
        val jsonString = sharedPreferences5.getString("dateIndexMap", "")

        if (jsonString.isNullOrEmpty()) return

        val jsonArray = JSONArray(jsonString)
        for (i in 0 until jsonArray.length()) {
            val jsonObject = jsonArray.getJSONObject(i)
            val dateStr = jsonObject.getString("date")
            val index = jsonObject.getInt("index")

            val date = CalendarDay.from(parseDate(dateStr))
            dateIndexMap[date] = index
        }
    }

    private fun clearDateIndexMap() {
        dateIndexMap.clear()
        saveDateIndexMapToSharedPreferences()
        Log.d("dateIndexMap 초기화", "dateIndexMap이 초기화되었습니다.")
    }

    // dateCntMap을 SharedPreferences에 저장하는 함수
    private fun saveDateCntMapToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyDateCntMapPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()

        val jsonArray = JSONArray()
        dateCntIndexMap.forEach { (key, value) ->
            val jsonObject = JSONObject()
            jsonObject.put("date", formatDate(key.date))
            jsonObject.put("index", value)
            jsonArray.put(jsonObject)
        }

        editor.putString("dateCntIndexMap", jsonArray.toString())
        editor.apply()
    }

    // SharedPreferences에서 dateCntMap 값을 복원하는 함수
    private fun restoreDateCntMapFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyDateCntMapPrefs", MODE_PRIVATE)
        val jsonString = sharedPreferences5.getString("dateCntIndexMap", "")

        if (jsonString.isNullOrEmpty()) return

        val jsonArray = JSONArray(jsonString)
        for (i in 0 until jsonArray.length()) {
            val jsonObject = jsonArray.getJSONObject(i)
            val dateStr = jsonObject.getString("date")
            val index = jsonObject.getInt("index")

            val date = CalendarDay.from(parseDate(dateStr))
            dateCntIndexMap[date] = index
        }
    }

    private fun clearDateCntMap() {
        dateCntIndexMap.clear()
        saveDateCntMapToSharedPreferences()
        Log.d("dateCntIndexMap 초기화", "dateCntIndexMap 초기화되었습니다.")
    }

    private fun savecnt_flag_ToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("Mycnt_flag_Prefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("cnt_flag", cnt_flag)
        editor.apply()
    }

    private fun restorecnt_flag_FromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("Mycnt_flag_Prefs", MODE_PRIVATE)
        cnt_flag = sharedPreferences5.getInt("cnt_flag", 0)
        Log.d("복원된 cnt_flag 값", "cnt_flag: $cnt_flag")
    }

    private fun saveIndex_flag_ToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyIndex_Flag_Prefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("index_flag", index_flag)
        editor.apply()
    }

    private fun restoreIndex_flag_FromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyIndex_Flag_Prefs", MODE_PRIVATE)
        index_flag = sharedPreferences5.getInt("index_flag", 0)
        Log.d("복원된 index_flag 값", "index_flag: $index_flag")
    }

    private fun saveIndexToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyIndexPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("index", index)
        editor.apply()
    }

    private fun restoreIndexFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyIndexPrefs", MODE_PRIVATE)
        index = sharedPreferences5.getInt("index", 0)
        Log.d("복원된 index 값", "index: $index")
    }

    // date_currentIndex 값을 SharedPreferences에 저장하는 함수
    private fun saveDateCurrentIndexToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("date_currentIndex", date_currentIndex)
        editor.apply()
    }

    // SharedPreferences에서 date_currentIndex 값을 복원하는 함수
    private fun restoreDateCurrentIndexFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyPrefs", MODE_PRIVATE)
        date_currentIndex = sharedPreferences5.getInt("date_currentIndex", 0)
    }

    // 현재 날짜를 SharedPreferences에 저장하는 함수
    private fun saveCurrentDateToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MyPrefs", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        editor.putString("current_date", currentDate)
        editor.apply()
    }

    // SharedPreferences에서 저장된 날짜를 가져오는 함수
    private fun getSavedDateFromSharedPreferences(): String? {
        val sharedPreferences5 = getSharedPreferences("MyPrefs", MODE_PRIVATE)
        return sharedPreferences5.getString("current_date", null)
    }

    // 측정 상한각 저장
    private fun saveUpperToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("UpperDegree", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("real_upper_limit_angle", real_upper_limit_angle)
        editor.apply()
    }

    // 저장된 측정 상한각 불러오기
    private fun restoreUpperFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("UpperDegree", MODE_PRIVATE)
        save_upper_limit_angle = sharedPreferences5.getInt("real_upper_limit_angle", 0)
        Log.d("복원된 save_upper_limit_angle 값", "save_upper_limit_angle: $save_upper_limit_angle")
    }

    // 측정 하한각 저장
    private fun saveLowerToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("LowerDegree", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("real_lower_limit_angle", real_lower_limit_angle)
        editor.apply()
    }

    // 저장된 측정 하한각 불러오기
    private fun restoreLowerFromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("LowerDegree", MODE_PRIVATE)
        save_lower_limit_angle = sharedPreferences5.getInt("real_lower_limit_angle", 0)
        Log.d("복원된 save_lower_limit_angle 값", "save_lower_limit_angle: $save_lower_limit_angle")
    }

    private fun save_dateCnt_ToSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MydateCnt_Prefs5", MODE_PRIVATE)
        val editor = sharedPreferences5.edit()
        editor.putInt("dateCnt5", dateCnt)
        editor.apply()
        Log.d("저장된 dateCnt 값", "dateCnt: $dateCnt")
    }

    private fun restore_dateCnt_FromSharedPreferences() {
        val sharedPreferences5 = getSharedPreferences("MydateCnt_Prefs5", MODE_PRIVATE)
        dateCnt = sharedPreferences5.getInt("dateCnt5", 0)
        Log.d("복원된 dateCnt 값", "dateCnt: $dateCnt")
    }

    private fun addChartData() {
        // 이전에 그려진 데이터 삭제
        lineChartBlue.clear()

        // 현재 날짜의 월을 가져옵니다.
        val currentDate = Calendar.getInstance()
        val currentMonth = currentDate.get(Calendar.MONTH) + 1 // Calendar.MONTH는 0부터 시작하므로 +1을 해줍니다.

        // 여기에 실제 데이터를 추가하세요.
        val entriesBlue = mutableListOf<Entry>()
        val entriesRed = mutableListOf<Entry>()

        var upDataFloat: Float
        var upDataFlag: Float

        // X 축 설정
        val xAxis = lineChartBlue.xAxis

        val dateLabels = mutableSetOf<String>() // 중복을 방지하기 위해 Set 사용

        // Up_data_Array에 대한 평균
        if (cnt_flag == 0) {
            if (timeArray[index][0] == "" && timeArray[index][1] == "") {
                var validIndex = 0
                var dataCnt_Fg = 0
                for (i in 0 until index_Array[cnt_flag] + 1) {
                    upDataFloat = 0.0F
                    upDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Up_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val upDataArray = value.toFloat()
                                    upDataFloat += upDataArray
                                    upDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && upDataFlag > 0) {
                        upDataFloat /= upDataFlag
                        entriesBlue.add(Entry(validIndex.toFloat(), upDataFloat))
                        validIndex++
                    }
                    for(cnt in 0 until 31){
                        if(dateArray[cnt_flag][cnt] != "") {
                            dateLabels.add(dateArray[cnt_flag][cnt])
                        }
                        else if(dateArray[cnt_flag][cnt] == ""){
                            Log.d("dateArray[cnt_flag][cnt]값이","${dateArray[cnt_flag][cnt]}값이 빈칸 이다.")
                        }
                    }
                    dateLabels.addAll(dateLabels) // Set을 다시 List로 변환
                }
            } else {
                var validIndex = 0
                var dataCnt_Fg = 0
                for (i in 0 until index_Array[cnt_flag] + 1) {
                    upDataFloat = 0.0F
                    upDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Up_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val upDataArray = value.toFloat()
                                    upDataFloat += upDataArray
                                    upDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && upDataFlag > 0) {
                        upDataFloat /= upDataFlag
                        entriesBlue.add(Entry(validIndex.toFloat(), upDataFloat))
                        validIndex++
                    }
                    for(cnt in 0 until 31){
                        if(dateArray[cnt_flag][cnt] != "") {
                            dateLabels.add(dateArray[cnt_flag][cnt])
                        }
                        else if(dateArray[cnt_flag][cnt] == ""){
                            Log.d("dateArray[cnt_flag][cnt]값이","${dateArray[cnt_flag][cnt]}값이 빈칸 이다.")
                        }
                    }
                    dateLabels.addAll(dateLabels) // Set을 다시 List로 변환
                }
            }
        } else if (cnt_flag != 0 && cnt_flag >= 0) {
            if (timeArray[index][0] == "" && timeArray[index][1] == "") {
                var validIndex = 0
                var dataCnt_Fg = 0
                for (i in index_Array[cnt_flag - 1] + 1 until index_Array[cnt_flag] + 1) {
                    upDataFloat = 0.0F
                    upDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Up_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val upDataArray = value.toFloat()
                                    upDataFloat += upDataArray
                                    upDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && upDataFlag > 0) {
                        upDataFloat /= upDataFlag
                        entriesBlue.add(Entry(validIndex.toFloat(), upDataFloat))
                        validIndex++
                    }
                    for(cnt in 0 until 31){
                        if(dateArray[cnt_flag][cnt] != "") {
                            dateLabels.add(dateArray[cnt_flag][cnt])
                        }
                        else if(dateArray[cnt_flag][cnt] == ""){
                            Log.d("dateArray[cnt_flag][cnt]값이","${dateArray[cnt_flag][cnt]}값이 빈칸 이다.")
                        }
                    }
                    dateLabels.addAll(dateLabels) // Set을 다시 List로 변환
                }
            } else {
                var validIndex = 0
                var dataCnt_Fg = 0
                for (i in index_Array[cnt_flag - 1] + 1 until index_Array[cnt_flag] + 1) {
                    upDataFloat = 0.0F
                    upDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Up_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val upDataArray = value.toFloat()
                                    upDataFloat += upDataArray
                                    upDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && upDataFlag > 0) {
                        upDataFloat /= upDataFlag
                        entriesBlue.add(Entry(validIndex.toFloat(), upDataFloat))
                        validIndex++
                    }
                    for(cnt in 0 until 31){
                        if(dateArray[cnt_flag][cnt] != "") {
                            dateLabels.add(dateArray[cnt_flag][cnt])
                        }
                        else if(dateArray[cnt_flag][cnt] == ""){
                            Log.d("dateArray[cnt_flag][cnt]값이","${dateArray[cnt_flag][cnt]}값이 빈칸 이다.")
                        }
                    }
                    dateLabels.addAll(dateLabels) // Set을 다시 List로 변환
                }
            }
        }

        var downDataFloat: Float
        var downDataFlag: Float

        // Down_data_Array에 대한 평균
        if (cnt_flag == 0) {
            if (timeArray[index][0] == "" && timeArray[index][1] == "") {
                var validIndex = 0
                for (i in 0 until index_Array[cnt_flag] + 1) {
                    downDataFloat = 0.0F
                    downDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Down_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val downDataArray = value.toFloat()
                                    downDataFloat += downDataArray
                                    downDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && downDataFlag > 0) {
                        downDataFloat /= downDataFlag
                        entriesRed.add(Entry(validIndex.toFloat(), downDataFloat))
                        Log.d("downDataFloat는", "$downDataFloat")
                        validIndex++
                    }
                }
            } else {
                var validIndex = 0
                for (i in 0 until index_Array[cnt_flag] + 1) {
                    downDataFloat = 0.0F
                    downDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Down_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val downDataArray = value.toFloat()
                                    downDataFloat += downDataArray
                                    downDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && downDataFlag > 0) {
                        downDataFloat /= downDataFlag
                        entriesRed.add(Entry(validIndex.toFloat(), downDataFloat))
                        Log.d("downDataFloat는", "$downDataFloat")
                        validIndex++
                    }
                }
            }
        } else if (cnt_flag != 0 && cnt_flag >= 0) {
            if (timeArray[index][0] == "" && timeArray[index][1] == "") {
                var validIndex = 0
                for (i in index_Array[cnt_flag - 1] + 1 until index_Array[cnt_flag] + 1) {
                    downDataFloat = 0.0F
                    downDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Down_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val downDataArray = value.toFloat()
                                    downDataFloat += downDataArray
                                    downDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && downDataFlag > 0) {
                        downDataFloat /= downDataFlag
                        entriesRed.add(Entry(validIndex.toFloat(), downDataFloat))
                        Log.d("downDataFloat는", "$downDataFloat")
                        validIndex++
                    }
                }
            } else {
                var validIndex = 0
                for (i in index_Array[cnt_flag - 1] + 1 until index_Array[cnt_flag] + 1) {
                    downDataFloat = 0.0F
                    downDataFlag = 0.0F
                    var isValidData = false
                    for (k in 0 until 10) {
                        Down_data_Array[i][k]?.let { value ->
                            if (value.isNotEmpty()) {
                                try {
                                    val downDataArray = value.toFloat()
                                    downDataFloat += downDataArray
                                    downDataFlag++
                                    isValidData = true
                                } catch (e: NumberFormatException) {
                                    Log.e("Error", "Invalid float value: $value")
                                }
                            }
                        }
                    }
                    if (isValidData && downDataFlag > 0) {
                        downDataFloat /= downDataFlag
                        entriesRed.add(Entry(validIndex.toFloat(), downDataFloat))
                        Log.d("downDataFloat는", "$downDataFloat")
                        validIndex++
                    }
                }
            }
        }

        // 데이터셋 생성
        val dataSetBlue = LineDataSet(entriesBlue, "측정 상한각")
        val dataSetRed = LineDataSet(entriesRed, "측정 하한각")

        // 데이터 포인트의 숫자 표시 비활성화
        dataSetBlue.setDrawValues(false)
        dataSetRed.setDrawValues(false)

        // ValueFormatter 설정
        dataSetBlue.valueFormatter = MyValueFormatter()
        dataSetRed.valueFormatter = MyValueFormatter()

        // 꺾은선 그래프 스타일 설정
        dataSetBlue.color = getColor(R.color.up_degree_graph_color)
        dataSetBlue.lineWidth = 2f // 두께 설정
        //dataSetBlue.valueTextSize = 5f // 데이터 숫자 크기 설정
        //dataSetBlue.valueTypeface = Typeface.DEFAULT_BOLD // 데이터 숫자를 진하게 설정
        dataSetBlue.setCircleColor(getColor(R.color.up_degree_graph_color)) // 데이터 포인트에 찍히는 점의 색 설정
        dataSetBlue.setCircleRadius(4f) // 데이터 포인트에 찍히는 점의 크기 설정
        dataSetBlue.mode = LineDataSet.Mode.LINEAR // 선 그래프 모드 설정

        dataSetRed.color = getColor(R.color.down_degree_graph_color)
        dataSetRed.lineWidth = 2f // 두께 설정
        //dataSetRed.valueTextSize = 5f // 데이터 숫자 크기 설정
        //dataSetRed.valueTypeface = Typeface.DEFAULT_BOLD // 데이터 숫자를 진하게 설정
        dataSetRed.setCircleColor(getColor(R.color.down_degree_graph_color)) // 데이터 포인트에 찍히는 점의 색 설정
        dataSetRed.setCircleRadius(4f) // 데이터 포인트에 찍히는 점의 크기 설정
        dataSetRed.mode = LineDataSet.Mode.LINEAR // 선 그래프 모드 설정

        // 라인차트에 데이터셋 설정
        val lineData = LineData(dataSetBlue, dataSetRed)

        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.granularity = 1f
        xAxis.setDrawLabels(true) // X축 라벨 표시
        xAxis.textSize = 10f
        xAxis.typeface = Typeface.DEFAULT_BOLD
        lineChartBlue.xAxis.setDrawLabels(true)

        xAxis.valueFormatter = IndexAxisValueFormatter(dateLabels)

        // X 축 간격 조정 - 이 부분을 BarChart 객체에서 설정
        lineChartBlue.xAxis.granularity = 1f // X 축 간격을 1로 설정 (기본 값)

        // Description Label 제거
        lineChartBlue.description.isEnabled = false

        // X 축 숫자 숨기기
        //lineChartBlue.xAxis.setDrawLabels(false)

        // Y 축 스타일 설정
        val yAxisLeft = lineChartBlue.axisLeft
        yAxisLeft.textSize = 10f // 숫자 크기 설정
        yAxisLeft.typeface = Typeface.DEFAULT_BOLD // 진하게 설정
        yAxisLeft.axisMinimum = 20f
        yAxisLeft.axisMaximum = 180f

        // 오른쪽 Y 축 제거
        lineChartBlue.axisRight.isEnabled = false

        // 차트에 데이터 설정
        lineChartBlue.data = lineData

        // 터치 이벤트 비활성화
        lineChartBlue.setTouchEnabled(false)

        // 차트 갱신
        lineChartBlue.invalidate()

        // 범례 설정
        val legend = lineChartBlue.legend
        legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        legend.horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
        legend.orientation = Legend.LegendOrientation.HORIZONTAL
        legend.setDrawInside(false)
        legend.textSize = 12f
    }

    /*override fun onPause() {
        Log.d("onPause","")
        super.onPause()
        saveCurrentDateToSharedPreferences() // Activity가 Pause되거나 Stop될 때 현재 날짜 저장
        finish()
    }*/

    override fun onDestroy() {
        Log.d("onDestroy","")
        super.onDestroy()
        // BroadcastReceiver 등록 해제
        unregisterReceiver(Exer_Report_Receiver)
        // BroadcastReceiver 등록 해제
        unregisterReceiver(dataErrorReceiver)
        // 액티비티가 종료될 때 타이머 중지
        timer.cancel()
    }

    // 뒤로가기 버튼 이벤트 핸들러
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        //뒤로가기 버튼을 눌렀을 때 처리
        if (keyCode === KeyEvent.KEYCODE_BACK) {
            // BroadcastReceiver 등록 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            finish()
            // intent를 활용해서 액티비티 이동하기 및 소리 출력 여부 변수 값 다른 액티비티로 이동
            val intent = Intent(this, MainActivity2::class.java)
            startActivity(intent)
        }
        return super.onKeyDown(keyCode, event)
    }
}