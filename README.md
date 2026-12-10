# ShaTuApp

ShaTu is a tutoring program for the SHA-256 hash function. It is meant for undergraduate computer science students and covers how SHA-256 works, including the bitwise operations it is built from. It follows the See One, Do One, Teach One approach. This repository holds the Java program, built by students at Regis University.

This page describes the development branch as of 2026-12-09, after pull requests #326, #337, #338, #339, #340, #341, #342, #354, #355, #356, #357 and #358 were merged. The build, test and run steps on this page were carried out on that version of the code.

The program is a Swing desktop application. The window sends most of its requests to the tutor over a socket, and the tutor runs inside the same program. The tutor keeps accounts, progress and course content in a MySQL database.

## What you need

| Item | What the repository says |
|---|---|
| Java | JDK 21 or newer. `pom.xml` sets Java 21 and the build stops on an older Java. GitHub tests with Temurin 21. |
| Maven | Needed to build and test. `pom.xml` does not pin a Maven version. |
| MySQL | Server 8.0. `pom.xml` names only the JDBC driver (`mysql-connector-j` 9.0.0). [DATABASE_SETUP.md](documentation/DATABASE_SETUP.md) says its commands were tried on MySQL 8.0.42 only, and that other versions, newer ones included, were not tried. |
| MySQL programs | `mysql` on your PATH, to run the database script. The update steps in DATABASE_SETUP.md also use `mysqldump` and `mysqlshow`. |
| Git | To clone the repository and follow [GIT_WORKFLOW.md](documentation/GIT_WORKFLOW.md). |
| NetBeans | Optional. The repository has `nb-configuration.xml` and `nbactions.xml` for it. The command line build below does not use it. |

## Set up the database

`setup_ShaTuDB.sql` in the project folder builds everything ShaTu needs in MySQL: the database `ShaTuDB`, the database user `ShaTuTs` (rights on `ShaTuDB` only), 20 tables and the course content. It creates no account. Open a shell in the project folder and run:

```
mysql -u root -p -e "source setup_ShaTuDB.sql"
```

**The script drops `ShaTuDB` first if it exists, then builds it again. Every account and all progress in it are lost.** To move an existing database to a newer script and keep its accounts, follow "Update an existing database and keep the accounts" in [DATABASE_SETUP.md](documentation/DATABASE_SETUP.md).

ShaTu reads the connection settings from `src/main/java/resources/ShaTu.properties`: the five keys `edu.regis.shatu.DB_HOST`, `edu.regis.shatu.DB_PORT`, `edu.regis.shatu.DB_NAME`, `edu.regis.shatu.DB_USER` and `edu.regis.shatu.DB_PASS`. The values match what the script creates, so on a normal install you change nothing. The file is part of the repository, so the database user and password are written in it. The password is the value of `edu.regis.shatu.DB_PASS`, which is the one the script gives `ShaTuTs`. The comment above that key names a different password.

Change `edu.regis.shatu.DB_HOST` or `edu.regis.shatu.DB_PORT` only if MySQL runs somewhere else. The script creates `ShaTuTs` for `localhost` only, and only if that user does not exist yet. The properties file is packaged with the program, so build again after a change.

## Build and run

In the project folder, run:

```
mvn package
```

This runs the tests, then builds one jar with its dependencies inside: `target/ShaTuApp-1.0-SNAPSHOT.jar`. Maven prints one warning about an overlapping `META-INF/MANIFEST.MF`. The jar is still built. A failing test stops the build before the jar is made. The tests use your `ShaTuDB` when MySQL is running (see Tests). A `ShaTuDB` made by an older script can fail them (see Common problems). Start the jar with:

```
java -jar target/ShaTuApp-1.0-SNAPSHOT.jar
```

The console shows log lines such as "Server is running." and "ShaTu Initialization successful." The first window shows "ShaTu: SHA-256 Tutor" and a Sign in box with User Id and Password: fields and the buttons Sign In and Forgot Password. In the top right corner is the New User button, next to the text "New to ShaTu?".

ShaTu opens TCP port 53636 when it starts, on all network addresses of your computer, not only the local one. The window uses it to reach the tutor. On a shared network, another computer that can reach the port can connect to the tutor while ShaTu is open. If another copy of ShaTu, or another program, already holds the port, ShaTu shows a dialog titled "Error" and exits with status 1:

```
ShaTu could not start because port 53636 is already in use.
ShaTu may already be open. Use the window that is already open,
or close it and start ShaTu again.
```

## First sign-in

No account exists after the database script, so make one.

1. Press **New User**.
2. Fill in Name (first and last), User Id, Create a Password, Confirm your password, Choose Security Question and Answer. The User Id has to be an email address.
3. **Create Account** stays disabled until the first and last names, a valid User Id, two matching passwords and an answer are filled in. While it is disabled, the message "(* Please fix problems highlighted in red.)" shows above the Back and Create Account buttons. Once the form is complete the message goes away. Press the button. A dialog titled "Welcome" says "Your account has been created successfully." and the program goes back to the first window.
4. Type the User Id and password and press **Sign In**. The button is disabled while either field is empty.
5. A new account first sees a dialog titled "Information" with a welcome message. Press **Acknowledged**.

`deleteTestUser.sql` is set up for the id `test@regis.edu`, so use that id for a test account you want to remove later.

## Using it

After sign-in the tutoring view opens. The steps of the SHA-256 algorithm are listed on the left, and the screen for the selected step is on the right. Convert Numbers, for converting a number between decimal, hex and binary, is at the top of the list. Every step label ends with "(Teach Me)". The headings Message Preprocessing and Hash Computation are not step labels: each opens a page of text. The code that would show "(Practice)" or a check mark reads a fixed user id and looks the result up under the wrong names, so the label does not follow the student's progress (see [Known gaps](documentation/KNOWN_GAPS.md)).

Step screens have the buttons Check, Hint and New Example. A correct answer that finishes a step can move you on to the next step or task. In Do One, if you stay on a step for about 60 seconds, a message says you can ask for a hint. At the bottom are **Go to Dashboard** and **Request New Problem**. The File menu has Edit Account, Save and Sign out.

The dashboard has the buttons See One, Do One and Teach One, and progress columns named Teach Me Progress, Practice Progress and Quiz Me Progress. These are the same three modes under two sets of names: Teach Me is See One, Practice is Do One and Quiz Me is Teach One. The dashboard shows one column in See One, two in Do One and three in Teach One. The tutor sets the mode from the student's assessment level for the type of step. The mode is Do One while the level is in progress, medium, high or very high. It is Teach One once the level is completed, and See One otherwise.

**Developer mode** fixes the tutoring mode of your account for testing, in place of the mode from your progress. To turn it on:

1. Sign in, press **Go to Dashboard**, then press **Settings**.
2. Tick **Enable developer mode**, pick a Tutoring mode (SEE_ONE, DO_ONE or TEACH_ONE) and press OK.
3. The program says "Developer mode settings saved. Sign in again to test the full login override."

The setting is saved for the user in the `DeveloperMode` table. The box starts cleared each time you open Settings, so to turn developer mode off, press OK with it cleared.

## Tests

```
mvn --batch-mode --no-transfer-progress clean test
```

GitHub runs this command for every pull request and every push to `development`, on Ubuntu with Temurin 21, in two jobs. "Run Tests" does not start MySQL, so the tests that need the database are skipped there. "Run Tests With MySQL" starts MySQL on the runner, loads `setup_ShaTuDB.sql`, runs the same command, lists the skipped tests, builds the jar with `mvn package` (tests skipped) and keeps it as the artifact `ShaTuApp-jar`. A skipped test shows as a warning and does not fail the job.

- Tests that need the database check for it first and skip, not fail, when it cannot be reached. These classes have such tests: `CompletedStepDAOTest`, `AccountUpdateTransactionTest`, `ProblemDAOInconsistencyTest`, `ProblemDAOStepDataTest`, `ProblemDAOStepLoadingTest`, `ResetPasswordTutorTest`, `CompletedStepTutorTest`, `ErrorReplyTutorTest`, `LessonProgressTutorTest`, `AccountRequestUserIdTest`, `DeleteTestUserScriptTest` and `SeedDataTest`.
- The tests use the database named in `ShaTu.properties` and run against it when it can be reached. They add test users with ids such as `completed-step-test@regis.edu` and remove them again.
- `SvcFacadeTest` has a test that opens port 53636 itself. It is skipped with "Port 53636 is in use" when something holds the port, so close ShaTu before you run the tests.

## Where things are

The packages under `src/main/java/edu/regis/shatu`:

| Package | What is in it |
|---|---|
| `edu.regis.shatu` | `ShaTuApp`, the main class. |
| `dao` | Reads and writes MySQL through JDBC, one class per area. `MySqlDAO` builds the connection URL. |
| `dao.interfaces` | `CRUD`, a create, retrieve, update and delete interface that `AccountDAO` and `SessionDAO` implement. |
| `err` | The program's exception classes. |
| `model` | Data classes for accounts, students, tutoring sessions, courses, tasks and step completions. |
| `model.aol` | Student model, assessments, pending tasks and steps, and the `ProblemType`, `StepSubType` and `TutoringMode` enums. |
| `model.steps` | The step data classes, one per kind of step, and the base class `Step`. |
| `objectives` | One class per kind of exercise (`XorBits`, `EncodeAscii` and so on). Each builds examples and hints and grades answers. `Objective` is the base class. |
| `svc` | The tutor (`ShaTuTutor`), `LessonSequence` (finds the next step of the course), the socket server (`ShaTuServer`), the client side of the socket (`SvcFacade`), request and reply classes, service interfaces and `SHA_256`. |
| `util` | `ResourceMgr` (properties), `XmlMgr`, `ImgFactory` (icons), `CustomProgressBar`, `ErrorLogFile` (the error log file) and `RedactingFormatter` (formats its lines and masks secrets). |
| `view` | The Swing window and panels: `MainFrame`, `SplashPanel`, `DashboardPanel`, one screen per kind of step, and two text pages (`LessonView`). |
| `view.act` | The Swing actions (`SignInAction`, `StepCompletionAction` and so on; most of them send a request to the tutor), plus `InactivityManager` and `HintReminder` (the Do One hint reminder). |
| `view.style` | `ColorScheme`. |

Other folders and files:

| Path | What is in it |
|---|---|
| `src/main/java/resources` | `ShaTu.properties`, `Logging.properties`, `Msgs.properties`, the gif icons and `Data/Course_1.xml`. It is a Maven resource folder, so these files are packaged with the program. |
| `src/test/java/edu/regis/shatu` | The tests, in the same package folders (`dao`, `model`, `model/aol`, `model/steps`, `objectives`, `svc`, `util`, `view`, `view/act`). |
| `setup_ShaTuDB.sql` | The database script. |
| `deleteTestUser.sql` | Removes one user, the one named on the line `SET @userId = 'test@regis.edu';`. See [DATABASE_SETUP.md](documentation/DATABASE_SETUP.md) before you run it. |
| `pom.xml` | The Maven build. |
| `nb-configuration.xml`, `nbactions.xml`, `licenseheader.txt` | NetBeans project settings, its run actions and the license header it puts on new files. |
| `.github/workflows/maven-tests.yml` | The GitHub jobs: tests without MySQL, and tests with MySQL that also build the jar. |

Pages under `documentation/`:

| Page | What is in it |
|---|---|
| [GIT_WORKFLOW.md](documentation/GIT_WORKFLOW.md) | The git steps for a task, from a branch to a pull request. |
| [DATABASE_SETUP.md](documentation/DATABASE_SETUP.md) | First-time setup, connection settings, updating a database that has accounts, and removing a test user. |
| [DATABASE_SCHEMA.md](documentation/DATABASE_SCHEMA.md) | The 20 tables with their columns and foreign keys, as a diagram. |
| [CLIENT_SERVER_API.md](documentation/CLIENT_SERVER_API.md) | The messages between the window and the tutor. |
| [SRS_STATUS.md](documentation/SRS_STATUS.md) | Where the program stands against the requirements in the SRS. |
| [LEARNING_OUTCOMES.md](documentation/LEARNING_OUTCOMES.md) | Where the program stands against the learning outcomes. |
| [KNOWN_GAPS.md](documentation/KNOWN_GAPS.md) | Known gaps in the program. |

## Common problems

| Problem | What you see | What to do |
|---|---|---|
| Port 53636 is taken | The three-line "Error" dialog above. | Use the window that is already open, or close the other copy and start ShaTu again. A program that is not ShaTu on that port gives the same message. |
| MySQL is off, the database is missing or the settings are wrong | "ShaTu had a problem with its database. Please try again. If it keeps happening, check that MySQL is running." It appears, for example, when you sign in. | Start MySQL, run `setup_ShaTuDB.sql` if `ShaTuDB` does not exist, and check the five `DB_` keys in `ShaTu.properties`. The details are in the log. |
| A request fails in a way you cannot fix | "ShaTu had a problem with that request. Please try again." | Try again. The details are in the log. |
| A database made by an older script | `mvn package` stops because some tests fail. The current script sets the Add One Bit step (Step 2) to knowledge component 110, and the previous script set it to 101. It also adds the task and step "Add bit strings" (Id 240). An older `ShaTuDB` keeps its old rows. The tests in `SeedDataTest`, and one test each in `ProblemDAOStepDataTest` (`tasksHaveTheirKnowledgeComponents`), `LessonProgressTutorTest` (`endOfTheCourseStaysPut`) and `CompletedStepDAOTest` (`addBitsStepIsLinkedToItsTaskAndStep`), expect the new ones, so they fail against the old rows. | Update the database as in [DATABASE_SETUP.md](documentation/DATABASE_SETUP.md). If there are no accounts to keep, run the script again. |
| `mysql` is not found | Your shell says it cannot find the program. | Add the MySQL `bin` folder to your PATH. In Git Bash the password prompt may not accept typing; use Command Prompt or PowerShell instead. |
| Signed out by itself | "You have been logged out due to inactivity." (dialog titled "Session Expired") | The window returns to the sign-in screen when a signed-in user has had no mouse or key event for 30 minutes. Sign in again. |
| Locked out of sign-in | After three "Invalid Password attempt" messages, the next wrong password shows "You exceeded the max number of sign in attempts" and the window closes. | Start ShaTu again. A correct sign-in resets the count. |

## Logs

ShaTu writes its log to the console, as set in `Logging.properties`. Console lines have no time and no masking.

ShaTu also writes warnings and errors to `shatu-error-0.log` in the `.shatu/logs` folder of your home folder, for example `C:\Users\<you>\.shatu\logs` on Windows. A file is closed at 1,000,000 bytes and 3 files are kept. The times, which are in UTC, and the masking apply to this file only. In it, passwords, security tokens and security answers are replaced with `[REDACTED]`, but only when the text gives their name first, as in `password=abc`. A secret logged without such a name is not masked. If a second copy of ShaTu starts while the first is open, it writes to `shatu-error-0.log.1`. Each start adds a "Received empty request" warning, which comes from the program checking that its own server is ready. If the log file cannot be opened, ShaTu still runs and logs "Unable to write the error log file in" followed by the folder.
