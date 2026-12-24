-- Run this script in SQL Server Management Studio (SSMS) to set up
-- the database and table used by NotePopupApp.

-- 1. Create the database (skip this if you already have one you want to use)
IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = 'NotesDB')
BEGIN
    CREATE DATABASE NotesDB;
END
GO

USE NotesDB;
GO

-- 2. Create the table that stores the encrypted notes
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'Notes')
BEGIN
    CREATE TABLE Notes (
        Id            INT IDENTITY(1,1) PRIMARY KEY,
        EncryptedData VARBINARY(MAX) NOT NULL,  -- AES-encrypted bytes (IV + ciphertext)
        CreatedAt     DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- Quick check: this should show the empty table structure
SELECT * FROM Notes;
