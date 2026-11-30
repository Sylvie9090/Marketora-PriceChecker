package com.example.pricecheckerapplicationproject;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class AccountDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "price_checker_accounts.db";
    private static final int DATABASE_VERSION = 3;
    private static final String TABLE_ACCOUNTS = "accounts";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_SALT = "password_salt";
    private static final String COLUMN_PASSWORD_HASH = "password_hash";
    private static final String COLUMN_ROLE = "role";
    private static final String COLUMN_PHONE_NUMBER = "phone_number";

    static final class Account {
        final String email;
        final String phoneNumber;
        final UserRole role;

        Account(String email, String phoneNumber, UserRole role) {
            this.email = email;
            this.phoneNumber = phoneNumber;
            this.role = role;
        }
    }

    AccountDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE " + TABLE_ACCOUNTS + " ("
                + COLUMN_EMAIL + " TEXT PRIMARY KEY COLLATE NOCASE, "
                + COLUMN_SALT + " BLOB NOT NULL, "
                + COLUMN_PASSWORD_HASH + " BLOB NOT NULL, "
                + COLUMN_ROLE + " TEXT NOT NULL, "
                + COLUMN_PHONE_NUMBER + " TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            database.execSQL("ALTER TABLE " + TABLE_ACCOUNTS + " ADD COLUMN "
                    + COLUMN_ROLE + " TEXT NOT NULL DEFAULT '" + UserRole.SHOPPER.storedValue + "'");
            database.execSQL("UPDATE " + TABLE_ACCOUNTS + " SET " + COLUMN_ROLE + " = '"
                    + UserRole.ADMINISTRATOR.storedValue + "' WHERE rowid = (SELECT rowid FROM "
                    + TABLE_ACCOUNTS + " ORDER BY rowid LIMIT 1)");
        }
        if (oldVersion < 3) {
            database.execSQL("ALTER TABLE " + TABLE_ACCOUNTS + " ADD COLUMN "
                    + COLUMN_PHONE_NUMBER + " TEXT");
        }
    }

    UserRole createAccount(String email, String phoneNumber, char[] password, UserRole requestedRole) {
        if (requestedRole != UserRole.SHOPPER && requestedRole != UserRole.RETAILER) {
            throw new IllegalArgumentException("Only shopper and retailer roles can self-register.");
        }
        if (phoneNumber != null && !phoneNumber.isEmpty()
                && !PhoneNumberPolicy.isValidOptionalNumber(phoneNumber)) {
            throw new IllegalArgumentException("Phone numbers must contain exactly 10 digits.");
        }
        byte[] salt = PasswordHasher.newSalt();
        byte[] passwordHash = PasswordHasher.derive(password, salt);
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try {
            boolean firstAccount = countAccounts(database) == 0;
            UserRole assignedRole = firstAccount ? UserRole.ADMINISTRATOR : requestedRole;
            ContentValues values = new ContentValues();
            values.put(COLUMN_EMAIL, normalizeEmail(email));
            values.put(COLUMN_SALT, salt);
            values.put(COLUMN_PASSWORD_HASH, passwordHash);
            values.put(COLUMN_ROLE, assignedRole.storedValue);
            if (phoneNumber != null && !phoneNumber.isEmpty()) {
                values.put(COLUMN_PHONE_NUMBER, phoneNumber);
            }
            long inserted = database.insertWithOnConflict(
                    TABLE_ACCOUNTS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
            if (inserted == -1) return null;
            database.setTransactionSuccessful();
            return assignedRole;
        } finally {
            database.endTransaction();
        }
    }

    boolean authenticate(String email, char[] password) {
        String normalizedEmail = normalizeEmail(email);
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ACCOUNTS,
                new String[]{COLUMN_SALT, COLUMN_PASSWORD_HASH},
                COLUMN_EMAIL + " = ?",
                new String[]{normalizedEmail},
                null,
                null,
                null,
                "1")) {
            if (!cursor.moveToFirst()) return false;
            return PasswordHasher.matches(
                    password, cursor.getBlob(0), cursor.getBlob(1));
        }
    }

    UserRole roleFor(String email) {
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ACCOUNTS,
                new String[]{COLUMN_ROLE},
                COLUMN_EMAIL + " = ?",
                new String[]{normalizeEmail(email)},
                null,
                null,
                null,
                "1")) {
            if (!cursor.moveToFirst()) return null;
            return UserRole.fromStoredValue(cursor.getString(0));
        }
    }

    boolean hasAccounts() {
        return countAccounts(getReadableDatabase()) > 0;
    }

    List<Account> accounts() {
        List<Account> accounts = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_ACCOUNTS,
                new String[]{COLUMN_EMAIL, COLUMN_PHONE_NUMBER, COLUMN_ROLE},
                null,
                null,
                null,
                null,
                COLUMN_EMAIL + " COLLATE NOCASE")) {
            while (cursor.moveToNext()) {
                accounts.add(new Account(cursor.getString(0),
                        cursor.getString(1),
                        UserRole.fromStoredValue(cursor.getString(2))));
            }
        }
        return accounts;
    }

    boolean updateRole(String email, UserRole role) {
        if (role == null) throw new IllegalArgumentException("An account role is required.");
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try {
            UserRole previousRole = roleForInDatabase(database, email);
            if (previousRole == null) return false;
            if (previousRole == UserRole.ADMINISTRATOR && role != UserRole.ADMINISTRATOR
                    && countAdministrators(database) <= 1) {
                return false;
            }
            ContentValues values = new ContentValues();
            values.put(COLUMN_ROLE, role.storedValue);
            int updated = database.update(TABLE_ACCOUNTS, values,
                    COLUMN_EMAIL + " = ?", new String[]{normalizeEmail(email)});
            if (updated != 1) return false;
            database.setTransactionSuccessful();
            return true;
        } finally {
            database.endTransaction();
        }
    }

    private static long countAccounts(SQLiteDatabase database) {
        try (Cursor cursor = database.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_ACCOUNTS, null)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0;
        }
    }

    private static long countAdministrators(SQLiteDatabase database) {
        try (Cursor cursor = database.query(
                TABLE_ACCOUNTS,
                new String[]{"COUNT(*)"},
                COLUMN_ROLE + " = ?",
                new String[]{UserRole.ADMINISTRATOR.storedValue},
                null,
                null,
                null)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0;
        }
    }

    private static UserRole roleForInDatabase(SQLiteDatabase database, String email) {
        try (Cursor cursor = database.query(
                TABLE_ACCOUNTS,
                new String[]{COLUMN_ROLE},
                COLUMN_EMAIL + " = ?",
                new String[]{normalizeEmail(email)},
                null,
                null,
                null,
                "1")) {
            if (!cursor.moveToFirst()) return null;
            return UserRole.fromStoredValue(cursor.getString(0));
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
