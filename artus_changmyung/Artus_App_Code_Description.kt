package com.example.artus_changmyung

class Artus_App_Code_Description {
    /** Artus App 코드 설명 **/

    /** 어플 처음 실행시 나타나는 권한 설정 ( 중요 !!!!! )
     * 안드로이드 9버전 이상부터는 위치 권한,알림 권한, 근처 기기 권한, 블루투스 스캔 권한이 필요함 따라서 모두 권한을 승인 해야지만 블루투스 연결이 가능함
     * 또한 안드로이드 9버전 이상부터는 백그라운드에서 어플을 자동으로 절전 모드로 바꿔 배터리 효율를 높이려하기에 배터리 최적화를 무시해야지 백그라운드에서도 블루투스 연결이 안끊김
     * 운동각 측정 완료시나 운동이 종료되었을때 자동으로 어플에 데이터가 담기도록 하려면 어플이 다른 앱보다 항상 위에 표시도록 허용해야함 따라서 다른 앱위에 표시 권한도 허용해주어야한다.
     *
     * 어플을 처음 실행하면 나타나는 권한은 무조건 전부 승인 해야지 어플이 정상적으로 작동할것이다(중요!!!!!!!!!!)
     **/

    /** 각각의 액티비티 설명
     MainActivity : 어플 처음 시작시 2초간 로딩 화면
     MainActivity2 : 홈 화면
     MainACtivity3 : 블루투스 스캔 화면
     MainACtivity4 : 운동 정보 화면
     MainACtivity_Option : 환경 설정 화면

     MainACtivity5 : 운동각 측정 화면(어깨)
     MainACtivity6 : 운동 기록 화면(어깨)

     MainACtivity7 : 운동각 측정 화면(팔꿈치)
     MainACtivity8 : 운동 기록 화면(팔꿈치)

     MainACtivity9 : 운동각 측정 화면(무릎)
     MainACtivity10 : 운동 기록 화면(무릎)

     MainACtivity11 : 운동각 측정 화면(손목)
     MainACtivity12 : 운동 기록 화면(손목)

     MainACtivity13 : 운동각 측정 화면(발목)
     MainACtivity14 : 운동 기록 화면(발목)


     MainActivity 5,7,9,11,13( 홀수 ) = 운동각 측정 화면( 어깨, 팔꿈치, 무릎, 손목, 발목 )

     MainActivity 6,8,10,12,14( 짝수 ) = 운동 기록 화면( 어깨, 팔꿈치, 무릎, 손목, 발목 )

     BluetoothService = 블루투스 연결시 백그라운드 서비스(모터 드라이버 데이터 전달)
     Motion_Type_Service = 어플실행시 백그라운드 서비스(운동 부위 데이터 전달)

     EventDecorator = 운동각 측정 기록 화면이나 운동 기록 화면의 캘린더에서 운동종료나 측정완료시 해당 날짜에 데이터가 저장되면서 해당날짜에 점을 찍히게 해줌
     DecoratorRemover = 운동각 측정 기록 화면이나 운동 기록 화면의 캘린더에서 데이터 초기화시 해당 날짜에 있던 점을 삭제시켜줌

     MonthYearPickerDialog = 운동각 측정 기록 화면이나 운동 기록 화면에서의 캘린더에서 년을 누르면 년이랑 달로 자유롭게 이동할수있는 팝업창을 띄움.

     TodayDecorator = 운동각 측정 기록 화면이나 운동 기록 화면에서의 캘린더에서 현재 날짜에 데코레이터를 부여함(글짜크기를 크고 색깔을 진하게)
     SaturadayDecorator = 운동각 측정 기록 화면이나 운동 기록 화면에서의 캘린더에서 토요일 날짜에 데코레이터를 부여함(하늘색)
     SundayDecorator = 운동각 측정 기록 화면이나 운동 기록 화면에서의 캘린더에서(빨간색)
     **/

     /** 각각의 xml 설명
      activity_main.xml : Logo화면
      activity_main2.xml : 홈 화면
      activity_main3.xml : 블루투스 스캔 화면
      activity_main4.xml : 운동 정보 화면
      activity_main5.xml : 운동각 측정 기록 화면(어깨)
      activity_main6.xml : 운동각 기록 화면(어깨)
      activity_main7.xml : 운동각 측정 기록 화면(팔꿈치)
      activity_main8.xml : 운동각 기록 화면(팔꿈치)
      activity_main9.xml : 운동각 측정 기록 화면(무릎)
      activity_main10.xml : 운동각 기록 화면(무릎)
      activity_main11.xml : 운동각 측정 기록 화면(손목)
      activity_main12.xml : 운동각 기록 화면(손목)
      activity_main13.xml : 운동각 측정 기록 화면(발목)
      activity_main14.xml : 운동각 기록 화면(발목)
      activity_main_option.xml : 환경설정 화면

      custom_dialog.xml : 블루투스 연결실패 팝업창
      custom_dialog_2.xml : 블루투스 연결 해제 팝업창
      custom_dialog_delete.xml : 환경설정에서 운동각 측정 기록 삭제 팝업창
      custom_dialog_delete_2.xml : 환경설정에서 운동 기록 삭제 팝업창
     
      shoulder_motion_type_change_popup.xml : 환경설정에서 어깨 운동 부위 설정 팝업창
      elbow_motion_type_change_popup.xml : 환경설정에서 팔꿈치 운동 부위 설정 팝업창
      knee_motion_type_change_popup.xml : 환경설정에서 무릎 운동 부위 설정 팝업창
      wrist_motion_type_change_popup.xml : 환경설정에서 손목 운동 부위 설정 팝업창
      ankle_motion_type_change_popup.xml : 환경설정에서 발목 운동 부위 설정 팝업창

      date_click_2_second_dialog_shoulder.xml : 운동각 측정 기록 팝업창(날짜를 2초간 누르면)-시간, 어깨,팔꿈치,무릎,손목,발목 운동각 측정 기록 팝업창은 전부 이 xml 사용함
      another_popup_shoulder.xml : 운동각 측정 기록 팝업창에서 시간을 누르면 해당 시간에 기록된 어깨 측정 상한각, 하한각이 뜸
      another_popup_elbow.xml : 운동각 측정 기록 팝업창에서 시간을 누르면 해당 시간에 기록된 팔꿈치 측정 상한각, 하한각이 뜸
      another_popup_knee.xml : 운동각 측정 기록 팝업창에서 시간을 누르면 해당 시간에 기록된 무릎 측정 상한각, 하한각이 뜸
      another_popup_wrist.xml : 운동각 측정 기록 팝업창에서 시간을 누르면 해당 시간에 기록된 손목 측정 상한각, 하한각이 뜸
      another_popup_ankle.xml : 운동각 측정 기록 팝업창에서 시간을 누르면 해당 시간에 기록된 발목 측정 상한각, 하한각이 뜸
      measure_degree_data_delete_dialog.xml : 운동각 측정 기록 팝업창에서 해당 측정 기록 데이터를 삭제하는 팝업창, 어깨,팔꿈치,무릎,손목,발목 운동각 측정 기록 팝업창은 전부 이 xml 사용함

      date_click_2_second_dialog_exer_report_shoulder.xml : 운동 기록 팝업창(날짜를 2초간 누르면)-시간, 어깨,팔꿈치,무릎,손목,발목 전부 이 xml을 공유해서 사용함
      another_popup_shoulder2.xml : 운동 기록 팝업창에서 시간을 누르면 해당 시간에 기록된 운동 데이터가 뜸, 어깨,팔꿈치,무릎,손목,발목 운동기록 화면의 팝업창은 전부 이 xml 사용함
      report_exercise_data_delet_dialog_6.xml : 운동 기록 팝업창에서 해당 운동 기록 데이터를 삭제하는 팝업창, 어깨,팔꿈치,무릎,손목,발목 운동 기록 팝업창은 전부 이 xml 사용함

      recyclerview_item.xml : 블루투스 기기 스캔 목록 xml
      month_year_picker_dialog.xml : 운동각 측정 기록이나 운동 기록 화면의 캘린더에서 년을 누르면 년이랑 달로 자유롭게 이동할수있는 팝업창을 띄움.
      **/

     /** MainActivity(Logo 화면) 코드 관련 설명
      * 어플 실행시 부팅 화면이 나오고 2초후에 MainActivity3(블루투스 스캔화면)으로 이동한다.
      **/

     /** MainActivity3(블루투스 스캔 화면) 코드 관련 설명
      * 어플을 처음 실행하였을때는 권한 승인 창이 뜸(권한이 이미 승인 되었다면 그다음 어플 실행시부터는 권한 승인 요구 창이 뜨지 않는다)
      * /** 어플 처음 실행시 나타나는 권한 설정 ( 중요 !!!!! )
      *      * 안드로이드 9버전 이상부터는 위치 권한,알림 권한, 근처 기기 권한, 블루투스 스캔 권한이 필요함 따라서 모두 권한을 승인 해야지만 블루투스 연결이 가능함
      *      * 또한 안드로이드 9버전 이상부터는 백그라운드에서 어플을 자동으로 절전 모드로 바꿔 배터리 효율를 높이려하기에 배터리 최적화를 무시해야지 백그라운드에서도 블루투스 연결이 안끊김
      *      * 운동각 측정 완료시나 운동이 종료되었을때 자동으로 어플에 데이터가 담기도록 하려면 어플이 다른 앱보다 항상 위에 표시도록 허용해야함 따라서 다른 앱위에 표시 권한도 허용해주어야한다.
      *      *
      *      * 어플을 처음 실행하면 나타나는 권한은 무조건 전부 승인 해야지 어플이 정상적으로 작동할것이다(중요!!!!!!!!!!)
      * **/
      * 블루투스 스캔목록에서 기기와 연결하려고 할때는 Artus로 시작하는 블루투스 장치 이름이 아니라면 연결할수없으며 다시 블루투스 스캔 화면으로 이동하게 된다.(모터드라이버에서 블루투스 모듈 이름 바꾸기)
      * 블루투스 연결시 BluetoothService로 부터 데이터를 받는다(broadcastReceiver).
      * 블루투스 연결이 끊겼다면 블루투스 연결이 끊김 알림을 BluetoothService로 부터 받아(dataErrorReceiver) 연결 끊김 팝업창이 뜨며 확인 버튼을 누르면 블루투스 스캔 화면(MainActivity3 화면)으로 이동한다.
      * Motion_Type_Service로 부터 현재 운동 부위 데이터를 받아(Motion_Type_broadcastReceiver) 운동각 측정 기록 화면이나 운동 기록 화면으로 이동할때 어느 부위가 실행될지 결정한다.
      **/

     /** MainActivity2(홈 화면) 코드 관련 설명
      * sharedPreferences을 사용하여 가장 최근에 한 운동 데이터(운동부위,상한각,하한각,운동시간,운동횟수,남은 운동시간 및 운동 횟수)를 저장하고 불러온다.
      * 블루투스 연결시 BluetoothService로 부터 데이터를 받아(broadcastReceiver) 운동 데이터를 저장하고 UI를 업데이트(assignDataToBleData)한다.
      * 블루투스 연결이 끊겼다면 블루투스 연결이 끊김 알림을 BluetoothService로 부터 받아(dataErrorReceiver) 연결 끊김 팝업창이 뜨며 확인 버튼을 누르면 블루투스 스캔 화면(MainActivity3 화면)으로 이동한다.
      * Motion_Type_Service로 부터 현재 운동 부위 데이터를 받아(Motion_Type_broadcastReceiver) 운동각 측정 기록 화면이나 운동 기록 화면으로 이동할때 어느 부위가 실행될지 결정한다.
      **/

     /** MainActivity4(운동 정보 화면) 코드 관련 설명
      * 블루투스 연결시 BluetoothService로 부터 데이터를 받아(broadcastReceiver) UI를 업데이트(assignDataToBleData)한다.
      * 블루투스 연결이 끊겼다면 블루투스 연결이 끊김 알림을 BluetoothService로 부터 받아(dataErrorReceiver) 연결 끊김 팝업창이 뜨며 확인 버튼을 누르면 블루투스 스캔 화면(MainActivity3 화면)으로 이동한다.
      * Motion_Type_Service로 부터 현재 운동 부위 데이터를 받아(Motion_Type_broadcastReceiver) 운동각 측정 기록 화면이나 운동 기록 화면으로 이동할때 어느 부위가 실행될지 결정한다.
      * 홈화면에서 가장 최근에 했던 운동 데이터를 기억하고 저장하지만 운동 정보 화면에서는 최근에 했던 운동 데이터를 저장하지는 않는다.
      **/

     /** MainActivity_Option(환경설정 화면) 코드 관련 설명
      * 블루투스 연결시 BluetoothService로 부터 데이터를 받아(broadcastReceiver) UI를 업데이트(assignDataToBleData)한다.
      * 블루투스 연결이 끊겼다면 블루투스 연결이 끊김 알림을 BluetoothService로 부터 받아(dataErrorReceiver) 연결 끊김 팝업창이 뜨며 확인 버튼을 누르면 블루투스 스캔 화면(MainActivity3 화면)으로 이동한다.
      * Motion_Type_Service로 부터 현재 운동 부위 데이터를 받아(Motion_Type_broadcastReceiver) 운동각 측정 기록 화면이나 운동 기록 화면으로 이동할때 어느 부위가 실행될지 결정한다.
      * 어깨,팔꿈치,무릎,손목,발목 버튼을 누르면 운동 부위를 바꿀것인지 팝업창(shoulder_motion_type_change_popup외 4)이 뜨며 팝업창에서 확인 버튼을 누르면 setExercise로 선택된 exercise 변수만 1로 설정하며 변경된 데이터를 Motion_Type_Service로 보내서 데이터 저장한다.
      * exercise_degree_measure_report_delete_Button을 누르면 해당 운동 부위의 운동각 측정 기록화면의 데이터를 초기화할것이냐라는 팝업창이 뜨며 확인 버튼을 누르면 해당 운동 부위의 운동각 측정 기록 화면에 exercise_degree_measure_report_delete 데이터를 전송하고 해당 부위의 운동각 측정 기록 화면으로 바로 이동하여 저장된 데이터를 초기화한다.
      * exercise_measure_report_delete_Button을 누르면 해당 운동 부위의 운동 기록화면의 데이터를 초기화할것이냐라는 팝업창이 뜨며 확인 버튼을 누르면 해당 운동 부위의 운동 기록 화면에 exercise_report_delete 데이터를 전송하고 해당 부위의 운동 기록 화면으로 바로 이동하여 저장된 데이터를 초기화한다.
      **/

     /** MainActivity5,7,9,11,13(운동각 측정 기록 화면) 코드 관련 설명
      * 블루투스 연결시 BluetoothService로 부터 데이터를 받아(broadcastReceiver) UI를 업데이트(assignDataToBleData)하고 측정 완료 데이터가 오면(Exer_Report_Receiver) 측정 데이터를 저장한다.
      * 블루투스 연결이 끊겼다면 블루투스 연결이 끊김 알림을 BluetoothService로 부터 받아(dataErrorReceiver) 연결 끊김 팝업창이 뜨며 확인 버튼을 누르면 블루투스 스캔 화면(MainActivity3 화면)으로 이동한다.
      * Motion_Type_Service로 부터 현재 운동 부위 데이터를 받아(Motion_Type_broadcastReceiver) 운동각 측정 기록 화면이나 운동 기록 화면으로 이동할때 어느 부위가 실행될지 결정한다.
      * 현재 날짜(isToday)에만 운동 데이터가 저장된다.
      * 운동각 측정 화면과 운동 기록 화면에서는 각각의 날짜마다 데이터를 10개까지 저장할수있으며 저장할수있는 날짜의 수는 3650일(10년)이다.
      * 따라서 1일당 10개의 데이터를 저장할수있으므로 최대 저장할수있는 데이터의 수는 각각(MainActivity5 ~ 14) 36500개 이다.
      * 운동각 측정 기록 화면과 운동 기록 화면에서는 최근에 저장된 날짜가 다르면 변수값이 +1되며 배열[변수+1]이런식으로 날짜에 데이터가 담긴다.
      * 운동각 측정 기록 화면과 운동 기록 화면에서 데이터를 저장하고 불러올때는 SharedPreferences를 사용한다.
      * 운동각 측정 기록 화면에서는 측정 상한각,측정 하한각의 평균을 그래프로 그리지만 운동 기록화면에서는 운동이 기록된 시간의 갯수로 그래프를 그린다.
      * 캘린더 날짜에 데이터를 수시로 저장하기 위해서는 타이머를 이용(200ms Timer)하여 UI를 자동으로 활성화시켜 해당 날짜에 데이터가 저장되게끔 만들었다(timerTask).
      * 하루에 최대로 저장될수있는 측정 데이터의 수는 10개이며 10개 넘어가면 마지막으로 한 운동 시간을 없애고 그자리에 자동으로 최근에한 측정 데이터를 넣는다.
      * 운동각 측정 기록화면과 운동기록화면에서는 해당 화면에서 날짜가 다음날로 바뀌면 버그 방지를 위해 액티비티를 종료한다.( 해당 액티비티에서는 과거 날짜로 데이터를 저장하려고 하기때문에 버그가 발생할수도있음 )
      * MainActivity_Option으로 부터 exercise_degree_measure_report_delete값을 받아 해당 운동부위 운동각 측정 기록 화면에서의 모든 저장된 데이터를 초기화한다.
      **/

     /** MainActivity6,8,10,12,14(운동 기록 화면) 코드 관련 설명
      * 블루투스 연결시 BluetoothService로 부터 데이터를 받아(broadcastReceiver) UI를 업데이트(assignDataToBleData)하고 운동 종료 데이터가 오면(Exer_Report_Receiver) 운동 데이터를 저장한다. .
      * 블루투스 연결이 끊겼다면 블루투스 연결이 끊김 알림을 BluetoothService로 부터 받아(dataErrorReceiver) 연결 끊김 팝업창이 뜨며 확인 버튼을 누르면 블루투스 스캔 화면(MainActivity3 화면)으로 이동한다.
      * Motion_Type_Service로 부터 현재 운동 부위 데이터를 받아(Motion_Type_broadcastReceiver) 운동각 측정 기록 화면이나 운동 기록 화면으로 이동할때 어느 부위가 실행될지 결정한다.
      * 현재 날짜(isToday)에만 운동 데이터가 저장된다.
      * 운동각 측정 화면과 운동 기록 화면에서는 각각의 날짜마다 데이터를 10개까지 저장할수있으며 저장할수있는 날짜의 수는 3650일(10년)이다.
      * 따라서 1일당 10개의 데이터를 저장할수있으므로 최대 저장할수있는 데이터의 수는 각각(MainActivity5 ~ 14) 36500개 이다.
      * 운동각 측정 기록 화면과 운동 기록 화면에서는 최근에 저장된 날짜가 다르면 변수값이 +1되며 배열[변수+1]이런식으로 날짜에 데이터가 담긴다.
      * 운동각 측정 기록 화면과 운동 기록 화면에서 데이터를 저장하고 불러올때는 SharedPreferences를 사용한다.
      * 운동각 측정 기록 화면에서는 측정 상한각,측정 하한각의 평균을 그래프로 그리지만 운동 기록화면에서는 운동이 기록된 시간의 갯수로 그래프를 그린다.
      * 캘린더 날짜에 데이터를 수시로 저장하기 위해서는 타이머를 이용(200ms Timer)하여 UI를 자동으로 활성화시켜 해당 날짜에 데이터가 저장되게끔 만들었다(timerTask).
      * 하루에 최대로 저장될수있는 측정 데이터의 수는 10개이며 10개 넘어가면 마지막으로 한 운동 시간을 없애고 그자리에 자동으로 최근에한 측정 데이터를 넣는다.
      * 운동각 측정 기록화면과 운동기록화면에서는 해당 화면에서 날짜가 다음날로 바뀌면 버그 방지를 위해 액티비티를 종료한다.( 해당 액티비티에서는 과거 날짜로 데이터를 저장하려고 하기때문에 버그가 발생할수도있음 )
      * MainActivity_Option으로 부터 exercise_report_delete값을 받아 해당 운동부위 운동 기록 화면에서의 모든 저장된 데이터를 초기화한다.
      **/

    /** BluetoothService 코드 관련 설명
     * 블루투스 스캔목록에서 기기와 연결이 성공하게 되면 자동으로 모터 드라이버에 "RD"라는 데이터를 200ms 마다 전송하며 모터 드라이버의 데이터를 읽어온다.
     * 블루투스 서비스에서 브로드캐스트를 사용하여 각각의 MainActivity에 모터 드라이버의 데이터를 전송한다.
     * ex) val intentMainActivity2 = Intent("receivedData_flag") // 원하는 액션을 설정
     *     intentMainActivity2.putExtra("receivedData", buffer) // 데이터를 바이트 배열로 직접 추가
     *     // Broadcast를 사용하여 앱의 액티비티에 오류 메시지 전송
     *     val intent = Intent("BluetoothDataError")
     *     intent.putExtra("errorMessage", "Bluetooth 데이터 전송 중 오류 발생")
     *     sendBroadcast(intent)
     * 운동 완료 데이터나, 측정 완료 데이터가 온다면 브로드캐스트를 통해서 각각의 운동 기록 화면에 데이터를 전송해 각각의 화면에서 데이터를 저장시킨다( 백그라운드에서도 가능 )( broadcastReceiver )
     * 운동 완료 데이터나, 측정 완료 데이터가 온다면 Motion_Type_Service로 운동 부위 데이터를 전송하여 저장시킨다.
     **/


     /** Motion_Type_Service 코드 관련 설명
      * 어플 실행시 자동으로 활성화되며 운동 부위 알림 서비스 이다.
      * 첫 어플 실행시에는 초기값 어깨로 설정되어있으며 최근에 저장한 운동 부위를 불러와, sendMotionTypeDataPeriodically 함수를 통해 200ms 마다 브로드캐스트를 통해 각각의 액티비티 화면에 모션 타입 데이터를 전송하며, 운동각 측정 기록 화면이나 운동 기록 화면으로 이동할때 어느 부위로 실행될지 결정한다.
      * 운동 완료나 측정 완료시에는 BluetoothService로 부터 자동으로 운동 부위 데이터를 받아 저장시키며, MainActivity_Option화면에서 각각의 운동 부위 설정 변경을 통해 수동으로 운동 부위 데이터를 받아 저장시킬수 있다.
      **/
}