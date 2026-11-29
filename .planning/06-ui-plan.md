# UI plan

Thymeleaf pages styled with Bootstrap 5 (D-01). Every page extends `layout.html`. Mockups of five screens, each next to its current version, are in the "Screen preview" section of the [architecture guide](https://claude.ai/artifact/PwrfRtrXkUATaGuyJZ9Y2C#screens).

## Shared layout (`layout.html`)

- A dark navbar with the "LabSlot" brand. Admin pages add a yellow **ADMIN** badge.
- Navigation links that depend on the role, plus the user's name and a **Log out** button (a POST form).
- Flash messages: green for success and red for errors, closable.
- A single `container` holds the page content. The layout stacks into one column on phones.

## Formatting rules

- Dates: `Fri 5 Dec 2026`. Times: `10:00 – 12:00`. Never raw database values like `10:00:00`.
- Status badges: Pending is yellow, Approved green, Rejected red, Cancelled grey. They come from one fragment, `fragments/status-badge.html`.
- Every destructive action (Cancel, Reject) asks the user to confirm first, using a Bootstrap modal.
- Form errors appear in red under the field (`is-invalid` with `invalid-feedback`), and the values already typed are kept.
- Every list has an empty state that says what will appear and how to add the first item.

## Screens

| Screen | Template | Main content |
|---|---|---|
| Landing | `public/index` | What the app does, plus Log in and Register buttons |
| Log in | `public/login` | Email or username, password, and a link to Register |
| Register | `public/register` | Name, email, password, confirm password, and a home college dropdown |
| Student home | `student/home` | Next approved session, cards counting approved, pending and available labs, and a "Find a lab slot" button |
| Colleges | `student/colleges` | Cards for every other college, with location and number of labs |
| Labs | `student/labs` | A breadcrumb, then a list of labs with capacity and a "View slots" button |
| Slots | `student/slots` | A table of date, time, a seats-left bar, and Book, Full, or "You requested this" |
| My bookings | `student/bookings` | Upcoming and Past tabs, status badges, and Cancel or Book again |
| Admin requests | `admin/bookings` | Status filter tabs, plus a table of student (with home college), lab, slot, seats left, and Approve or Reject |
| Admin labs | `admin/labs` | Labs grouped by college, with "Add lab" and "Add slot" buttons |
| Add lab | `admin/lab-form` | College dropdown, name and capacity |
| Add slot | `admin/slot-form` | Lab dropdown, date, start, end and seats, with validation messages |
| Admin colleges | `admin/colleges` | A list of colleges and an add form |
| Errors | `error/403`, `404`, `500` | Plain wording on what happened, and a button back to home |
