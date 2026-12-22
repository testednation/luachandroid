package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LuachFirestoreRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun milestonesRef(uid: String) =
        db.collection("users").document(uid).collection("milestones")

    private fun plannerDaysRef(uid: String) =
        db.collection("users").document(uid).collection("planner_days")

    private fun omerYearsRef(uid: String) =
        db.collection("users").document(uid).collection("omer_years")

    fun observeMilestones(uid: String): Flow<List<PersonalMilestone>> {
        val path = "users/$uid/milestones"
        return milestonesRef(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(PersonalMilestone::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observePlannerDays(uid: String): Flow<Map<String, DailyPlannerEntry>> {
        val path = "users/$uid/planner_days"
        return plannerDaysRef(uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(DailyPlannerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.associateBy { it.dateKey }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, path)
                emit(emptyMap())
            }
    }

    fun observeOmerProgress(uid: String, hebrewYear: Int): Flow<OmerProgress> {
        val docId = hebrewYear.toString()
        val path = "users/$uid/omer_years/$docId"
        return omerYearsRef(uid)
            .document(docId)
            .snapshots()
            .map { doc ->
                doc.toObject(OmerProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: OmerProgress(id = docId, userId = uid, hebrewYear = hebrewYear)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.GET, path)
                emit(OmerProgress(id = docId, userId = uid, hebrewYear = hebrewYear))
            }
    }

    suspend fun addMilestone(
        uid: String,
        title: String,
        type: MilestoneType,
        hebrewYear: Int,
        hebrewMonth: Int,
        hebrewDay: Int,
        afterSunset: Boolean,
        reminderEnabled: Boolean,
        notes: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Title cannot be empty"))
        val cleanNotes = notes.trim().take(500)
        val docRef = milestonesRef(uid).document()
        val path = "users/$uid/milestones/${docRef.id}"
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "title" to cleanTitle,
            "milestoneType" to type.name,
            "hebrewYear" to hebrewYear.coerceIn(5600, 6000),
            "hebrewMonth" to hebrewMonth.coerceIn(1, 13),
            "hebrewDay" to hebrewDay.coerceIn(1, 30),
            "afterSunset" to afterSunset,
            "reminderEnabled" to reminderEnabled,
            "notes" to cleanNotes,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.CREATE, path))
        }
    }

    suspend fun updateMilestone(
        uid: String,
        milestoneId: String,
        title: String,
        type: MilestoneType,
        hebrewYear: Int,
        hebrewMonth: Int,
        hebrewDay: Int,
        afterSunset: Boolean,
        reminderEnabled: Boolean,
        notes: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Title cannot be empty"))
        val path = "users/$uid/milestones/$milestoneId"
        val updates = hashMapOf<String, Any>(
            "title" to cleanTitle,
            "milestoneType" to type.name,
            "hebrewYear" to hebrewYear.coerceIn(5600, 6000),
            "hebrewMonth" to hebrewMonth.coerceIn(1, 13),
            "hebrewDay" to hebrewDay.coerceIn(1, 30),
            "afterSunset" to afterSunset,
            "reminderEnabled" to reminderEnabled,
            "notes" to notes.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            milestonesRef(uid).document(milestoneId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.UPDATE, path))
        }
    }

    suspend fun deleteMilestone(uid: String, milestoneId: String): Result<Unit> {
        val path = "users/$uid/milestones/$milestoneId"
        return try {
            milestonesRef(uid).document(milestoneId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.DELETE, path))
        }
    }

    suspend fun savePlannerEntry(
        uid: String,
        dateKey: String,
        intention: String,
        gratitude: String,
        priorities: List<String>,
        completedPriorities: List<Int>,
        completedStudies: List<String>
    ): Result<Unit> {
        val docRef = plannerDaysRef(uid).document(dateKey)
        val path = "users/$uid/planner_days/$dateKey"
        val cleanPriorities = priorities.map { it.trim().take(140) }.filter { it.isNotEmpty() }.take(5)
        val cleanCompletedPriorities = completedPriorities.filter { it in cleanPriorities.indices }.distinct().take(5)
        val cleanStudies = completedStudies.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(10)

        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                val updates = hashMapOf<String, Any>(
                    "intention" to intention.trim().take(200),
                    "gratitude" to gratitude.trim().take(500),
                    "priorities" to cleanPriorities,
                    "completedPriorities" to cleanCompletedPriorities,
                    "completedStudies" to cleanStudies,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "intention" to intention.trim().take(200),
                    "gratitude" to gratitude.trim().take(500),
                    "priorities" to cleanPriorities,
                    "completedPriorities" to cleanCompletedPriorities,
                    "completedStudies" to cleanStudies,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun saveOmerProgress(
        uid: String,
        hebrewYear: Int,
        nusach: OmerNusach,
        countedDays: List<Int>
    ): Result<Unit> {
        val clampedYear = hebrewYear.coerceIn(5700, 6000)
        val docId = clampedYear.toString()
        val docRef = omerYearsRef(uid).document(docId)
        val path = "users/$uid/omer_years/$docId"
        val cleanDays = countedDays.filter { it in 1..49 }.distinct().sorted()

        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                val updates = hashMapOf<String, Any>(
                    "nusach" to nusach.name,
                    "countedDays" to cleanDays,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "hebrewYear" to clampedYear,
                    "nusach" to nusach.name,
                    "countedDays" to cleanDays,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.WRITE, path))
        }
    }
}
