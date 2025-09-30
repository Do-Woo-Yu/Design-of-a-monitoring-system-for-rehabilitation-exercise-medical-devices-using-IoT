package com.example.artus_changmyung

import android.app.Dialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.prolificinteractive.materialcalendarview.CalendarDay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// 홈 화면===================================================================================================================

class MainActivity2 : ComponentActivity() {
    // Exer_Report_Cnt = 0( 어깨 ), Exer_Report_Cnt = 1( 팔꿈치 ), Exer_Report_Cnt = 2( 무릎 ), Exer_Report_Cnt = 4( 손목 ), Exer_Report_Cnt = 8( 발목 )
    private var Exer_Report_Cnt = 0


    var last_motion : Int = 0
    var last_upperAngle : Int = 0
    var last_lowerAngle : Int = 0
    var last_exercTimeAndExercNum : Int = 0
    var last_remainTimeAndCnt : Int = 0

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

        val real_saved_Date = getSavedDateFromSharedPreferences()
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        last_motion = bleData.motion.toInt()
        last_upperAngle  = bleData.upper_angle.toInt() - 50
        last_lowerAngle  = bleData.lower_angle.toInt() - 70
        /*if(bleData.upper_angle.toInt() > 180) { // 하한각 조정
            last_upperAngle  = bleData.upper_angle.toInt()-256
        }else{
            last_upperAngle  = bleData.upper_angle.toInt()
        }
        if(bleData.lower_angle.toInt() > 180) { // 하한각 조정
            last_lowerAngle  = bleData.lower_angle.toInt()-256
        }else{
            last_lowerAngle  = bleData.lower_angle.toInt()
        }*/
        last_exercTimeAndExercNum = bleData.exerc_time_and_exercnum.toInt()

        last_remainTimeAndCnt = bleData.remain_time_and_cnt.toInt()

        if(last_upperAngle != 0) {
            if (last_motion == 0) { // 팔꿈치 운동
                last_exercise_information_text_data.text = "팔꿈치"
            } else if (last_motion == 1) { // 어깨 운동
                last_exercise_information_text_data.text = "어깨"
            } else if (last_motion == 2) { // 무릎 운동
                last_exercise_information_text_data.text = "무릎"
            } else if (last_motion == 4) { // 손목 운동
                last_exercise_information_text_data.text = "손목"
            } else if (last_motion == 8) { // 발목 운동
                last_exercise_information_text_data.text = "발목"
            }

            exercise_degree_data_low.text = last_lowerAngle.toString()
            progressBar1.progress = last_lowerAngle + 70
            progressBar1.secondaryProgress = last_upperAngle + 50

            exercise_degree_data_high.text = last_upperAngle.toString()

            if ((last_exercTimeAndExercNum and 0x80) == 0x80) { // 운동 횟수
                exercise_time_text.text = "진행 중인 운동 횟수"

                val last_remainCnt = last_remainTimeAndCnt and 0x7F // 진행중인 운동 횟수
                exercise_time_data.text = last_remainCnt.toString()

                exercise_time_icon.text = "회"
                time_progress_bar_min.text = "0회"

                val last_ExercNum = last_exercTimeAndExercNum and 0x7F // 전체 운동 횟수
                time_progress_bar_max.text = "${last_ExercNum}회"

                progressBar2.progress = 0
                progressBar2.secondaryProgress = last_remainCnt
                progressBar2.max = last_ExercNum
            } else { // 운동 시간
                exercise_time_text.text = "남은 운동 시간"

                exercise_time_data.text = "$last_remainTimeAndCnt" // 진행중인 운동 시간

                exercise_time_data.text = last_remainTimeAndCnt.toString()
                exercise_time_icon.text = "분"
                time_progress_bar_min.text = "0분"
                time_progress_bar_max.text = "${last_exercTimeAndExercNum}분" // 전체 운동 시간

                progressBar2.progress = 0
                progressBar2.secondaryProgress = last_remainTimeAndCnt
                progressBar2.max = last_exercTimeAndExercNum
            }
        }

        if(bleData.velocity_mode.toInt() != 0) {
            // 현재 날짜 저장
            saveCurrentDateToSharedPreferences() // 새로운 현재 날짜 저장
            // 데이터 저장
            editor.putInt("last_motion", bleData.motion.toInt())
            editor.putInt("last_upperAngle", bleData.upper_angle.toInt()-50)
            editor.putInt("last_lowerAngle", bleData.lower_angle.toInt()-70)
            /*if(bleData.upper_angle.toInt() > 180) { // 하한각 조정
                editor.putInt("last_upperAngle", bleData.upper_angle.toInt()-256)
            }else{
                editor.putInt("last_upperAngle", bleData.upper_angle.toInt())
            }*/
            /*if(bleData.lower_angle.toInt() > 180) { // 하한각 조정
                editor.putInt("last_lowerAngle", bleData.lower_angle.toInt()-256)
            }else{
                editor.putInt("last_lowerAngle", bleData.lower_angle.toInt())
            }*/
            editor.putInt("last_exercTimeAndExercNum", bleData.exerc_time_and_exercnum.toInt())
            editor.putInt("last_remainTimeAndCnt", bleData.remain_time_and_cnt.toInt())

            // 변경 사항을 적용
            editor.apply()
        }

        if(real_saved_Date == null){
            last_exercise_information_data.text = "-"
        }else {
            last_exercise_information_data.text = real_saved_Date
        }

        Log.d("저장된 날짜는 : ", "$real_saved_Date")
        Log.d("현재 날짜는 : ", "$currentDate")

        // Ble_Data 객체를 Log로 출력
        Log.d("홈 화면에서의 데이터", bleData.toString())

        return bleData
    }

    private val bluetoothAdapter: BluetoothAdapter = BluetoothAdapter.getDefaultAdapter()

    private var lastReceivedData: String? = null

    private val dataErrorReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null && intent.action == "BluetoothDataError") {
                val BluetoothDataError = intent.getStringExtra("errorMessage")

                if (BluetoothDataError != null && BluetoothDataError != lastReceivedData) {
                    lastReceivedData = BluetoothDataError

                    blu_connet_home_o.visibility = View.GONE
                    blu_connet_home_x.visibility = View.VISIBLE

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

    // textViewReceivedData 전역 변수로 선언
    private lateinit var last_exercise_information_data: TextView

    private var lastReceivedData_2: Float ?= null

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
                    blu_connet_home_o.visibility = View.VISIBLE
                    blu_connet_home_x.visibility = View.GONE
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

    // 홈화면에서 블루투스 연결여부 변수
    private lateinit var blu_connet_home_o : ImageView
    private lateinit var blu_connet_home_x : ImageView

    // 브로드캐스트 리시버 등록 여부를 추적하는 변수
    private var isReceiverRegistered = false

    // 최근 운동 부위 텍스트 전역 변수
    private lateinit var last_exercise_information_text_data : TextView

    // 최근 운동 각도(상한각,하한각) 텍스트 전역 변수
    private lateinit var exercise_degree_data_low : TextView
    private lateinit var exercise_degree_data_high : TextView

    // 최근 운동 시간,횟수 텍스트 전역 변수
    private lateinit var exercise_time_text : TextView
    private lateinit var exercise_time_data : TextView
    private lateinit var exercise_time_icon : TextView
    private lateinit var time_progress_bar_min : TextView
    private lateinit var time_progress_bar_max : TextView

    // findViewById로 프로그래스바1(운동 각도) 초기화
    private lateinit var progressBar1 : ProgressBar

    // findViewById로 프로그래스바2(운동 시간 & 횟수) 초기화
    private lateinit var progressBar2 : ProgressBar

    // SharedPreferences 객체 선언
    lateinit var sharedPreferences: SharedPreferences
    lateinit var editor: SharedPreferences.Editor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.xml.activity_main2)

        // SharedPreferences 객체 초기화
        sharedPreferences = getSharedPreferences("MySharedPreferences", Context.MODE_PRIVATE)
        editor = sharedPreferences.edit()

        val home_btn: Button = findViewById(R.id.home_btn)

        val exercise_information_btn: Button = findViewById(R.id.exercise_information_btn)

        val exersise_degree_measure_report_btn: Button = findViewById(R.id.exersise_degree_measure_report_btn)

        val exersise_report_image_btn: Button = findViewById(R.id.exersise_report_image_btn)

        // findViewById로 블루투스 연결 여부 이미지 초기화
        blu_connet_home_o = findViewById<ImageView>(R.id.blu_connet_home_o)
        blu_connet_home_x = findViewById<ImageView>(R.id.blu_connet_home_x)

        // findViewById로 마지막 운동부위 텍스트 초기화
        last_exercise_information_text_data = findViewById<TextView>(R.id.last_exercise_information_text_data)

        // findViewById로 최근 운동 각도(상한각,하한각) 텍스트 전역 변수 초기화
        exercise_degree_data_low = findViewById<TextView>(R.id.exercise_degree_data_low)
        exercise_degree_data_high = findViewById<TextView>(R.id.exercise_degree_data_high)

        // findViewById로 최근 운동 시간,횟수 텍스트 전역 변수 초기화
        exercise_time_text = findViewById<TextView>(R.id.exercise_time_text)
        exercise_time_data = findViewById<TextView>(R.id.exercise_time_data)
        exercise_time_icon = findViewById<TextView>(R.id.exercise_time_icon)
        time_progress_bar_min = findViewById<TextView>(R.id.time_progress_bar_min)
        time_progress_bar_max = findViewById<TextView>(R.id.time_progress_bar_max)

        // findViewById로 프로그래스바1(운동 각도) 초기화
        progressBar1 = findViewById<ProgressBar>(R.id.progress_bar_1)

        // findViewById로 프로그래스바1(운동 각도) 초기화
        progressBar2 = findViewById<ProgressBar>(R.id.progress_bar_2)

        // findViewById로 마지막 운동 일수 텍스트 초기화
        last_exercise_information_data = findViewById(R.id.last_exercise_information_data)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { // 안드로이드 9.0 이상
            // BroadcastReceiver 등록
            val filter = IntentFilter("BluetoothDataError")
            registerReceiver(dataErrorReceiver, filter, Context.RECEIVER_EXPORTED)
            isReceiverRegistered = true // 리시버가 등록되었음을 표시

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter = IntentFilter("receivedData_flag") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(broadcastReceiver, intentFilter, Context.RECEIVER_EXPORTED)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter_motion_type = IntentFilter("Motion_Type") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Motion_Type_broadcastReceiver, intentFilter_motion_type, Context.RECEIVER_EXPORTED)
            isReceiverRegistered = true // 리시버가 등록되었음을 표시
        } else { // 안드로이드 9.0 이하
            // BroadcastReceiver 등록
            val filter = IntentFilter("BluetoothDataError")
            registerReceiver(dataErrorReceiver, filter)
            isReceiverRegistered = true // 리시버가 등록되었음을 표시

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter = IntentFilter("receivedData_flag") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(broadcastReceiver, intentFilter)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter_motion_type = IntentFilter("Motion_Type") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Motion_Type_broadcastReceiver, intentFilter_motion_type)
            isReceiverRegistered = true // 리시버가 등록되었음을 표시
        }

        val device: BluetoothDevice? = bluetoothAdapter.bondedDevices?.find { it.name == "ARTUS" }
        val intent = Intent(this, BluetoothService::class.java)
        startService(intent)

        val real_saved_Date = getSavedDateFromSharedPreferences()

        if(real_saved_Date == null){
            last_exercise_information_data.text = "-"
        }else {
            last_exercise_information_data.text = real_saved_Date
        }

        // 데이터 불러오기
        last_motion = sharedPreferences.getInt("last_motion", 1)
        last_upperAngle = sharedPreferences.getInt("last_upperAngle", 0)
        last_lowerAngle = sharedPreferences.getInt("last_lowerAngle", 0)
        last_exercTimeAndExercNum = sharedPreferences.getInt("last_exercTimeAndExercNum", 0)
        last_remainTimeAndCnt = sharedPreferences.getInt("last_remainTimeAndCnt", 0)


        if(last_motion == 0) { // 팔꿈치 운동
            last_exercise_information_text_data.text = "팔꿈치"
        }else if(last_motion == 1) { // 어깨 운동
            last_exercise_information_text_data.text = "어깨"
        }else if(last_motion == 2) { // 무릎 운동
            last_exercise_information_text_data.text = "무릎"
        }else if(last_motion == 4) { // 손목 운동
            last_exercise_information_text_data.text = "손목"
        }else if(last_motion == 8) { // 발목 운동
            last_exercise_information_text_data.text = "발목"
        }

        exercise_degree_data_low.text = last_lowerAngle.toString()

        Log.d("저장된 상한각, 저장된 하한각","$last_upperAngle,$last_lowerAngle")

        if(last_upperAngle != 0 || last_lowerAngle != 0) {
            progressBar1.progress = last_lowerAngle + 70
            progressBar1.secondaryProgress = last_upperAngle + 70
        }
        else if(last_upperAngle == 0 && last_lowerAngle == 0){
            progressBar1.progress = 0
            progressBar1.secondaryProgress = 0
        }

        Log.d("상한각,하한각","$last_upperAngle,$last_lowerAngle")

        exercise_degree_data_high.text = last_upperAngle.toString()

        if((last_exercTimeAndExercNum and 0x80) == 0x80){ // 운동 횟수
            exercise_time_text.text = "진행 중인 운동 횟수"

            val last_remainCnt = last_remainTimeAndCnt and 0x7F // 진행중인 운동 횟수
            exercise_time_data.text = last_remainCnt.toString()

            exercise_time_icon.text = "회"
            time_progress_bar_min.text = "0회"

            val last_ExercNum = last_exercTimeAndExercNum and 0x7F // 전체 운동 횟수
            time_progress_bar_max.text = "${last_ExercNum}회"

            progressBar2.progress = 0
            progressBar2.secondaryProgress = last_remainCnt
            progressBar2.max = last_ExercNum
        }
        else { // 운동 시간
            exercise_time_text.text = "남은 운동 시간"

            exercise_time_data.text = "$last_remainTimeAndCnt" // 진행중인 운동 시간

            exercise_time_data.text = last_remainTimeAndCnt.toString()
            exercise_time_icon.text = "분"
            time_progress_bar_min.text = "0분"
            time_progress_bar_max.text = "${last_exercTimeAndExercNum}분" // 전체 운동 시간

            progressBar2.progress = 0
            progressBar2.secondaryProgress = last_remainTimeAndCnt
            progressBar2.max = last_exercTimeAndExercNum
        }

        exercise_information_btn.setOnClickListener { v: View? ->
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "운동 정보 화면", Toast.LENGTH_SHORT).show()
            val intent_4 = Intent(this, MainActivity4::class.java)
            startActivity(intent_4)
            finish()
        }
        exersise_degree_measure_report_btn.setOnClickListener { v: View? ->
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "운동각 측정 기록 화면", Toast.LENGTH_SHORT).show()
            if(Exer_Report_Cnt == 0) { // 어깨 운동각 측정 기록 화면
                val intent_5 = Intent(this, MainActivity5::class.java)
                startActivity(intent_5)
                finish()
            }else if(Exer_Report_Cnt == 1) { // 팔꿈치 운동각 측정 기록 화면
                val intent_7 = Intent(this, MainActivity7::class.java)
                startActivity(intent_7)
                finish()
            }else if(Exer_Report_Cnt == 2) { // 무릎 운동각 측정 기록 화면
                val intent_9= Intent(this, MainActivity9::class.java)
                startActivity(intent_9)
                finish()
            }else if(Exer_Report_Cnt == 4) { // 손목 운동각 측정 기록 화면
                val intent_11 = Intent(this, MainActivity11::class.java)
                startActivity(intent_11)
                finish()
            }else if(Exer_Report_Cnt == 8) { // 발목 운동각 측정 기록 화면
                val intent_13 = Intent(this, MainActivity13::class.java)
                startActivity(intent_13)
                finish()
            }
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

        val main_exercise_information_btn: Button = findViewById(R.id.main_exercise_information_btn)

        val main_exersise_degree_measure_report_btn: Button = findViewById(R.id.main_exersise_degree_measure_report_btn)

        val main_exersise_report_image_btn: Button = findViewById(R.id.main_exersise_report_image_btn)

        val main_bt_connect_btn: Button = findViewById(R.id.main_bt_connect_btn)

        val main_manual_image_btn: Button = findViewById(R.id.main_manual_image_btn)

        val main_manual_option_btn: Button = findViewById(R.id.main_manual_option_btn)

        main_exercise_information_btn.setOnClickListener { v: View? ->
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "운동 정보 화면", Toast.LENGTH_SHORT).show()
            val intent_4 = Intent(this, MainActivity4::class.java)
            startActivity(intent_4)
            finish()
        }
        main_exersise_degree_measure_report_btn.setOnClickListener { v: View? ->
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "운동각 측정 기록 화면", Toast.LENGTH_SHORT).show()
            if(Exer_Report_Cnt == 0) { // 어깨 운동각 측정 기록 화면
                val intent_5 = Intent(this, MainActivity5::class.java)
                startActivity(intent_5)
                finish()
            }else if(Exer_Report_Cnt == 1) { // 팔꿈치 운동각 측정 기록 화면
                val intent_7 = Intent(this, MainActivity7::class.java)
                startActivity(intent_7)
                finish()
            }else if(Exer_Report_Cnt == 2) { // 무릎 운동각 측정 기록 화면
                val intent_9= Intent(this, MainActivity9::class.java)
                startActivity(intent_9)
                finish()
            }else if(Exer_Report_Cnt == 4) { // 손목 운동각 측정 기록 화면
                val intent_11 = Intent(this, MainActivity11::class.java)
                startActivity(intent_11)
                finish()
            }else if(Exer_Report_Cnt == 8) { // 발목 운동각 측정 기록 화면
                val intent_13 = Intent(this, MainActivity13::class.java)
                startActivity(intent_13)
                finish()
            }
        }
        main_exersise_report_image_btn.setOnClickListener { v: View? ->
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
        main_bt_connect_btn.setOnClickListener { v: View? ->
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "제품 연결 화면", Toast.LENGTH_SHORT).show()
            val intent_3 = Intent(this, MainActivity3::class.java)
            startActivity(intent_3)
            finish()
        }
        main_manual_image_btn.setOnClickListener { v: View? ->
            Toast.makeText(this, "제품 설명서 화면", Toast.LENGTH_SHORT).show()
            // 웹사이트 주소를 정의합니다.
            val websiteUrl = "https://www.youtube.com/" // 여기에 원하는 웹사이트 주소를 입력하세요

            // 웹사이트로 이동하는 인텐트를 생성합니다.
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(websiteUrl))

            // 인텐트를 실행하여 웹사이트로 이동합니다.
            startActivity(webIntent)
        }
        main_manual_option_btn.setOnClickListener { v: View? ->
            super.onDestroy()
            Toast.makeText(this, "환경설정 화면", Toast.LENGTH_SHORT).show()
            val intent_option = Intent(this, MainActivity_Option::class.java)
            startActivity(intent_option)
            finish()
        }
    }

    // 현재 날짜를 SharedPreferences에 저장하는 함수
    private fun saveCurrentDateToSharedPreferences() {
        val sharedPreferences2 = getSharedPreferences("MyPrefs_2", MODE_PRIVATE)
        val editor = sharedPreferences2.edit()
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        editor.putString("current_date2", currentDate)
        editor.apply()
    }

    // SharedPreferences에서 저장된 날짜를 가져오는 함수
    private fun getSavedDateFromSharedPreferences(): String? {
        val sharedPreferences2 = getSharedPreferences("MyPrefs_2", MODE_PRIVATE)
        return sharedPreferences2.getString("current_date2", null)
    }

    override fun onDestroy() {
        super.onDestroy()
        // BroadcastReceiver 등록 해제
        unregisterReceiver(dataErrorReceiver)
    }

    // 뒤로가기 버튼을 누른 시각을 저장하는 속성
    var initTime = 0L

    // 뒤로가기 버튼 이벤트 핸들러
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // 뒤로가기 버튼을 눌렀을 때 처리
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // 뒤로가기 버튼을 처음 눌렀거나 누른 지 3초가 지났을 때 처리
            if (System.currentTimeMillis() - initTime > 3000) {
                Toast.makeText(this, "종료하려면 한 번 더 누르세요!!", Toast.LENGTH_SHORT)
                    .show()
                initTime = System.currentTimeMillis()
                return true
            } else {
                // BluetoothService 종료
                val stopIntent = Intent(this, BluetoothService::class.java)
                stopService(stopIntent)

                // 브로드캐스트 리시버 등록 여부 확인 후 해제
                if (isReceiverRegistered) {
                    unregisterReceiver(dataErrorReceiver)
                    unregisterReceiver(broadcastReceiver)
                    unregisterReceiver(Motion_Type_broadcastReceiver)
                    isReceiverRegistered = false
                }

                super.onDestroy()
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}