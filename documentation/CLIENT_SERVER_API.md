# Client-server API

This page describes how the ShaTu client and the tutor talk to each other, as the code does it. The client side is `SvcFacade`, the server side is `ShaTuServer`, and `ShaTuServer` passes every request to `ShaTuTutor`. This page is an up-to-date version of the request list in the course document "ShaTu Client-Server Architecture and Communication" (`ClientServerAPI.pdf`), which names 7 request types. The code declares 14.

This page describes the development branch as of 2026-12-09, after pull requests #326, #337, #338, #339, #340, #341, #342, #354, #355, #356, #357 and #358 were merged. The requests, replies and error texts were checked against the running tutor with a MySQL database, and "How a request travels" against the running server. Statements about how the code is arranged, a few error replies that could not be produced in a test run, and the course document column come from reading the code and the course document.

## How a request travels

| Topic | What the code does |
|---|---|
| Port | `53636`. The number is written twice, in `ShaTuServer.PORT` and in `SvcFacade`. Both must be changed together. |
| Server socket | `ShaTuServer` opens `new ServerSocket(port)`, which binds every network interface, not only the loopback address. The client always connects to the host `localhost`. |
| Start-up | `ShaTuApp` calls `ShaTuServer.bind()` and then runs the server on a daemon thread named `ShaTuServer`. If the port cannot be opened, `ShaTuApp` logs it and exits with status 1. Before it exits, it shows a dialog titled "Error" that starts with "ShaTu could not start because port 53636 is already in use." With no display, it logs the same text on one line (the line breaks become spaces) instead of showing the dialog. |
| Connections | One new TCP connection for each request. `SvcFacade` connects, writes the request, reads one line, and closes the socket. |
| Clients at a time | One. The server accepts a connection, handles it to the end on the server thread, and only then accepts the next one. |
| Tutor object | `ShaTuServer` makes a new `ShaTuTutor` for each connection, so the tutor keeps no state in memory between requests. For a token-checked request the tutor loads the account, the student model and the session from MySQL again. |
| Framing | One line each way. The client writes the `ClientRequest` as compact JSON followed by a line end. The server reads one line with `readLine`, writes the `TutorReply` as compact JSON on one line, and closes the connection. The `data` field is JSON text inside a JSON string, so a line break inside it travels as the two characters `\n`. |
| Size limit | A request line longer than 8192 characters is logged as a warning and gets no reply. The server closes the socket and the client shows "No reply from the tutor. Please try again." The check runs after the whole line is read. An empty line, or a connection that closes before a line arrives, is treated the same way. Replies have no length limit. |
| Timeouts | None. Neither `SvcFacade` nor `ShaTuServer` sets a connect or read timeout. |
| Encoding | Both ends use Gson. Field names are the Java field names, enums are written as their constant names, and null fields are left out. Gson writes `&`, `<`, `>`, `=` and `'` inside strings as `\uXXXX` escapes, which is still valid JSON. Neither end names a charset, so both use the default charset of the Java virtual machine. |
| Request type on the wire | `requestType` is the constant name of `ServerRequestType`, for example `SIGN_IN`. It is not the request name `:SignIn`. With Gson 2.13.2, the version in `pom.xml`, the tutor also reads the request name as a `requestType` value. A name that matches nothing, or a missing key, gives a null `requestType`. |
| Encryption | None. The connection is a plain `Socket` and `ServerSocket`. |

## ClientRequest and TutorReply

`ClientRequest` is what the client sends.

| Field | Type | Meaning |
|---|---|---|
| `requestType` | `ServerRequestType` | Which request this is. |
| `userId` | `String` | The user the request is for. The token is checked against this user. The client constructor sets it to `""`. |
| `securityToken` | `String` | The session token. The client constructor sets it to `""`. |
| `data` | `String` | JSON text of the object this request type needs. The client constructor sets it to `""`. |

`ClientRequest.toString` leaves the token and the data out, because its text can end up in logs. It prints the user id, the length of `data` and the request type.

`TutorReply` is what the tutor sends back.

| Field | Type | Meaning |
|---|---|---|
| `status` | `String` | The outcome. See "Reply statuses". |
| `data` | `String` | JSON text of the result, or the error message when `status` is `:ERR`. Default `""`. |
| `tutoringMode` | `TutoringMode` | Optional. The mode the tutor synced during the request: `SEE_ONE`, `DO_ONE` or `TEACH_ONE`. Left out of the JSON when null. `COMPLETED_STEP` and `NEW_EXAMPLE` set it. When `COMPLETED_STEP` moves the student on, it is the mode for the task moved to. `NewExampleAction` and `StepCompletionAction` apply it to the session. `DashboardPanel` and `TutoringSessionView` also send these requests and do not read it. |

`TutorReply.getErrorMessage()` returns `data` with white space at both ends removed. When `data` is blank it returns "An unexpected error occurred. Please contact ShaTu support."

### The security token

- The token is made when a `TutoringSession` row is made: the SHA-256 of the text `Session`, the user id and a random integer. It is stored in the `SecurityToken` column of the `TutoringSession` table.
- `CREATE_ACCOUNT` makes a session row. `SIGN_IN` and `VERIFY_USER` make one only when the user has none.
- The client gets the token from `TutoringSession.securityToken` in the `SIGN_IN` reply. For the forgotten password flow it gets the token from the `VERIFY_USER` reply.
- The token does not change after it is made. A sign-in reuses it and `SIGN_OUT` does not clear it.
- Eight requests need a valid token: `COMPLETED_STEP`, `COMPLETED_TASK`, `NEW_EXAMPLE`, `REQUEST_HINT`, `REQUEST_CORRECT_ANSWER`, `RESET_PASSWORD`, `UPDATE_ACCOUNT` and `SAVE_SESSION`.
- The tutor runs `SELECT SecurityToken FROM TutoringSession WHERE UserId = ?` for the `userId` of the request and compares the result with `securityToken` using `equals`. On a match it loads the account, the student model and the session of that user and calls the handler.
- `RESET_PASSWORD` and `UPDATE_ACCOUNT` have one more check, and it runs before the token check: the `userId` of the `Account` in `data` must be the same as the `userId` of the request.

In an error text, a word in braces, such as {userId}, stands for a value that the tutor fills in.

| Problem | Reply |
|---|---|
| The token differs | `:ERR`, "Illegal Security Token" |
| The user has no session row (this includes an unknown or empty user id) | `:ERR`, "No session exists for user: {userId}" |
| The student model is missing | `:ERR`, "Student model not found for: {userId}" |
| MySQL fails during the check | `:ERR`, the database sentence (see "Errors that can come with any request") |
| `RESET_PASSWORD` or `UPDATE_ACCOUNT` with different user ids, or with `data` that is not a valid `Account` | `:ERR`, "The account in the request does not belong to user: {userId of the request}" |

## Reply statuses

The tutor produces 13 statuses. The client compares them as exact strings.

| Status | Sent for | `data` | Meaning |
|---|---|---|---|
| `:ERR` | any request | The error message | The request failed. It is also used for ordinary conditions, for example an account that exists or a wrong token. |
| `:Success` | `COMPLETED_STEP`, `NEW_EXAMPLE`, `REQUEST_HINT`, `REQUEST_CORRECT_ANSWER` | `PendingTask` JSON, `PendingStep` JSON for `REQUEST_HINT`, `""` for `REQUEST_CORRECT_ANSWER` | The request worked. |
| `Created` | `CREATE_ACCOUNT` | `""` | The account, the student and the session were made. |
| `Success` | `UPDATE_ACCOUNT` | `""` | The account was updated. This status has no colon. |
| `IllegalUserId` | `VERIFY_USER`, `RESET_PASSWORD` | `""` | No account has that user id. |
| `Verified` | `VERIFY_USER` | The session token as a JSON string | The security question and answer match. |
| `InvalidAnswer` | `VERIFY_USER` | `""` | The question or the answer does not match. |
| `UnknownUser` | `SIGN_IN`, `VERIFY_USER` | `""` | The account was not found. |
| `Authenticated` | `SIGN_IN`, `VERIFY_PASSWORD` | `TutoringSession` JSON for `SIGN_IN`, `""` for `VERIFY_PASSWORD` | The password matches. |
| `InvalidPassword` | `SIGN_IN`, `VERIFY_PASSWORD` | `""` | The password does not match. |
| `PasswordReset` | `RESET_PASSWORD` | `""` | The password was changed. |
| `SIGN_OUT` | `SIGN_OUT` | `""` | The logout time is written to the `Student` row and the latest `LoginHistory` row of the user, where they exist. A user id that matches no row gets the same status and nothing is written. |
| `SAVED` | `SAVE_SESSION` | `""` | The session row was written. |

A failed sign-in is not an error status. It is `InvalidPassword` or `UnknownUser`.

### Errors that can come with any request

All of these have status `:ERR`.

| Where it happens | `data` |
|---|---|
| The request is not valid JSON, or has no usable `requestType` (`ShaTuServer`) | "The tutor couldn't handle that request. Please try again." |
| The request type has no handler (`GET_TASK`) | "Tutor received an unknown request type: {request name}" |
| The handler cannot be called by reflection (`ShaTuTutor`) | The general sentence |
| The handler throws a `NonRecoverableException` | The database sentence |
| The handler throws an `IllegalArgumentException` that was created in an `edu.regis.shatu` class and has a message | That message |
| The handler throws any other exception, for example a `NullPointerException` | The general sentence |
| No line comes back, or the line is blank (`SvcFacade`) | "No reply from the tutor. Please try again." |
| The reply is not JSON, is the JSON literal `null`, or has `"status": null` (`SvcFacade`) | "The tutor sent a reply that could not be read. Please try again." |
| The reply has no `status` key (`SvcFacade`) | Read as `:ERR` with the reply's own `data` |
| The client cannot connect, or the socket fails (`SvcFacade`) | "A non-recoverable error occurred in the socket connection (see logs)" |

The two sentences are:

- The general sentence: "ShaTu had a problem with that request. Please try again."
- The database sentence: "ShaTu had a problem with its database. Please try again. If it keeps happening, check that MySQL is running."

For the two sentences, the details of the exception are written to the log and not sent to the client. The last three rows are made by `SvcFacade`, not by the tutor.

## Requests

`ServerRequestType` declares 14 requests. Of these, 13 have a handler in `ShaTuTutor` and the client sends 12.

| `requestType` | Request name | Token | Sent by the client | What it is for |
|---|---|---|---|---|
| `COMPLETED_STEP` | `:CompletedStep` | yes | yes | The student finished the current step. |
| `COMPLETED_TASK` | `:CompletedTask` | yes | no | Declared for finishing a task. Open. |
| `CREATE_ACCOUNT` | `:CreateAccount` | no | yes | Make a new account. |
| `UPDATE_ACCOUNT` | `:UpdateAccount` | yes | yes | Change the account details. |
| `NEW_EXAMPLE` | `:NewExample` | yes | yes | Get a new practice example. |
| `SIGN_IN` | `:SignIn` | no | yes | Sign in and get the tutoring session. |
| `SIGN_OUT` | `:SignOut` | no | yes | Record the logout. |
| `REQUEST_HINT` | `:RequestHint` | yes | yes | Get hints for the current step. |
| `REQUEST_CORRECT_ANSWER` | `:RequestCorrectAnswer` | yes | yes | Record that the student asked for the correct answer. |
| `RESET_PASSWORD` | `:ResetPassword` | yes | yes | Set a new password. |
| `VERIFY_PASSWORD` | `:VerifyPassword` | no | yes | Check a password. |
| `VERIFY_USER` | `:VerifyUser` | no | yes | Check the security answer and get the session token. |
| `GET_TASK` | `:GetTask` | no | no | Declared for getting the current task. Open. |
| `SAVE_SESSION` | `:SaveSession` | yes | yes | Write the session row back. |

Each request below lists the errors that belong to that request. The errors in "Errors that can come with any request" apply on top of them. A request marked yes in the Token column is "token-checked" and also gets the errors in "The security token".

### COMPLETED_STEP

- **Does.** Grades the student's answer for the problem type of the step. After a correct answer it adds one success to the student's assessment of the problem type, saves the success count and the level, and records the step as completed. If the answer was correct, the student was practicing the task the session is on, and the step is finished, it also moves the student on and saves the new place. The step is finished at once for `ASCII_ENCODE`, and for the other problem types when the assessment is `COMPLETED` (4 or more successes). The next place is the next step of the same task, or else the first step of the next task in the seeded order. At the end of the course there is no next place and the reply is the grading. `INITIALIZE_VARS` differs: it works out and saves the level after every answer, wrong ones too. For the welcome message step (`INFO_MESSAGE`) it marks the welcome as done and moves to the first task, Encode ASCII.
- **Data sent.** `StepCompletion`. The tutor reads `step.subType` to choose the problem type. `ENCODE_ASCII` gives `ASCII_ENCODE`, `ENCODE_HEX` gives `HEX_CONVERT`, `ENCODE_BINARY` gives `BINARY_CONVERT`, the other problem-type subtypes map one to one, and the remaining subtypes (apart from `INFO_MESSAGE`) have no problem type. The objective for that type reads `data`, the JSON text of the step class of that type (see "What the tutor reads for each problem type"). To record a correct answer the tutor also uses `step`, `date`, `hintsGiven` and `timeoutOccur`. The client sets `timeoutOccur` to true when the Do One hint reminder was shown for the step.
- **Reply on success.** Status `:Success`. `data` is a `PendingTask`. Its `task` has `kind` `PROBLEM`, `type` `STEP_COMPLETION_REPLY` and one step. `currentStep.step.subType` is `STEP_COMPLETION_REPLY`, and `currentStep.step.data` is the JSON of a `StepCompletionReply`. `isNewTask` is true when the assessment of the problem type is `COMPLETED` (4 or more successes) after the answer is graded. For every problem type except `INITIALIZE_VARS`, that can happen only after a correct answer. `INITIALIZE_VARS` also sets it after a wrong answer when the assessment is already `COMPLETED`. `tutoringMode` is set when the tutor synced it.
  - When the tutor moves the student on, `data` is instead the `PendingTask` of the next place: `task` is the seeded task of that place (the same task when the next place is its next step), with its own `type`, not `STEP_COMPLETION_REPLY`; `currentStep.step` is the seeded step of that place with `data` set to a new question; and `tutoringMode` is the mode for that task.
  - For `INFO_MESSAGE`, `data` is the `PendingTask` of the first task, an `ASCII_ENCODE` example. If the session is no longer at the welcome step, nothing moves and `data` is the `PendingTask` the session already has.
  - For a correct `ENCODE_ASCII` answer on the task the session is on, `data` is the `PendingTask` of the next task instead of the grading: `ADD_ONE_BIT` after the first Encode ASCII task, `SHA_ZERO` after the second.
- **Errors.** The error texts of the problem type, in "What the tutor reads for each problem type". For `INFO_MESSAGE`, "Failed to update welcome acknowledgement assessment" and also "There is no welcome task to complete". When the tutor moves the student on: "There are no practice questions for {type} tasks", "Could not generate the next lesson step", "Could not save the next lesson task", or the error reply of the objective that makes the next question. "Unknown error" when the assessment cannot be saved, and "Failed to update assessment data in database" for `INITIALIZE_VARS`. A `step.subType` with no problem type ends in a `NullPointerException`, so the reply is the general sentence.
- **Sent by.** `StepCompletionAction`. For the welcome message, `TutoringSessionView`.

### COMPLETED_TASK

- **Does.** Nothing. The handler is `return new TutorReply();`.
- **Data sent.** Not read.
- **Reply on success.** There is none. The reply has status `:ERR` and `data` `""`.
- **Errors.** The token errors only.
- **Sent by.** No client class.
- **Open.** Declared and token-checked, but the handler does nothing.

### CREATE_ACCOUNT

- **Does.** Inserts the account, makes the student with its student model (one assessment for each outcome of the course), and makes the tutoring session with a new token. It fails if the user id exists.
- **Data sent.** `Account`. All seven fields are stored as they arrive.
- **Reply on success.** Status `Created`, `data` `""`.
- **Errors.** `:ERR` "Account {userId} exists". `:ERR` "Unknown course: 1". A MySQL failure gives the database sentence, and so does a seeded problem whose message is empty (`Problem.Message`), as for `SIGN_IN`.
- **Sent by.** `CreateAcctAction`, with `userId` and `securityToken` set to `""`.
- **Note.** `CreateAcctAction` also handles `IllegalUserId`, but the tutor never sends it for this request.

### UPDATE_ACCOUNT

- **Does.** In one transaction, writes `password`, `firstName`, `lastName`, `securityQuestion` and `securityAnswer` to the account and the names to the student record. The account row is changed only when the stored account is a student. The `userId` of the request must equal the `userId` in `data`.
- **Data sent.** `Account`. The handler uses `userId`, `password`, `firstName`, `lastName`, `securityQuestion` and `securityAnswer`. It does not use `isStudent`.
- **Reply on success.** Status `Success` (no colon), `data` `""`.
- **Errors.** `:ERR` "The account in the request does not belong to user: {userId of the request}". `:ERR` "Account not found for: {userId in data}". A MySQL failure gives the database sentence.
- **Sent by.** `UpdateAcctAction`, with `userId` and token set. It sends `VERIFY_PASSWORD` first with the password the user typed, and sends this request only when that reply is `Authenticated`.

### NEW_EXAMPLE

- **Does.** Builds a new practice example of the requested problem type, adds one exposure to the student's assessment for that type, syncs the tutoring mode and returns the example.
- **Data sent.** `NewExampleRequest`. The handler reads `exampleType` and `data`. An empty request `data` gives a default `NewExampleRequest` with `exampleType` `ALL`. `ALL`, `STEP_COMPLETION_REPLY` and `REQUEST_HINT` have no objective, so a request for one of them fails in the handler with the general sentence. For the other 17 types, `data` is the JSON text of the step class of that type (see "What the tutor reads for each problem type").
- **Reply on success.** Status `:Success`. `data` is a `PendingTask`. Its `task` has `kind` `PROBLEM`, the requested `type`, a `description` and one step of the matching subtype whose `data` holds the example. `currentStep` has `currentHintIndex` 0, `notifyTutor` true and `isCompleted` false. `tutoringMode` is set when the tutor synced it.
- **Errors.** The error texts of the problem type, in "What the tutor reads for each problem type". "Unknown error" when the assessment cannot be saved. The message of an `IllegalArgumentException` from an objective is sent as it is.
- **Sent by.** `NewExampleAction`, with `data` from the current practice view. For Convert Numbers, `data` is a `NumberConvertStep` with `from` and `to` set to the chosen direction. `DashboardPanel`, when a lesson is opened, with `data` set to `""`. `TutoringSessionView` ("Request New Problem") calls `ServiceFactory.findTutorSvc().request(...)`, which is a `new ShaTuTutor()` in the same Java process, so this sender does not use the socket. It sends the `data` `{"exampleType":"ASCII_ENCODE","data":null}`.
- **Note.** See "Not covered or open" for the dashboard request.

### SIGN_IN

- **Does.** Compares the password, loads the tutoring session or makes one, rebuilds the first pending task if the session has none, applies a saved developer-mode tutoring mode, records the login time and returns the session. In the session, each seeded practice step gets a question built from the message of the problem. Prepare Schedule and Initialize Variables are the exceptions: their step class is used as it is built, without a question from the message, which gives question 1 for Prepare Schedule and the fixed H0 to H7 answers and hints for Initialize Variables.
- **Data sent.** `Account`. The tutor reads `userId` and `password` and compares the password text with the stored one.
- **Reply on success.** Status `Authenticated`, `data` a `TutoringSession`. Each practice step in `problem.tasks` carries its question in `Step.data`. The same message and step always give the same question, so a student who signs in again gets the saved question. It can differ from the question the tutor sent when it moved the student to that step.
- **Errors.** `InvalidPassword` and `UnknownUser`, both with `data` `""`. A MySQL failure gives `:ERR` and the database sentence. A seeded step whose question cannot be made (no question loader for its type, a loader that fails, or a message step in a problem with no message) gives `:ERR` and the database sentence (`ProblemDAO-ERR-13` to `-15` in the log). The tutor does not count attempts. The client counts wrong passwords against a limit of 3 (`MainFrame.MAX_SIGNIN_ATTEMPTS`).
- **Sent by.** `SignInAction`, with `userId` and `securityToken` set to `""`.

### SIGN_OUT

- **Does.** Writes the logout time to the `Student` row of the user and to the latest `LoginHistory` row of the user. It does not touch the token. A user id that matches no row in either table changes nothing, and the reply is still `SIGN_OUT`.
- **Data sent.** `Account`. The tutor reads `userId`.
- **Reply on success.** Status `SIGN_OUT`, `data` `""`.
- **Errors.** A MySQL failure gives the database sentence.
- **Sent by.** `SignOutAction` (File menu), with `userId` and `securityToken` set to `""`.

### REQUEST_HINT

- **Does.** Returns the hints of the current step and adds one to the hint count of the problem type in the student's assessment. For `INFO_MESSAGE` it does the same as `COMPLETED_STEP`.
- **Data sent.** `StepCompletion`. The tutor reads `step.subType`. The objective adds `Hint` entries to `step`. `CHOICE_FUNCTION` also reads `step.data` and `SHIFT_BITS` reads `data`. `HEX_CONVERT` and `BINARY_CONVERT` read `data`.
- **Reply on success.** Status `:Success`. `data` is a `PendingStep`, not a `PendingTask`. Its `step` has `subType` `REQUEST_HINT`, the `hints`, and a `data` that holds a `StepCompletionReply`. `currentHintIndex` is 0, `notifyTutor` is true and `isCompleted` is false. For `INFO_MESSAGE`, `data` is the same `PendingTask` as in `COMPLETED_STEP`.
- **Errors.** "Unknown error" when the hint count cannot be saved. For `SHIFT_BITS` the messages in the problem type table. For `HEX_CONVERT` and `BINARY_CONVERT`, "This step is not a number conversion problem. Press New Example on the Convert Numbers screen." when `data` holds no conversion, and "No progress record for Encode Hex on this account." or "No progress record for Binary Hex on this account." when the account has no progress row for the direction. For `INFO_MESSAGE`, the same as `COMPLETED_STEP`. A `step.subType` with no problem type gives the general sentence.
- **Sent by.** `HintAction`.

### REQUEST_CORRECT_ANSWER

- **Does.** Adds one to the count of correct answers requested for the problem type. It does not return the answer.
- **Data sent.** `StepCompletion`. The tutor reads `step.subType` only.
- **Reply on success.** Status `:Success`, `data` `""`.
- **Errors.** `:ERR` with one of: "Missing step information for correct answer request", "Unknown problem type for correct answer request: null" (sent when `step.subType` has no problem type, so the text after the colon is always `null`), "Assessment not found for: {title}", "Unknown error updating correct answer request count".
- **Sent by.** `StepCompletionAction`, when the student asks to see the correct answer.

### RESET_PASSWORD

- **Does.** Sets the password of the account named in `data`. The stored name, security question and security answer stay as they are. The `userId` of the request must equal the `userId` in `data`.
- **Data sent.** `Account`. The tutor reads `userId` and `password`.
- **Reply on success.** Status `PasswordReset`, `data` `""`.
- **Errors.** `IllegalUserId` with `data` `""`. `:ERR` "The account in the request does not belong to user: {userId of the request}". A MySQL failure gives the database sentence.
- **Sent by.** `ResetPasswordAction`. The token is the session token when a user is signed in. Otherwise it is the token that `VERIFY_USER` returned.

### VERIFY_PASSWORD

- **Does.** Compares a password with the stored one.
- **Data sent.** `Account`. The tutor reads `userId` and `password`.
- **Reply on success.** Status `Authenticated` or `InvalidPassword`, `data` `""`.
- **Errors.** `:ERR` "Account not found for: {userId}". A MySQL failure gives the database sentence.
- **Sent by.** `ChangePasswordAction` and `UpdateAcctAction`. Both put the typed password in a copy of an account and leave `userId` and `securityToken` at `""`. `ChangePasswordAction` copies the signed-in account. `UpdateAcctAction` copies the account that `MainFrame.getAccount()` returns, which on the Update Account view is the account as edited in the form.

### VERIFY_USER

- **Does.** Compares the security question and answer with the stored ones. On a match it returns the session token, and it makes the student, student model and session first if they are missing. The request does not need a password.
- **Data sent.** `Account`. The tutor reads `userId`, `securityAnswer` and `securityQuestion`.
- **Reply on success.** Status `Verified`. `data` is the token as a JSON string, so it includes the double quotes.
- **Errors.** `IllegalUserId`, `InvalidAnswer` and `UnknownUser`, all with `data` `""`. A MySQL failure gives the database sentence.
- **Sent by.** `CheckSecurityQuestAction`, with `userId` and `securityToken` set to `""`.

### GET_TASK

- **Does.** Nothing. The constant exists and its comment says "Get the current task of the user."
- **Data sent.** Not read.
- **Reply on success.** There is none. The reply is `:ERR` "Tutor received an unknown request type: :GetTask". There is no `getTask` method, because the old one is inside a block comment in `ShaTuTutor`.
- **Sent by.** No client class.
- **Open.** Declared, not handled and not sent. It is not token-checked.

### SAVE_SESSION

- **Does.** Writes the session row back to MySQL: `SecurityToken`, `IsActive`, `StartDate`, `CourseId` and `UnitId`. The values are the ones the tutor loaded from MySQL for this request.
- **Data sent.** `Account`. The tutor does not read it.
- **Reply on success.** Status `SAVED`, `data` `""`.
- **Errors.** `:ERR` "Session not found for: {userId}". A MySQL failure gives the database sentence.
- **Sent by.** `SaveSessionAction` (File > Save, Ctrl+S), and `MainFrame` when the window is closed while a user is signed in.

## Data classes

Gson sends every non-static field under its Java field name, including inherited fields. No field is `transient` and no field is renamed. The tutor builds `Step.data` with Gson. The client builds `StepCompletion.data` and `NewExampleRequest.data` with Gson, except for one `NEW_EXAMPLE` request in `TutoringSessionView`, which uses a fixed text instead.

### Classes the client sends

`Account`, in `data` of `CREATE_ACCOUNT`, `UPDATE_ACCOUNT`, `SIGN_IN`, `SIGN_OUT`, `RESET_PASSWORD`, `VERIFY_PASSWORD`, `VERIFY_USER` and `SAVE_SESSION`.

| Field | Type | Meaning |
|---|---|---|
| `userId` | `String` | The login id, for example `name@university.edu`. |
| `password` | `String` | A SHA-256 hash. The client hashes it before sending. |
| `firstName` | `String` | First name. |
| `lastName` | `String` | Last name. |
| `securityQuestion` | `int` | The question the user chose to answer. |
| `securityAnswer` | `String` | A SHA-256 hash of the answer. |
| `isStudent` | `boolean` | True for a student. |

`StepCompletion`, in `data` of `COMPLETED_STEP`, `REQUEST_HINT` and `REQUEST_CORRECT_ANSWER`.

| Field | Type | Meaning |
|---|---|---|
| `step` | `Step` | The step that was completed. |
| `date` | `long` | When the step was completed, in milliseconds. The client sets it. |
| `timeoutOccur` | `boolean` | Whether the Do One hint reminder was shown for this step. The client sets it when Check is pressed. The tutor saves it with the completed step, for a correct answer and for the welcome acknowledgement. |
| `hintsGiven` | `int` | The number of hints shown for this step. |
| `data` | `String` | JSON text of the step class for the step type. It holds the student's answer. |

`NewExampleRequest`, in `data` of `NEW_EXAMPLE`.

| Field | Type | Meaning |
|---|---|---|
| `exampleType` | `ProblemType` | The example wanted. Default `ALL`. |
| `data` | `String` | JSON text of the step class for that type. Default `""`. |

### Classes in replies

Each row is one class. `Model` adds `id` (`int`) and `TitledModel` adds `title` and `description` (`String`) to the classes that extend them. A class that extends `Step` also carries the `Step` fields.

| Class | Extends | Fields |
|---|---|---|
| `TutoringSession` | | `id` int, `tutoringMode` `TutoringMode`, `securityToken` String, `student` `Student`, `course` `CourseDigest`, `unit` `UnitDigest`, `isActive` boolean, `startDate` `GregorianCalendar`, `problem` `Problem`, `tasks` ArrayList of `PendingTask` |
| `Student` | | `account` `Account`, `studentModel` `StudentModel`, `lastLogin` long, `lastLogout` long |
| `StudentModel` | | `userId` String, `assessments` HashMap of Integer to `Assessment`, `scaffoldLevel` `ScaffoldLevel`, `tutoringMode` `TutoringMode` |
| `Assessment` | `Model` | `outcome` `KnowledgeComponent`, `assessment` `AssessmentLevel`, `exposures` int, `successess` int (spelled so in the code), `hints` int, `correctAnswersRequested` int |
| `KnowledgeComponent` | `TitledModel` | `bloomLevel` `BloomLevel`, `granularity` `OutcomeGranularity`, `pedagogy` `TaskSelectionKind`, `isDomainFocus` boolean, `exercisingLocations` ArrayList of `ExercisingLocation`, `problemType` `ProblemType` |
| `ExercisingLocation` | | `id`, `courseId`, `unitId`, `taskId`, `stepId`, all int |
| `CourseDigest`, `UnitDigest` | `TitledModel` | No fields of their own |
| `Problem` | `TitledModel` | `tasks` ArrayList of `Task`, `messageToHash` String, `unitId` int, `sequenceIndex` int |
| `Task` | `TitledModel` | `kind` `TaskKind`, `type` `ProblemType`, `sequenceIndex` int, `currentStepIndex` int, `steps` ArrayList of `Step`, `state` `TaskState`, `exercisedComponentIds` ArrayList of Integer |
| `TaskState` | | `currentTask` int, `currentStep` int, `currentHint` int, `completedSteps` LinkedList of `StepCompletion` |
| `Step` | `TitledModel` | `subType` `StepSubType`, `sequenceIndex` int, `hints` ArrayList of `Hint`, `timeout` `Timeout`, `exercisedComponentIds` ArrayList of Integer, `data` String, `question` String, `correctAnswer` String |
| `Hint` | `Model` | `text` String, `sequenceIndex` int |
| `Timeout` | | `type` String, `seconds` int, `event` String, `text` String |
| `PendingTask` | | `task` `Task`, `currentStep` `PendingStep` |
| `PendingStep` | | `id` int, `step` `Step`, `currentHintIndex` int, `notifyTutor` boolean, `isCompleted` boolean |
| `StepCompletionReply` | `Step` | `isCorrect`, `isRepeatStep`, `isNewTask`, `isNewStep`, `isNextStep` (all boolean), `studentAnswer` String |
| `InformationStep` | | `msg` String. The `data` of the welcome `INFO_MESSAGE` step. |

`startDate` is written by Gson as `{year, month, dayOfMonth, hourOfDay, minute, second}`. The `TutoringSession` in the `SIGN_IN` reply holds the stored `Account`, so it carries the `password` and `securityAnswer` hashes.

A step the tutor builds for `NEW_EXAMPLE` has the `timeout` type "Complete Step", seconds 60, event "Reminder", text "You can ask for a hint." (`Objective.practiceTimeout`). A seeded step has the timeout of its database row: every seeded step uses the row "Info Message", 60 seconds, event "Reminder".

The enums are written as constant names:

- `TutoringMode`: `SEE_ONE`, `DO_ONE`, `TEACH_ONE`.
- `TaskKind`: `MESSAGE`, `PROBLEM`, `USAGE`.
- `AssessmentLevel`: `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH`, `VERY_HIGH`, `IN_PROGRESS`, `COMPLETED`, `NOT_STARTED`.
- `ScaffoldLevel`: `NONE`, `LOW`, `MEDIUM`, `HIGH`, `EXTREME`.
- `ProblemType` (20): `ALL`, `ASCII_ENCODE`, `ADD_ONE_BIT`, `PAD_ZEROS`, `ADD_MSG_LENGTH`, `PREPARE_SCHEDULE`, `INITIALIZE_VARS`, `COMPRESS_ROUND`, `ROTATE_BITS`, `SHIFT_BITS`, `XOR_BITS`, `ADD_BITS`, `MAJORITY_FUNCTION`, `CHOICE_FUNCTION`, `SHA_ZERO`, `SHA_ONE`, `STEP_COMPLETION_REPLY`, `REQUEST_HINT`, `HEX_CONVERT`, `BINARY_CONVERT`.
- `StepSubType` (22): `INFO_MESSAGE`, `GUI_ACTION`, `ENCODE_BINARY`, `ENCODE_HEX`, `ENCODE_ASCII`, `ADD_ONE_BIT`, `PAD_ZEROS`, `ADD_MSG_LENGTH`, `PREPARE_SCHEDULE`, `INITIALIZE_VARS`, `COMPRESS_ROUND`, `ROTATE_BITS`, `SHIFT_BITS`, `XOR_BITS`, `ADD_BITS`, `MAJORITY_FUNCTION`, `CHOICE_FUNCTION`, `SHA_ZERO`, `SHA_ONE`, `STEP_COMPLETION_REPLY`, `REQUEST_HINT`, `DEFAULT`.
- `NumberBase`: `DECIMAL`, `HEX`, `BINARY`.

### Step data classes

These are the JSON texts inside `Step.data`, `StepCompletion.data` and `NewExampleRequest.data`. A class that extends `Step` also carries the `Step` fields. For `BitShiftStep`, `MajorityStep`, `ShaZeroStep` and `ShaOneStep` the answer is read and written with `getResult` and `setResult`, which use the `Step` field `correctAnswer`. The tutor puts its own answer there in an example, and the client puts the student's answer there when it completes the step.

| Class | Extends | Fields |
|---|---|---|
| `EncodeAsciiStep` | `Step` | `messageLength` int, `ascii` String |
| `AddOneStep` | `Step` | `messageLength` int, `userAnswer` String |
| `Pad0Step` | `Step` | `messageLength` int, `userAnswer` String |
| `MessageLenStep` | `Step` | `lengthBits64` String, `messageLength` int, `userAnswer` String |
| `PrepScheduleStep` | `Step` | `questionNumber` int, `answer` String |
| `InitVarStep` | | `answers`, `userAnswers`, `hint1`, `hint2`, `hint3`, all Map of String to String |
| `CompressRoundStep` | `Step` | `round` int, `a`, `b`, `c`, `d`, `e`, `f`, `g`, `h` int (the working variables), `scheduleWord` int, `roundConstant` int, `expectedT1`, `expectedT2`, `studentT1`, `studentT2` String |
| `RotateStep` | | `direction` `Direction` (only `RIGHT`), `amount` int, `length` int, `data` String, `userResponse` String |
| `BitShiftStep` | `Step` | `operand` String, `bitLength` int, `shiftLength` int, `shiftRight` boolean |
| `BitOpStep` | | `example` `BitOpExample`, `isMultiStep` boolean |
| `BitOpExample` | | `operation` `ProblemType`, `preSize` int, `operand1` String, `operand1Val` long, `operand2` String, `operand2Val` long, `postSize` int, `result` String, `resultVal` long, `timeOut` int |
| `MajorityStep` | `Step` | `operandA`, `operandB`, `operandC` String, `isTruthTableVisible` boolean, `bitLength` int |
| `ChoiceFunctionStep` | | `operand1`, `operand2`, `operand3`, `result` String, `isTruthTableVisible` boolean, `bitLength` int |
| `ShaZeroStep`, `ShaOneStep` | `Step` | `operandA` String, `bitLength` int |
| `NumberConvertStep` | | `from` `NumberBase`, `to` `NumberBase`, `value` String, `answer` String, `worked` String, `userResponse` String |

### What the tutor reads for each problem type

This table applies to `NEW_EXAMPLE` (column "Example"), `COMPLETED_STEP` (column "Completion") and `REQUEST_HINT`. A text in the last column is the `data` of an `:ERR` reply when it is marked "reply". When it is marked "thrown", the objective throws an `IllegalArgumentException` and its message is the `data`.

| `ProblemType` | Data class | Example reads | Completion reads | Errors |
|---|---|---|---|---|
| `ASCII_ENCODE` | `EncodeAsciiStep` | `question`, else `messageLength`. Empty `data` means length 20. | `question`, `ascii` | Reply: "Enter a valid printable ASCII question or message length."; "Enter a message length between 1 and 1024."; "The question must contain 1 to 1024 printable ASCII characters (spaces are allowed)."; "The question must contain printable ASCII characters." |
| `ADD_ONE_BIT` | `AddOneStep` | `question`, else `messageLength`. Null or empty `data` means length 35. | `question`, `userAnswer` | Reply: "Enter a message length between 1 and 120." |
| `PAD_ZEROS` | `Pad0Step` | `messageLength` | `question`, `userAnswer` | None written |
| `ADD_MSG_LENGTH` | `MessageLenStep` | `messageLength` | `question`, `userAnswer` | Reply: "Enter a message length between 1 and 1024."; "There is no message to measure. Request a new example." |
| `PREPARE_SCHEDULE` | `PrepScheduleStep` | `questionNumber` | `questionNumber`, `answer` | Reply: "Pick a question from 1 to 4."; "The tutor couldn't tell which question was answered." |
| `INITIALIZE_VARS` | `InitVarStep` | Nothing. The parsed `data` is echoed back. | `userAnswers` for `H0` to `H7` | Reply: "Failed to update assessment data in database" |
| `COMPRESS_ROUND` | `CompressRoundStep` | Nothing from the request. The tutor makes round 0 with a random schedule word and sends the inputs and `expectedT1`, `expectedT2`. | The inputs of round 0 and `studentT1`, `studentT2` (1 to 8 hex digits, 0x optional, either case). The tutor works the answer out again from the inputs. | Reply: "Request a compression round example before checking an answer." |
| `ROTATE_BITS` | `RotateStep` | `length` (16 or 32), `data` | `data`, `amount`, `length`, `userResponse` | Thrown: "Rotation problems must be 16 or 32 bits long"; "Rotation requires a nonempty binary string of the selected length"; "Rotation requires a binary string of {length} bits" |
| `SHIFT_BITS` | `BitShiftStep` | `bitLength`, `shiftRight` | `operand`, `shiftLength`, `shiftRight`, `bitLength`, `correctAnswer` | Thrown: "bitLength must be 4, 8, 16, or 32"; "shiftLength must not be negative"; "operand must contain exactly {bitLength} binary digits" |
| `XOR_BITS` | `BitOpExample` in the example request, `BitOpStep` in the reply and the completion | `preSize` | `example.operand1`, `example.operand2`, `example.result` | None written |
| `ADD_BITS` | `BitOpExample` in the example request, `BitOpStep` in the reply and the completion | `preSize`. 0 or none (what the client sends) means the tutor picks 4 bits, 8 at `MEDIUM` or `IN_PROGRESS`, 16 at `HIGH`, 32 at `VERY_HIGH` or `COMPLETED`; 1 to 32 is used as sent. | `example.operand1`, `example.operand2`, `example.postSize`, `example.result` | Reply: "Select a bit width between 1 and 32." |
| `MAJORITY_FUNCTION` | `MajorityStep` | `bitLength` | `operandA`, `operandB`, `operandC`, `bitLength`, `correctAnswer` | Thrown: "Majority problems must be 4, 8, 16, or 32 bits"; "Each majority operand must contain exactly {bitLength} binary digits" |
| `CHOICE_FUNCTION` | `ChoiceFunctionStep` | `bitLength` | `operand1`, `operand2`, `operand3`, `bitLength`, `result` | Reply: "Select a Choice Function problem size of 4, 8, 16, or 32 bits." Thrown: "Choice problems must be 4, 8, 16, or 32 bits"; "Each choice operand must contain exactly {bitLength} binary digits" |
| `SHA_ZERO` | `ShaZeroStep` | `bitLength` | `operandA`, `bitLength`, `correctAnswer` | Thrown: "Sigma zero problems must be 4, 8, 16, or 32 bits"; "Sigma zero operand must contain exactly {bitLength} binary digits" |
| `SHA_ONE` | `ShaOneStep` | `bitLength` | `operandA`, `bitLength`, `correctAnswer` | Thrown on completion: "bitLength must be between 1 and 63, was: {bitLength}". A New Example with a `bitLength` outside 1 to 63 gets the general sentence. |
| `HEX_CONVERT` | `NumberConvertStep` | `from` and `to`, or neither (the tutor then picks a direction for Encode Hex). The number is random, 16 to 255. | `from`, `to`, `value`, `userResponse` | Reply: "Choose how to convert the number, then press New Example."; "This step is not a number conversion problem. Press New Example on the Convert Numbers screen." Thrown: "Choose two different bases to convert between."; "Converting from {base} to {base} does not count for Encode Hex."; "No progress record for Encode Hex on this account." |
| `BINARY_CONVERT` | `NumberConvertStep` | `from` and `to`, or neither (the tutor then picks a direction for Binary Hex). The number is random, 16 to 255. | `from`, `to`, `value`, `userResponse` | Reply: "Choose how to convert the number, then press New Example."; "This step is not a number conversion problem. Press New Example on the Convert Numbers screen." Thrown: "Choose two different bases to convert between."; "Converting from {base} to {base} does not count for Binary Hex."; "No progress record for Binary Hex on this account." |

Decimal to hex, binary to hex and hex to decimal count for Encode Hex. Decimal to binary, hex to binary and binary to decimal count for Binary Hex.

## What is different from the course document

Page numbers are pages of `ClientServerAPI.pdf`.

| The course document says | The code does |
|---|---|
| p5: `ServerRequestType` has 7 requests. | `ServerRequestType` has 14 requests. |
| p5, p6 and the p8 heading: `COMPLETE_STEP`. | The constant is `COMPLETED_STEP`. |
| p5: `GET_TASK` is a request. | The constant exists, but there is no handler and no client sends it. |
| p3 and p8: the `ClientRequest` field is `tokenId`, and the p3 text calls it `sessionId`. | The field is `securityToken`. |
| p2 and p3: the sign-in code uses `SplashFrame.instance().getUser()` and `getAccount()`. | The sign-in action uses `MainFrame.instance().getAccount()`. The code has no `SplashFrame` class and no `User` class. |
| p4: `Account` has `userId` and `password`. | `Account` has 7 fields. |
| p4: `TutorReply` has `status` and `data`. | `TutorReply` also has the optional `tutoringMode`. |
| p4: `:ERR` is for a non-recoverable error. | `:ERR` is also sent for ordinary conditions, for example "Account {userId} exists". |
| p4: three sign-in statuses are listed. | The tutor produces 13 statuses. |
| p2: the server spawns a new connection thread for each client. | The server handles each connection on its one thread, one at a time. |
| p1: the client and server use "localhost sockets over port 53636". | The client connects to `localhost`. The server binds every network interface. |
| p5: `NewExampleRequest.exampleType` is an `ExampleType` with 12 values. | It is a `ProblemType` with 20 values. The extra ones are `ALL`, `ADD_BITS`, `SHA_ZERO`, `SHA_ONE`, `STEP_COMPLETION_REPLY`, `REQUEST_HINT`, `HEX_CONVERT` and `BINARY_CONVERT`. |
| p8: `StepCompletion` has `isTimeout`. | The field is `timeoutOccur`. |
| p6 to p8: `ChoiceFunctionStep` has `bitlength`. | The field is `bitLength`. |
| p8: the reply status is `:Sucess` and the reply contains a `StepCompletionReply`. | The status is `:Success`. `data` is a `PendingTask` and the `StepCompletionReply` is in `currentStep.step.data`. |
| p5: request and reply data "for each of these example types is presented below", but only `CHOICE_FUNCTION` is shown. | The problem type table above lists all 17 types. |
| p9: "Other requests are made and handled in a similar fashion". | Each request has its own section above. |

## Not covered or open

- `GET_TASK` is declared. It has no handler (`ShaTuTutor` has `getTask` only inside a block comment, and the case line in `request` is commented out) and no client sends it.
- `COMPLETED_TASK` has a handler that returns an `:ERR` reply with empty `data`. No client sends it.
- The comments of `ServerRequestType` name the statuses "AttemptsExceeded", "Hint", "NoHints" and "NoneLeft". The tutor never sends them. The class comments of `ShaTuServer` and `SvcFacade` name requests that do not exist (`:CreateStudentAccount`, `:LaunchSession`). This page follows the code.
- The tutor does not count failed sign-ins. The limit of 3 wrong passwords is checked in `MainFrame`.
- `SIGN_OUT` is sent only from the File menu. The 30 minute inactivity logout (`InactivityManager`, `BackToLogin`) sends no request. Closing the window sends `SAVE_SESSION` when a user is signed in, and does not send `SIGN_OUT`.
- The token never changes and `SIGN_OUT` does not clear it.
- `SIGN_IN`, `SIGN_OUT`, `CREATE_ACCOUNT`, `VERIFY_PASSWORD` and `VERIFY_USER` need no token. `VERIFY_USER` returns the session token after a matching security answer, without a password.
- The `SIGN_IN` reply holds the stored `password` and `securityAnswer` hashes of the account.
- `SAVE_SESSION` ignores the `data` it is sent.
- The connection has no encryption and no timeouts, and the server handles one connection at a time.
- `DashboardPanel` sends `NEW_EXAMPLE` with `data` set to `""`, and Gson reads `""` as null. For `PAD_ZEROS`, `ROTATE_BITS`, `SHIFT_BITS`, `XOR_BITS`, `MAJORITY_FUNCTION`, `SHA_ZERO` and `SHA_ONE` the objective calls a method on that null object with no null check. Such a request ends in a `NullPointerException` and the reply is `:ERR` with the general sentence. For `ADD_BITS` the reply is `:ERR` "Select a bit width between 1 and 32." because it checks for null. `COMPRESS_ROUND` ignores `data`, and `HEX_CONVERT` and `BINARY_CONVERT` read empty `data` as "no direction given" and pick one, so these three get an example.
- This page does not describe how the Swing views react to each reply, and it does not show a sample JSON text for each reply.
