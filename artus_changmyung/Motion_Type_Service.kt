package com.example.artus_changmyung

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log

class Motion_Type_Service : Service() {

    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var savedData: Map<String, Int>
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        sharedPreferences = getSharedPreferences("ExercisePreferences", Context.MODE_PRIVATE)
        Log.d("운동 부위 알림 서비스 실행", "")

        // 서비스 시작 시 저장된 데이터를 로드하여 로그 출력
        savedData = loadExerciseData()
        Log.d("로드된 데이터 (onCreate)", savedData.toString())

        if (savedData.values.all { it == 0 }) {
            Log.d("초기값 저장", "") // 저장된 값이 아예 없다면 어깨 부위로 초기화

            // 데이터 저장
            saveExerciseData(1, 0, 0, 0, 0)

            // 서비스 시작 시 저장된 데이터를 로드하여 로그 출력
            savedData = loadExerciseData()
            Log.d("초기값 저장후 로드된 데이터 (onCreate)", savedData.toString())
        }

        sendMotionTypeDataPeriodically()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("intent값은", "$intent")
        if (intent != null) {
            val extras = intent.extras
            if (extras != null) {
                val shoulderExer = extras.getInt("shoulder_exer", 0)
                val elbowExer = extras.getInt("elbow_exer", 0)
                val kneeExer = extras.getInt("knee_exer", 0)
                val wristExer = extras.getInt("wrist_exer", 0)
                val ankleExer = extras.getInt("ankle_exer", 0)

                Log.d("받은 데이터", "Shoulder: $shoulderExer, Elbow: $elbowExer, Knee: $kneeExer, Wrist: $wristExer, Ankle: $ankleExer")

                // 데이터 저장
                saveExerciseData(shoulderExer, elbowExer, kneeExer, wristExer, ankleExer)

                // 데이터 저장 후 다시 로드하여 로그 출력
                savedData = loadExerciseData()
                Log.d("로드된 데이터 (onStartCommand)", savedData.toString())
            } else {
                Log.d("intent Extras가 null", "Intent extras are null")
            }
        } else {
            Log.d("intent가 null", "Intent is null")
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun saveExerciseData(shoulderExer: Int, elbowExer: Int, kneeExer: Int, wristExer: Int, ankleExer: Int) {
        with(sharedPreferences.edit()) {
            putInt("shoulder_exer", shoulderExer)
            putInt("elbow_exer", elbowExer)
            putInt("knee_exer", kneeExer)
            putInt("wrist_exer", wristExer)
            putInt("ankle_exer", ankleExer)
            apply()
        }
        Log.d("저장된 데이터", "Shoulder: $shoulderExer, Elbow: $elbowExer, Knee: $kneeExer, Wrist: $wristExer, Ankle: $ankleExer")
    }

    private fun loadExerciseData(): Map<String, Int> {
        return mapOf(
            "shoulder_exer" to sharedPreferences.getInt("shoulder_exer", 0),
            "elbow_exer" to sharedPreferences.getInt("elbow_exer", 0),
            "knee_exer" to sharedPreferences.getInt("knee_exer", 0),
            "wrist_exer" to sharedPreferences.getInt("wrist_exer", 0),
            "ankle_exer" to sharedPreferences.getInt("ankle_exer", 0)
        )
    }

    // 200ms마다 운동 부위 데이터를 전송하는 함수
    private fun sendMotionTypeDataPeriodically() {

        val runnable = object : Runnable {
            override fun run() {
                Log.d("모션 타입 데이터 전송", savedData.toString())

                // Broadcast를 사용하여 앱의 액티비티에 오류 메시지 전송
                val intent_motion_type = Intent("Motion_Type")
                intent_motion_type.putExtra("MotionType", savedData.toString())
                sendBroadcast(intent_motion_type)

                // 200ms 후에 다시 실행
                handler.postDelayed(this, 200)
            }
        }

        // 처음 실행
        handler.post(runnable)
    }
}