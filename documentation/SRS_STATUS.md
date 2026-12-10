# SRS status for ShaTu

This page describes the development branch as of 2026-12-09, after pull requests #326, #337, #338, #339, #340, #341, #342, #354, #355, #356, #357 and #358 were merged. Rows about what the program does were checked in the running program, and rows about documents and the layout of the code were checked against the files.

This page follows the Software Requirements Specification for ShaTu, version 1.0.2 of 8/22/2025 (16 pages). Every requirement is kept as written. Each one has a mark in a table, or is listed under Summary as left out. It is dated December 9, 2026.

The marks:

- **Met**: the program does what the sentence says.
- **Partly**: it does some of it, and the note says what is missing.
- **Not met**: the program does not do it, or does something else.
- **Not checked**: the sentence cannot be settled from the code, and running the program did not settle it, for example a legal question, a team process, a timing that was not measured, or an SRS sentence that ends early.

Page numbers are the SRS's own (1 to 16). Quotation marks inside a quote are written as single quotes, and the SRS wording is quoted exactly as printed. Rows for the use cases in the Appendix are labeled UC1 to UC9. The tutoring modes are called See One, Do One and Teach One; SEE_ONE, DO_ONE and TEACH_ONE are their names in the code (`TutoringMode`).

## Summary

| Mark | Rows |
|---|---|
| Met | 49 |
| Partly | 52 |
| Not met | 6 |
| Not checked | 6 |
| Total in the tables | 113 |

28 more rows are left out of the tables. One rule decides this for every sentence. A sentence that says what the program in Release 1.0 or a later release will do, or should do or consider, is compared with the program and marked in a table. A sentence is left out only when it puts no demand on the program in any release. This page counts 141 rows in all (113 in the tables and 28 left out). In the use cases, 20 of the left out rows are the preconditions of use cases 3 to 9 (7), the "use case ends" steps (7), the steps that only say where a use case begins (3), the post conditions that point to another use case (2) and the "None" alternate flow of use case 2 (1). The other 8 are the sentence on the document in 1.2, the users in 2.4 (it says who the user is, not what the program does), the pointer in 3.2, "no specific compliance requirements" in 3.4, and 3.6.1 (reusability), 3.6.3 (cost), 3.6.4 (deadline) and 3.6.5 (proof of concept; it says what Release 1.0 is for, not what the program does). The page does not count the cover and contents pages, the headings, sections 1.1, 1.3, 1.4 and 1.5, the lead-in lines of 2.2, 2.3 and the Appendix, the Actor lines of use cases 1 to 9, the "None" precondition of use case 1 and the "Do" lines of use cases 3 and 6.

## Requirements by SRS section

### Introduction (page 4)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| 1 (p4) | "ShaTu is an Intelligent Tutoring System (ITS) application that is designed to tutor undergraduate computer science students with respect to learning outcomes focused on understanding the operation of the Secure Hash Algorithm 256 (SHA-256) cryptographic hash function, associated digests, and the underlying logical bitwise operations upon which the algorithm is founded." | Partly | `StepSelectorView` lists 16 step screens. All 16 have New Example, Check and Hint. No step covers the digest: none of the 16 asks for the final hash value, and Compress Round asks for T1 and T2 of the first round only, with the 64 rounds of one message block drawn and not graded. |
| 1.2 (p4) | "The objective of the ShaTu application is to tutor students on the operation of the SHA-256 algorithm including the logical bitwise operations upon which this algorithm rests." | Partly | The step list has a screen for each bitwise operation: `RotateView`, `ShiftRightView`, `ExclusiveOrView`, `ChoiceFunctionView`, `MajFunctionView`, `ShaZeroView`, `ShaOneView` and `AddTwoBitView`. For the rest of the algorithm the gap in the row for section 1 (page 4) applies: no step covers the final hash value, and Compress Round grades only T1 and T2 of round 0. |
| 1.2 (p4) | "The tutor's design follows Dr. Blumenthal's See One, Do One, Teach One approach to Intelligent Tutoring System (ITS) applications." | Met | `TutoringMode` has SEE_ONE, DO_ONE and TEACH_ONE, and `ShaTuTutor.syncSessionTutoringMode` sets the mode from the student's assessment level. |
| 1.2 (p4) | "When a student first signs into ShaTu, the tutor will be in the See-One phase." | Met | A new student model and a new session both start in SEE_ONE (`StudentModel`, `ShaTuTutor.createSession`). Developer mode can set another mode at sign-in. |
| 1.2 (p4) | "In this phase, students will be able to step through the operation of the SHA-256 algorithm, while simultaneously learning the basic functionality of the ShaTu application." | Partly | In SEE_ONE every label in the step list can be opened. Check and Hint stay off until New Example is pressed, with three exceptions: on Choice Function and Compress Round they stay off in See One even after New Example, and on Convert Numbers they are on in See One once a problem of its own is on screen. The tutor moves the saved task along the seeded course (`ShaTuTutor.moveToNextPosition`, `LessonSequence`) when the Welcome is acknowledged, and after a correct answer on the saved task that finishes its step (Encode ASCII at once, the other tasks once the assessment is COMPLETED), by which time that task is no longer in See One. |
| 1.2 (p4) | "When the student completes the See-One phase, the tutor will transition to the Do-One phase." | Partly | There is no event for completing See One. The mode follows the assessment level of the problem type in use (DO_ONE after the first correct answer for that type) and is not saved in the session, so each sign-in starts in SEE_ONE. |
| 1.2 (p4) | "In this phase, either the student or the tutor will select a practice task (problem) for the student to complete." | Partly | The student picks a step in the step list, or a lesson on the dashboard, which works for Encode ASCII, Add One Bit, Encode Hex, Binary Hex, Compression Round and Initialize Variables, while most bit-operation lessons show an error message and open their screen with no new example. The tutor picks the next step or task after a correct answer that finishes the step (`LessonSequence.next`). `determineNextProblemType` is not reached. |
| 1.2 (p4) | "While in the Do-One phase, the student can still access and use the See-One phase." | Partly | The See One button on the dashboard is always on. The next New Example on a step screen sets the mode from the assessment level again, so the student is back in DO_ONE after one correct answer. |
| 1.2 (p4) | "When completing the steps associated with a task, the student can ask the tutor for a hint." | Met | All 16 step screens have a Hint button (`HintAction`). Compress Round turns it on in Do One and Teach One once an example is on screen. Hint is off on a screen that does not belong to the session's current step. |
| 1.2 (p4) | "Release 1.0 of the ShaTu application will only support the See and Do One phases of the tutoring process." | Partly | The program has the See One and Do One phases. It also has a Teach One button, a TEACH_ONE mode (assessment level COMPLETED) and a Quiz Me column on the dashboard. Teach One has no tutoring of its own: the step screens treat TEACH_ONE like DO_ONE (Check and Hint on); only the hint reminder differs, it counts in DO_ONE only (`HintReminder`), and the Teach One button opens the same lesson list as Do One. |

### Product overview (pages 5 and 6)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| 2.1 (p5) | "The ShaTu application is a newly developed, self-contained software-based tutoring application consisting of a Graphical User Interface and Tutoring Logic that utilizes a MySQL relational database for persistence, as depicted in Figure 1." | Met | The program has a Swing GUI (`view`), the tutor (`ShaTuTutor`) and MySQL persistence (`dao`; `ShaTu.properties` sets DB_HOST, DB_PORT and DB_NAME). |
| Figure 1 (p5) | "Proposed Release 1.0 Deployment" (Student, Graphical User Interface, Tutoring Logic, MySQL) | Partly | The GUI also goes to MySQL directly in 3 places: `DashboardPanel` reads the assessment level for the progress bars, `StepSelectorView` reads the incomplete lessons for the step labels, and `DashboardPanel` writes the developer mode settings. `TutoringSessionView` also runs a `ShaTuTutor` object inside the GUI for Request New Problem. |
| 2.2 (p5) | "to sign into the application." | Met | `SignInAction` sends the user id and password to the tutor, and `ShaTuTutor.signIn` checks the password. |
| 2.2 (p5) | "to view their progress towards the learning objectives." | Met | `DashboardPanel` shows a percent bar for each lesson (course outcome) and an overall bar for each column, from the assessment level. The bars are worked out when the session is set (sign-in, Settings, a lesson click), so Go to Dashboard shows the values from that moment. |
| 2.2 (p5) | "to see (visualize) the operation of the SHA-256 algorithm." | Met | `CompressionCanvasView` draws the compression round diagram. Next Round runs one round of `SHA_256.compressionRound` for the message typed under New Message, and a right click on W, K, T1 or T2 shows its value. Next Round and New Message are off in See One and work in Do One and Teach One. |
| 2.2 (p5) | "to practice problems associated with the operation of the SHA-256 algorithm." | Met | All 16 step screens have New Example, Check and Hint. Compress Round grades T1 and T2 of round 0 (`CompressRound.completeStep`). |
| 2.3 (p5) | "Be implemented using Java in a NetBeans environment" | Met | `pom.xml` sets Java 21 and the main class, and the project has `nb-configuration.xml` and `nbactions.xml`. It also builds with Maven alone (`.github/workflows/maven-tests.yml`). The program was built with Maven and started with `java -jar`; running it inside NetBeans was not tried. |
| 2.3 (p5) | "Utilize JDBC to persist data to a MySQL database" | Met | `pom.xml` has mysql-connector-j 9.0.0, and the `dao` classes open connections with `DriverManager`, for example `StudentModelDAO`. |
| 2.3 (p5) | "Use GitHub for version control" | Met | The repository's remote is github.com/rblument/ShaTuApp, and `.github/workflows/maven-tests.yml` runs the tests on pull requests. |
| 2.3 (p5) | "Use Jira for managing development tasks" | Not checked | Jira use is a process the code cannot show. 27 lines in `src/main` name SHAT keys, and `documentation/GIT_WORKFLOW.md` does not mention Jira. |
| 2.5 (p5) | "As noted in Section 2.3, ShaTu depends on Java NetBeans and MySQL 3rd party products." | Partly | It depends on Java, MySQL, Gson and the MySQL connector (`pom.xml`). NetBeans is not needed to build it, or to run the jar that `mvn package` makes. |
| 2.6 (p6) | "The graphical user interface, which will be based on Java Swing in Release 1.0, should minimally execute within a logical client tier, ..." | Met | The GUI is Swing (`view`) and sends tutor requests through `SvcFacade`. |
| 2.6 (p6) | "... whose architecture should support relative ease in moving this client component to a physical host that differs from the server component." | Partly | Requests use a TCP socket, but `SvcFacade` fixes the host to localhost, `ShaTuApp` starts client and server in one process, and four places in the GUI skip the service (see the Figure 1 row). |
| 2.6 (p6) | "The tutoring logic should be executed within a logical server tier." | Partly | Tutor requests run in `ShaTuServer`, except Request New Problem, which builds `new ShaTuTutor()` inside the GUI (`ServiceFactory.findTutorSvc`). |
| 2.6 (p6) | "The Teach-One phase of tutoring logic will be developed in a subsequent release." | Partly | A Teach One mode exists (`TutoringMode.TEACH_ONE`), but it has no tutoring logic of its own yet. The step screens treat it like DO_ONE (Check and Hint on); only the hint reminder differs, it counts in DO_ONE only (`HintReminder`), and the Teach One button opens the same lesson list as Do One. |

### User interface (pages 6 to 8)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| 3.1.1 (p6) | "The student user will interact with the ShaTu application via a graphical user interface (GUI)." | Met | `MainFrame` is the window that holds every screen. |
| Figure 2 (p6) | "Figure 2 depicts the envisioned Splash page for the ShaTu application, which also allows the student user to sign into the tutor." | Met | `SplashPanel` has each control in the figure (New User, User Id, Password, Sign In, Forgot Password, the banner, description and copyright text). The window title reads "ShaTut" and a File menu is added; the figure has neither. |
| Figure 3 (p7) | "Figure 3 depicts one possible rendering of the students progress towards satisfying the learning objectives ..." | Partly | `DashboardPanel` has Settings, a Welcome line that shows no text, three progress columns with a percent bar and Not Started, In Progress and Completed lists. The bottom buttons read See One, Do One and Teach One, not Teach Me, Practice and Quiz Me; there is no Log Out button (File > Sign out); the Practice column shows from DO_ONE and Quiz Me from TEACH_ONE. |
| 3.1.1 (p7) | "Figures 4 and 5 depict the primary user interface displayed to the student during both the See-One and Do-One phases of tutoring." | Met | `TutoringSessionView` is the one tutoring screen, shown for all three modes after sign-in. |
| 3.1.1 (p7) | "As shown, the Task selections on the left correspond to the steps in the SHA-256 algorithm that can be tutored to the student by the ShaTu application." | Met | The step list has 16 labels and each opens its screen. All 16 tutor (example, grading, hint). The headings Message Preprocessing and Hash Computation open text pages. |
| 3.1.1 (p7) | "In the See-One phase, these steps are presented to the student in sequential order (following the logic of the SHA-256 algorithm)." | Partly | The list is in algorithm order, but in SEE_ONE every label can be clicked in any order (the line that would disable them is commented out in `TutoringSessionView`). |
| Figure 4 (p8) | "Encoding ASCII step of the SHA-256 Algorithm" | Met | `StepSelectorView` and `EncodeView` show Step Selections, a Convert Numbers entry above the two groups of labels, the labels ending in (Teach Me), ENCODE ASCII with its instructions, the length and question fields, and New Example, Check, Hint and Go to Dashboard. The endings stay (Teach Me) because `StepSelectorView` queries the status of the literal user id "USER_ID". Request New Problem is an extra button. |
| Figure 5 (p8) | "Compress Rounds step of the SHA-256 algorithm" | Met | `CompressionCanvasView` draws the diagram with the Compression Round counter and the New Message and Next Round buttons. It also has two answer fields for T1 and T2 and the New Example, Check and Hint buttons, which the figure does not show. Check and Hint work in Do One and Teach One once an example is on screen. |
| 3.1.1 (p7) | "In the Do-" | Not checked | The SRS sentence ends here, so there is no requirement to compare. |

### Interfaces and use case diagram (page 9)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| 3.1.2 (p9) | "In this release (1.0), the client presentation and server application tiers will execute within a Java NetBeans environment, thus executing within either a Windows or MacOs host environment." | Partly | `nbactions.xml` has a run action, and `src/main/java` has no `os.name` check, drive letter or `.exe`. On Windows, `java -jar` starts the server, opens the window titled "ShaTut" and listens on port 53636. Running it inside NetBeans or on macOS was not tried. |
| 3.1.2 (p9) | "The persistence tier will execute within MySQl, also on Windows or MacOs." | Partly | `setup_ShaTuDB.sql` is MySQL SQL. `documentation/DATABASE_SETUP.md` says its commands were tried on MySQL 8.0.42 only, in Windows Command Prompt, PowerShell and Git Bash. On Windows the script loads into a MySQL 8.0 server, and the 516 tests of the code described here pass against it with 0 failures, 0 errors and 0 skipped. It was not tried on macOS. |
| 3.1.3 (p9) | "This GUI will interact with the tutoring logic on the server via a Tutoring Service (software interface)." | Partly | `SvcFacade` sends tutor requests over the socket (`TutorSvc`). Four places in the GUI do not: the two database reads and the database write listed in the Figure 1 row, and the in-GUI tutor. |
| 3.1.3 (p9) | "The server will interact with the MySQL database via JDBC." | Met | The `dao` classes connect with `DriverManager.getConnection`. |
| Figure 6 (p9) | "ShaTu Use Case Diagram" (Create Account, Sign In, See Next Task, Request Task, Select Task, View Progress, Send Reminder, Request Hint, Complete Task, Complete Step) | Partly | Send Reminder runs in Do One only, after a fixed 60 seconds. See Next Task has no Next request: the tutor moves the student on after a correct answer that finishes the step (see the UC6 step 6 row). Request Task is a fixed Encode ASCII request. The other use cases are present, with the differences in the tables below. |
| Figure 6 (p9) | Use case "View Progress" (no use case table for it in the Appendix) | Met | `DashboardPanel` is the progress screen, and the tutoring screen has a Go to Dashboard button. |

### Quality of service, compliance, design and verification (pages 10 and 11)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| 3.3.1 (p10) | "As there are no real-time constraints for this application, performance is related to having a reasonably responsive user interface experience for the students." | Not checked | Every request runs inside the button handler and blocks the window until the reply arrives (`SignInAction`, `SvcFacade`), and no `SwingWorker` is used. Response times were not measured. |
| 3.3.2 (p10) | "Security is determined by FERPA regulations for student data." | Not checked | Whether the program meets FERPA is a legal question and cannot be decided from the code. |
| 3.3.2 (p10) | "Consequently, access to the application ... should be protected using passwords." | Met | Sign-in needs the password. Eight requests need the session token of the request's user: `:CompletedStep`, `:CompletedTask`, `:NewExample`, `:RequestHint`, `:RequestCorrectAnswer`, `:ResetPassword`, `:UpdateAccount` and `:SaveSession`. `:ResetPassword` and `:UpdateAccount` also need the account in the request to belong to that user. `:CreateAccount`, `:VerifyUser`, `:VerifyPassword` and `:SignOut` need no token. |
| 3.3.2 (p10) | "... and the underlying database should be protected using passwords." | Met | The database user `ShaTuTs` is created with a password (`setup_ShaTuDB.sql`) and the program connects with it (`DB_USER`, `DB_PASS` in `ShaTu.properties`). Both files are in the repository. |
| 3.3.2 (p10) | "Application passwords should be SHA-256 encrypted before storing them in the database." | Met | The client hashes the password with SHA-256 (`NewAccountPanel.encryptSHA256`) and `AccountDAO` stores that value. The hash has no salt, and the security answer is hashed the same way. |
| 3.3.2 (p10) | "Future releases should consider encrypting the student information before storing it in the database." | Not met | Nothing in the program encrypts student information; the SRS asks a later release to consider it. |
| 3.3.3 (p10) | "In the event of a system failure, upon recovery, the student should be able to continue with the current task and step, as saved in their student model." | Partly | Sign-in restores the saved pending task and step. After a correct answer that finishes the step, the saved task moves along the seeded course (`ShaTuTutor.moveTo`), and sign-in builds a question for that step again from the problem's message, which can differ from the one the student had on screen. A task picked from the step list or the dashboard stays in the client, Save writes the session row but not the pending task, and the mode is not saved. |
| 3.3.4 (p10) | "In the current release, the system should be available on an as needed basis." | Met | `ShaTuApp` is a local program that starts the server and the window in one process when the student runs it. |
| 3.4 (p10) | "... though an error log should be kept to determine the cause of potential application errors." | Met | `ErrorLogFile` writes WARNING and higher messages to `~/.shatu/logs/shatu-error-%g.log` (a new file after about 1,000,000 bytes, 3 files), with passwords, tokens and security answers masked (`RedactingFormatter`). Masking was confirmed in the running program for a password; the same formatter has patterns for tokens and security answers. The student sees a plain sentence and the details go to the log (`ShaTuTutor.createPlainError`). |
| 3.5.1 (p10) | "In the current release, a manual installation of Java NetBeans and MySQL will be required on the student's computer." | Partly | Java and MySQL are installed by hand. NetBeans is not needed to run the jar. |
| 3.5.1 (p10) | "Installation of the ShaTu application should be via a Jar file with an initialization script for the database." | Met | `mvn package` builds one jar with the main class and the dependencies (maven-shade-plugin in `pom.xml`), and `setup_ShaTuDB.sql` is the database script. The jar starts with `java -jar`. The GitHub job "Run Tests With MySQL" also builds the jar and keeps it as the artifact `ShaTuApp-jar`. |
| 3.5.1 (p10) | "The initial development version for this release can use a manual process for executing the database initialization script and the installation of the source code from GitHub into NetBeans." | Met | The script is run by hand. `documentation/DATABASE_SETUP.md` lists the steps and replaces `database_setup_steps.txt`, which named 5 files that are not in the repository. |
| 3.5.2 (p10) | "Currently the application will be manually distributed to local student computers (possibly only in a Regis environment)." | Not checked | The repository has no release or distribution script; its only workflow runs the tests (a second time with MySQL) and keeps the built jar as an artifact of the run, which is not a distribution. |
| 3.6 (p10) | "The design should be based on best-practice Design Patterns." | Partly | The code uses Singleton (`SignInAction.instance()`), Facade (`SvcFacade`), DAO (`dao`), Factory (`ServiceFactory`) and Swing `Action` classes. `ShaTuTutor.request` picks the handler by method name with reflection, and four places in the GUI skip the facade. |
| 3.6.2 (p11) | "... the client user interface and server tutor tiers should be designed as independent logical components that can be physically distributed, as depicted in Figure 7." | Partly | The same facts as the 2.6 row on moving the client: the host is fixed to localhost, client and server share one process, and four GUI places skip the service. |
| 3.6.2 (p11) | "These tiers should communicate by passing JSON encoded objects." | Partly | The socket path sends one JSON line each way (`SvcFacade`, `ShaTuServer`, Gson). Request New Problem passes a Java object to an in-GUI tutor, and three GUI places read or write MySQL directly. |
| 3.6.2 (p11) | "For the initial release, all components will execute on a single host." | Met | `SvcFacade` connects to localhost, and `ShaTu.properties` sets DB_HOST to localhost. |
| Figure 7 (p11) | "Release 1.0 Deployment Diagram" (Client with GUI, Server with Tutor, TutorSvc on 53636, JDBC on 3306, inside NetBeans on one host) | Partly | The ports match (`SvcFacade` 53636, DB_PORT 3306). Client and server run in one Java process, the server on its own thread, and the GUI also reaches MySQL directly, which the figure does not show. A second copy of the program shows a message and exits when port 53636 is taken. |
| 4 (p11) | "Unit test using JUnit within NetBeans should be developed to validate the use cases." | Partly | `src/test` has 78 test files on JUnit 5. Complete Step has objective tests, `CompletedStepTutorTest` and `LessonProgressTutorTest`, which drives `ShaTuTutor.request` through the course. Request Hint has `HintActionTest`, `ChoiceFunctionExampleHintTest` and `InitVarsTest`. The hint reminder has `HintReminderTest` and `PracticeTimeoutTest`. For Create Account and Sign In, `CredentialsPanelTest` checks the two screens: the Sign In button stays off until both fields are filled, and the Create Account button is off while the two passwords differ, on when they match, and off again after the fields are cleared. `CompletedStepTutorTest` and `ErrorReplyTutorTest` call `createAccount` and sign in on the tutor to set up an account and a session, and `AccountRequestUserIdTest` calls `createAccount` for the same purpose; each checks the reply status. `ErrorReplyTutorTest` also checks the reply of a Sign In while the database is down. No test file names `DashboardPanel`, `requestProblem` or `SeeNextTask`. |

### Use case 1, Create Account (page 12)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC1 description | "Allows a student user to create a new account, which results in a Student Model being created for the associated student" | Met | `ShaTuTutor.createAccount` stores the account, and `createStudent` builds a student model with one assessment per course outcome. |
| UC1 step 1 | "This use case begins when the student selects 'Create Account', while in the Splash Screen." | Partly | The Splash button is "New User" (as in Figure 2). The "Create Account" button is on the next screen. |
| UC1 step 2 | "The system displays the Create Account user interface." | Met | `NewUserAction` shows the NEW_ACCOUNT view (`NewAccountPanel`). |
| UC1 step 3 | "The student enters a user id, password, security question, etc. and selects 'Create Account'" | Met | `NewAccountPanel` has Name, User Id, Create a Password, Confirm, Security Question and Answer fields and a Create Account button. |
| UC1 step 4 | "The system registers the student account in the database." | Met | `ShaTuTutor.createAccount` calls `AccountSvc.create`, and `AccountDAO` inserts the row. |
| UC1 step 5 | "The system creates a new student model for the student in the database and creates a new tutoring session in this model, which contains the initial tutoring task." | Met | `createAccount` calls `createStudent` and `createSession`. The session holds the Welcome task as its first pending task and has its own table, not a place inside the student model. |
| UC1 step 6 | "The system returns the current session containing the initial tutoring task and associated step(s) to the user interface and this task is presented to the student." | Not met | The reply is "Created" with no data. `CreateAcctAction` shows "Please sign in to begin." and returns to the splash screen. |
| UC1 post conditions | "The student can complete the presented task and submit it to the tutor." | Not met | No task is presented after Create Account. The student signs in first. |
| UC1 alternate flow | "The student may cancel this use case prior to selecting 'Create Account'" | Met | The Back button (`BackToLogin`) on the Create Account screen returns to the splash screen. |

### Use case 2, SignIn (page 12)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC2 description | "The student can log into the tutor, which results in a tutoring state where the student previously 'left off' (i.e., the current tutoring session is restored)." | Partly | As in the 3.3.3 row: sign-in restores the saved pending task, which is the task and step the student last moved to. |
| UC2 precondition | "The student has previously completed the Create Account use case" | Met | A user id the tutor does not know gets the message "... is not a known user". |
| UC2 step 1 | "The use case begins when the student enters their user id and password in the Splash Screen and select 'Sign In." | Met | `SplashPanel` has the User Id and Password fields, and `SignInAction` is the Sign In button. |
| UC2 step 2 | "The system restores the student's current session and returns it to the user interface, which displays the current task and step that must be completed by the student." | Partly | `signIn` returns the saved session and `MainFrame` shows the screen of its current step. Which task is current is limited as in the 3.3.3 row, and the mode is SEE_ONE again. |
| UC2 post conditions | "The student can complete the current step / task." | Partly | After sign-in the mode is SEE_ONE, so Check and Hint are off until New Example is pressed (on Choice Function and Compress Round they stay off in See One even then), and New Example replaces the restored example with a new one. |

### Use case 3, SeeNextTask (page 13)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC3 description | "In the 'See One' phase, the student can asks the system (tutor) to display the next task in the SHA-256 algorithm." | Not met | No request asks the tutor for the next task: `getTask` is commented out in `ShaTuTutor` and `completedTask` returns an empty reply. The tutor moves the student on by itself after a correct answer that finishes the step. In See One that happens only when the Welcome is acknowledged or an Encode ASCII answer is right; the other tasks move on once mastered, when their mode is no longer See One. The student can still move on by clicking the step list, which is client only. |
| UC3 step 1 | "The use case begins after the student completes the Sign In use case and the student model indicates the See One phase of tutoring is active." | Met | After sign-in the student model is in SEE_ONE (`StudentModel`). |
| UC3 step 2.1 | "The system displays the current Task and Step, which describes the operation of the SHA-256 algorithm for the current task/step" | Partly | Each step screen shows its step. 11 of the 14 screens other than Convert Numbers and Compress Round have an explanation text; `RotateView` and `AddTwoBitView` show one line about the operation, and Prepare Schedule shows one instruction line and a multiple-choice question. Convert Numbers shows the question and, in See One, a worked line for the number. Compress Round draws the round and shows the inputs of round 0 with a line for T1 and T2. |
| UC3 step 3 | "Until the student selects the 'Next' Task/Step (versus selecting to repeat the current step)" | Not met | There is no Next Task/Step control. The Next Round button on the Compress Round screen steps rounds inside one screen. The choice Move on to Next Task does nothing. It is shown only after a mastered answer on a task other than the saved one, or on the last task of the course. |
| UC3 step 4 | "The system updates the student model to reflect the student has seen the current Task" | Partly | The assessment's exposure count and level are saved when an example is generated, which includes the example the tutor makes when it moves the student on, not when the student presses a Next control. The Welcome step is marked completed when the student presses Acknowledged. |
| UC3 step 5 | "The Use Case ends (and begins again with the next Task/Step." | Partly | After a correct answer that finishes the step, the tutor puts the next step or task on the screen, so the round begins again. With no Next control this happens only after a correct answer (see step 3). |
| UC3 post conditions | "The student model is update to reflect that the student has seen this Task." | Partly | As in step 4. |

### Use case 4, RequestTask (page 13)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC4 description | "The student request the tutor to provide them with the next task to do (practice)" | Partly | The Request New Problem button (`TutoringSessionView`) asks for an Encode ASCII example every time, from a `ShaTuTutor` object created in the GUI. |
| UC4 step 1 | "The use case begins when the student selects 'Request Task'" | Partly | The button is labeled "Request New Problem". |
| UC4 step 2 | "The system retrieves the current tutoring task and step, as determined by the student model and authored courseware" | Not met | `requestProblem` sets the type to ASCII_ENCODE in the code, so the student model and the seeded task order are not used. |
| UC4 step 3 | "The system updates the student model to reflect that the current task was requested." | Partly | Generating the example adds one exposure for Encode ASCII. Nothing records a request. |
| UC4 step 4 | "`<<include>>` CompleteTask use case" | Partly | The Encode as ASCII screen opens, but the requested example is not shown: the screen says "Please click new example button to get started" and Check and Hint are off, so the student presses New Example, which makes another example (`requestProblem`). |

### Use case 5, SelectTask (page 14)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC5 description | "The student manually selects a task to do (practice)." | Partly | The student picks a step in the step list and presses New Example, or clicks a lesson in a dashboard column; that works for Encode ASCII, Add One Bit, Encode Hex, Binary Hex, Compression Round and Initialize Variables, while most bit-operation lessons show an error message and open their screen with no new example. The Lesson Selection list that Do One and Teach One open does not use the choice. |
| UC5 step 1 | "The use case begins when the student selects a Task to do (practice)." | Partly | As in the description row. |
| UC5 step 2 | "The system retrieves the selected Task and step." | Partly | The tutor creates a new task and step of the selected type (`ShaTuTutor.newExample`, `Objective.genericExample`). It does not read the seeded Task rows. |
| UC5 step 3 | "The student model is updated to reflect the fact that the student selected this task. (The existing recommended task is 'pushed on a stack' in the student model.)" | Partly | Exposures are saved. There is no stack in the student model: the client adds the new task at the front of its own task list (`TutoringSession.addCurrentTask`), and that list is not saved. |
| UC5 step 4 | "`<<include>>` CompleteTask use case" | Met | The selected example is shown on the step screen where the student answers it. |

### Use case 6, CompleteTask (page 14)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC6 description | "The student practices a current pending task step." | Met | All 16 step screens allow practice. |
| UC6 step 2 | "The system displays the current pending task step to the student requesting the student to complete the task step." | Met | `UserRequestView.setModel` calls `updateView` on the screen of the current step. |
| UC6 step 3.1 | "If the student selects 'Request Hint'" | Partly | The button is labeled "Hint". |
| UC6 step 3.1.1 | "`<<extend>>` RequestHint use case" | Met | The Hint button runs `HintAction`, which asks the tutor for a hint (see use case 8). All 16 screens have the button. |
| UC6 step 3.2 | "Student performs operations necessary to enter task step solution in the user interface" | Met | All 16 screens have answer fields, for example `ExclusiveOrView`. |
| UC6 step 4 | "Until the student select 'Complete Step'" | Partly | The button is labeled "Check". Check is off on a screen that does not belong to the session's current step. |
| UC6 step 5 | "`<<include>>` CompleteStep use case" | Met | `StepCompletionAction` sends a COMPLETED_STEP request to the tutor. |
| UC6 step 6 | "Based on the result of CompleteStep the student chooses how to continue." | Partly | After a wrong answer the choices are Try Same Problem Again, Try a Similar Problem and Show the correct Answer. When a correct answer finishes the step the student is on (Encode ASCII at once, the other tasks once the assessment is COMPLETED), the tutor moves the student on and replies with the next question, and `StepCompletionAction` shows that screen and no dialog. Every other correct answer opens a dialog. Before the assessment is COMPLETED its only choice is Try a Similar Problem. After that, on a task other than the saved one or on the last task of the course, the choices are Move on to Next Task, which does nothing, and Try a Similar Problem. |
| UC6 step 6.1 | "If the student repeats the current pending task renter this CompleteTask use case." | Met | Try Same Problem Again closes the dialog and leaves the same problem on screen. |

### Use case 7, CompleteStep (page 15)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC7 description | "The student request the tutor to check their solution to a task step problem." | Met | Check sends the answer to `ShaTuTutor.completedStep`, which grades it. All 16 screens have the button. |
| UC7 step 2 | "The system (tutor) checks the student's solution for correctness" | Met | Each objective compares the answer with the computed one (`Objective.genericComplete`). `CompressRound` works T1 and T2 out again from the inputs of round 0. |
| UC7 step 3 | "The student model is updated to reflect the (in)correctness of the solution." | Partly | A correct answer adds a success, a new level and a CompletedStep row. A wrong answer changes nothing in the database, on Initialize Variables too (its check counts an exposure in memory, but that count is not saved). |
| UC7 step 4 | "The system returns an appropriate set of next step choices to student, which are presented in the user interface." | Partly | The reply flags become the dialog choices in the UC6 step 6 row, and Move on to Next Task does nothing. When the tutor moves the student on, the reply is the next task and not a Step Completion Reply, so no choices reach the dialog. |
| UC7 post conditions | "The student model is updated with the student's attempt to solve the task." | Partly | Correct attempts are recorded. Wrong attempts are not (see step 3). |

### Use case 8, RequestHint (page 15)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC8 description | "The student request the tutor to give them a hint as to how to complete the current pending task step.." | Met | All 16 screens have Hint. `ShaTuTutor.requestHint` picks the objective from the step's sub type and returns its hint. |
| UC8 step 2 | "The system (tutor) uses the information associated with" | Not checked | The SRS sentence ends here, so there is no requirement to compare. |
| UC8 step 3 | "The student model is updated to reflect the (in)correctness of the solution." | Partly | A hint adds one to the assessment's hint count. A hint request does not grade a solution, so there is no correctness to record. |
| UC8 step 4 | "The system returns an appropriate set of next step choices to student, which are presented in the user interface." | Partly | The reply carries flags, but `HintAction` shows only the hint text in a dialog, with no choices. |
| UC8 post conditions | "The student model is updated with the student's attempt to solve the task." | Partly | Only the hint count changes. |

### Use case 9, SendReminder (pages 15 and 16)

| SRS location | Requirement in the SRS's words | Mark | What the program does |
|---|---|---|---|
| UC9 description | "The system sends the student a reminder that they can request a hint." | Met | In Do One, a student who has had a step on its practice screen for the step's timeout, 60 seconds, gets one dialog "You have been on this step for a while. You can ask for a hint." (`HintReminder`). It is shown once for a step, and not if the student already asked for a hint on it. |
| UC9 step 1 | "The use case begins when the CmpleteTask use case is entered." | Met | `HintReminder` starts timing a step when it first appears on its practice screen. It checks once a second from sign-in until sign-out and counts only in Do One (see step 2). |
| UC9 step 2 | "After an appropriate amount of time passes, as determined by the current pending task step and student model information as to estimated student ability, the system asynchronously notifies the student ..." | Partly | The student is notified by a dialog after the step's timeout. The delay is the fixed 60 seconds of the step, the same for every student, and counts only in Do One, with the window in front. It does not use the student model. |
| UC9 post conditions | "The student model is updated to indicate this use case activated" | Partly | Check sends whether the reminder was shown in `StepCompletion.timeoutOccur`. The tutor saves it in `CompletedStep.TimeoutOccurred`, for a correct answer and for the welcome acknowledgement. The student model (`Assessment`) is not changed. |

## Where the program differs from the SRS

- The Splash button reads "New User" (page 6, Figure 2), and "Create Account" is on the next screen, while use case 1 step 1 (page 12) puts "Create Account" on the Splash Screen (`SplashPanel`, `NewAccountPanel`).
- After Create Account the program returns to the splash screen with "Please sign in to begin." and shows no task, while use case 1 steps 5 and 6 (page 12) present the initial task (`CreateAcctAction`).
- The dashboard's bottom buttons read See One, Do One and Teach One, there is no Log Out button, and the Practice and Quiz Me columns show only from DO_ONE and TEACH_ONE, while Figure 3 (page 7) shows Teach Me, Practice and Quiz Me, a Log Out button and all three columns (`DashboardPanel`). Sign out is File > Sign out (`SignOutAction`).
- The window title reads "ShaTut", while Figure 2 (page 6) shows "ShaTu" (`MainFrame`).
- The program has a Teach One mode, button and Quiz Me column, while page 4 and page 6 put Teach One in a later release (`TutoringMode`, `DashboardPanel`).
- In SEE_ONE every label in the step list can be opened in any order, while page 7 describes the steps in sequential order (`TutoringSessionView`).
- The buttons are named Request New Problem, Hint and Check, while use cases 4, 6 and 8 (pages 13 to 15) name them Request Task, Request Hint and Complete Step (`TutoringSessionView`, `HintAction`, `StepCompletionAction`).
- Request New Problem always asks for an Encode ASCII example from a tutor object inside the GUI, while use case 4 (page 13) retrieves the current task and step from the student model (`TutoringSessionView`).
- There is no Next control. The tutor moves the student on after a correct answer that finishes the step, and Move on to Next Task in the answer dialog does nothing when the student practiced another task or finished the last one, while use case 3 (page 13) has a 'Next' Task/Step (`StepCompletionAction`, `ShaTuTutor.moveToNextPosition`).
- The tutor creates a new task for the selected problem type, and the new task goes to the front of the client's own list with no stack in the student model, while use case 5 steps 2 and 3 (page 14) retrieve the task and push the recommended task on a stack (`ShaTuTutor.newExample`, `TutoringSession`).
- The mode follows the assessment level of the problem type in use and is not saved, while page 4 and page 10 describe completing the See One phase and continuing from the saved student model (`ShaTuTutor.modeFor`).
- The GUI reads MySQL in 2 places, writes it in 1 and runs a tutor object in the GUI, while Figure 1 (page 5) and section 3.1.3 (page 9) put the database and the tutor behind the Tutoring Service (`DashboardPanel`, `StepSelectorView`, `TutoringSessionView`).
- Exposures are saved when an example is generated, a wrong answer changes nothing in the student model, and a hint changes only the hint count, while use cases 3, 7 and 8 (pages 13 and 15) update the student model for each step, attempt and hint (`Objective`).
- A hint appears as text in a dialog with no choices, while use case 8 step 4 (page 15) returns a set of next step choices (`HintAction`).

## What the program has that the SRS does not mention

- Edit Account, under File: `UpdateUserAction` opens `UpdateAccountPanel` ("Edit Account Information") with "Update Account" (`UpdateAcctAction`) and "Change Password" (`ChangePasswordAction`). Its Back button signs the user out (`BackToLogin`).
- Forgot Password: the button is in Figure 2, but no use case describes it. `ForgotPasswordAction` leads to "Verify User" (`CheckSecurityQuestAction`, `ShaTuTutor.verifyUser`) and "Reset Password" (`ResetPasswordAction`, `ShaTuTutor.resetPassword`).
- Developer mode: the dashboard's Settings button opens "Developer Mode Settings" with "Enable developer mode" and a mode list. The saved mode (table `DeveloperMode`, `DeveloperModeDAO`) wins over the assessment level (`ShaTuTutor.developerModeOverride`).
- Sign-out after 30 minutes without activity (`InactivityManager`), with the message "You have been logged out due to inactivity." It starts at sign-in (`SignInAction`).
- Teach One mode, the Teach One button and the Quiz Me column (`TutoringMode`, `DashboardPanel`).
- A limit on wrong passwords: after 3 wrong password messages, the next wrong password shows a message and closes the window (`MainFrame.invalidPass`). The count starts over after a good sign-in (`SignInAttempts`).
- File > Save (`SaveSessionAction`), a save when the window closes (`MainFrame.windowClosing`), and File > Sign out (`SignOutAction`).
- A welcome message with an "Acknowledged" button on the first sign-in (`TutoringSessionView.handleInfoMessage`). Acknowledging marks the welcome component completed (`ShaTuTutor.completeInfoMsgStep`).
- A "Show the correct Answer" choice after a wrong answer, counted by `:RequestCorrectAnswer` (`StepCompletionAction`, `ShaTuTutor.requestCorrectAnswer`).
- Each sign-in adds a login row and File > Sign out writes the logout time (`ShaTuTutor.notifyLogin`, `notifyLogout`). A new row starts with the previous logout time, and the inactivity sign-out, the Edit Account Back button and closing the window write no logout time. Each correct step is recorded with its mode in a CompletedStep row (`ShaTuTutor.recordCompletedStep`, `CompletedStepDAO`).
- A password strength label on the Create Account screen, which starts as "(Strength: very poor)" (`NewAccountPanel`).
- A GitHub Actions workflow with two jobs: `mvn clean test` without MySQL, and `mvn clean test` with MySQL that also builds the jar and keeps it as an artifact (`.github/workflows/maven-tests.yml`).
- An error log file with masking (`ErrorLogFile`, `RedactingFormatter`), a runnable jar (maven-shade-plugin in `pom.xml`), newer Gson (2.13.2) and a fixed protobuf-java (4.31.1), no Mockito, JUnit 4 or PowerMock test dependencies, and a check that the account in `:ResetPassword` and `:UpdateAccount` belongs to the requesting user.
- Check and Hint are off on a screen that does not belong to the session's current step (`UserRequestView.disableCheckAndHintForOtherStep`). Convert Numbers has the same rule in `NumberConvertView.currentOwnStep`, and its Check and Hint are on in See One.
- The student gets a plain sentence for a failed request, and the details go to the log (`ShaTuTutor.createPlainError`).
- `documentation/DATABASE_SETUP.md` (first-time setup, update without losing accounts, removing a test user), a delete script limited to one user (`deleteTestUser.sql`), and a warning at the top of `setup_ShaTuDB.sql`. `database_setup_steps.txt` is deleted.
- A second copy of the program shows a message and exits when port 53636 is taken (`ShaTuApp.showPortInUse`, `ShaTuServer.bind`).
- `documentation/DATABASE_SCHEMA.md` (a diagram of the tables), seed rows Task 240 and Step 240 for "Add bit strings" in `setup_ShaTuDB.sql`, and new branch and pull request title rules in `documentation/GIT_WORKFLOW.md`.
- Convert Numbers, a practice screen for converting an 8-bit number between decimal, hex and binary. The dashboard lessons Encode Hex and Binary Hex open it (`NumberConvertView`, `DashboardPanel.getStepSelectionForLesson`).
- Two text pages, opened by the step list headings Message Preprocessing and Hash Computation (`LessonView`, `LessonContent`).

## Version history

The SRS prints this table on page 1, with a version and a date only:

| Version | Date |
|---|---|
| 1.0.0 | 8/14/2024 |
| 1.0.1 | 1/12/2025 |
| 1.0.2 | 8/22/2025 |

A later revision of the table could add this row:

| Version | Date | What changed in the program since 1.0.2 that the SRS text does not show |
|---|---|---|
| 1.0.3 | 12/9/2026 | The program has an Edit Account screen (first commit 12/1/2025), developer mode settings (4/26/2026) and a CompletedStep record of each correct step (11/22/2026). The pull requests named at the top of this page add, among other changes, an error log file, a runnable jar, plain error messages, a message when port 53636 is taken, the database setup and schema pages, lesson progression through the course, Compress Round practice, a Convert Numbers screen, two lesson pages, a hint reminder, fewer console prints, and a GitHub job that tests with MySQL. |

## Questions about the SRS text

These are places where the SRS text can be read in more than one way, or where it ends early.

1. Page 7: "In the See-One phase, these steps are presented to the student in sequential order (following the logic of the SHA-256 algorithm). In the Do-" The sentence stops. What does the Do-One phase do with the step list?
2. Page 15, use case 8 step 2: "The system (tutor) uses the information associated with" The sentence stops, and steps 3 and 4 and the post condition use the same words as use case 7 ("the (in)correctness of the solution"). What should a hint update in the student model?
3. Page 4 says Release 1.0 "will only support the See and Do One phases" and page 6 says "The Teach-One phase of tutoring logic will be developed in a subsequent release", but Figure 2 (page 6) reads "A See_1, Do_1, Teach_1 Intelligent Tutoring System." and Figure 3 (page 7) has a "Quiz Me Progress" column and a "Quiz Me" button. Is Quiz Me the Teach One phase, and is it in Release 1.0?
4. Page 12, use case 1 step 1 says the student "selects 'Create Account', while in the Splash Screen", but the Splash button in Figure 2 (page 6) reads "New User". Which name should the button use?
5. Figure 6 (page 9) has 10 use cases, including View Progress. Page 12 says "This appendix presents use case details for each of the use cases introduction in Section 3.2" but has 9 tables and none for View Progress. Should View Progress have its own table?
6. Page 4: "When the student completes the See-One phase". Is See One complete per step, per task, or once for the whole algorithm? Use case 3 (page 13) works per Task/Step.
7. Page 13, use case 3: the description says "display the next task" and step 3 says "selects the 'Next' Task/Step (versus selecting to repeat the current step)". Is it the next task or the next step?
8. Page 13, use case 4: the description says "provide them with the next task" and step 2 says "retrieves the current tutoring task and step". Is it the next task or the current one?
9. Page 14, use case 5 step 3: "The existing recommended task is 'pushed on a stack' in the student model." When is it popped, and does the stack have to survive a sign-out?
10. Use case 6 (page 14) has a blank "Post Conditions:", and "Alternate Flows:" is blank in use cases 3 to 9 (pages 13 to 16). Is that intended?
11. Page 12, use case 1 step 5 creates the tutoring session "in this model", and page 10 (3.3.3) says the task and step are "saved in their student model". Is the session part of the student model, or its own record?
12. Page 9 (3.1.2) says the tiers "will execute within a Java NetBeans environment", and page 10 (3.5.1) says installation "should be via a Jar file", which runs without NetBeans. Which is the Release 1.0 target?
13. Page 10 (3.3.2): "Application passwords should be SHA-256 encrypted". The program stores an unsalted SHA-256 hash of each password. Is an unsalted hash acceptable for Release 1.0?
14. Page 11 (3.6.2) says "all components will execute on a single host", and Figure 7 shows them inside NetBeans, while page 6 (2.6) asks for "relative ease in moving this client component to a physical host that differs from the server component". Is a two host run expected in Release 1.0, or only possible later?
15. Page 6 (2.6): the graphical user interface "should minimally execute within a logical client tier". Does "minimally" mean that a logical client tier is the least that is required?
16. Page 16, use case 9 step 2: the delay is "determined by the current pending task step and student model information as to estimated student ability". The SRS names no ability measure. What should set the delay?
17. Small text points: page 1 titles the document "ShatTu" and the rest says "ShaTu"; page 6 has a "V" after the end of a sentence; page 13 has "can asks" and "is update"; page 14 has "renter"; page 15 has "CmpleteTask" three times; page 8 has "Figure 5|"; page 2 numbers both "Table of Contents" and "Introduction" as 1. Would you like these changed in the next revision?
