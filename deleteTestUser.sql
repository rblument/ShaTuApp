-- SHATU: SHA-256 Tutor

-- (C) Johanna & Richard Blumenthal, All rights reserved

-- Unauthorized use, duplication or distribution without the authors' permission is strictly prohibited.

-- Unless required by applicable law or agreed to in writing, this software is 
-- distributed on an "AS IS" basis without warranties or conditions of any kind, 
-- either expressed or implied.


-- Author:  rickb
-- Created: Jan 11, 2025

-- Removes one user from ShaTuDB: the account and every row stored for it (student
-- record, student model, developer mode, login history, assessments, tutoring
-- sessions, pending steps and tasks, and completed steps). The rows of every other
-- user and all course content stay as they are.
--
-- To remove another user, change the user id on the SET line below and nothing else.
-- To run it, see "Remove a test user" in documentation/DATABASE_SETUP.md.
--
-- Foreign key checks stay on. The rows that point at another row are deleted first and the
-- account last, so the script does not depend on ON DELETE CASCADE.

SET @userId = 'test@regis.edu';

USE ShaTuDB;

-- A pending task points at a pending step, and a pending step at a tutoring session.
DELETE FROM PendingTask WHERE SessionId IN (SELECT Id FROM TutoringSession WHERE UserId = @userId);
DELETE FROM PendingStep WHERE SessionId IN (SELECT Id FROM TutoringSession WHERE UserId = @userId);
DELETE FROM TutoringSession WHERE UserId = @userId;

-- These point at the account.
DELETE FROM CompletedStep WHERE UserId = @userId;
DELETE FROM Assessment WHERE UserId = @userId;
DELETE FROM DeveloperMode WHERE UserId = @userId;

-- These have no foreign key, but belong to the user too.
DELETE FROM LoginHistory WHERE UserId = @userId;
DELETE FROM StudentModel WHERE UserId = @userId;
DELETE FROM Student WHERE UserId = @userId;

DELETE FROM Account WHERE UserId = @userId;
