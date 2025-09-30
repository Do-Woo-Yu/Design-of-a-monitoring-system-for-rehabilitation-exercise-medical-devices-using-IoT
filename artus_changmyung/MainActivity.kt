package com.example.artus_changmyung

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

// 어플 최초 실행시 로딩 화면===================================================================================================================

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // XML 화면 출력(첫 시작 화면)
            setContentView(R.xml.activity_main)


            // 2초 후에 블루투스 스캔화면으로 전환
            Handler().postDelayed({
                val motionserviceIntent = Intent(this, Motion_Type_Service::class.java)
                startService(motionserviceIntent)
                val intent = Intent(this, MainActivity3::class.java)
                startActivity(intent)
                finish() // 현재 액티비티 종료
            }, 2000) // 2초
        }
    }
}
