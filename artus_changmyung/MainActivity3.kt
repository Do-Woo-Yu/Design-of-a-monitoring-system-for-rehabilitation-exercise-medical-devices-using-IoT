package com.example.artus_changmyung

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.ToggleButton
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityCompat.startActivityForResult
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.IOException
import java.lang.Exception
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID


// 블루투스 스캔 화면===================================================================================================================
class MainActivity3 : ComponentActivity() {

    // 브로드캐스트 리시버 등록 여부를 추적하는 변수
    private var isReceiverRegistered = false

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
        Log.d("블루투스 연결 화면에서의 데이터", bleData.toString())

        return bleData
    }

    private fun hasOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!hasOverlayPermission()) {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivityForResult(intent, REQUEST_OVERLAY_PERMISSION)
            }
        }
    }

    private val REQUEST_OVERLAY_PERMISSION = 1234

    private fun requestIgnoreBatteryOptimizations() {
        // 배터리 최적화 무시 설정 화면 열기
        val intent = Intent()
        intent.action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
        val uri = Uri.parse("package:${packageName}")
        intent.data = uri
        startActivity(intent)
    }

    // Bluetooth Device Scan을 위한 Permission 확인하기
    private val REQUEST_ENABLE_BT = 1

    // 안드로이드 버전에 따라서 권한 승인 요청이 달라짐
    private val REQUEST_ALL_PERMISSION = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        6
    } else {
        1
    }

    private val PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

    private var bluetoothAdapter: BluetoothAdapter? = null

    // Bluetooth Device Scan 하는 변수
    private var scanning: Boolean = false // scan중인지 나타내는 state 변수
    private var devicesArr = ArrayList<BluetoothDevice>() // scan한 Device를 담는 배열
    private val SCAN_PERIOD = 10000 // 스캔 시간 (10초로 수정)
    private val handler = Handler()

    private lateinit var viewManager: RecyclerView.LayoutManager
    private lateinit var recyclerViewAdapter: RecyclerViewAdapter

    private var lastReceivedData: String? = null

    private val dataErrorReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null && intent.action == "BluetoothDataError") {
                val bluetoothDataError = intent.getStringExtra("errorMessage")

                if (bluetoothDataError != null && bluetoothDataError != lastReceivedData) {
                    lastReceivedData = bluetoothDataError

                    blu_connet_o.visibility = View.GONE
                    blu_connet_x.visibility = View.VISIBLE

                    Log.d("BluetoothDataError는", "$bluetoothDataError")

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

    // 홈화면에서 블루투스 연결여부 변수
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


    private val mReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device =
                        intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                    device?.let {
                        if (!devicesArr.contains(device) && device.name != null) {
                            devicesArr.add(device)
                            recyclerViewAdapter.notifyDataSetChanged()
                        }
                    }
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

    private fun scanDevice(state: Boolean) {
        if (state) {
            handler.postDelayed({
                scanning = false
                bluetoothAdapter?.cancelDiscovery()
            }, SCAN_PERIOD.toLong())
            scanning = true
            devicesArr.clear()
            recyclerViewAdapter.notifyDataSetChanged()
            bluetoothAdapter?.startDiscovery()
            if(bluetoothAdapter?.isEnabled == true) {
                Toast.makeText(this, "기기를 스캔중입니다", Toast.LENGTH_SHORT).show()
            }
        } else {
            scanning = false
            bluetoothAdapter?.cancelDiscovery()
        }
    }

    // Bluetooth Device Scan을 위한 Permission 확인하기
    private fun hasPermissions(context: Context?, permissions: Array<String>): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && context != null && permissions != null) {
            for (permission in permissions) {
                if (ActivityCompat.checkSelfPermission(context, permission)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    return false
                }
            }
        }
        return true
    }

    // Permission 확인
    @RequiresApi(Build.VERSION_CODES.M)
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String?>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_ALL_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permissions granted!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Permissions must be granted", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_OVERLAY_PERMISSION) {
            if (hasOverlayPermission()) {
                Toast.makeText(this, "Overlay permission granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Overlay permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.xml.activity_main3)

        // 배터리 최적화 무시 권한 요청
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val packageName = packageName
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val isIgnoring = pm.isIgnoringBatteryOptimizations(packageName)
            if (!isIgnoring) {
                requestIgnoreBatteryOptimizations()
            }
        }

        // Overlay 권한 요청
        requestOverlayPermission()

        val filter = IntentFilter(BluetoothDevice.ACTION_FOUND)

        val scanBtn: Button = findViewById(R.id.scanBtn)
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        viewManager = LinearLayoutManager(this)

        val home_btn: Button = findViewById(R.id.home_btn)

        val exercise_information_btn: Button = findViewById(R.id.exercise_information_btn)

        val exersise_degree_measure_report_btn: Button = findViewById(R.id.exersise_degree_measure_report_btn)

        val exersise_report_image_btn: Button = findViewById(R.id.exersise_report_image_btn)

        // findViewById로 블루투스 연결 여부 이미지 초기화
        blu_connet_o = findViewById<ImageView>(R.id.blu_connet_o)
        blu_connet_x = findViewById<ImageView>(R.id.blu_connet_x)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // BroadcastReceiver 등록
            val filter_3 = IntentFilter("BluetoothDataError")
            registerReceiver(dataErrorReceiver, filter_3, Context.RECEIVER_EXPORTED)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter = IntentFilter("receivedData_flag") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(broadcastReceiver, intentFilter, Context.RECEIVER_EXPORTED)

            registerReceiver(mReceiver, filter, Context.RECEIVER_EXPORTED)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter_motion_type = IntentFilter("Motion_Type") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Motion_Type_broadcastReceiver, intentFilter_motion_type, Context.RECEIVER_EXPORTED)
            isReceiverRegistered = true // 리시버가 등록되었음을 표시
        } else {
            // BroadcastReceiver 등록
            val filter_3 = IntentFilter("BluetoothDataError")
            registerReceiver(dataErrorReceiver, filter_3)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter = IntentFilter("receivedData_flag") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(broadcastReceiver, intentFilter)

            registerReceiver(mReceiver, filter)

            // ********************************************브로드캐스트 리시버 등록*************************************************(중요!!)
            val intentFilter_motion_type = IntentFilter("Motion_Type") // 브로드캐스트 액션을 동일하게 설정
            registerReceiver(Motion_Type_broadcastReceiver, intentFilter_motion_type)
            isReceiverRegistered = true // 리시버가 등록되었음을 표시
        }

        recyclerViewAdapter = RecyclerViewAdapter(devicesArr)
        recyclerViewAdapter.mListener = object : RecyclerViewAdapter.OnItemClickListener {
            override fun onClick(view: View, position: Int) {
                scanDevice(false)
                val device = devicesArr[position]
                // 클래식 모드 장치 선택 시 동작 추가
                connectDevice(device)
            }
        }
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView).apply {
            layoutManager = viewManager
            adapter = recyclerViewAdapter
        }

        home_btn.setOnClickListener { v: View? ->
            if (!hasPermissions(this, PERMISSIONS)) {
                requestPermissions(PERMISSIONS, REQUEST_ALL_PERMISSION)
            }else {
                // 액티비티가 종료될 때 브로드캐스트 리시버 해제
                unregisterReceiver(broadcastReceiver)
                unregisterReceiver(Motion_Type_broadcastReceiver)
                super.onDestroy()
                Toast.makeText(this, "홈 화면", Toast.LENGTH_SHORT).show()
                val intent_2 = Intent(this, MainActivity2::class.java)
                startActivity(intent_2)
                finish()
            }
        }

        exercise_information_btn.setOnClickListener { v: View? ->
            if (!hasPermissions(this, PERMISSIONS)) {
                requestPermissions(PERMISSIONS, REQUEST_ALL_PERMISSION)
            }else {
                // 액티비티가 종료될 때 브로드캐스트 리시버 해제
                unregisterReceiver(broadcastReceiver)
                unregisterReceiver(Motion_Type_broadcastReceiver)
                super.onDestroy()
                Toast.makeText(this, "운동 정보 화면", Toast.LENGTH_SHORT).show()
                val intent_4 = Intent(this, MainActivity4::class.java)
                startActivity(intent_4)
                finish()
            }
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

        if (bluetoothAdapter != null) {
            if (bluetoothAdapter?.isEnabled == false) {
                scanBtn.isVisible = true
            } else {
                scanBtn.isVisible = true
            }
        }

        // scanBtn을 누르면, Permission 검사 함수를 통해 필요 Permission을 요청한 후, ScanDevice(true)를 통해 Bluetooth Device Scan을 실행
        scanBtn.setOnClickListener { v: View? ->
            bluetoothOnOff()
            devicesArr.clear()
            recyclerViewAdapter.notifyDataSetChanged()
            if (!hasPermissions(this, PERMISSIONS)) {
                requestPermissions(PERMISSIONS, REQUEST_ALL_PERMISSION)
            }else {
                scanDevice(true)
            }
        }
    }

    private fun bluetoothOnOff() {
        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()

        if (bluetoothAdapter == null) {
            // 장치가 블루투스를 지원하지 않음
            Log.d("bluetoothAdapter", "Device doesn't support Bluetooth")
        } else {
            // 블루투스가 꺼져 있는 경우 활성화 요청
            if (!bluetoothAdapter.isEnabled) {
                // BLUETOOTH_CONNECT 권한 체크
                if (ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    // 권한 요청
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                        REQUEST_ENABLE_BT
                    )
                } else {
                    // 권한이 이미 허용되어 있으면 블루투스 활성화 인텐트 실행
                    val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                    startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
                }
            }
        }
    }

    // 클래식 블루투스 장치와 연결하는 함수
    private fun connectDevice(device: BluetoothDevice) {
        val deviceName = device.name

        val serviceIntent = Intent(this, BluetoothService::class.java)
        startService(serviceIntent)

        // "ARTUS"로 시작하지 않는 기기의 연결을 실패 처리
        if (deviceName == null || !deviceName.startsWith("ARTUS")) {
            if (this.isFinishing || this.isDestroyed) {
                return
            }

            Handler(Looper.getMainLooper()).post {
                val dialog = AlertDialog.Builder(this)
                    .setTitle("Connection Error")
                    .setMessage("The device does not support the required service.")
                    .setCancelable(false)
                    .setPositiveButton("OK") { _, _ ->
                        finish()
                        val intent = Intent(this, MainActivity3::class.java)
                        startActivity(intent)
                    }
                    .create()

                dialog.show()
            }
            return
        }

        val uuid = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb") // SPP 프로파일을 위한 UUID

        val intentMainActivity2 = Intent(this, MainActivity2::class.java)

        // 액티비티가 종료될 때 브로드캐스트 리시버 해제
        super.onDestroy()

        // MainActivity2를 시작하도록 수정
        startActivity(intentMainActivity2)

        finish()

        val intent = Intent(this, BluetoothService::class.java)
        intent.putExtra("device", device)
        startService(intent)
    }

    // RecyclerView를 통해 스캔한 기기 리스트 보여주기
    class RecyclerViewAdapter(private val myDataset: ArrayList<BluetoothDevice>) :
        RecyclerView.Adapter<RecyclerViewAdapter.MyViewHolder>() {

        var mListener: OnItemClickListener? = null

        interface OnItemClickListener {
            fun onClick(view: View, position: Int)
        }

        class MyViewHolder(val linearView: LinearLayout) : RecyclerView.ViewHolder(linearView)

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int
        ): RecyclerViewAdapter.MyViewHolder {
            // create a new view
            val linearView = LayoutInflater.from(parent.context)
                .inflate(R.xml.recyclerview_item, parent, false) as LinearLayout
            return MyViewHolder(linearView)
        }

        override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
            val itemName: TextView = holder.linearView.findViewById(R.id.item_name)

            itemName.text = myDataset[position].name
            if (mListener != null) {
                holder?.itemView?.setOnClickListener { v ->
                    mListener?.onClick(v, position)
                }
            }
        }

        override fun getItemCount() = myDataset.size
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isReceiverRegistered) {
            unregisterReceiver(dataErrorReceiver)
            //unregisterReceiver(mReceiver)
            //unregisterReceiver(broadcastReceiver)
            isReceiverRegistered = false
        }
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
                    unregisterReceiver(mReceiver)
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