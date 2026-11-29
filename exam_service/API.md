# Exam Service API

All paths below are served directly by Exam Service under `/api` or through the
Gateway under `/exam-service/api`. Authenticated requests use
`Authorization: Bearer <JWT>`.

## Exams

| Method and path | Role | Behavior |
|---|---|---|
| `POST /api/exams` | `TEACHER` | Create an exam owned by the authenticated teacher. New exams always start as `DRAFT`. |
| `GET /api/exams` | `TEACHER`, `STUDENT` | Teachers receive only their own exams; students receive only `PUBLISHED` exams. |
| `GET /api/exams/{id}` | `TEACHER`, `STUDENT` | Teachers can read their own exam; students can read only a published exam. |
| `PUT /api/exams/{id}` | Owning `TEACHER` | Update title, description, date, duration, and marks. Ownership and lifecycle are not request-controlled. |
| `DELETE /api/exams/{id}` | Owning `TEACHER` | Delete an exam only after its questions have been deleted. Returns `409 Conflict` while questions remain. |
| `POST /api/exams/{id}/publish` | Owning `TEACHER` | Transition `DRAFT` to `PUBLISHED`; other transitions return `409 Conflict`. |
| `POST /api/exams/{id}/close` | Owning `TEACHER` | Transition `PUBLISHED` to `CLOSED`; other transitions return `409 Conflict`. |

Example create request:

```json
{
  "title": "Biology Midterm",
  "description": "Chapter 1-4",
  "date": "2026-12-10",
  "durationMinutes": 60,
  "totalMarks": 50
}
```

The authenticated user's `userId` is assigned as `ownerId`; request-supplied
owner or lifecycle fields are not used. The response retains the existing exam
fields, including the legacy boolean `status`, and adds `ownerId` and
`lifecycleState`.

## Questions

| Method and path | Role | Behavior |
|---|---|---|
| `POST /api/questions` | `TEACHER` | Create a question for an existing exam owned by that teacher; provide `examId`. |
| `GET /api/questions` | `TEACHER` | Return the teacher's questions, optionally filtered with `?examId={id}`. |
| `GET /api/questions?examId={id}` | `STUDENT` | Return questions only for a published exam; response omits `correctAnswer`. |
| `GET /api/questions/{id}` | `TEACHER`, `STUDENT` | The owner receives the teacher response; students receive a safe response only while the exam is published. |
| `PUT /api/questions/{id}` | Owning `TEACHER` | Update question fields without changing its exam association. |
| `DELETE /api/questions/{id}` | Owning `TEACHER` | Delete a question from the teacher's exam. |

Example create request:

```json
{
  "examId": 42,
  "questionText": "Which option is correct?",
  "optionA": "First",
  "optionB": "Second",
  "optionC": "Third",
  "optionD": "Fourth",
  "correctAnswer": "B",
  "marks": 2
}
```

`correctAnswer` accepts `A`-`D` or a value uniquely matching one option;
stored answers are normalized to the corresponding letter.

Teacher responses include `id`, `examId`, `questionText`, all four options,
`correctAnswer`, and `marks`. Student responses contain the same fields except
`correctAnswer` is not part of the student response type or JSON.

## Authorization and legacy rows

Student write requests and non-owner teacher access are denied (`403` for a
role mismatch; `404` for another teacher's or unavailable resource). Admin
access remains as configured before Phase 2; these Exam endpoints do not grant
Admin a new permission.

Pre-existing exams keep their data and have nullable `owner_id` and
`lifecycle_state`; pre-existing questions keep their data and have nullable
`exam_id`. Such records are treated as legacy/unassigned: they are not made
visible to students and are not claimable or manageable by an arbitrary
teacher. No ownership or exam association is inferred.
