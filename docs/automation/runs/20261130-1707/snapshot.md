# Khảo sát cấu trúc trang

- Web: http://192.168.88.234:3000
- Mã chạy: 20261130170729; viewport 1440x900; cpf_lang = en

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

- Đăng nhập System Admin: thành công; path sau đăng nhập: /

- localStorage có khóa: [cpf_sidebar_collapsed, cpf_lang, cpf_auth_session, cpf_token, cpf_user]
- Thẻ HTML: aside=0, nav=1, header=0, main=0

- Sidebar: div 0,0 256x900
- Header (thanh chứa chuông): div 280,12 1136x36
- Thẻ tài khoản: div 16,832 224x52
- Nút chuông: button 1380,12 36x36

## Sidebar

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
```

Phần tử bấm được (17):

| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |
|---|---|---|---|---|---|---|---|---|---|
| 0 | button |  | Collapse sidebar | Collapse sidebar |  | có |  |  | CP Swine Farm System |
| 1 | button |  |  | English | 🇬🇧 EN |  |  |  | 🇬🇧 EN 🇻🇳 VI |
| 2 | button |  |  | Tiếng Việt | 🇻🇳 VI |  |  |  | 🇬🇧 EN 🇻🇳 VI |
| 3 | a |  |  |  | Dashboard | có | / |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 4 | a |  |  |  | AI Events 1039 | có | /events |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 5 | a |  |  |  | Camera Wall | có | /camera-wall |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 6 | a |  |  |  | Camera Playback | có | /playback |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 7 | a |  |  |  | Camera Management | có | /camera-management |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 8 | a |  |  |  | Edge Devices | có | /edge-devices |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 9 | a |  |  |  | AI Model Library | có | /ai-models |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 10 | a |  |  |  | User Management | có | /users |  | Dashboard AI Events 1039 Camera Wall Camera Playback Camera Management Edge Devi |
| 11 | a |  |  |  | FaceID Access Control | có | /applications/faceid-access-control |  | FaceID Access Control Face Monitoring Vehicle Access Control Pig Counting PPE Co |
| 12 | a |  |  |  | Face Monitoring | có | /applications/face-monitoring |  | FaceID Access Control Face Monitoring Vehicle Access Control Pig Counting PPE Co |
| 13 | a |  |  |  | Vehicle Access Control | có | /applications/vehicle-access-control |  | FaceID Access Control Face Monitoring Vehicle Access Control Pig Counting PPE Co |
| 14 | a |  |  |  | Pig Counting | có | /applications/pig-counting |  | FaceID Access Control Face Monitoring Vehicle Access Control Pig Counting PPE Co |
| 15 | a |  |  |  | PPE Compliance | có | /applications/ppe-compliance |  | FaceID Access Control Face Monitoring Vehicle Access Control Pig Counting PPE Co |
| 16 | button |  |  | Sign out |  | có |  |  | Admin User Biosecurity Officer |

## Header

```yaml
- button "Event Violations":
  - img
  - text: "1039"
```

Phần tử bấm được (1):

| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |
|---|---|---|---|---|---|---|---|---|---|
| 0 | button[type=button] |  | Event Violations | Event Violations | 1039 | có |  |  | 1039 |

## Thẻ tài khoản

```yaml
- img
- paragraph: Admin User
- paragraph: Biosecurity Officer
- button "Sign out":
  - img
```

Phần tử bấm được (1):

| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |
|---|---|---|---|---|---|---|---|---|---|
| 0 | button |  |  | Sign out |  | có |  |  | Admin User Biosecurity Officer |

- Bấm "Collapse sidebar": trang đổi = true; sidebar sau khi thu gọn: div 0,0 64x900

## Sidebar thu gọn

```yaml
- img "SW Command Center"
- button "Expand sidebar":
  - img
- button "EN"
- button "VI"
- navigation:
  - link "Dashboard":
    - /url: /
    - img
  - link "AI Events":
    - /url: /events
    - img
  - link "Camera Wall":
    - /url: /camera-wall
    - img
  - link "Camera Playback":
    - /url: /playback
    - img
  - link "Camera Management":
    - /url: /camera-management
    - img
  - link "Edge Devices":
    - /url: /edge-devices
    - img
  - link "AI Model Library":
    - /url: /ai-models
    - img
  - link "User Management":
    - /url: /users
    - img
  - link "FaceID Access Control":
    - /url: /applications/faceid-access-control
    - img
  - link "Face Monitoring":
    - /url: /applications/face-monitoring
    - img
  - link "Vehicle Access Control":
    - /url: /applications/vehicle-access-control
    - img
  - link "Pig Counting":
    - /url: /applications/pig-counting
    - img
  - link "PPE Compliance":
    - /url: /applications/ppe-compliance
    - img
- img
- button "Sign out":
  - img
```

Phần tử bấm được (17):

| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |
|---|---|---|---|---|---|---|---|---|---|
| 0 | button |  | Expand sidebar | Expand sidebar |  | có |  |  |  |
| 1 | button |  |  | English | EN |  |  |  | EN VI |
| 2 | button |  |  | Tiếng Việt | VI |  |  |  | EN VI |
| 3 | a |  |  | Dashboard |  | có | / |  |  |
| 4 | a |  |  | AI Events |  | có | /events |  |  |
| 5 | a |  |  | Camera Wall |  | có | /camera-wall |  |  |
| 6 | a |  |  | Camera Playback |  | có | /playback |  |  |
| 7 | a |  |  | Camera Management |  | có | /camera-management |  |  |
| 8 | a |  |  | Edge Devices |  | có | /edge-devices |  |  |
| 9 | a |  |  | AI Model Library |  | có | /ai-models |  |  |
| 10 | a |  |  | User Management |  | có | /users |  |  |
| 11 | a |  |  | FaceID Access Control |  | có | /applications/faceid-access-control |  |  |
| 12 | a |  |  | Face Monitoring |  | có | /applications/face-monitoring |  |  |
| 13 | a |  |  | Vehicle Access Control |  | có | /applications/vehicle-access-control |  |  |
| 14 | a |  |  | Pig Counting |  | có | /applications/pig-counting |  |  |
| 15 | a |  |  | PPE Compliance |  | có | /applications/ppe-compliance |  |  |
| 16 | button |  |  | Sign out |  | có |  |  |  |

- Bấm lại để mở rộng: sidebar div 0,0 256x900

## Hộp chuông đang mở

- Bấm "Event Violations": trang đổi = true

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
  - link "AI Events":
    - /url: /events
    - img
    - text: AI Events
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
- button "Event Violations" [expanded]:
  - img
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
- heading "Critical Events — Live" [level=3]
- paragraph: 0 events in the last 24 hours
- link "View Event Details":
  - /url: /events
- paragraph: No events in the last 24 hours
- heading "Camera Health" [level=3]
- img:
  - img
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
- dialog:
  - paragraph: Event Violations
  - text: "10"
  - link "Unrecognised person at Office Area Face Recognition · Office Area · New 30/11/2026 17:05:33":
    - /url: /events/EVT-10366f6be5b5
    - paragraph: Unrecognised person at Office Area
    - paragraph: Face Recognition · Office Area · New
    - text: 30/11/2026 17:05:33
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:05:22":
    - /url: /events/EVT-f7a6d1d1ef14
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:05:22
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:02:43":
    - /url: /events/EVT-6bef9e3a49ed
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:02:43
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:02:25":
    - /url: /events/EVT-2162109bb2cb
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:02:25
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:00:57":
    - /url: /events/EVT-94fb85ed8e62
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:00:57
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:00:49":
    - /url: /events/EVT-c30908946f54
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:00:49
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 16:59:17":
    - /url: /events/EVT-9c30938c88b3
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 16:59:17
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 16:59:03":
    - /url: /events/EVT-341cdc72c8bb
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 16:59:03
  - link "Unrecognised person at Office Area Face Recognition · Office Area · New 30/11/2026 16:56:08":
    - /url: /events/EVT-1c681d8bfb32
    - paragraph: Unrecognised person at Office Area
    - paragraph: Face Recognition · Office Area · New
    - text: 30/11/2026 16:56:08
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 16:53:41":
    - /url: /events/EVT-ce448a6548f8
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 16:53:41
  - link "View All Events":
    - /url: /events
```

## role=dialog

```yaml
- dialog:
  - paragraph: Event Violations
  - text: "10"
  - link "Unrecognised person at Office Area Face Recognition · Office Area · New 30/11/2026 17:05:33":
    - /url: /events/EVT-10366f6be5b5
    - paragraph: Unrecognised person at Office Area
    - paragraph: Face Recognition · Office Area · New
    - text: 30/11/2026 17:05:33
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:05:22":
    - /url: /events/EVT-f7a6d1d1ef14
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:05:22
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:02:43":
    - /url: /events/EVT-6bef9e3a49ed
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:02:43
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:02:25":
    - /url: /events/EVT-2162109bb2cb
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:02:25
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:00:57":
    - /url: /events/EVT-94fb85ed8e62
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:00:57
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 17:00:49":
    - /url: /events/EVT-c30908946f54
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 17:00:49
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 16:59:17":
    - /url: /events/EVT-9c30938c88b3
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 16:59:17
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 16:59:03":
    - /url: /events/EVT-341cdc72c8bb
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 16:59:03
  - link "Unrecognised person at Office Area Face Recognition · Office Area · New 30/11/2026 16:56:08":
    - /url: /events/EVT-1c681d8bfb32
    - paragraph: Unrecognised person at Office Area
    - paragraph: Face Recognition · Office Area · New
    - text: 30/11/2026 16:56:08
  - link "Unrecognised person at Main Gate Face Recognition · Main Gate · New 30/11/2026 16:53:41":
    - /url: /events/EVT-ce448a6548f8
    - paragraph: Unrecognised person at Main Gate
    - paragraph: Face Recognition · Main Gate · New
    - text: 30/11/2026 16:53:41
  - link "View All Events":
    - /url: /events
```

