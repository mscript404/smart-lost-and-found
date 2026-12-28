# Where was I: Smart Lost and Found

A JavaFX desktop app for reporting lost items, logging found items and returning them to their verified owner.

Built by Mathilda Stephan and Lynn El Hajj Omar for the Object Oriented Programming 2 course at Antonine University (December 2026).

## Features

- Lost and found reports with photos, filters and duplicate detection
- Weighted matching with automatic notifications for strong matches
- Claims with a private verification question, approval, rejection and appeal
- Pickup scheduling with no-show tracking and handover confirmation
- Scheduled checks for claim escalation, reminders and expiry
- Statistics dashboard with charts and CSV/PDF export
- JSON import and export without private data
- Admin queue for escalated claims

## Tech stack

Java 17, JavaFX 21, Maven, MySQL 8, JDBC, BCrypt, Gson, iText

## Architecture

| Package | Responsibility |
|---|---|
| `model` | entities, statuses and filters |
| `dao` | database access and SQL |
| `service` | business rules, matching, claims and pickups |
| `ui` | JavaFX screens |
| `task` | background tasks and scheduled checks |
| `json` | data transfer objects for import and export |
| `util` | password hashing, validation, text and image helpers |

`Report` is an abstract class extended by `LostReport` and `FoundReport`. Matching uses the Strategy pattern through the `MatchCriterion` interface.

## Matching score

| Criterion | Weight |
|---|---|
| Category | 0.25 |
| Description | 0.30 |
| Color and brand | 0.15 |
| Location | 0.15 |
| Date | 0.15 |

Criteria with missing information are left out of the average. Matches from 0.30 are shown, and from 0.60 the user is notified.

## Setup

1. Run `sql/schema.sql` in MySQL Workbench. It drops and recreates the `lostfound` database.
2. Create a database user for the app:

```sql
CREATE USER 'lf_app'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL ON lostfound.* TO 'lf_app'@'localhost';
```

3. Copy `src/main/resources/db.properties.example` to `db.properties` in the same folder and enter your password.
4. Run the app:

```bash
mvn javafx:run
```

To create an admin, register in the app and then run:

```sql
UPDATE users SET role = 'ADMIN' WHERE username = 'yourname';
```

`samples/sample-import.json` can be used to try the JSON import.
