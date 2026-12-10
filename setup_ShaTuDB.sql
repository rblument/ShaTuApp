-- setup_ShaTuDB.sql
-- SHATU: SHA-256 Tutor
-- (C) Johanna & Richard Blumenthal, All rights reserved
-- Unauthorized use, duplication or distribution without the authors' permission is strictly prohibited.
-- Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" basis without warranties or conditions of any kind, either expressed or implied.
-- Authors: chand, rickb
-- Created: Nov 8, 2024
-- Last modified: Nov 16, 2026 for completed step persistence

-- ***************************************************************************
-- WARNING: this script DELETES the ShaTuDB database and builds it again.
-- Every account and all progress stored in it is lost (see DROP DATABASE below).
-- Do not run it on a database you want to keep. To update an existing
-- database and keep the accounts, follow documentation/DATABASE_SETUP.md.
-- ***************************************************************************
--
-- Course content is in these tables, which only this script fills: Course,
-- ExercisingLocation, Hint, InfoMsgStep, KnowledgeComponent, Problem, Step,
-- Task, Timeout and Unit. The update steps in documentation/DATABASE_SETUP.md
-- leave them out of the data they copy back (the --ignore-table list). When you
-- add a table that only this script fills, add it to that list in the page.

-- If the ShaTuDB exists, drop it. In general, you will lose any existing data.
DROP DATABASE IF EXISTS ShaTuDB;

-- Create a database in MySql named: ShaTuDB
CREATE DATABASE ShaTuDB;

-- Create user representing the ShaTu tutor.
CREATE USER IF NOT EXISTS 'ShaTuTs'@'localhost' IDENTIFIED BY 'ShaTu2023';

-- Give the ShaTu tutor the following priveledges.
GRANT SELECT,INSERT,UPDATE,DELETE,CREATE,DROP ON ShaTuDB.* TO 'ShaTuTs'@'localhost';

/* ********** ADD TABLES TO NEW DATABASE ********** */
USE ShaTuDB;

CREATE TABLE Account (
    UserId VARCHAR(256) PRIMARY KEY,
    Password VARCHAR(256) NOT NULL,
    FirstName VARCHAR(256),
    LastName VARCHAR(256),
    Question INT,
    Answer VARCHAR(256),
    IsStudent TINYINT DEFAULT 0
);

CREATE TABLE Assessment (
    AssessmentId INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    UserId VARCHAR(256) NOT NULL,
    KnowledgeComponentId INT NOT NULL,
    AssessmentLevel ENUM ('VERY_LOW', 'LOW', 'MEDIUM', 'HIGH', 'VERY_HIGH',
                          'IN_PROGRESS', 'COMPLETED', 'NOT_STARTED'),
    Exposures INT,
    Successes INT,
    Hints INT,
    CorrectAnswersRequested INT DEFAULT 0
);

-- Truncate Table Assessment;
-- Will delete data, but also reset the next id counter to zero

CREATE TABLE Course (
    Id INT NOT NULL DEFAULT 0 PRIMARY KEY,
    Title VARCHAR(255) DEFAULT NULL,
    PrimaryPedagogy ENUM ('STUDENT_CHOICE', 'FIXED_SEQUENCE', 'MASTERY_LEARNING',
                   'MICROADAPTATION', 'OTHER'),
    Description VARCHAR(255) DEFAULT NULL
);

CREATE TABLE ExercisingLocation (
    Id INT NOT NULL PRIMARY KEY,
    CourseId INT,
    UnitId INT,
    TaskId INT,
    StepId INT
);

CREATE TABLE Hint (
    Id INT NOT NULL DEFAULT 0 PRIMARY KEY,
    StepId INT NOT NULL,
    Text VARCHAR(256) DEFAULT NULL,
    SequenceIndex INT DEFAULT NULL
);

CREATE TABLE InfoMsgStep (
    SubStepId INT NOT NULL PRIMARY KEY,
    Text VARCHAR(4096)
);

CREATE TABLE KnowledgeComponent (
    Id INT NOT NULL PRIMARY KEY,
    CourseId INT NOT NULL,
    Title VARCHAR(256) NOT NULL,
    Description VARCHAR(255),
    BloomLevel ENUM ('KNOWLEDGE', 'COMPREHENSION', 'APPLICATION', 'ANALYSIS',
                     'SYNTHESIS', 'EVALUATION'),
    IsDomainFocus TINYINT,
    Pedagogy ENUM ('STUDENT_CHOICE', 'FIXED_SEQUENCE', 'MASTERY_LEARNING',
                   'MICROADAPTATION', 'OTHER'),
    ExercisingLocations VARCHAR(256),
    Granularity VARCHAR(256)
);

CREATE TABLE PendingStep (
    Id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    SessionId INT NOT NULL,
    StepId INT NOT NULL,
    NotifyTutor TINYINT DEFAULT 0,
    IsCompleted TINYINT DEFAULT 0,
    CurrentHintIndex INT NOT NULL
);

CREATE TABLE PendingTask (
    SessionId INT NOT NULL PRIMARY KEY,
    TaskId INT NOT NULL,
    PendingStepId INT NOT NULL
);

CREATE TABLE Problem (
  Id INT NOT NULL DEFAULT -1,
  Title varchar(256) NOT NULL,
  Description varchar(256) NOT NULL,
  UnitId INT NOT NULL,
  SequenceIndex INT NOT NULL,
  Message VARCHAR(512) NOT NULL,
  PRIMARY KEY (Id)
);

CREATE TABLE Step (
    Id INT NOT NULL PRIMARY KEY,
    TaskId INT NOT NULL,
    Title VARCHAR(256) DEFAULT NULL,
    Description VARCHAR(256) DEFAULT NULL,
    SequenceIndex INT DEFAULT NULL,
    ExercisedComponentId INT,
    StepSubType ENUM(
      'INFO_MESSAGE', 'REQUEST_HINT', 'GUI_ACTION', 'ENCODE_BINARY', 'ENCODE_HEX',
      'ENCODE_ASCII', 'ADD_ONE_BIT', 'PAD_ZEROS', 'ADD_MSG_LENGTH', 'PREPARE_SCHEDULE',
      'INITIALIZE_VARS', 'COMPRESS_ROUND', 'ROTATE_BITS', 'SHIFT_BITS', 'XOR_BITS',
      'ADD_BITS', 'MAJORITY_FUNCTION', 'CHOICE_FUNCTION', 'SHA_ZERO', 'SHA_ONE',    
      'STEP_COMPLETION_REPLY'),
    SubTypeId INT,
    TimeoutId INT
);

CREATE TABLE Student (
    UserId VARCHAR(255),
    FirstName VARCHAR(30) NOT NULL,
    LastName VARCHAR(255) NOT NULL,
    LastLogin TIMESTAMP,
    LastLogout TIMESTAMP
);

CREATE TABLE LoginHistory (
    Id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    UserId VARCHAR(255) NOT NULL,
    LogoutTime TIMESTAMP NULL,
    LoginTime TIMESTAMP NOT NULL,
    INDEX idx_login_userid (UserId),
    INDEX idx_login_current (LoginTime)
);

CREATE TABLE StudentModel (
    UserId VARCHAR(255) NOT NULL PRIMARY KEY,
    ScaffoldLevel ENUM ('NONE', 'LOW', 'MEDIUM', 'HIGH', 'EXTREME')
);

CREATE TABLE DeveloperMode (
    UserId VARCHAR(255) NOT NULL PRIMARY KEY,
    IsEnabled TINYINT DEFAULT 0,
    TutoringMode ENUM('SEE_ONE', 'DO_ONE', 'TEACH_ONE') DEFAULT 'SEE_ONE'
);

-- A static description of a task to complete within a course unit.
-- Should ExampleType be ProblemType instead?
CREATE TABLE Task (
    Id INT NOT NULL DEFAULT 0 PRIMARY KEY,
    ProblemId INT NOT NULL DEFAULT 1,
    Title VARCHAR(256) NOT NULL,
    Description VARCHAR(256) NOT NULL,
    Kind ENUM('PROBLEM', 'MESSAGE') NOT NULL,
    SequenceIndex INT,
    ExampleType ENUM(
        'ASCII_ENCODE', 'ADD_ONE_BIT', 'PAD_ZEROS', 'ADD_MSG_LENGTH', 'PREPARE_SCHEDULE', 'INITIALIZE_VARS',
        'COMPRESS_ROUND', 'ROTATE_BITS', 'SHIFT_BITS', 'XOR_BITS', 'ADD_BITS', 'MAJORITY_FUNCTION', 'CHOICE_FUNCTION',
        'SHA_ZERO', 'SHA_ONE', 'STEP_COMPLETION_REPLY', 'REQUEST_HINT', 'ALL')
);

CREATE TABLE Timeout (
    Id INT NOT NULL PRIMARY KEY,
    TimeoutType VARCHAR(256),
    Seconds INT,
    Event VARCHAR(256),
    Msg VARCHAR(4096)
);

CREATE TABLE TutoringSession (
    Id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    UserId VARCHAR(256) NOT NULL,
    SecurityToken VARCHAR(256) NOT NULL,
    IsActive TINYINT DEFAULT 0,
    StartDate TIMESTAMP NOT NULL,
    CourseId INT NOT NULL,
    UnitId INT NOT NULL,
    ProblemId INT
);

CREATE TABLE Unit (
    Id INT NOT NULL DEFAULT 0 PRIMARY KEY,
    CourseId INT DEFAULT NULL,
    Title VARCHAR(255) DEFAULT NULL,
    Description VARCHAR(255) DEFAULT NULL,
    SequenceIndex INT DEFAULT NULL,
    Pedagogy ENUM ('STUDENT_CHOICE', 'FIXED_SEQUENCE', 'MASTERY_LEARNING',
                   'MICROADAPTATION', 'OTHER')
);

-- The steps each student has correctly completed. UnitId is the unit matching the
-- tutoring mode the student was in (Unit 0 = See One, 1 = Do One, 2 = Teach One).
-- Task, Step and Unit ids are NULL if the completed step has no matching static row.
CREATE TABLE CompletedStep (
    Id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    UserId VARCHAR(256) NOT NULL,
    UnitId INT DEFAULT NULL,
    TaskId INT DEFAULT NULL,
    StepId INT DEFAULT NULL,
    StepSubType VARCHAR(64) NOT NULL,
    TutoringMode ENUM('SEE_ONE', 'DO_ONE', 'TEACH_ONE') NOT NULL,
    HintsGiven INT NOT NULL DEFAULT 0,
    TimeoutOccurred TINYINT NOT NULL DEFAULT 0,
    CompletionDate TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

/* ********** POPULATE TABLES ********** */

INSERT INTO Course (Id, Title, PrimaryPedagogy, Description)
 VALUES (1, 'SHA-256 Message Digest', 'FIXED_SEQUENCE',
    'Familiarizes students with the operation of the SHA-256 message digest algorithm along with its underlying bitwise operations and encodings.');

INSERT INTO ExercisingLocation (Id, CourseId, UnitId, TaskId, StepId)
  VALUES (0,1,0,0,0);

INSERT INTO Hint (Id, StepId, Text, SequenceIndex)
 VALUES (0, 0, 'Acknowledge this message by pressing the Acknowledged button.', 0);

INSERT INTO InfoMsgStep (SubStepId, Text)
 VALUES (
    0, CONCAT('Welcome, I''m ShaTu. I''ll begin by showing you how this application works by demonstrating each step used to create a ',
        'SHA-256 message digest including the bitwise operations associated with these steps.\n\nWhen I send you an information message, ',
        'like this one, all you have to do is acknowledge it by pressing the ''Acknowledged'' button.')
);

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description,
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (0, 1, 'Information Message Acknowledgement', 'Student has appropriately demonstrated acknowleding information messages presented by the tutor.',
    'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description,
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (10, 1, 'Step Completion Reply', 'Student has appropriately demonstrated step completion.',
    'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (20, 1, 'Hint Request', 'Student has appropriately requested a step hint.', 
    'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description,
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (
    100, 1, 'Encode ASCII', 'Convert an English Text String into its ASCII equivalent.',
    'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, BloomLevel, 
    IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (101, 1, 'Encode Hex', 'Convert to Hex equivalent', 
  'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (102, 1, 'Binary Hex', 'Convert to Binary equivalent', 
   'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (110, 1, 'Add One Bit', 'Add a single bit to the end of a bit string.', 
   'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
   BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (120, 1, 'Pad with Zeroes', 'Pad a bit string to the appropriate length with zeroes', 
   'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description,
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (130, 1, 'Add a msg length to the bit string', 'Add the appropriate message length to the bit string',
    'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
     BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (140, 1, 'Prepare Schedue', 'Prepare the schedule', 
  'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
     BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (150, 1, 'Initialize Variables', 'Initialize the compression round variables.', 
  'APPLICATION', 0, 'Other', '0', 'Knowledge Component');
    
INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
     BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
  VALUES (160, 1, 'Compression Round', 'Sequence the Compression Round.', 
     'APPLICATION', 0, 'Other', '0', 'Knowledge Component');
    
INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (170, 1, 'Rotate BIts', 'Rotate a bit string.', 
     'APPLICATION', 0, 'Other', '0', 'Knowledge Component');
    
INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
    BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (180, 1, 'Shift Bits', 'Shift a bit string.', 
   'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
   BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (190, 1, 'XOR Bits', 'XOR a bit string.', 'APPLICATION', 0, 'Other', '0', 'Knowledge Component');
    
INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
   BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (200, 1, 'Majority Function', 'Use the majority function on appropriate bit strings.', 'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
   BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (210, 1, 'Choice Function', 'Demonstrate the choice function on appropriate bit strings.', 'APPLICATION', 0, 'Other', '0', 'Knowledge Component'); 

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
   BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (220, 1, 'Add bit strings', 'Demonstrate the ability to add two bit strings together.', 'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
   BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (230, 1, 'SHA Sum 0 Function', 'Use the Sigma0 function.', 'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

INSERT INTO KnowledgeComponent (Id, CourseId, Title, Description, 
   BloomLevel, IsDomainFocus, Pedagogy, ExercisingLocations, Granularity)
 VALUES (240, 1, 'SHA Sum 1 Function', 'Use the Sigma1 function.', 
  'APPLICATION', 0, 'Other', '0', 'Knowledge Component');

-- This problem will be referenced by the Encode as ASCII task
INSERT INTO Problem (Id, Title, Description, UnitId, SequenceIndex, Message)
 VALUES (1, 'Introductory Problem', 'Introduces the student to the tutor.', 0, 0, 
         'Regis Computer Science Rocks!');

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (0, 0, 'Acknowledge Welcome', 'First Step in learning the tutor', 0, 0, 'INFO_MESSAGE', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
VALUES (1, 10, 'Encode ASCII', 'Convert the question to binary', 0, 100, 'ENCODE_ASCII', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
VALUES (2, 20, 'Add One Bit', 'Append a single 1 bit to the encoded message', 0, 110, 'ADD_ONE_BIT', 0, 0);

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (0, 1, 'Welcome', 'Let''s get started', 'MESSAGE', 0, 'ALL');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (10, 1, 'Encode ASCII', 'Convert an English Text String into its ASCII equivalent.', 'PROBLEM', 1, 'ASCII_ENCODE');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (20, 1, 'Add One Bit', 'Add a single bit to the end of a bit string.', 'PROBLEM', 2, 'ADD_ONE_BIT');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (30, 1, 'Pad with Zeroes', 'Pad a bit string to the appropriate length with zeroes', 'PROBLEM', 3, 'PAD_ZEROS');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (40, 1, 'Add a msg length to the bit string', 'Add the appropriate message length to the bit string', 'PROBLEM', 4, 'ADD_MSG_LENGTH');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (50, 1, 'Prepare Schedule', 'Prepare the schedule', 'PROBLEM', 5, 'PREPARE_SCHEDULE');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (60, 1, 'Initialize Variables', 'Initialize the compression round variables.', 'PROBLEM', 6, 'INITIALIZE_VARS');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (70, 1, 'Compression Round', 'Sequence the Compression Round.', 'PROBLEM', 7, 'COMPRESS_ROUND');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (80, 1, 'Rotate Bits', 'Rotate a bit string.', 'PROBLEM', 8, 'ROTATE_BITS');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (90, 1, 'Shift Bits', 'Shift a bit string.', 'PROBLEM', 9, 'SHIFT_BITS');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (100, 1, 'XOR Bits', 'XOR a bit string.', 'PROBLEM', 10, 'XOR_BITS');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (110, 1, 'Choice Function', 'Demonstrate the choice function on appropriate bit strings.', 'PROBLEM', 11, 'CHOICE_FUNCTION');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (120, 1, 'Majority Function', 'Use the majority function on appropriate bit strings.', 'PROBLEM', 12, 'MAJORITY_FUNCTION');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (130, 1, 'Encode ASCII', 'Convert an English Text String into its ASCII equivalent.', 'PROBLEM', 13, 'ASCII_ENCODE');

INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (140, 1, 'SHA Sum 0 Function', 'Use the Sigma0 function.', 'PROBLEM', 14, 'SHA_ZERO');

-- NEW: SHA ONE Task (TaskId 230) for the Sigma1 function
INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (230, 1, 'SHA Sum 1 Function', 'Use the Sigma1 function.', 'PROBLEM', 15, 'SHA_ONE');

-- Add Bits is the last task: 240 is the next Id after 230 and 16 the next SequenceIndex after 15
INSERT INTO Task (Id, ProblemId, Title, Description, Kind, SequenceIndex, ExampleType)
 VALUES (240, 1, 'Add bit strings', 'Demonstrate the ability to add two bit strings together.', 'PROBLEM', 16, 'ADD_BITS');


INSERT INTO Timeout (Id, TimeoutType, Seconds, Event, Msg)
 VALUES (0, 'Info Message', 60, 'Reminder', 'Please acknowledge the current information message to continue.');


INSERT INTO Unit (Id, CourseId, Title,
    Description,
    SequenceIndex, Pedagogy)
 VALUES (0, 1, 'SHA-256: See One',
    CONCAT('In this unit, the student will see an example of how each primary step of the SHA-256 algorithm is performed. ',
        'It also exposes the student to the general operation of the ShaTu application.'),
    0, 'FIXED_SEQUENCE');

INSERT INTO Unit (Id, CourseId, Title, Description, SequenceIndex, Pedagogy)
 VALUES (1, 1, 'SHA-256: Do One',
    'In this unit, the student performs each primary step of the SHA-256 algorithm with the tutor providing hints.',
    1, 'FIXED_SEQUENCE');

INSERT INTO Unit (Id, CourseId, Title, Description, SequenceIndex, Pedagogy)
 VALUES (2, 1, 'SHA-256: Teach One',
    'In this unit, the student demonstrates mastery of each primary step of the SHA-256 algorithm.',
    2, 'FIXED_SEQUENCE');

/* ********** ADD FOREIGN KEY CONSTRAINTS ********** */
ALTER TABLE DeveloperMode
ADD CONSTRAINT fk_developermode_userid
FOREIGN KEY (UserId) REFERENCES Account(UserId)
ON UPDATE CASCADE ON DELETE CASCADE;


ALTER Table Assessment
ADD CONSTRAINT fk_assessment_userid
FOREIGN KEY (UserId) REFERENCES Account(UserId)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table Assessment
ADD CONSTRAINT fk_assessment_knowledgecomponentid
FOREIGN KEY (KnowledgeComponentId) REFERENCES KnowledgeComponent(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table ExercisingLocation
ADD CONSTRAINT fk_exercisinglocation_courseid
FOREIGN KEY (CourseId) REFERENCES Course(Id)
ON UPDATE CASCADE ON DELETE SET NULL;  -- Currently nullable in table definition

ALTER Table ExercisingLocation
ADD CONSTRAINT fk_exercisinglocation_stepid
FOREIGN KEY (StepId) REFERENCES Step(Id)
ON UPDATE CASCADE ON DELETE SET NULL;  -- Currently nullable in table definition

ALTER Table ExercisingLocation
ADD CONSTRAINT fk_exercisinglocation_taskid
FOREIGN KEY (TaskId) REFERENCES Task(Id)
ON UPDATE CASCADE ON DELETE SET NULL;  -- Currently nullable in table definition

ALTER Table ExercisingLocation
ADD CONSTRAINT fk_exercisinglocation_unitid
FOREIGN KEY (UnitId) REFERENCES Unit(Id)
ON UPDATE CASCADE ON DELETE SET NULL;  -- Currently nullable in table definition

ALTER Table Hint
ADD CONSTRAINT fk_hint_stepid
FOREIGN KEY (StepId) REFERENCES Step(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table KnowledgeComponent
ADD CONSTRAINT fk_knowledgecomponent_courseid
FOREIGN KEY (CourseId) REFERENCES Course(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table PendingStep
ADD CONSTRAINT fk_pendingstep_sessionid
FOREIGN KEY (SessionId) REFERENCES TutoringSession(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table PendingStep
ADD CONSTRAINT fk_pendingstep_stepid
FOREIGN KEY (StepId) REFERENCES Step(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table PendingTask
ADD CONSTRAINT fk_pendingtask_pendingstepid
FOREIGN KEY (PendingStepId) REFERENCES PendingStep(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table PendingTask
ADD CONSTRAINT fk_pendingtask_taskid
FOREIGN KEY (TaskId) REFERENCES Task(id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table Step
ADD CONSTRAINT fk_step_taskid
FOREIGN KEY (TaskId) REFERENCES Task(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table Step
ADD CONSTRAINT fk_step_timeoutid
FOREIGN KEY (TimeoutId) REFERENCES Timeout(Id)
ON UPDATE CASCADE ON DELETE SET NULL;  -- Currently nullable in table definition

ALTER Table Task
ADD CONSTRAINT fk_task_problemid
FOREIGN KEY (ProblemId) REFERENCES Problem(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table TutoringSession
ADD CONSTRAINT fk_tutoringsession_courseid
FOREIGN KEY (CourseId) REFERENCES Course(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table TutoringSession
ADD CONSTRAINT fk_tutoringsession_problemid
FOREIGN KEY (ProblemId) REFERENCES Problem(Id)
ON UPDATE CASCADE ON DELETE SET NULL;    -- Deleting a problem should not delete a session

ALTER Table TutoringSession
ADD CONSTRAINT fk_tutoringsession_unitid
FOREIGN KEY (UnitId) REFERENCES Unit(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table TutoringSession
ADD CONSTRAINT fk_tutoringsession_userid
FOREIGN KEY (UserId) REFERENCES Account(UserId)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table Unit
ADD CONSTRAINT fk_unit_courseid
FOREIGN KEY (CourseId) REFERENCES Course(Id)
ON UPDATE CASCADE ON DELETE CASCADE;

-- Every Task now has at least one Step, so completed steps can be recorded against
-- a Step, its Task, and the Unit (see CompletedStep). A new step's Id is its Task's Id.

-- added for SHAT-368 work
-- adds required steps for task Choice Function. The Ids were 1, 2 and 3, which
-- collided with the Encode ASCII and Add One Bit steps above.
INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (110, 110, 'Choice Function Step', 'Compute Ch(x,y,z)', 0, 210, 'CHOICE_FUNCTION', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (111, 110, 'Compare First Bit', 'using the selected vars, walk through how to calculate the first outcome', 1, 210, 'CHOICE_FUNCTION', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (112, 110, 'Repeat bit calculation', 'perform bit calculation on remaining bits', 2, 210, 'CHOICE_FUNCTION', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (30, 30, 'Pad with Zeroes', 'Pad a bit string to the appropriate length with zeroes', 0, 120, 'PAD_ZEROS', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (40, 40, 'Add Message Length', 'Add the appropriate message length to the bit string', 0, 130, 'ADD_MSG_LENGTH', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (50, 50, 'Prepare Schedule', 'Prepare the schedule', 0, 140, 'PREPARE_SCHEDULE', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (60, 60, 'Initialize Variables', 'Initialize the compression round variables.', 0, 150, 'INITIALIZE_VARS', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (70, 70, 'Compression Round', 'Sequence the Compression Round.', 0, 160, 'COMPRESS_ROUND', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (80, 80, 'Rotate Bits', 'Rotate a bit string.', 0, 170, 'ROTATE_BITS', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (90, 90, 'Shift Bits', 'Shift a bit string.', 0, 180, 'SHIFT_BITS', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (100, 100, 'XOR Bits', 'XOR a bit string.', 0, 190, 'XOR_BITS', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (120, 120, 'Majority Function', 'Use the majority function on appropriate bit strings.', 0, 200, 'MAJORITY_FUNCTION', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (130, 130, 'Encode ASCII', 'Convert the question to binary', 0, 100, 'ENCODE_ASCII', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (140, 140, 'SHA Sum 0 Function', 'Use the Sigma0 function.', 0, 230, 'SHA_ZERO', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (230, 230, 'SHA Sum 1 Function', 'Use the Sigma1 function.', 0, 240, 'SHA_ONE', 0, 0);

INSERT INTO Step (Id, TaskId, Title, Description, SequenceIndex, ExercisedComponentId, StepSubType, SubTypeId, TimeoutId)
 VALUES (240, 240, 'Add bit strings', 'Demonstrate the ability to add two bit strings together.', 0, 220, 'ADD_BITS', 0, 0);

ALTER Table CompletedStep
ADD CONSTRAINT fk_completedstep_userid
FOREIGN KEY (UserId) REFERENCES Account(UserId)
ON UPDATE CASCADE ON DELETE CASCADE;

ALTER Table CompletedStep
ADD CONSTRAINT fk_completedstep_unitid
FOREIGN KEY (UnitId) REFERENCES Unit(Id)
ON UPDATE CASCADE ON DELETE SET NULL;

ALTER Table CompletedStep
ADD CONSTRAINT fk_completedstep_taskid
FOREIGN KEY (TaskId) REFERENCES Task(Id)
ON UPDATE CASCADE ON DELETE SET NULL;

ALTER Table CompletedStep
ADD CONSTRAINT fk_completedstep_stepid
FOREIGN KEY (StepId) REFERENCES Step(Id)
ON UPDATE CASCADE ON DELETE SET NULL;
