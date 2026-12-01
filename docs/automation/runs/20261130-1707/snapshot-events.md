# Khảo sát trang AI Events

- Vùng nội dung: div 256,61 1184x839
- Dòng dữ liệu đầu: tr 281,523 1119x97

## Dòng dữ liệu đầu của bảng

```yaml
- row "EVT-4c4883e0ef03 Warning Face Recognition Main Gate 184 Unrecognised person at Main Gate 30/11/2026 17:09:21 New —":
  - cell:
    - checkbox
  - cell "EVT-4c4883e0ef03":
    - link "EVT-4c4883e0ef03":
      - /url: /events/EVT-4c4883e0ef03
  - cell "Warning"
  - cell "Face Recognition"
  - cell "Main Gate"
  - cell "184":
    - img
    - text: "184"
  - cell "Unrecognised person at Main Gate"
  - cell "30/11/2026 17:09:21"
  - cell "New"
  - cell "—"
  - cell:
    - link "View Evidence":
      - /url: /events/EVT-4c4883e0ef03
      - img
    - button "Resolved":
      - img
    - button "Mark as False Positive":
      - img
```

Phần tử bấm được (5):

| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |
|---|---|---|---|---|---|---|---|---|---|
| 0 | input[type=checkbox] |  |  |  | placeholder= |  |  |  |  |
| 1 | a |  |  |  | EVT-4c4883e0ef03 |  | /events/EVT-4c4883e0ef03 |  | EVT-4c4883e0ef03 |
| 2 | a |  |  | View Evidence |  | có | /events/EVT-4c4883e0ef03 |  |  |
| 3 | button |  |  | Resolved |  | có |  |  |  |
| 4 | button |  |  | Mark as False Positive |  | có |  |  |  |

## Vùng nội dung /events (rút gọn 120 dòng)

```yaml
- heading "AI Event Inbox" [level=1]
- paragraph: Review, assign, and manage AI-detected incidents
- img
- paragraph: New Events
- heading "6,250" [level=2]
- img
- paragraph: Critical
- heading "15" [level=2]
- img
- paragraph: Warning
- heading "6,118" [level=2]
- img
- paragraph: False Positive Rate
- heading "33.3%" [level=2]
- combobox:
  - option "All Severity" [selected]
  - option "Critical"
  - option "High"
  - option "Warning"
  - option "Info"
- combobox:
  - option "All Status" [selected]
  - option "New"
  - option "False Positive"
  - option "Resolved"
- button "Filter":
  - img
  - text: Filter
- button "Reset":
  - img
  - text: Reset
- paragraph: 1–50 / 6,588 events
- text: "Sort by:"
- combobox:
  - option "Most Recent" [selected]
  - option "Severity (High to Low)"
  - option "Zone (A–Z)"
  - option "Event Type (A–Z)"
  - option "Camera (A–Z)"
- table:
  - rowgroup:
    - row "Event ID Severity Event Type Zone Camera Detected Time Status Note Actions":
      - columnheader:
        - checkbox
      - columnheader "Event ID"
      - columnheader "Severity"
      - columnheader "Event Type"
      - columnheader "Zone"
      - columnheader "Camera"
      - columnheader "Detected"
      - columnheader "Time"
      - columnheader "Status"
      - columnheader "Note"
      - columnheader "Actions"
  - rowgroup:
    - row "EVT-4c4883e0ef03 Warning Face Recognition Main Gate 184 Unrecognised person at Main Gate 30/11/2026 17:09:21 New —":
      - cell:
        - checkbox
      - cell "EVT-4c4883e0ef03":
        - link "EVT-4c4883e0ef03":
          - /url: /events/EVT-4c4883e0ef03
      - cell "Warning"
      - cell "Face Recognition"
      - cell "Main Gate"
      - cell "184":
        - img
        - text: "184"
      - cell "Unrecognised person at Main Gate"
      - cell "30/11/2026 17:09:21"
      - cell "New"
      - cell "—"
      - cell:
        - link "View Evidence":
          - /url: /events/EVT-4c4883e0ef03
          - img
        - button "Resolved":
          - img
        - button "Mark as False Positive":
          - img
    - row "EVT-10366f6be5b5 Warning Face Recognition Office Area CAM-X-002 Unrecognised person at Office Area 30/11/2026 17:05:33 New —":
      - cell:
        - checkbox
      - cell "EVT-10366f6be5b5":
        - link "EVT-10366f6be5b5":
          - /url: /events/EVT-10366f6be5b5
      - cell "Warning"
      - cell "Face Recognition"
      - cell "Office Area"
      - cell "CAM-X-002":
        - img
        - text: CAM-X-002
      - cell "Unrecognised person at Office Area"
      - cell "30/11/2026 17:05:33"
      - cell "New"
      - cell "—"
      - cell:
        - link "View Evidence":
          - /url: /events/EVT-10366f6be5b5
          - img
        - button "Resolved":
          - img
        - button "Mark as False Positive":
          - img
    - row "EVT-f7a6d1d1ef14 Warning Face Recognition Main Gate CAM-MG-001 Unrecognised person at Main Gate 30/11/2026 17:05:22 New —":
      - cell:
        - checkbox
      - cell "EVT-f7a6d1d1ef14":
        - link "EVT-f7a6d1d1ef14":
          - /url: /events/EVT-f7a6d1d1ef14
      - cell "Warning"
      - cell "Face Recognition"
      - cell "Main Gate"
      - cell "CAM-MG-001":
        - img
        - text: CAM-MG-001
      - cell "Unrecognised person at Main Gate"
      - cell "30/11/2026 17:05:22"
      - cell "New"
      - cell "—"
      - cell:
```

- Bấm phần tử bấm được đầu tiên có icon ở dòng đầu: <a class="p-1.5 hover:bg-gray-100 rounded" title="View Evidence" href="/events/EVT-4c4883e0ef03" data-discover="true"><svg xmlns="http://www.w3.org/2000/svg" wi; path: /events/EVT-4c4883e0ef03

## Trang chi tiết (vùng nội dung)

```yaml
- link:
  - /url: /events
  - img
- heading "Event EVT-4c4883e0ef03" [level=1]
- paragraph: Evidence Overview
- img
- paragraph: This event has no evidence.
- text: 2026-11-30 17:09:21
- heading "Event timeline" [level=3]
- list:
  - listitem:
    - paragraph: Event detected
    - paragraph: 2026-11-30 17:09:21
    - paragraph: Phát hiện đeo khẩu trang, vui lòng tháo khẩu trang và chụp lại
  - listitem:
    - paragraph: Awaiting response
    - paragraph: Action required
- heading "Event information" [level=3]
- paragraph: Severity
- text: Warning
- paragraph: Status
- text: New
- paragraph:
  - img
  - text: Camera
- paragraph: "184"
- paragraph:
  - img
  - text: Detected at
- paragraph: 2026-11-30 17:09:21
- heading "Actions" [level=3]
- button "Resolve":
  - img
  - text: Resolve
- button "False Positive":
  - img
  - text: False Positive
- button "Note":
  - img
  - text: Note
- paragraph: Note
- paragraph: No note yet
```

Phần tử bấm được (4):

| # | thẻ | role | aria-label | title | chữ | icon | href | data-testid | chữ của khối cha |
|---|---|---|---|---|---|---|---|---|---|
| 0 | a |  |  |  |  | có | /events |  | Event EVT-4c4883e0ef03 Evidence Overview |
| 1 | button |  |  |  | Resolve | có |  |  | Resolve False Positive Note |
| 2 | button |  |  |  | False Positive | có |  |  | Resolve False Positive Note |
| 3 | button |  |  |  | Note | có |  |  | Resolve False Positive Note |

