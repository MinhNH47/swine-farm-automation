# Khảo sát cấu trúc trang

- Web: http://192.168.88.234:3000
- Mã chạy: 20261130170600; viewport 1440x900; cpf_lang = en

## Trang /login

```yaml
- button "🇬🇧 EN"
- button "🇻🇳 VI"
- img "CP Swine Farm System"
- heading "CP Swine Farm System" [level=1]
- paragraph: Biosecurity & Risk Monitoring Platform
- text: Username
- textbox "Username":
  - /placeholder: Enter your username
- text: Password
- textbox "Password":
  - /placeholder: Enter your password
- button "Sign In"
- paragraph: © 2026 CP Swine Farm System
- paragraph: Enterprise Biosecurity Monitoring System
```

Phần tử bấm được (5):

| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |
|---|---|---|---|---|---|---|---|---|---|
| 0 | button |  |  | English | 🇬🇧 EN |  |  |  | 🇬🇧 EN 🇻🇳 VI |
| 1 | button |  |  | Tiếng Việt | 🇻🇳 VI |  |  |  | 🇬🇧 EN 🇻🇳 VI |
| 2 | input[type=text] |  |  |  | placeholder=Enter your username |  |  |  | Username |
| 3 | input[type=password] |  |  |  | placeholder=Enter your password |  |  |  | Password |
| 4 | button[type=submit] |  |  |  | Sign In |  |  |  | Username Password Sign In |

- Đăng nhập System Admin: thành công; URL sau đăng nhập: /

- Khung ứng dụng (aside/nav) hiện: true; localStorage có khóa: [cpf_sidebar_collapsed, cpf_lang, cpf_auth_session, cpf_token, cpf_user]

- Số phần tử hiển thị: aside=0, nav=1, header=0, main=0

## Sidebar (aside)

```yaml
(không có phần tử)
```

## Header

```yaml
(không có phần tử)
```

## Toàn trang Dashboard (body)

```yaml
- img "SW Command Center"
- paragraph: CP Swine Farm System
- button "Collapse sidebar":
  - img
- button "🇬🇧 EN"
- button "🇻🇳 VI"
- navigation:
  - link "Dashboard":
    - /url: /
    - img
    - text: Dashboard
  - link "AI Events 1039":
    - /url: /events
    - img
    - text: AI Events 1039
  - link "Camera Wall":
    - /url: /camera-wall
    - img
    - text: Camera Wall
  - link "Camera Playback":
    - /url: /playback
    - img
    - text: Camera Playback
  - link "Camera Management":
    - /url: /camera-management
    - img
    - text: Camera Management
  - link "Edge Devices":
    - /url: /edge-devices
    - img
    - text: Edge Devices
  - link "AI Model Library":
    - /url: /ai-models
    - img
    - text: AI Model Library
  - link "User Management":
    - /url: /users
    - img
    - text: User Management
  - paragraph: Applications
  - link "FaceID Access Control":
    - /url: /applications/faceid-access-control
    - img
    - text: FaceID Access Control
  - link "Face Monitoring":
    - /url: /applications/face-monitoring
    - img
    - text: Face Monitoring
  - link "Vehicle Access Control":
    - /url: /applications/vehicle-access-control
    - img
    - text: Vehicle Access Control
  - link "Pig Counting":
    - /url: /applications/pig-counting
    - img
    - text: Pig Counting
  - link "PPE Compliance":
    - /url: /applications/ppe-compliance
    - img
    - text: PPE Compliance
- img
- paragraph: Admin User
- paragraph: Biosecurity Officer
- button "Sign out":
  - img
- button "Event Violations":
  - img
  - text: "1039"
- heading "CP Swine Farm System" [level=1]
- paragraph: Farm Monitoring Overview
- img
- paragraph: Active Cameras
- heading "16" [level=2]
- text: / 17
- img
- paragraph: Offline Cameras
- heading "1" [level=2]
- img
- paragraph: Total Critical Events
- heading "0" [level=2]
- text: last 7 days
- img
- paragraph: Pig In / Out
- heading "909 / 0" [level=2]
- text: In / Out
- heading "Event Violations — Last 7 Days" [level=3]
- img: 24/11 25/11 26/11 27/11 28/11 29/11 30/11 0 65 130 195 260
- paragraph: 24/11/2026
- text: Total violations 0
- heading "Critical Events — Live" [level=3]
- paragraph: 0 events in the last 24 hours
- link "View Event Details":
  - /url: /events
- paragraph: No events in the last 24 hours
- heading "Camera Health" [level=3]
- img
- text: 17 Camera Offline 1 (5.9%) Online 16 (94.1%)
- heading "Pig In / Out — Last 10 Sessions" [level=3]
- img: 12/11 15:27 13/11 10:52 17/11 18:42 19/11 15:44 19/11 15:47 19/11 15:50 19/11 15:55 19/11 15:57 0 150 300 450 600
- list:
  - listitem:
    - img
    - text: In
  - listitem:
    - img
    - text: Out
```

## Hộp chuông đang mở

- Nút đã bấm (nút cuối trong header): `không có nút`

## Toàn trang khi hộp chuông mở (body)

```yaml
- img "SW Command Center"
- paragraph: CP Swine Farm System
- button "Collapse sidebar":
  - img
- button "🇬🇧 EN"
- button "🇻🇳 VI"
- navigation:
  - link "Dashboard":
    - /url: /
    - img
    - text: Dashboard
  - link "AI Events 1039":
    - /url: /events
    - img
    - text: AI Events 1039
  - link "Camera Wall":
    - /url: /camera-wall
    - img
    - text: Camera Wall
  - link "Camera Playback":
    - /url: /playback
    - img
    - text: Camera Playback
  - link "Camera Management":
    - /url: /camera-management
    - img
    - text: Camera Management
  - link "Edge Devices":
    - /url: /edge-devices
    - img
    - text: Edge Devices
  - link "AI Model Library":
    - /url: /ai-models
    - img
    - text: AI Model Library
  - link "User Management":
    - /url: /users
    - img
    - text: User Management
  - paragraph: Applications
  - link "FaceID Access Control":
    - /url: /applications/faceid-access-control
    - img
    - text: FaceID Access Control
  - link "Face Monitoring":
    - /url: /applications/face-monitoring
    - img
    - text: Face Monitoring
  - link "Vehicle Access Control":
    - /url: /applications/vehicle-access-control
    - img
    - text: Vehicle Access Control
  - link "Pig Counting":
    - /url: /applications/pig-counting
    - img
    - text: Pig Counting
  - link "PPE Compliance":
    - /url: /applications/ppe-compliance
    - img
    - text: PPE Compliance
- img
- paragraph: Admin User
- paragraph: Biosecurity Officer
- button "Sign out":
  - img
- button "Event Violations":
  - img
  - text: "1039"
- heading "CP Swine Farm System" [level=1]
- paragraph: Farm Monitoring Overview
- img
- paragraph: Active Cameras
- heading "16" [level=2]
- text: / 17
- img
- paragraph: Offline Cameras
- heading "1" [level=2]
- img
- paragraph: Total Critical Events
- heading "0" [level=2]
- text: last 7 days
- img
- paragraph: Pig In / Out
- heading "909 / 0" [level=2]
- text: In / Out
- heading "Event Violations — Last 7 Days" [level=3]
- img: 24/11 25/11 26/11 27/11 28/11 29/11 30/11 0 65 130 195 260
- paragraph: 24/11/2026
- text: Total violations 0
- heading "Critical Events — Live" [level=3]
- paragraph: 0 events in the last 24 hours
- link "View Event Details":
  - /url: /events
- paragraph: No events in the last 24 hours
- heading "Camera Health" [level=3]
- img
- text: 17 Camera Offline 1 (5.9%) Online 16 (94.1%)
- heading "Pig In / Out — Last 10 Sessions" [level=3]
- img: 12/11 15:27 13/11 10:52 17/11 18:42 19/11 15:44 19/11 15:47 19/11 15:50 19/11 15:55 19/11 15:57 0 150 300 450 600
- list:
  - listitem:
    - img
    - text: In
  - listitem:
    - img
    - text: Out
```

## Hộp thoại / popover (role=dialog)

```yaml
(không có phần tử)
```

