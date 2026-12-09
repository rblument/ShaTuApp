# ShaTuDB tables

This diagram shows the tables that `setup_ShaTuDB.sql` creates, with their columns and foreign keys. GitHub draws it from the text in the block below. When the script changes, change this page too.

```mermaid
erDiagram
    Account {
        VARCHAR(256) UserId PK
        VARCHAR(256) Password
        VARCHAR(256) FirstName
        VARCHAR(256) LastName
        INT Question
        VARCHAR(256) Answer
        TINYINT IsStudent
    }
    Assessment {
        INT AssessmentId PK
        VARCHAR(256) UserId FK
        INT KnowledgeComponentId FK
        ENUM AssessmentLevel
        INT Exposures
        INT Successes
        INT Hints
        INT CorrectAnswersRequested
    }
    Course {
        INT Id PK
        VARCHAR(255) Title
        ENUM PrimaryPedagogy
        VARCHAR(255) Description
    }
    ExercisingLocation {
        INT Id PK
        INT CourseId FK
        INT UnitId FK
        INT TaskId FK
        INT StepId FK
    }
    Hint {
        INT Id PK
        INT StepId FK
        VARCHAR(256) Text
        INT SequenceIndex
    }
    InfoMsgStep {
        INT SubStepId PK
        VARCHAR(4096) Text
    }
    KnowledgeComponent {
        INT Id PK
        INT CourseId FK
        VARCHAR(256) Title
        VARCHAR(255) Description
        ENUM BloomLevel
        TINYINT IsDomainFocus
        ENUM Pedagogy
        VARCHAR(256) ExercisingLocations
        VARCHAR(256) Granularity
    }
    PendingStep {
        INT Id PK
        INT SessionId FK
        INT StepId FK
        TINYINT NotifyTutor
        TINYINT IsCompleted
        INT CurrentHintIndex
    }
    PendingTask {
        INT SessionId PK
        INT TaskId FK
        INT PendingStepId FK
    }
    Problem {
        INT Id PK
        VARCHAR(256) Title
        VARCHAR(256) Description
        INT UnitId
        INT SequenceIndex
        VARCHAR(512) Message
    }
    Step {
        INT Id PK
        INT TaskId FK
        VARCHAR(256) Title
        VARCHAR(256) Description
        INT SequenceIndex
        INT ExercisedComponentId
        ENUM StepSubType
        INT SubTypeId
        INT TimeoutId FK
    }
    Student {
        VARCHAR(255) UserId
        VARCHAR(30) FirstName
        VARCHAR(255) LastName
        TIMESTAMP LastLogin
        TIMESTAMP LastLogout
    }
    LoginHistory {
        INT Id PK
        VARCHAR(255) UserId
        TIMESTAMP LogoutTime
        TIMESTAMP LoginTime
    }
    StudentModel {
        VARCHAR(255) UserId PK
        ENUM ScaffoldLevel
    }
    DeveloperMode {
        VARCHAR(255) UserId PK, FK
        TINYINT IsEnabled
        ENUM TutoringMode
    }
    Task {
        INT Id PK
        INT ProblemId FK
        VARCHAR(256) Title
        VARCHAR(256) Description
        ENUM Kind
        INT SequenceIndex
        ENUM ExampleType
    }
    Timeout {
        INT Id PK
        VARCHAR(256) TimeoutType
        INT Seconds
        VARCHAR(256) Event
        VARCHAR(4096) Msg
    }
    TutoringSession {
        INT Id PK
        VARCHAR(256) UserId FK
        VARCHAR(256) SecurityToken
        TINYINT IsActive
        TIMESTAMP StartDate
        INT CourseId FK
        INT UnitId FK
        INT ProblemId FK
    }
    Unit {
        INT Id PK
        INT CourseId FK
        VARCHAR(255) Title
        VARCHAR(255) Description
        INT SequenceIndex
        ENUM Pedagogy
    }
    CompletedStep {
        INT Id PK
        VARCHAR(256) UserId FK
        INT UnitId FK
        INT TaskId FK
        INT StepId FK
        VARCHAR(64) StepSubType
        ENUM TutoringMode
        INT HintsGiven
        TINYINT TimeoutOccurred
        TIMESTAMP CompletionDate
    }

    Account ||--o| DeveloperMode : UserId
    Account ||..o{ Assessment : UserId
    KnowledgeComponent ||..o{ Assessment : KnowledgeComponentId
    Course |o..o{ ExercisingLocation : CourseId
    Step |o..o{ ExercisingLocation : StepId
    Task |o..o{ ExercisingLocation : TaskId
    Unit |o..o{ ExercisingLocation : UnitId
    Step ||..o{ Hint : StepId
    Course ||..o{ KnowledgeComponent : CourseId
    TutoringSession ||..o{ PendingStep : SessionId
    Step ||..o{ PendingStep : StepId
    PendingStep ||..o{ PendingTask : PendingStepId
    Task ||..o{ PendingTask : TaskId
    Task ||..o{ Step : TaskId
    Timeout |o..o{ Step : TimeoutId
    Problem ||..o{ Task : ProblemId
    Course ||..o{ TutoringSession : CourseId
    Problem |o..o{ TutoringSession : ProblemId
    Unit ||..o{ TutoringSession : UnitId
    Account ||..o{ TutoringSession : UserId
    Course |o..o{ Unit : CourseId
    Account ||..o{ CompletedStep : UserId
    Unit |o..o{ CompletedStep : UnitId
    Task |o..o{ CompletedStep : TaskId
    Step |o..o{ CompletedStep : StepId
```

The lines are the foreign keys of the script, and a column that holds another table's id without a foreign key has no line, such as LoginHistory.UserId (an Account's UserId) and Step.ExercisedComponentId (a KnowledgeComponent's Id).
