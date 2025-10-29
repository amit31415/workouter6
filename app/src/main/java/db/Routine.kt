package com.example.workouter6.db // ודא שזה שם החבילה שלך

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

// מגדירים את הטבלה
@Entity(tableName = "routines_table",
    // מפתח ראשי מורכב: יום בשבוע + ID משתמש (כרגע אין לנו משתמשים, נשתמש ב-0)
    primaryKeys = ["dayOfWeek", "userId"],
    // מגדיר קשר לטבלת תוכניות האימון
    foreignKeys = [ForeignKey(entity = WorkoutPlan::class,
        parentColumns = ["planId"],
        childColumns = ["assignedPlanId"],
        // אם נמחק תוכנית, נרצה לאפס את השיוך שלה בטבלה הזו (לא למחוק את כל השורה)
        onDelete = ForeignKey.SET_NULL)],
    // אינדקס לשיפור ביצועי השליפה
    indices = [Index(value = ["assignedPlanId"])]
)
data class Routine(
    // מייצג את היום בשבוע (למשל, Calendar.MONDAY = 2, Calendar.TUESDAY = 3 וכו')
    val dayOfWeek: Int,

    // ID של תוכנית האימון המשויכת ליום זה.
    // יכול להיות null אם זה יום מנוחה.
    val assignedPlanId: Int?,

    // כרגע נשתמש ב-ID משתמש קבוע (0). בעתיד, כשנוסיף משתמשים, זה יהיה דינמי.
    val userId: Int = 0
)