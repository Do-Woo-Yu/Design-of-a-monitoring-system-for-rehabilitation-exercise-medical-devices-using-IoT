package com.example.artus_changmyung

import android.app.Dialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.widget.ToggleButton
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat.startActivity

// 환경설정 화면===================================================================================================================

class MainActivity_Option : ComponentActivity() {

    private var shoulder_exer = 0
    private var elbow_exer = 0
    private var knee_exer = 0
    private var wrist_exer = 0
    private var ankle_exer = 0

    // Exer_Report_Cnt = 0( 어깨 ), Exer_Report_Cnt = 1( 팔꿈치 ), Exer_Report_Cnt = 2( 무릎 ), Exer_Report_Cnt = 4( 손목 ), Exer_Report_Cnt = 8( 발목 )
    private var Exer_Report_Cnt = 0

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
        Log.d("환경 설정 화면에서의 데이터", bleData.toString())
        return bleData
    }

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

    // 운동화면에서 블루투스 연결여부 변수
    private lateinit var blu_connet_o: ImageView
    private lateinit var blu_connet_x: ImageView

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

                        // ToggleButton 상태 업데이트
                        findViewById<ToggleButton>(R.id.shoulder_toggleButton).isChecked = (shoulderExer == "1")
                        findViewById<ToggleButton>(R.id.elbow_toggleButton).isChecked = (elbowExer == "1")
                        findViewById<ToggleButton>(R.id.knee_toggleButton).isChecked = (kneeExer == "1")
                        findViewById<ToggleButton>(R.id.wrist_toggleButton).isChecked = (wristExer == "1")
                        findViewById<ToggleButton>(R.id.ankle_toggleButton).isChecked = (ankleExer == "1")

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.xml.activity_main_option)

        val home_btn: Button = findViewById(R.id.home_btn)
        val exercise_information_btn: Button = findViewById(R.id.exercise_information_btn)
        val exersise_degree_measure_report_btn: Button = findViewById(R.id.exersise_degree_measure_report_btn)
        val exersise_report_image_btn: Button = findViewById(R.id.exersise_report_image_btn)

        val shoulder_toggleButton: ToggleButton = findViewById(R.id.shoulder_toggleButton)
        val elbow_toggleButton: ToggleButton = findViewById(R.id.elbow_toggleButton)
        val knee_toggleButton: ToggleButton = findViewById(R.id.knee_toggleButton)
        val wrist_toggleButton: ToggleButton = findViewById(R.id.wrist_toggleButton)
        val ankle_toggleButton: ToggleButton = findViewById(R.id.ankle_toggleButton)

        // 운동 부위 설정 토글 버튼 클릭 리스너 설정
        shoulder_toggleButton.setOnClickListener {
            // ToggleButton 상태를 검사합니다.
            if (shoulder_toggleButton.isChecked) {
                // 상태가 체크되지 않은 경우 팝업창을 띄웁니다.
                // 여기서 다이얼로그 표시 로직을 수행
                val dialog = Dialog(this)
                dialog.setContentView(R.xml.shoulder_motion_type_change_popup) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                dialog.setCancelable(false)

                // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                // 예 버튼 클릭 이벤트 설정
                yesButton.setOnClickListener {
                    // 확인 버튼 클릭 시 실행할 코드
                    setExercise(1) // 어깨 운동 선택
                    dialog.dismiss()
                }

                val noButton = dialog.findViewById<Button>(R.id.noButton)
                // 아니요 버튼 클릭 이벤트 설정
                noButton.setOnClickListener {
                    dialog.dismiss()
                }

                dialog.show()
            }
        }
        elbow_toggleButton.setOnClickListener {
            // ToggleButton 상태를 검사합니다.
            if (elbow_toggleButton.isChecked) {
                // 상태가 체크되지 않은 경우 팝업창을 띄웁니다.
                // 여기서 다이얼로그 표시 로직을 수행
                val dialog = Dialog(this)
                dialog.setContentView(R.xml.elbow_motion_type_change_popup) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                dialog.setCancelable(false)

                // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                // 예 버튼 클릭 이벤트 설정
                yesButton.setOnClickListener {
                    // 확인 버튼 클릭 시 실행할 코드
                    setExercise(2) // 팔꿈치 운동 선택
                    dialog.dismiss()
                }

                val noButton = dialog.findViewById<Button>(R.id.noButton)
                // 아니요 버튼 클릭 이벤트 설정
                noButton.setOnClickListener {
                    dialog.dismiss()
                }

                dialog.show()
            }
        }
        knee_toggleButton.setOnClickListener {
            // ToggleButton 상태를 검사합니다.
            if (knee_toggleButton.isChecked) {
                // 상태가 체크되지 않은 경우 팝업창을 띄웁니다.
                // 여기서 다이얼로그 표시 로직을 수행
                val dialog = Dialog(this)
                    dialog.setContentView(R.xml.knee_motion_type_change_popup) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                    dialog.setCancelable(false)

                    // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                    val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                    // 예 버튼 클릭 이벤트 설정
                    yesButton.setOnClickListener {
                        // 확인 버튼 클릭 시 실행할 코드
                        setExercise(3) // 무릎 운동 선택
                    dialog.dismiss()
                }

                val noButton = dialog.findViewById<Button>(R.id.noButton)
                // 아니요 버튼 클릭 이벤트 설정
                noButton.setOnClickListener {
                    dialog.dismiss()
                }

                dialog.show()
            }
        }
        wrist_toggleButton.setOnClickListener {
            // ToggleButton 상태를 검사합니다.
            if (wrist_toggleButton.isChecked) {
                // 상태가 체크되지 않은 경우 팝업창을 띄웁니다.
                // 여기서 다이얼로그 표시 로직을 수행
                val dialog = Dialog(this)
                dialog.setContentView(R.xml.wrist_motion_type_change_popup) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                dialog.setCancelable(false)

                // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                // 예 버튼 클릭 이벤트 설정
                yesButton.setOnClickListener {
                    // 확인 버튼 클릭 시 실행할 코드
                    setExercise(4) // 손목 운동 선택
                    dialog.dismiss()
                }

                val noButton = dialog.findViewById<Button>(R.id.noButton)
                // 아니요 버튼 클릭 이벤트 설정
                noButton.setOnClickListener {
                    dialog.dismiss()
                }

                dialog.show()
            }
        }
        ankle_toggleButton.setOnClickListener{
            // ToggleButton 상태를 검사합니다.
            if (ankle_toggleButton.isChecked) {
                // 상태가 체크되지 않은 경우 팝업창을 띄웁니다.
                // 여기서 다이얼로그 표시 로직을 수행
                val dialog = Dialog(this)
                dialog.setContentView(R.xml.ankle_motion_type_change_popup) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
                dialog.setCancelable(false)

                // 커스텀 다이얼로그 내부의 View를 가져옵니다.
                val yesButton = dialog.findViewById<Button>(R.id.yesButton)

                // 예 버튼 클릭 이벤트 설정
                yesButton.setOnClickListener {
                    // 확인 버튼 클릭 시 실행할 코드
                    setExercise(5) // 발목 운동 선택
                    dialog.dismiss()
                }

                val noButton = dialog.findViewById<Button>(R.id.noButton)
                // 아니요 버튼 클릭 이벤트 설정
                noButton.setOnClickListener {
                    dialog.dismiss()
                }

                dialog.show()
            }
        }

        // findViewById로 블루투스 연결 여부 이미지 초기화
        blu_connet_o = findViewById(R.id.blu_connet_o)
        blu_connet_x = findViewById(R.id.blu_connet_x)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // BroadcastReceiver 등록
            val filter = IntentFilter("BluetoothDataError")
            registerReceiver(dataErrorReceiver, filter, Context.RECEIVER_EXPORTED)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter = IntentFilter("receivedData_flag") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(broadcastReceiver, intentFilter, Context.RECEIVER_EXPORTED)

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
            val intentFilter_motion_type = IntentFilter("Motion_Type") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Motion_Type_broadcastReceiver, intentFilter_motion_type)
        }

        home_btn.setOnClickListener { v: View? ->
            // 액티비티가 종료될 때 브로드캐스트 리시버 해제
            unregisterReceiver(broadcastReceiver)
            unregisterReceiver(Motion_Type_broadcastReceiver)
            super.onDestroy()
            Toast.makeText(this, "홈 화면", Toast.LENGTH_SHORT).show()
            val intent_2 = Intent(this, MainActivity2::class.java)
            startActivity(intent_2)
            finish()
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

        val exercise_degree_measure_report_delete_Button: Button = findViewById(R.id.exercise_degree_measure_report_delete_Button)
        exercise_degree_measure_report_delete_Button.setOnClickListener { v: View? ->
            // 여기서 다이얼로그 표시 로직을 수행
            val dialog = Dialog(this)
            dialog.setContentView(R.xml.custom_dialog_delete) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
            dialog.setCancelable(false)

            // 커스텀 다이얼로그 내부의 View를 가져옵니다.
            val yesButton = dialog.findViewById<Button>(R.id.yesButton)

            // 예 버튼 클릭 이벤트 설정
            yesButton.setOnClickListener {
                Toast.makeText(this, "운동각 측정 기록을 초기화했습니다.", Toast.LENGTH_SHORT).show()
                if(Exer_Report_Cnt == 0){ // 어깨 운동각 측정 기록 화면 초기화
                    val intent_5 = Intent(this, MainActivity5::class.java)
                    intent_5.putExtra("exercise_degree_measure_report_delete", 1)
                    startActivity(intent_5)
                }else if(Exer_Report_Cnt == 1){ // 팔꿈치 운동각 측정 기록 화면 초기화
                    val intent_7 = Intent(this, MainActivity7::class.java)
                    intent_7.putExtra("exercise_degree_measure_report_delete", 1)
                    startActivity(intent_7)
                }else if(Exer_Report_Cnt == 2){ // 무릎 운동각 측정 기록 화면 초기화
                    val intent_9 = Intent(this, MainActivity9::class.java)
                    intent_9.putExtra("exercise_degree_measure_report_delete", 1)
                    startActivity(intent_9)
                }else if(Exer_Report_Cnt == 4){ // 손목 운동각 측정 기록 화면 초기화
                    val intent_11 = Intent(this, MainActivity11::class.java)
                    intent_11.putExtra("exercise_degree_measure_report_delete", 1)
                    startActivity(intent_11)
                }else if(Exer_Report_Cnt == 8){ // 발목 운동각 측정 기록 화면 초기화
                    val intent_13 = Intent(this, MainActivity13::class.java)
                    intent_13.putExtra("exercise_degree_measure_report_delete", 1)
                    startActivity(intent_13)
                }
                finish()
                dialog.dismiss()
            }

            val noButton = dialog.findViewById<Button>(R.id.noButton)
            // 아니요 버튼 클릭 이벤트 설정
            noButton.setOnClickListener {
                dialog.dismiss()
            }

            dialog.show()
        }

        val exercise_measure_report_delete_Button: Button = findViewById(R.id.exercise_measure_report_delete_Button)
        exercise_measure_report_delete_Button.setOnClickListener { v: View? ->
            // 여기서 다이얼로그 표시 로직을 수행
            val dialog = Dialog(this)
            dialog.setContentView(R.xml.custom_dialog_delete_2) // 여기서 R.xml.custom_dialog_2 대신에 다이얼로그 레이아웃 리소스 ID를 사용해야 합니다.
            dialog.setCancelable(false)

            // 커스텀 다이얼로그 내부의 View를 가져옵니다.
            val yesButton = dialog.findViewById<Button>(R.id.yesButton)

            // 예 버튼 클릭 이벤트 설정
            yesButton.setOnClickListener {
                Toast.makeText(this, "운동 기록을 초기화했습니다.", Toast.LENGTH_SHORT).show()
                if(Exer_Report_Cnt == 0) { // 어깨 운동 기록 화면 초기화
                    val intent_6 = Intent(this, MainActivity6::class.java)
                    intent_6.putExtra("exercise_report_delete", 1)
                    startActivity(intent_6)
                }else if(Exer_Report_Cnt == 1) { // 팔꿈치 운동 기록 화면 초기화
                    val intent_8 = Intent(this, MainActivity8::class.java)
                    intent_8.putExtra("exercise_report_delete", 1)
                    startActivity(intent_8)
                }else if(Exer_Report_Cnt == 2) { // 무릎 운동 기록 화면 초기화
                    val intent_10 = Intent(this, MainActivity10::class.java)
                    intent_10.putExtra("exercise_report_delete", 1)
                    startActivity(intent_10)
                }else if(Exer_Report_Cnt == 4) { // 손목 운동 기록 화면 초기화
                    val intent_12 = Intent(this, MainActivity12::class.java)
                    intent_12.putExtra("exercise_report_delete", 1)
                    startActivity(intent_12)
                }else if(Exer_Report_Cnt == 8) { // 발목 운동 기록 화면 초기화
                    val intent_14 = Intent(this, MainActivity14::class.java)
                    intent_14.putExtra("exercise_report_delete", 1)
                    startActivity(intent_14)
                }
                finish()
                dialog.dismiss()
            }

            val noButton = dialog.findViewById<Button>(R.id.noButton)
            // 아니요 버튼 클릭 이벤트 설정
            noButton.setOnClickListener {
                dialog.dismiss()
            }

            dialog.show()
        }
    }

    // 체크 설정 함수 정의
    private fun setExercise(exerciseNumber: Int) {
        // 모든 exercise 변수를 0으로 초기화
        shoulder_exer = 0
        elbow_exer = 0
        knee_exer = 0
        wrist_exer = 0
        ankle_exer = 0

        // 선택된 exercise 변수만 1로 설정
        when (exerciseNumber) {
            1 -> shoulder_exer = 1
            2 -> elbow_exer = 1
            3 -> knee_exer = 1
            4 -> wrist_exer = 1
            5 -> ankle_exer = 1
        }

        Log.d("바뀜?", "$shoulder_exer,$elbow_exer,$knee_exer,$wrist_exer,$ankle_exer")

        // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
        val intent = Intent(this, Motion_Type_Service::class.java).apply {
            putExtra("shoulder_exer", shoulder_exer)
            putExtra("elbow_exer", elbow_exer)
            putExtra("knee_exer", knee_exer)
            putExtra("wrist_exer", wrist_exer)
            putExtra("ankle_exer", ankle_exer)
        }
        startService(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        // BroadcastReceiver 등록 해제
        unregisterReceiver(dataErrorReceiver)
    }

    // 뒤로가기 버튼 이벤트 핸들러
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // 뒤로가기 버튼을 눌렀을 때 처리
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // intent를 활용해서 액티비티 이동하기 및 소리 출력 여부 변수 값 다른 액티비티로 이동
            val intent = Intent(this, MainActivity2::class.java)
            startActivity(intent)
            finish()
        }
        return super.onKeyDown(keyCode, event)
    }
}
