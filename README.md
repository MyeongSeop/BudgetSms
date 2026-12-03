# 가계부 문자 (BudgetSms)

결제 문자를 받으면 가계부 서버의 문자함(`/api/inbox/<MCP_SECRET>`)으로 보내는 개인용 안드로이드 앱.
기록과 중복 제거는 가계부 서버와 Claude 커넥터(`list_inbox`, `process_inbox`)가 한다.

## 동작
- 문자 앱 **알림**을 읽는다 (NotificationListenerService). SMS와 장문(LMS/MMS)을 똑같이 잡는다.
- 설정한 문자 앱 패키지 + 키워드(기본 `승인,취소`)가 맞는 것만 보낸다. 인증번호 같은 문자는 안 나간다.
- 보낼 내용: `보낸 사람\n문자 내용\n(수신 yyyy-MM-dd HH:mm)`, `text/plain`
- 같은 알림이 다시 떠도 24시간 안에는 한 번만 보낸다.
- 보낼 문자는 폰에 저장했다가 JobScheduler로 전송. 네트워크가 없거나 서버 오류면 자동 재시도, 재부팅 후에도 유지.
  400(빈 내용/너무 김)은 버리고, 404(주소 틀림)는 주소를 고칠 때까지 보관.
- 의존성 없음(AndroidX 미사용). 테스트: `RulesTest`

## 빌드 / 설치
1. Android Studio에서 이 폴더 열기 (AGP 8.7.3, compileSdk 35, minSdk 33)
2. 폰: 개발자 옵션 → USB 디버깅 켜고 PC에 연결 → Run
3. 앱에서
   - "알림 접근 권한 설정 열기" → 가계부 문자 허용
   - 서버 주소: `https://<배포 주소>/api/inbox/<MCP_SECRET>` (커넥터 주소에서 `mcp` → `inbox`)
   - 문자 앱 패키지: 기본값(삼성 메시지, Google 메시지) 그대로면 됨
   - 저장 → 연결 테스트 ("성공"이면 끝)
4. 문자 앱 알림이 꺼져 있으면 못 읽는다. 문자 앱 알림은 켜 두기.
5. 배터리 최적화가 강하면 설정 → 앱 → 가계부 문자 → 배터리 → "제한 없음" 권장.

CLI 빌드: `JAVA_HOME=<Android Studio>/jbr ./gradlew testDebugUnitTest assembleDebug`
