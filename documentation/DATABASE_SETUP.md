# Database setup

ShaTu keeps accounts, progress and course content in a MySQL database named ShaTuDB. This page
covers building it for the first time, the connection settings, updating an existing database
without losing the accounts, and removing a test user.

## What you need

- MySQL Server 8.0 running on your computer, and the password of its root account. The commands
  below were tried on MySQL 8.0.42 only. Other versions, newer ones included, were not tried.
- The programs `mysql`, `mysqldump` and `mysqlshow`, which come with MySQL Server. On a default
  Windows install of 8.0 they are in `C:\Program Files\MySQL\MySQL Server 8.0\bin` (the folder
  name has the server version in it). If your shell says it cannot find one of them, add that
  folder to your PATH.
- Windows Command Prompt, PowerShell or Git Bash. The commands were tried in all three. File paths
  use forward slashes because all three accept them.
- The shell opened in the ShaTuApp folder, the one that holds `setup_ShaTuDB.sql`.

Every command uses `-u root -p`, so it asks for the root password. It is root because `mysqldump`
needs more rights than ShaTuTs, the database user the tutor logs in as. The commands assume MySQL
runs on this computer on the default port. If yours does not, add `--host=...` and `--port=...` to
each command.

The commands were tried with the password given on the command line (`-p` followed by the
password, with no space between them) instead of the prompt. If the password prompt does not take
typing in Git Bash, run the command in Command Prompt or PowerShell.

## First-time setup

1. Run the script from the ShaTuApp folder:

   ```
   mysql -u root -p -e "source setup_ShaTuDB.sql"
   ```

   It creates ShaTuDB with its tables and the course content, and creates the database user ShaTuTs
   with rights on ShaTuDB only. It does not create any account.

   **The script starts by dropping ShaTuDB if it exists, with every account and all progress in
   it.** If you already have a ShaTuDB you want to keep, use "Update an existing database" below
   instead.

2. Check the connection settings in `src/main/java/resources/ShaTu.properties` (see the next part).
3. Start ShaTu. In NetBeans, use Run Project; the main class is `edu.regis.shatu.ShaTuApp`.
4. Make the first account. On the sign-in window press **New User** (next to "New to ShaTu?").
   Fill in Name (First and Last), User Id, Create a Password, Confirm your password, the security
   question and its Answer. The User Id has to be an email address. `deleteTestUser.sql` is set up
   for `test@regis.edu`, so use that id for a test account you want to remove later. The
   **Create Account** button stays disabled until every field is filled in and the two passwords
   match.
5. After "Welcome to ShaTu!" the app goes back to the sign-in window. Enter the User Id and
   password and press **Sign In**.

## Connection settings

ShaTu reads them from `src/main/java/resources/ShaTu.properties`, which has five `DB_` keys:

| Key                      | Value in the file                                    |
|--------------------------|------------------------------------------------------|
| `edu.regis.shatu.DB_HOST`| `localhost`, the computer where MySQL runs           |
| `edu.regis.shatu.DB_PORT`| `3306`, the MySQL port                               |
| `edu.regis.shatu.DB_NAME`| `ShaTuDB`, the database name                         |
| `edu.regis.shatu.DB_USER`| `ShaTuTs`, the database user                         |
| `edu.regis.shatu.DB_PASS`| the password `setup_ShaTuDB.sql` gives ShaTuTs       |

These match what the script creates, so on a normal install you change nothing. Change `DB_HOST`
or `DB_PORT` only if your MySQL is somewhere else.

## Update an existing database and keep the accounts

`setup_ShaTuDB.sql` deletes the database, so to take a newer version of it you copy the accounts
and progress out first, run the script, and copy them back. The course content comes from the
script, so it is not copied back.

Copied back (accounts and progress): Account, Assessment, CompletedStep, DeveloperMode,
LoginHistory, PendingStep, PendingTask, Student, StudentModel, TutoringSession.

Not copied back (course content, filled only by the script): Course, ExercisingLocation, Hint,
InfoMsgStep, KnowledgeComponent, Problem, Step, Task, Timeout, Unit.

### Step 0: get ready

Close ShaTu. Make an empty folder outside the ShaTuApp folder for the backup, for example
`C:\ShaTuBackup` (use a path without spaces). The commands below use `C:/ShaTuBackup`.

The two backup files hold every account's email, name, password hash and security answer hash.
Never put them in the ShaTuApp folder. When the update has worked, delete them, or keep them
somewhere private. On a default Windows install, the other user accounts of the same PC can read
a folder made directly under `C:\`. On a shared PC, use a folder that only you can open and that
is not synced to the cloud, and put its path in place of `C:/ShaTuBackup` in the commands.

### Step 1: back up the whole database

This is the safety copy. Step 7 uses it.

```
mysqldump -u root -p --databases ShaTuDB --result-file=C:/ShaTuBackup/shatu-full.sql
```

### Step 2: back up the accounts and progress

Only the rows of the account and progress tables, with the column names in every INSERT. The
course content tables are left out one by one.

```
mysqldump -u root -p --databases ShaTuDB --no-create-info --complete-insert --ignore-table=ShaTuDB.Course --ignore-table=ShaTuDB.ExercisingLocation --ignore-table=ShaTuDB.Hint --ignore-table=ShaTuDB.InfoMsgStep --ignore-table=ShaTuDB.KnowledgeComponent --ignore-table=ShaTuDB.Problem --ignore-table=ShaTuDB.Step --ignore-table=ShaTuDB.Task --ignore-table=ShaTuDB.Timeout --ignore-table=ShaTuDB.Unit --result-file=C:/ShaTuBackup/shatu-accounts.sql
```

### Step 3: check the backups

Open `shatu-full.sql` and `shatu-accounts.sql` in a text editor such as Notepad. The last line
with text on it, in each file, must start with `-- Dump completed`. If a file is missing or empty,
or ends any other way (a wrong password gives an empty file), the backup failed: stop. Nothing
has been changed yet. Fix the cause and repeat steps 1 and 2.

Then list the row count of every table and keep the result (copy it into a text file in the
backup folder):

```
mysqlshow -u root -p --count ShaTuDB
```

### Step 4: build the new database

From the ShaTuApp folder. This deletes ShaTuDB and builds it again, empty of accounts.

```
mysql -u root -p -e "source setup_ShaTuDB.sql"
```

If any line of the output starts with `ERROR`, go to step 7.

### Step 5: put the accounts and progress back

```
mysql -u root -p --show-warnings -e "source C:/ShaTuBackup/shatu-accounts.sql"
```

`--show-warnings` makes mysql print a line that starts with `Warning` when MySQL changes a value on
the way in. That happens when the new script made a column narrower (the text is cut short), no
longer lists a value of an ENUM column (the value becomes empty), or added a column that is NOT NULL
and has no default (a text column is filled with empty text, a number column with 0). Without the
option these changes print nothing.

If any line of the output starts with `ERROR` or `Warning`, go to step 7. If you gave the password
on the command line, mysql also prints `mysql: [Warning] Using a password on the command line
interface can be insecure.` for every command. That line is not a failure.

### Step 6: check the result

Count the rows again:

```
mysqlshow -u root -p --count ShaTuDB
```

In the Total Rows column, each of the ten account and progress tables must show the same number as in
step 3. A table your old database did not have shows 0, which is right.

Then list any account or progress row that points at course content that no longer exists. The
dump is loaded with foreign key checks off, so MySQL does not complain about these rows itself.
This is one long command:

```
mysql -u root -p --database=ShaTuDB -e "SELECT 'Assessment' AS tbl, AssessmentId AS id, 'KnowledgeComponentId' AS col, KnowledgeComponentId AS missing FROM Assessment WHERE KnowledgeComponentId NOT IN (SELECT Id FROM KnowledgeComponent) UNION ALL SELECT 'PendingStep', Id, 'StepId', StepId FROM PendingStep WHERE StepId NOT IN (SELECT Id FROM Step) UNION ALL SELECT 'PendingTask', SessionId, 'TaskId', TaskId FROM PendingTask WHERE TaskId NOT IN (SELECT Id FROM Task) UNION ALL SELECT 'TutoringSession', Id, 'CourseId', CourseId FROM TutoringSession WHERE CourseId NOT IN (SELECT Id FROM Course) UNION ALL SELECT 'TutoringSession', Id, 'UnitId', UnitId FROM TutoringSession WHERE UnitId NOT IN (SELECT Id FROM Unit) UNION ALL SELECT 'TutoringSession', Id, 'ProblemId', ProblemId FROM TutoringSession WHERE ProblemId NOT IN (SELECT Id FROM Problem) UNION ALL SELECT 'CompletedStep', Id, 'UnitId', UnitId FROM CompletedStep WHERE UnitId NOT IN (SELECT Id FROM Unit) UNION ALL SELECT 'CompletedStep', Id, 'TaskId', TaskId FROM CompletedStep WHERE TaskId NOT IN (SELECT Id FROM Task) UNION ALL SELECT 'CompletedStep', Id, 'StepId', StepId FROM CompletedStep WHERE StepId NOT IN (SELECT Id FROM Step)"
```

It prints nothing when every row has its course content. **If it prints a row, stop and go to
step 7.** The new script no longer has that content (it was removed or renumbered), so those rows
cannot be carried over as they are.

If the counts match, no row was printed, and step 5 printed no `Warning`, the update is done.
Start ShaTu and sign in.

### Step 7: go back if anything failed

Use this when step 4, 5 or 6 went wrong: an `ERROR`, a `Warning`, a count that differs or a printed
row. It drops ShaTuDB and loads the full backup from step 1, so the database is as it was before
step 1.

```
mysql -u root -p -e "DROP DATABASE IF EXISTS ShaTuDB"
```

```
mysql -u root -p -e "source C:/ShaTuBackup/shatu-full.sql"
```

## Remove a test user

`deleteTestUser.sql` removes one user and everything stored for that user, from the tables Account,
Student, StudentModel, DeveloperMode, LoginHistory, Assessment, TutoringSession, PendingStep,
PendingTask and CompletedStep. Every other user and all course content stay as they are.

**This cannot be undone.** A typo in the user id removes whatever user has that id, with all that
user's progress. Make the full backup from step 1 of the update first, and close ShaTu before you run
the script, because ShaTu may still write rows for a user who is signed in.

The script needs all ten tables. A database made before CompletedStep, LoginHistory or DeveloperMode
were added to the script does not have them, so run the update first; it creates them.

1. As it comes, the script removes `test@regis.edu`. To remove another user, open the file and put
   that user id between the quotes on the line `SET @userId = 'test@regis.edu';`. Change nothing
   else.
2. From the ShaTuApp folder, run:

   ```
   mysql -u root -p -e "source deleteTestUser.sql"
   ```

3. Put the `SET` line back as it was, so git does not show the file as changed.

If none of the ten tables has a row for that user id, nothing is deleted and there is no error.

If the run stops with an `ERROR` (a missing table, for example), the user is only partly removed:
the statements before the error already ran. Fix the cause, then run the script again. It removes
what is left.

## Limits

- The update copies rows. It cannot carry over a column or table that the new script renamed or
  removed. Step 5 fails with an `ERROR` (for example, unknown column), and step 7 puts everything
  back. Moving that data takes a hand-written change.
- A value that no longer fits the new script is changed on the way in, not refused. If the new script
  made a column narrower, no longer lists a value of an ENUM column, or added a NOT NULL column with
  no default, MySQL cuts the text, stores an empty value (empty text for a text column, 0 for a
  number column), and step 5 prints a `Warning` line for it. Treat it like an `ERROR`: go to step 7.
  A new column that has a default value is filled with that default and prints no warning.
- Account and progress rows point at course content by id, for example Assessment points at
  KnowledgeComponent. Step 6 finds ids that no longer exist. It cannot tell when an id now means
  something different.
- Course content you changed by hand in the database is replaced by what the script holds.
- The `--ignore-table` list in step 2 has to grow when a course content table is added to
  `setup_ShaTuDB.sql`. A content table that is missing from the list and that the old database
  already had comes back in step 5 as well as from the script. If its rows collide with the script's
  rows on a primary or unique key (every content table today has a primary key), step 5 fails with a
  duplicate key error and step 7 puts everything back. A table with no such key would get its rows
  twice with no error, and step 6 does not count the content tables. A new account or progress table
  needs no change. The warning at the top of `setup_ShaTuDB.sql` says the same.
- The warning at the top of `setup_ShaTuDB.sql` is a comment. It does not stop the script from
  running, so only run that script when you mean to delete the database.
- Databases made before LoginHistory, DeveloperMode and CompletedStep were added to the script do
  not have those tables. The update creates them, empty.
