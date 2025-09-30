package com.example.artus_changmyung

import android.app.Dialog
import android.bluetooth.BluetoothAdapter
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
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat.startActivity

// 운동 정보 화면===================================================================================================================
class MainActivity4 : ComponentActivity() {
    // Exer_Report_Cnt = 0( 어깨 ), Exer_Report_Cnt = 1( 팔꿈치 ), Exer_Report_Cnt = 2( 무릎 ), Exer_Report_Cnt = 4( 손목 ), Exer_Report_Cnt = 8( 발목 )
    private var Exer_Report_Cnt = 0

    var last_current_angle : Int = 0

    // Bluetooth 장치 정보를 저장하는 데이터 구조
    data class Ble_Data(
        //Read Only
        val current_angle: UByte,			    //현재각도

        val upper_angle: UByte,				    // 상한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은 -50 처리후 넣을것 ) ( -50 ~ 180 )
        val lower_angle: UByte,			        //  0 하한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은  -70 처리후 넣을것 ) ( -70 ~ 160 )
        val stop_time: UByte,					// ( 상한정지시간 : 상위 4bit, 하한정지시간 : 하위 4bit )
        val motion: UByte,					    // 0 ~ 4 ( 표준값은 : 0x00 ( 어깨 ), [ 0x00 : 어깨, 0x01 : 팔꿈치, 0x02 : 무릎 , 0x04 : 손목, 0x08 : 발목 ] )

        val mode: UByte,						    // 표준값은 : 0x00( 일반 등속 ), [ 0x00 : 일반(등속), 0x01 : 일반(가속), 0x02 : 적응, 0x03 : 집중 ]
        val velocity_mode: UByte,				// 0 ( 운동 속도 : 1 ~ 9단계 )
        val exerc_time_and_exercnum: UByte,	    // 0 ( 1 ~ 99 윤동시간 또는 운동횟수 선택이므로 MSB가 0이면 운동시간, 1이면 운동횟수 )
        val upper_limit_angle: UByte,			// 0 측정 상한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은 -50 처리후 넣을것 ) ( -50 ~ 180 )

        val lower_limit_angle: UByte,			// 0 측정 하한각 ( 0 ~ 230 통신후 실제 변수에 담기는 값은  -70 처리후 넣을것 ) ( -70 ~ 160 )
        val remain_time_and_cnt: UByte, 		    // 0 ( 0 ~ 99 남은 운동시간 또는 남은 운동횟수 선택이므로 MSB가 0이면 남은 운동시간, 1이면 남은 운동횟수 )
        val special_angle: UByte,			    //  5 ~ 15 ( 집중/적응 운동 각도 최소 5°, 최대 15° )
        val repeat_num: UByte,				    // 3 ~ 10 ( 집중/적응 운동 반복 횟수 최소 3회, 최대 10회 )

        val exerc_time: UByte,                   //운동 시간(분)
        val exerc_num: UByte                    //운동 횟수
    ) // 15byte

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

        /*if(bleData.upper_angle.toInt() > 180) { // 상한각 조정
            degree_time_icon_up_degree_data.text  = (bleData.upper_angle.toInt()-256).toString()
        }else{
            degree_time_icon_up_degree_data.text  = (bleData.upper_angle.toInt()).toString()
        }*/

        degree_time_icon_up_degree_data.text  = (bleData.upper_angle.toInt()-50).toString()

        degree_time_icon_down_degree_data.text  = (bleData.lower_angle.toInt()-70).toString()

        /*if(bleData.lower_angle.toInt() > 180) { // 하한각 조정
            degree_time_icon_down_degree_data.text  = (bleData.lower_angle.toInt()-256).toString()
        }else{
            degree_time_icon_down_degree_data.text  = (bleData.lower_angle.toInt()).toString()
        }*/

        // 상한 정지 시간, 하한 정지 시간
        degree_time_icon_up_time_data.text = ((stopTime.toInt() and 0xF0) shr 4 ).toString()
        degree_time_icon_down_time_data.text = (stopTime.toInt() and 0x0F).toString()

        // findViewById로 어깨 운동 이미지 초기화
        shoulder_up = findViewById<ImageView>(R.id.shoulder_up)
        shoulder_semiup = findViewById<ImageView>(R.id.shoulder_semiup)
        shoulder_mid = findViewById<ImageView>(R.id.shoulder_mid)
        shoulder_semidown = findViewById<ImageView>(R.id.shoulder_semidown)
        shoulder_down = findViewById<ImageView>(R.id.shoulder_down)

        // findViewById로 무릎 운동 이미지 초기화
        knee_up = findViewById<ImageView>(R.id.knee_up)
        knee_semiup = findViewById<ImageView>(R.id.knee_semiup)
        knee_mid = findViewById<ImageView>(R.id.knee_mid)
        knee_semidown = findViewById<ImageView>(R.id.knee_semidown)
        knee_down = findViewById<ImageView>(R.id.knee_down)

        // findViewById로 팔꿈치 운동 이미지 초기화
        elbow_up = findViewById<ImageView>(R.id.elbow_up)
        elbow_semiup = findViewById<ImageView>(R.id.elbow_semiup)
        elbow_mid = findViewById<ImageView>(R.id.elbow_mid)
        elbow_semidown = findViewById<ImageView>(R.id.elbow_semidown)
        elbow_down = findViewById<ImageView>(R.id.elbow_down)

        // findViewById로 손목 운동 이미지 초기화
        wrist_up = findViewById<ImageView>(R.id.wrist_up)
        wrist_mid = findViewById<ImageView>(R.id.wrist_mid)
        wrist_down = findViewById<ImageView>(R.id.wrist_down)

        // findViewById로 발목 운동 이미지 초기화
        ankle_up = findViewById<ImageView>(R.id.ankle_up)
        ankle_mid = findViewById<ImageView>(R.id.ankle_mid)
        ankle_down = findViewById<ImageView>(R.id.ankle_down)

        if(bleData.motion.toInt() != 2) {
            if(bleData.current_angle.toInt() > 180) {
                if ((bleData.current_angle.toInt()-256) > last_current_angle) {
                    exercise_arrow_up.visibility = View.VISIBLE
                    exercise_arrow.visibility = View.GONE
                } else if ((bleData.current_angle.toInt()-256) < last_current_angle) {
                    exercise_arrow_up.visibility = View.GONE
                    exercise_arrow.visibility = View.VISIBLE
                }
            }else{
                if (bleData.current_angle.toInt() > last_current_angle) {
                    exercise_arrow_up.visibility = View.VISIBLE
                    exercise_arrow.visibility = View.GONE
                } else if (bleData.current_angle.toInt() < last_current_angle) {
                    exercise_arrow_up.visibility = View.GONE
                    exercise_arrow.visibility = View.VISIBLE
                }
            }
        }
        else if(bleData.motion.toInt() == 2) {
            if(bleData.current_angle.toInt() > 200) {
                if ((bleData.current_angle.toInt()-256) > last_current_angle) {
                    exercise_arrow_up.visibility = View.GONE
                    exercise_arrow.visibility = View.VISIBLE
                } else if ((bleData.current_angle.toInt()-256) < last_current_angle) {
                    exercise_arrow_up.visibility = View.VISIBLE
                    exercise_arrow.visibility = View.GONE
                }
            }
            else{
                if (bleData.current_angle.toInt() > last_current_angle) {
                    exercise_arrow_up.visibility = View.GONE
                    exercise_arrow.visibility = View.VISIBLE
                } else if (bleData.current_angle.toInt() < last_current_angle) {
                    exercise_arrow_up.visibility = View.VISIBLE
                    exercise_arrow.visibility = View.GONE
                }
            }
        }

        if(bleData.current_angle.toInt() > 180) {
            last_current_angle = bleData.current_angle.toInt()-256
        }
        else{
            last_current_angle = bleData.current_angle.toInt()
        }

        if(bleData.motion.toInt() == 0 || bleData.motion.toInt() == 1) { // 팔꿈치, 어깨 운동 각도 조정
            degree_data.text = (bleData.current_angle.toInt()).toString()
        }

        if(bleData.motion.toInt() == 2) { // 무릎 운동 각도 조정
            if(bleData.current_angle.toInt() > 200) {
                degree_data.text = (bleData.current_angle.toInt()-256).toString()
            }
            else{
                degree_data.text = (bleData.current_angle.toInt()).toString()
            }
        }

        if(bleData.motion.toInt() == 4) { // 손목 운동 각도 조정
            if(bleData.current_angle.toInt() > 180) {
                degree_data.text = (bleData.current_angle.toInt()-256).toString()
            }
            else{
                degree_data.text = (bleData.current_angle.toInt()).toString()
            }
        }

        if(bleData.motion.toInt() == 8) { // 발목 운동 각도 조정
            if(bleData.current_angle.toInt() > 200) {
                degree_data.text = (bleData.current_angle.toInt()-256).toString()
            }
            else{
                degree_data.text = (bleData.current_angle.toInt()).toString()
            }
        }

        if(bleData.motion.toInt() == 1) { // 어깨 운동
            exercise_type_text.text = "어깨 운동"

            elbow_up.visibility = View.GONE
            elbow_semiup.visibility = View.GONE
            elbow_mid.visibility = View.GONE
            elbow_semidown.visibility = View.GONE
            elbow_down.visibility = View.GONE

            knee_up.visibility = View.GONE
            knee_semiup.visibility = View.GONE
            knee_mid.visibility = View.GONE
            knee_semidown.visibility = View.GONE
            knee_down.visibility = View.GONE

            wrist_up.visibility = View.GONE
            wrist_mid.visibility = View.GONE
            wrist_down.visibility = View.GONE

            ankle_up.visibility = View.GONE
            ankle_mid.visibility = View.GONE
            ankle_down.visibility = View.GONE

            // 어깨 운동
            if (bleData.current_angle.toInt() >= 148) {
                shoulder_up.visibility = View.VISIBLE
                shoulder_semiup.visibility = View.GONE
                shoulder_mid.visibility = View.GONE
                shoulder_semidown.visibility = View.GONE
                shoulder_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 116 && bleData.current_angle.toInt() < 148) {
                shoulder_up.visibility = View.GONE
                shoulder_semiup.visibility = View.VISIBLE
                shoulder_mid.visibility = View.GONE
                shoulder_semidown.visibility = View.GONE
                shoulder_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 84 && bleData.current_angle.toInt() < 116) {
                shoulder_up.visibility = View.GONE
                shoulder_semiup.visibility = View.GONE
                shoulder_mid.visibility = View.VISIBLE
                shoulder_semidown.visibility = View.GONE
                shoulder_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 52 && bleData.current_angle.toInt() < 84) {
                shoulder_up.visibility = View.GONE
                shoulder_semiup.visibility = View.GONE
                shoulder_mid.visibility = View.GONE
                shoulder_semidown.visibility = View.VISIBLE
                shoulder_down.visibility = View.GONE
            }
            else {
                shoulder_up.visibility = View.GONE
                shoulder_semiup.visibility = View.GONE
                shoulder_mid.visibility = View.GONE
                shoulder_semidown.visibility = View.GONE
                shoulder_down.visibility = View.VISIBLE
            }
        }
        else if(bleData.motion.toInt() == 0) { // 팔꿈치 운동
            exercise_type_text.text = "팔꿈치 운동"

            shoulder_up.visibility = View.GONE
            shoulder_semiup.visibility = View.GONE
            shoulder_mid.visibility = View.GONE
            shoulder_semidown.visibility = View.GONE
            shoulder_down.visibility = View.GONE

            knee_up.visibility = View.GONE
            knee_semiup.visibility = View.GONE
            knee_mid.visibility = View.GONE
            knee_semidown.visibility = View.GONE
            knee_down.visibility = View.GONE

            wrist_up.visibility = View.GONE
            wrist_mid.visibility = View.GONE
            wrist_down.visibility = View.GONE

            ankle_up.visibility = View.GONE
            ankle_mid.visibility = View.GONE
            ankle_down.visibility = View.GONE

            // 팔꿈치 운동
            if (bleData.current_angle.toInt() >= 108) {
                elbow_up.visibility = View.VISIBLE
                elbow_semiup.visibility = View.GONE
                elbow_mid.visibility = View.GONE
                elbow_semidown.visibility = View.GONE
                elbow_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 81 && bleData.current_angle.toInt() < 108) {
                elbow_up.visibility = View.GONE
                elbow_semiup.visibility = View.VISIBLE
                elbow_mid.visibility = View.GONE
                elbow_semidown.visibility = View.GONE
                elbow_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 54 && bleData.current_angle.toInt() < 81) {
                elbow_up.visibility = View.GONE
                elbow_semiup.visibility = View.GONE
                elbow_mid.visibility = View.VISIBLE
                elbow_semidown.visibility = View.GONE
                elbow_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 27 && bleData.current_angle.toInt() < 54) {
                elbow_up.visibility = View.GONE
                elbow_semiup.visibility = View.GONE
                elbow_mid.visibility = View.GONE
                elbow_semidown.visibility = View.VISIBLE
                elbow_down.visibility = View.GONE
            }
            else {
                elbow_up.visibility = View.GONE
                elbow_semiup.visibility = View.GONE
                elbow_mid.visibility = View.GONE
                elbow_semidown.visibility = View.GONE
                elbow_down.visibility = View.VISIBLE
            }
        }
        else if(bleData.motion.toInt() == 2) { // 무릎 운동
            exercise_type_text.text = "무릎 운동"

            shoulder_up.visibility = View.GONE
            shoulder_semiup.visibility = View.GONE
            shoulder_mid.visibility = View.GONE
            shoulder_semidown.visibility = View.GONE
            shoulder_down.visibility = View.GONE

            elbow_up.visibility = View.GONE
            elbow_semiup.visibility = View.GONE
            elbow_mid.visibility = View.GONE
            elbow_semidown.visibility = View.GONE
            elbow_down.visibility = View.GONE

            wrist_up.visibility = View.GONE
            wrist_mid.visibility = View.GONE
            wrist_down.visibility = View.GONE

            ankle_up.visibility = View.GONE
            ankle_mid.visibility = View.GONE
            ankle_down.visibility = View.GONE

            // 무릎 운동
            if (bleData.current_angle.toInt() >= 110) {
                knee_up.visibility = View.GONE
                knee_semiup.visibility = View.GONE
                knee_mid.visibility = View.GONE
                knee_semidown.visibility = View.GONE
                knee_down.visibility = View.VISIBLE
            }
            else if (bleData.current_angle.toInt() >= 80 && bleData.current_angle.toInt() < 110) {
                knee_up.visibility = View.GONE
                knee_semiup.visibility = View.GONE
                knee_mid.visibility = View.GONE
                knee_semidown.visibility = View.VISIBLE
                knee_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 50 && bleData.current_angle.toInt() < 80) {
                knee_up.visibility = View.GONE
                knee_semiup.visibility = View.GONE
                knee_mid.visibility = View.VISIBLE
                knee_semidown.visibility = View.GONE
                knee_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 20 && bleData.current_angle.toInt() < 50) {
                knee_up.visibility = View.GONE
                knee_semiup.visibility = View.VISIBLE
                knee_mid.visibility = View.GONE
                knee_semidown.visibility = View.GONE
                knee_down.visibility = View.GONE
            }
            if(bleData.current_angle.toInt() > 200) {
                if ((bleData.current_angle.toInt()-256) < 20){
                    knee_up.visibility = View.VISIBLE
                    knee_semiup.visibility = View.GONE
                    knee_mid.visibility = View.GONE
                    knee_semidown.visibility = View.GONE
                    knee_down.visibility = View.GONE
                }
            }
            else{
                if ((bleData.current_angle.toInt()) < 20) {
                    knee_up.visibility = View.VISIBLE
                    knee_semiup.visibility = View.GONE
                    knee_mid.visibility = View.GONE
                    knee_semidown.visibility = View.GONE
                    knee_down.visibility = View.GONE
                }
            }
        }
        else if(bleData.motion.toInt() == 4) { // 손목 운동
            exercise_type_text.text = "손목 운동"

            shoulder_up.visibility = View.GONE
            shoulder_semiup.visibility = View.GONE
            shoulder_mid.visibility = View.GONE
            shoulder_semidown.visibility = View.GONE
            shoulder_down.visibility = View.GONE

            elbow_up.visibility = View.GONE
            elbow_semiup.visibility = View.GONE
            elbow_mid.visibility = View.GONE
            elbow_semidown.visibility = View.GONE
            elbow_down.visibility = View.GONE

            knee_up.visibility = View.GONE
            knee_semiup.visibility = View.GONE
            knee_mid.visibility = View.GONE
            knee_semidown.visibility = View.GONE
            knee_down.visibility = View.GONE

            ankle_up.visibility = View.GONE
            ankle_mid.visibility = View.GONE
            ankle_down.visibility = View.GONE

            // 손목 운동
            if (bleData.current_angle.toInt() >= 42) {
                wrist_up.visibility = View.VISIBLE
                wrist_mid.visibility = View.GONE
                wrist_down.visibility = View.GONE
            }
            else if (bleData.current_angle.toInt() >= 22 && bleData.current_angle.toInt() < 42) {
                wrist_up.visibility = View.GONE
                wrist_mid.visibility = View.VISIBLE
                wrist_down.visibility = View.GONE
            }
            if(bleData.current_angle.toInt() > 180){
                if(bleData.current_angle.toInt()-256 < 22) {
                    wrist_up.visibility = View.GONE
                    wrist_mid.visibility = View.GONE
                    wrist_down.visibility = View.VISIBLE
                }
            }
            else{
                if(bleData.current_angle.toInt() < 22) {
                    wrist_up.visibility = View.GONE
                    wrist_mid.visibility = View.GONE
                    wrist_down.visibility = View.VISIBLE
                }
            }
        }
        else if(bleData.motion.toInt() == 8) { // 발목 운동
            exercise_type_text.text = "발목 운동"

            shoulder_up.visibility = View.GONE
            shoulder_semiup.visibility = View.GONE
            shoulder_mid.visibility = View.GONE
            shoulder_semidown.visibility = View.GONE
            shoulder_down.visibility = View.GONE

            elbow_up.visibility = View.GONE
            elbow_semiup.visibility = View.GONE
            elbow_mid.visibility = View.GONE
            elbow_semidown.visibility = View.GONE
            elbow_down.visibility = View.GONE

            knee_up.visibility = View.GONE
            knee_semiup.visibility = View.GONE
            knee_mid.visibility = View.GONE
            knee_semidown.visibility = View.GONE
            knee_down.visibility = View.GONE

            wrist_up.visibility = View.GONE
            wrist_mid.visibility = View.GONE
            wrist_down.visibility = View.GONE

            // 발목 운동
            if(bleData.current_angle.toInt() < 200) {
                if (bleData.current_angle.toInt() >= 16) {
                    ankle_up.visibility = View.VISIBLE
                    ankle_mid.visibility = View.GONE
                    ankle_down.visibility = View.GONE
                }else if(bleData.current_angle.toInt() < 16){
                    ankle_up.visibility = View.GONE
                    ankle_mid.visibility = View.VISIBLE
                    ankle_down.visibility = View.GONE
                }
            }
            else if(bleData.current_angle.toInt() > 200) {
                if ((bleData.current_angle.toInt()-256) >= -17) {
                    ankle_up.visibility = View.GONE
                    ankle_mid.visibility = View.VISIBLE
                    ankle_down.visibility = View.GONE
                } else if ((bleData.current_angle.toInt()-256) < -17) {
                    ankle_up.visibility = View.GONE
                    ankle_mid.visibility = View.GONE
                    ankle_down.visibility = View.VISIBLE
                }
            }
        }

        constant_speed_image = findViewById<ImageView>(R.id.constant_speed_image)
        plus_speed_image = findViewById<ImageView>(R.id.plus_speed_image)
        mode_text = findViewById<TextView>(R.id.mode_text)

        if(bleData.mode.toInt() == 0) { // 일반 등속
            constant_speed_image.visibility = View.VISIBLE
            plus_speed_image.visibility = View.GONE
            mode_text.text = "일반 운동"
        }
        else if(bleData.mode.toInt() == 1) { // 적응 등속
            constant_speed_image.visibility  = View.VISIBLE
            plus_speed_image.visibility  = View.GONE
            mode_text.text = "적응 운동"
        }
        else if(bleData.mode.toInt() == 2) { // 집중 등속
            constant_speed_image.visibility  = View.VISIBLE
            plus_speed_image.visibility  = View.GONE
            mode_text.text = "집중 운동"
        }
        else if(bleData.mode.toInt() == 3) { // 일반 가속
            constant_speed_image.visibility  = View.GONE
            plus_speed_image.visibility  = View.VISIBLE
            mode_text.text = "일반 운동"
        }

        exercise_speed_data.text = bleData.velocity_mode.toString()

        if((exercTimeAndExercNum.toInt() and 0x80) == 0x80) { // 운동 횟수
            cnt_icon.visibility = View.VISIBLE
            cnt_data_1.visibility = View.VISIBLE
            cnt_data_text.visibility = View.VISIBLE
            cnt_data_2.visibility = View.VISIBLE
            cnt_data_text_2.visibility = View.VISIBLE

            timer_icon.visibility = View.INVISIBLE
            timer_data_min_1.visibility = View.INVISIBLE
            timer_data_min_1_semicolon.visibility = View.INVISIBLE
            timer_data_sec_1.visibility = View.INVISIBLE
            timer_data_min_2.visibility = View.INVISIBLE
            timer_data_2_semicolon.visibility = View.INVISIBLE
            timer_data_sec_2.visibility = View.INVISIBLE

            cnt_data_2.text = (exercTimeAndExercNum.toInt() and 0x7F).toString()

            timer_and_cnt_data_slash.text = "/"
        }
        else { // 운동 시간
            cnt_icon.visibility = View.INVISIBLE
            cnt_data_1.visibility = View.INVISIBLE
            cnt_data_text.visibility = View.INVISIBLE
            cnt_data_2.visibility = View.INVISIBLE
            cnt_data_text_2.visibility = View.INVISIBLE

            timer_icon.visibility = View.VISIBLE
            timer_data_min_1.visibility = View.INVISIBLE
            timer_data_min_1_semicolon.visibility = View.INVISIBLE
            timer_data_sec_1.visibility = View.VISIBLE
            timer_data_min_2.visibility = View.VISIBLE
            timer_data_2_semicolon.visibility = View.INVISIBLE
            timer_data_sec_2.visibility = View.INVISIBLE

            val value = remainTimeAndCnt.toInt() % 60
            val formattedValue = String.format("%02d", value)

            timer_data_min_2.text = formattedValue

            timer_and_cnt_data_slash.text = ":"
        }

        if((remainTimeAndCnt.toInt() and 0x80) == 0x80) { // 남은 운동 횟수
            cnt_icon.visibility = View.VISIBLE
            cnt_data_1.visibility = View.VISIBLE
            cnt_data_text.visibility = View.VISIBLE
            cnt_data_2.visibility = View.VISIBLE
            cnt_data_text_2.visibility = View.VISIBLE

            timer_icon.visibility = View.INVISIBLE
            timer_data_min_1.visibility = View.INVISIBLE
            timer_data_min_1_semicolon.visibility = View.INVISIBLE
            timer_data_sec_1.visibility = View.INVISIBLE
            timer_data_min_2.visibility = View.INVISIBLE
            timer_data_2_semicolon.visibility = View.INVISIBLE
            timer_data_sec_2.visibility = View.INVISIBLE

            cnt_data_1.text = (remainTimeAndCnt.toInt() and 0x7F).toString()

            timer_and_cnt_data_slash.text = "/"
        }
        else { // 남은 운동 시간
            cnt_icon.visibility = View.INVISIBLE
            cnt_data_1.visibility = View.INVISIBLE
            cnt_data_text.visibility = View.INVISIBLE
            cnt_data_2.visibility = View.INVISIBLE
            cnt_data_text_2.visibility = View.INVISIBLE

            timer_icon.visibility = View.VISIBLE
            timer_data_min_1.visibility = View.INVISIBLE
            timer_data_min_1_semicolon.visibility = View.INVISIBLE
            timer_data_sec_1.visibility = View.VISIBLE
            timer_data_min_2.visibility = View.VISIBLE
            timer_data_2_semicolon.visibility = View.INVISIBLE
            timer_data_sec_2.visibility = View.INVISIBLE

            timer_data_sec_1.text = (remainTimeAndCnt.toInt()/60).toString()

            timer_and_cnt_data_slash.text = ":"
        }

        // Ble_Data 객체를 Log로 출력
        Log.d("운동 정보 화면에서의 데이터", bleData.toString())

        return bleData
    }

    private var bluetoothAdapter: BluetoothAdapter? = null

    private var lastReceivedData: String? = null

    private var lastReceivedData_exercise_image: String? = null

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

    // 어깨 운동 이미지 전역 변수
    private lateinit var shoulder_up : ImageView
    private lateinit var shoulder_semiup : ImageView
    private lateinit var shoulder_mid : ImageView
    private lateinit var shoulder_semidown : ImageView
    private lateinit var shoulder_down : ImageView

    // 무릎 운동 이미지 전역 변수
    private lateinit var knee_up : ImageView
    private lateinit var knee_semiup : ImageView
    private lateinit var knee_mid : ImageView
    private lateinit var knee_semidown : ImageView
    private lateinit var knee_down : ImageView

    // 팔꿈치 운동 이미지 전역 변수
    private lateinit var elbow_up : ImageView
    private lateinit var elbow_semiup : ImageView
    private lateinit var elbow_mid : ImageView
    private lateinit var elbow_semidown : ImageView
    private lateinit var elbow_down : ImageView

    // 손목 운동 이미지 전역 변수
    private lateinit var wrist_up : ImageView
    private lateinit var wrist_mid : ImageView
    private lateinit var wrist_down : ImageView

    // 발목 운동 이미지 전역 변수
    private lateinit var ankle_up : ImageView
    private lateinit var ankle_mid : ImageView
    private lateinit var ankle_down : ImageView

    // 실시간 운동 시간 이미지 및 텍스트 전역 변수
    private lateinit var timer_icon : ImageView
    private lateinit var timer_data_min_1 : TextView
    private lateinit var timer_data_min_1_semicolon : TextView
    private lateinit var timer_data_sec_1 : TextView
    private lateinit var timer_data_min_2 : TextView
    private lateinit var timer_data_2_semicolon : TextView
    private lateinit var timer_data_sec_2 : TextView

    // 실시간 운동 횟수 이미지 및 텍스트 전역 변수
    private lateinit var cnt_icon : ImageView
    private lateinit var cnt_data_1 : TextView
    private lateinit var cnt_data_text : TextView
    private lateinit var cnt_data_2 : TextView
    private lateinit var cnt_data_text_2 : TextView

    //상한각 하한각 변수
    private lateinit var degree_time_icon_up_degree_data : TextView
    private lateinit var degree_time_icon_down_degree_data : TextView

    //상한정지시간 하한정지시간 변수
    private lateinit var degree_time_icon_up_time_data : TextView
    private lateinit var degree_time_icon_down_time_data : TextView

    //운동 부위 변수
    private lateinit var exercise_type_text : TextView

    //등속 운동, 가속 운동, 적응 운동, 집중 운동 변수
    private lateinit var constant_speed_image : ImageView
    private lateinit var plus_speed_image : ImageView
    private lateinit var mode_text : TextView

    //운동 속도 변수
    private lateinit var exercise_speed_data : TextView

    //현재 각도 변수
    private lateinit var degree_data : TextView
    private lateinit var timer_and_cnt_data_slash : TextView
    private lateinit var exercise_arrow : ImageView
    private lateinit var exercise_arrow_up : ImageView

    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.xml.activity_main4)

        val home_btn: Button = findViewById(R.id.home_btn)

        val exercise_information_btn: Button = findViewById(R.id.exercise_information_btn)

        val exersise_degree_measure_report_btn: Button = findViewById(R.id.exersise_degree_measure_report_btn)

        val exersise_report_image_btn: Button = findViewById(R.id.exersise_report_image_btn)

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

        // findViewById로 블루투스 연결 여부 이미지 초기화
        blu_connet_o = findViewById<ImageView>(R.id.blu_connet_o)
        blu_connet_x = findViewById<ImageView>(R.id.blu_connet_x)

        // findViewById로 어깨 운동 이미지 초기화
        shoulder_up = findViewById<ImageView>(R.id.shoulder_up)
        shoulder_semiup = findViewById<ImageView>(R.id.shoulder_semiup)
        shoulder_mid = findViewById<ImageView>(R.id.shoulder_mid)
        shoulder_semidown = findViewById<ImageView>(R.id.shoulder_semidown)
        shoulder_down = findViewById<ImageView>(R.id.shoulder_down)

        // findViewById로 무릎 운동 이미지 초기화
        knee_up = findViewById<ImageView>(R.id.knee_up)
        knee_semiup = findViewById<ImageView>(R.id.knee_semiup)
        knee_mid = findViewById<ImageView>(R.id.knee_mid)
        knee_semidown = findViewById<ImageView>(R.id.knee_semidown)
        knee_down = findViewById<ImageView>(R.id.knee_down)

        // findViewById로 팔꿈치 운동 이미지 초기화
        elbow_up = findViewById<ImageView>(R.id.elbow_up)
        elbow_semiup = findViewById<ImageView>(R.id.elbow_semiup)
        elbow_mid = findViewById<ImageView>(R.id.elbow_mid)
        elbow_semidown = findViewById<ImageView>(R.id.elbow_semidown)
        elbow_down = findViewById<ImageView>(R.id.elbow_down)

        // findViewById로 손목 운동 이미지 초기화
        wrist_up = findViewById<ImageView>(R.id.wrist_up)
        wrist_mid = findViewById<ImageView>(R.id.wrist_mid)
        wrist_down = findViewById<ImageView>(R.id.wrist_down)

        // findViewById로 발목 운동 이미지 초기화
        ankle_up = findViewById<ImageView>(R.id.ankle_up)
        ankle_mid = findViewById<ImageView>(R.id.ankle_mid)
        ankle_down = findViewById<ImageView>(R.id.ankle_down)

        // findViewById로 실시간 운동 시간 이미지 및 텍스트 초기화
        timer_icon = findViewById<ImageView>(R.id.timer_icon)
        timer_data_min_1 = findViewById<TextView>(R.id.timer_data_min_1)
        timer_data_min_1_semicolon = findViewById<TextView>(R.id.timer_data_min_1_semicolon)
        timer_data_sec_1 = findViewById<TextView>(R.id.timer_data_sec_1)
        timer_data_min_2 = findViewById<TextView>(R.id.timer_data_min_2)
        timer_data_2_semicolon = findViewById<TextView>(R.id.timer_data_2_semicolon)
        timer_data_sec_2 = findViewById<TextView>(R.id.timer_data_sec_2)

        // findViewById로 실시간 운동 횟수 이미지 및 텍스트 초기화
        cnt_icon = findViewById<ImageView>(R.id.cnt_icon)
        cnt_data_1 = findViewById<TextView>(R.id.cnt_data_1)
        cnt_data_text = findViewById<TextView>(R.id.cnt_data_text)
        cnt_data_2 = findViewById<TextView>(R.id.cnt_data_2)
        cnt_data_text_2 = findViewById<TextView>(R.id.cnt_data_text_2)

        // findViewById로 상한각,하한각 텍스트 초기화
        degree_time_icon_up_degree_data = findViewById<TextView>(R.id.degree_time_icon_up_degree_data)
        degree_time_icon_down_degree_data = findViewById<TextView>(R.id.degree_time_icon_down_degree_data)

        // findViewById로 상한각,하한각 텍스트 초기화
        degree_time_icon_up_time_data = findViewById<TextView>(R.id.degree_time_icon_up_time_data)
        degree_time_icon_down_time_data = findViewById<TextView>(R.id.degree_time_icon_down_time_data)

        // findViewById로 운동 부위 텍스트 초기화
        exercise_type_text = findViewById<TextView>(R.id.exercise_type_text)

        // findViewById로 운동 모드 텍스트 초기화
        constant_speed_image = findViewById<ImageView>(R.id.constant_speed_image)
        plus_speed_image = findViewById<ImageView>(R.id.plus_speed_image)
        mode_text = findViewById<TextView>(R.id.mode_text)

        // findViewById로 운동 속도 텍스트 초기화
        exercise_speed_data = findViewById<TextView>(R.id.exercise_speed_data)

        // findViewById로 현재 각도 텍스트 초기화
        degree_data = findViewById<TextView>(R.id.degree_data)
        timer_and_cnt_data_slash = findViewById<TextView>(R.id.timer_and_cnt_data_slash)
        exercise_arrow = findViewById<ImageView>(R.id.exercise_arrow)
        exercise_arrow_up = findViewById<ImageView>(R.id.exercise_arrow_up)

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
    }

    override fun onDestroy() {
        super.onDestroy()
        // BroadcastReceiver 등록 해제
        unregisterReceiver(dataErrorReceiver)
    }


    // 뒤로가기 버튼 이벤트 핸들러
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        //뒤로가기 버튼을 눌렀을 때 처리
        if (keyCode === KeyEvent.KEYCODE_BACK) {
            // intent를 활용해서 액티비티 이동하기 및 소리 출력 여부 변수 값 다른 액티비티로 이동
            val intent = Intent(this, MainActivity2::class.java)
            startActivity(intent)
            finish()
        }
        return super.onKeyDown(keyCode, event)
    }
}