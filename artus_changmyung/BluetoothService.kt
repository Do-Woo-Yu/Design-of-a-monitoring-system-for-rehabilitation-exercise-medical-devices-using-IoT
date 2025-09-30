package com.example.artus_changmyung

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat.startActivity
import java.io.IOException
import java.io.InputStream
import java.util.UUID

class BluetoothService : Service() {
    private var Exer_Motion_Fg : Int = 0

    // Bluetooth 장치 정보를 저장하는 데이터 구조
    data class Ble_Data(
        //Read Only
        val current_angle: UByte,            //현재각도

        var upper_angle: UByte,                     // 상한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은 -50 처리후 넣을것 ) ( -50 ~ 180 )
        var lower_angle: UByte,                    //  0 하한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은  -70 처리후 넣을것 ) ( -70 ~ 160 )
        val stop_time: UByte,                      // ( 상한정지시간 : 상위 4bit, 하한정지시간 : 하위 4bit )
        val motion: UByte,                        // 0 ~ 4 ( 표준값은 : 0x00 ( 어깨 ), [ 0x00 : 어깨, 0x01 : 팔꿈치, 0x02 : 무릎 , 0x04 : 손목, 0x08 : 발목 ] )

        val mode: UByte,                            // 표준값은 : 0x00( 일반 등속 ), [ 0x00 : 일반(등속), 0x01 : 일반(가속), 0x02 : 적응, 0x03 : 집중 ]
        val velocity_mode: UByte,                  // 0 ( 운동 속도 : 1 ~ 9단계 )
        val exerc_time_and_exercnum: UByte,        // 0 ( 1 ~ 99 윤동시간 또는 운동횟수 선택이므로 MSB가 0이면 운동시간, 1이면 운동횟수 )
        var upper_limit_angle: UByte,              // 0 측정 상한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은 -50 처리후 넣을것 ) ( -50 ~ 180 )

        var lower_limit_angle: UByte,               // 0 측정 하한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은  -70 처리후 넣을것 ) ( -70 ~ 160 )
        val remain_time_and_cnt: UByte,            // 0 ( 0 ~ 99 남은 운동시간 또는 남은 운동횟수 선택이므로 MSB가 0이면 남은 운동시간, 1이면 남은 운동횟수 )
        val special_angle: UByte,                  //  5 ~ 15 ( 집중/적응 운동 각도 최소 5°, 최대 15° )
        val repeat_num: UByte,                    // 3 ~ 10 ( 집중/적응 운동 반복 횟수 최소 3회, 최대 10회 )

        val exerc_time: UByte,                   //운동 시간(분)
        val exerc_num: UByte,                     //운동 횟수
        val exer_state: UByte                    //운동 상태( 0 : 평상시, 1 : 운동 종료, 2 : 측정 완료 )
    ) // 16byte


    private lateinit var bluetoothAdapter: BluetoothAdapter
    private val uuid = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
    private var bluetoothSocket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var sendingData = false
    private val handler = Handler(Looper.getMainLooper())
    private var MD_Data_Read_data: Int = 0

    private var start_fg = 0

    /**운동각 측정 완료 알림창 변수**/
    private val CHANNEL_ID = "bluetooth_service_channel"
    private val NOTIFICATION_ID = 1

    /**운동 완료 알림창 변수**/
    private val CHANNEL_ID_2 = "bluetooth_service_channel_2"
    private val NOTIFICATION_ID_2 = 1

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val device = intent?.getParcelableExtra<BluetoothDevice>("device")

        if (device != null) {
            // 먼저 기존 연결 해제
            closeSocket()

            try {
                bluetoothSocket = device.createRfcommSocketToServiceRecord(uuid)
                bluetoothSocket?.connect()
                inputStream = bluetoothSocket?.inputStream

                // 연결 성공 메시지
                showToast("기기와 연결 되었습니다")

                // 데이터 전송 백그라운드 스레드 시작
                sendDataPeriodically()

                // 데이터 수신 백그라운드 스레드 시작
                receiveDataPeriodically()
            } catch (e: IOException) {
                // 데이터 수신 오류 처리
                Log.e("BluetoothService", "Error while receiving data", e)
                // Broadcast를 사용하여 앱의 액티비티에 오류 메시지 전송
                val intent = Intent("BluetoothDataError")
                intent.putExtra("errorMessage", "Bluetooth 데이터 전송 중 오류 발생")
                sendBroadcast(intent)
            }
        }
        return START_STICKY
    }

    // Bluetooth 소켓을 이용하여 데이터를 전송하는 함수
    private fun sendDataOverBluetooth(data: String) {
        try {
            val outputStream = bluetoothSocket?.outputStream
            outputStream?.write(data.toByteArray())
            // 데이터 전송 완료 메시지
            //showToast("데이터 전송 완료")
        } catch (e: IOException) {
            // 데이터 전송 오류 처리
            Log.e("BluetoothService", "Error while sending data", e)

            stopSendingData() // 데이터 전송 중지
        }
    }

    // 200ms마다 데이터를 전송하는 함수
    private fun sendDataPeriodically() {

        val runnable = object : Runnable {
            override fun run() {
                if (!sendingData) {
                    sendingData = true
                    // 데이터 전송
                    sendDataOverBluetooth("RD")
                    sendingData = false
                }

                // 1초 후에 다시 실행
                handler.postDelayed(this, 200)
            }
        }

        // 처음 실행
        handler.post(runnable)
    }

    // 데이터 수신 백그라운드 스레드를 실행하는 함수
    private fun receiveDataPeriodically() {
        Thread {
            try {
                val buffer = ByteArray(16)
                var index = 0

                while (true) {
                    var bytesRead: Int
                    // 데이터를 읽음
                    bytesRead = inputStream?.read(buffer, index, buffer.size - index) ?: -1

                    if (bytesRead != -1) {
                        // 인덱스 업데이트
                        index += bytesRead

                        // 버퍼가 가득 찼을 경우 데이터 처리 후 버퍼 초기화
                        if (index == buffer.size) {
                            // 데이터를 읽은 후에 처리
                            val bleData = assignDataToBleData(buffer)
                            Log.d("ReceivedData", buffer.contentToString())

                            if(bleData.exer_state.toInt() == 1) { // 운동 종료 신호가 오면 해당 부위의 운동 기록 화면으로 이동
                                if(bleData.motion.toInt() == 1) {
                                    startMainActivity6()
                                    Exer_Motion_Fg = 1 // 팝업창 누르면 어깨 운동각 측정 기록 화면으로 이동
                                    showNotification_2("어깨 운동 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 1)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 0) {
                                    startMainActivity8()
                                    Exer_Motion_Fg = 0 // 팝업창 누르면 팔꿈치 운동각 측정 기록 화면으로 이동
                                    showNotification_2("팔꿈치 운동 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 1)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 2) {
                                    startMainActivity10()
                                    Exer_Motion_Fg = 2 // 팝업창 누르면 무릎 운동각 측정 기록 화면으로 이동
                                    showNotification_2("무릎 운동 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 1)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 4) {
                                    startMainActivity12()
                                    Exer_Motion_Fg = 4 // 팝업창 누르면 손목 운동각 측정 기록 화면으로 이동
                                    showNotification_2("손목 운동 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 1)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 8) {
                                    startMainActivity14()
                                    Exer_Motion_Fg = 8 // 팝업창 누르면 발목 운동각 측정 기록 화면으로 이동
                                    showNotification_2("발목 운동 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 1)
                                    }
                                    startService(intent)
                                }
                            }

                            if(bleData.exer_state.toInt() == 2){ // 측정 완료 신호가 오면 해당 부위의 운동각 측정 기록 화면으로 이동(
                                if(bleData.motion.toInt() == 1) {
                                    startMainActivity5()
                                    Exer_Motion_Fg = 1 // 팝업창 누르면 어깨 운동 기록 화면으로 이동
                                    showNotification("어깨 운동각 측정 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 1)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 0) {
                                    startMainActivity7()
                                    Exer_Motion_Fg = 0 // 팝업창 누르면 팔꿈치 운동 기록 화면으로 이동
                                    showNotification("팔꿈치 운동각 측정 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 1)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 2) {
                                    startMainActivity9()
                                    Exer_Motion_Fg = 2 // 팝업창 누르면 무릎 운동 기록 화면으로 이동
                                    showNotification("무릎 운동각 측정 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 1)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 4) {
                                    startMainActivity11()
                                    Exer_Motion_Fg = 4 // 팝업창 누르면 손목 운동 기록 화면으로 이동
                                    showNotification("손목 운동각 측정 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 1)
                                        putExtra("ankle_exer", 0)
                                    }
                                    startService(intent)
                                }else if(bleData.motion.toInt() == 8) {
                                    startMainActivity13()
                                    Exer_Motion_Fg = 8 // 팝업창 누르면 발목 운동 기록 화면으로 이동
                                    showNotification("발목 운동각 측정 기록 화면을 확인해주세요.")
                                    // Intent를 사용하여 데이터를 Motion_Type_Service로 보냅니다.
                                    val intent = Intent(this, Motion_Type_Service::class.java).apply {
                                        putExtra("shoulder_exer", 0)
                                        putExtra("elbow_exer", 0)
                                        putExtra("knee_exer", 0)
                                        putExtra("wrist_exer", 0)
                                        putExtra("ankle_exer", 1)
                                    }
                                    startService(intent)
                                }
                            }

                            val intentMainActivity = Intent("receivedData_flag") // 원하는 액션을 설정
                            intentMainActivity.putExtra("receivedData", buffer) // 데이터를 바이트 배열로 직접 추가

                            // MainActivity로 데이터를 보내도록 설정
                            sendBroadcast(intentMainActivity)

                            // 버퍼 초기화
                            buffer.fill(0)

                            // 인덱스 초기화
                            index = 0
                        }
                    }
                }
            } catch (e: IOException) {
                // 데이터 수신 오류 처리
                Log.e("BluetoothService", "Error while receiving data", e)
                val intent = Intent("BluetoothDataError")
                intent.putExtra("errorMessage", "Bluetooth 데이터 수신 중 오류 발생")
                sendBroadcast(intent)
            }
        }.start()
    }

    private fun stopSendingData() {
        handler.removeCallbacksAndMessages(null)
    }

    // UI 스레드에서 Toast 메시지를 표시하는 함수
    private fun showToast(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun closeSocket() {
        try {
            // 기존 연결 해제
            inputStream?.close()
            if (bluetoothSocket != null) {
                bluetoothSocket?.close()
                bluetoothSocket = null
            }
        } catch (e: IOException) {
            Log.e("BluetoothService", "Error while closing socket", e)
        }
    }

    // 데이터를 읽어와서 Ble_Data 객체에 할당하는 함수
    private fun assignDataToBleData(data: ByteArray): Ble_Data {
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
        val bleData = Ble_Data(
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
        Log.d("Ble_Data", bleData.toString())

        return bleData
    }

    private fun startMainActivity5() { // 운동각 측정이 완료되면 어깨 운동각 측정 화면으로 이동
        // MainActivity5 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity5::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동각 측정 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "2")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity7() { // 운동각 측정이 완료되면 팔꿈치 운동각 측정 화면으로 이동
        // MainActivity7 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity7::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동각 측정 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "2")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity9() { // 운동각 측정이 완료되면 팔꿈치 운동각 측정 화면으로 이동
        // MainActivity9 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity9::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동각 측정 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "2")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity11() { // 운동각 측정이 완료되면 팔꿈치 운동각 측정 화면으로 이동
        // MainActivity11 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity11::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동각 측정 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "2")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity13() { // 운동각 측정이 완료되면 팔꿈치 운동각 측정 화면으로 이동
        // MainActivity13 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity13::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동각 측정 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "2")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }


    private fun startMainActivity6() { // 운동이 종료되면 어깨 운동 기록 화면으로 이동
        // MainActivity6 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity6::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "1")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity8() { // 운동이 종료되면 팔꿈치 운동 기록 화면으로 이동
        // MainActivity8 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity8::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "1")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity10() { // 운동이 종료되면 무릎 운동 기록 화면으로 이동
        // MainActivity10 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity10::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "1")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity12() { // 운동이 종료되면 손목 운동 기록 화면으로 이동
        // MainActivity12 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity12::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "1")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun startMainActivity14() { // 운동이 종료되면 발목 운동 기록 화면으로 이동
        // MainActivity14 시작 Intent 생성
        val intent = Intent(applicationContext, MainActivity14::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)

        // 새로운 액티비티 시작을 약간 지연시킴
        Handler(Looper.getMainLooper()).postDelayed({
            // Broadcast를 사용하여 앱의 액티비티에 운동 기록 데이터 저장 메시지 전송
            val intent_exer_report = Intent("Exer_Report_Fg")
            intent_exer_report.putExtra("Exer_Report", "1")
            sendBroadcast(intent_exer_report)
        }, 1000) // 1000ms 지연
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Bluetooth Service Channel"
            val descriptionText = "Channel for Bluetooth Service"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }

            val notificationManager: NotificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun showNotification(message: String) {
        createNotificationChannel()

        val intent = if (Exer_Motion_Fg == 1) { // 어깨 운동각 측정 기록 화면 출력
            Intent(this, MainActivity5::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 0){ // 팔꿈치 운동각 측정 기록 화면 출력
            Intent(this, MainActivity7::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 2){ // 무릎 운동각 측정 기록 화면 출력
            Intent(this, MainActivity9::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 4){ // 손목 운동각 측정 기록 화면 출력
            Intent(this, MainActivity11::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 8){ // 발목 운동각 측정 기록 화면 출력
            Intent(this, MainActivity13::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else { // 아무것도 없다면 어깨 운동각 측정 기록 화면 출력
            Intent(this, MainActivity5::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.artus_exer_end_notification_icon)
            .setContentTitle("측정 완료!")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            notify(NOTIFICATION_ID, builder.build())
        }
    }

    private fun createNotificationChannel_2() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Bluetooth Service Channel_2"
            val descriptionText = "Channel for Bluetooth Service_2"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID_2, name, importance).apply {
                description = descriptionText
            }

            val notificationManager: NotificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun showNotification_2(message: String) {
        createNotificationChannel_2()
        val intent = if (Exer_Motion_Fg == 1) { // 어깨 운동각 측정 기록 화면 출력
            Intent(this, MainActivity6::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 0){ // 팔꿈치 운동 기록 화면 출력
            Intent(this, MainActivity8::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 2){ // 무릎 운동 기록 화면 출력
            Intent(this, MainActivity10::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 4){ // 손목 운동 기록 화면 출력
            Intent(this, MainActivity12::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else if(Exer_Motion_Fg == 8){ // 발목 운동 기록 화면 출력
            Intent(this, MainActivity14::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } else {
            Intent(this, MainActivity6::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        } /*else if(Exer_Motion_Fg == 0){ // 팔꿈치 운동각 측정 기록 화면 출력
            Intent(this, DefaultActivity::class.java).apply {  // motion이 1이 아닌 경우, 다른 기본 액티비티로 변경하세요.
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        }*/
        val pendingIntent: PendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID_2)
            .setSmallIcon(R.drawable.artus_exer_end_notification_icon)
            .setContentTitle("운동 완료!")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            notify(NOTIFICATION_ID_2, builder.build())
        }
    }

    override fun onDestroy() {
        // 서비스 종료 시 처리
        super.onDestroy()
        stopSendingData()
        closeSocket()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}