package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.min
import kotlin.random.Random

class HabitRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun habitsCol(uid: String) = db.collection("users").document(uid).collection("habits")
    private fun goalsCol(uid: String) = db.collection("users").document(uid).collection("goals")
    private fun metaDoc(uid: String): DocumentReference =
        db.collection("users").document(uid).collection("meta").document("settings")

    fun observeHabits(userId: String): Flow<List<HabitRecord>> = flow {
        val path = "users/$userId/habits"
        emitAll(
            habitsCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HabitRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<HabitRecord> { it.monthKey }.thenBy { it.sortOrderInt }.thenBy { it.name })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGoals(userId: String): Flow<List<GoalRecord>> = flow {
        val path = "users/$userId/goals"
        emitAll(
            goalsCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GoalRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<GoalRecord> { it.monthKey }.thenBy { it.sortOrderInt }.thenBy { it.text })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMeta(userId: String): Flow<TrackerMetaRecord?> = flow {
        val path = "users/$userId/meta/settings"
        emitAll(
            metaDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            TrackerMetaRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureSeeded(userId: String): Result<Unit> {
        val path = "users/$userId/meta/settings"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val settingsSnap = metaDoc(uid).get().await()
            if (settingsSnap.exists()) {
                return Result.success(Unit)
            }

            // Double-check existing habits/goals before seeding in case meta was deleted separately
            val hasHabits = !habitsCol(uid).limit(1).get().await().isEmpty
            val hasGoals = !goalsCol(uid).limit(1).get().await().isEmpty
            if (hasHabits || hasGoals) {
                metaDoc(uid).set(
                    mapOf(
                        "seeded" to true,
                        "activeTab" to "Jan",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                return Result.success(Unit)
            }

            val batch = db.batch()
            Calendar2027.MONTHS.forEach { month ->
                Calendar2027.defaultHabitsFor(month).forEachIndexed { index, seed ->
                    val docId = "${month.key.lowercase()}_h_${index + 1}"
                    batch.set(
                        habitsCol(uid).document(docId),
                        mapOf(
                            "monthKey" to month.key,
                            "name" to seed.name,
                            "target" to seed.target,
                            "sortOrder" to index,
                            "completedDays" to emptyList<Int>(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                Calendar2027.DEFAULT_GOALS.forEachIndexed { index, goalText ->
                    val docId = "${month.key.lowercase()}_g_${index + 1}"
                    batch.set(
                        goalsCol(uid).document(docId),
                        mapOf(
                            "monthKey" to month.key,
                            "text" to goalText,
                            "done" to false,
                            "sortOrder" to index,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            batch.set(
                metaDoc(uid),
                mapOf(
                    "seeded" to true,
                    "activeTab" to "Jan",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveActiveTab(tabKey: String): Result<Unit> {
        val safeTab = tabKey.trim().take(12)
        if (safeTab.length < 3) return Result.success(Unit)
        var path = "users/unauthenticated/meta/settings"
        return try {
            val uid = requireUserId()
            val ref = metaDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "activeTab" to safeTab,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "seeded" to true,
                        "activeTab" to safeTab,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addHabit(
        monthKey: String,
        rawName: String,
        rawTarget: Int,
        allMonths: Boolean,
        existingByMonth: Map<String, List<HabitRecord>>,
    ): Result<Unit> {
        val name = rawName.trim().take(100)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("Habit name is required"))
        var path = "users/unauthenticated/habits"
        return try {
            val uid = requireUserId()
            path = "users/$uid/habits"
            val targets = if (allMonths) Calendar2027.MONTHS else listOf(Calendar2027.monthByKey(monthKey))
            val batch = db.batch()
            targets.forEach { month ->
                val nextOrder = ((existingByMonth[month.key]?.maxOfOrNull { it.sortOrderInt } ?: -1) + 1)
                    .coerceIn(0, 10000)
                val targetDays = rawTarget.coerceIn(1, month.days)
                val docRef = habitsCol(uid).document()
                batch.set(
                    docRef,
                    mapOf(
                        "monthKey" to month.key,
                        "name" to name,
                        "target" to targetDays,
                        "sortOrder" to nextOrder,
                        "completedDays" to emptyList<Int>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHabit(
        habit: HabitRecord,
        rawName: String,
        rawTarget: Int,
        applyToAllMonths: Boolean,
        allHabits: List<HabitRecord>,
    ): Result<Unit> {
        val name = rawName.trim().take(100)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("Habit name is required"))
        var path = "users/unauthenticated/habits/${habit.id}"
        return try {
            val uid = requireUserId()
            require(habit.id.isNotBlank()) { "Habit ID must not be blank" }
            val toUpdate = if (applyToAllMonths) {
                allHabits.filter { it.name.equals(habit.name, ignoreCase = true) }
                    .ifEmpty { listOf(habit) }
            } else {
                listOf(habit)
            }
            val batch = db.batch()
            toUpdate.forEach { item ->
                val month = Calendar2027.monthByKey(item.monthKey)
                val clampedTarget = rawTarget.coerceIn(1, month.days)
                val ref = habitsCol(uid).document(item.id)
                path = ref.path
                batch.update(
                    ref,
                    mapOf(
                        "name" to name,
                        "target" to clampedTarget,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(
        habit: HabitRecord,
        deleteFromAllMonths: Boolean,
        allHabits: List<HabitRecord>,
    ): Result<Unit> {
        var path = "users/unauthenticated/habits/${habit.id}"
        return try {
            val uid = requireUserId()
            require(habit.id.isNotBlank()) { "Habit ID must not be blank" }
            val toDelete = if (deleteFromAllMonths) {
                allHabits.filter { it.name.equals(habit.name, ignoreCase = true) }
                    .ifEmpty { listOf(habit) }
            } else {
                listOf(habit)
            }
            val batch = db.batch()
            toDelete.forEach { item ->
                val ref = habitsCol(uid).document(item.id)
                path = ref.path
                batch.delete(ref)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitDay(habit: HabitRecord, dayNumber: Int): Result<Unit> {
        var path = "users/unauthenticated/habits/${habit.id}"
        return try {
            val uid = requireUserId()
            require(habit.id.isNotBlank()) { "Habit ID must not be blank" }
            val month = Calendar2027.monthByKey(habit.monthKey)
            require(dayNumber in 1..month.days) { "Invalid day $dayNumber for ${month.name}" }
            val updatedDays = habit.completedDaySet.toMutableSet().apply {
                if (contains(dayNumber)) remove(dayNumber) else add(dayNumber)
            }.sorted()
            val ref = habitsCol(uid).document(habit.id)
            path = ref.path
            ref.update(
                mapOf(
                    "completedDays" to updatedDays,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addGoal(
        monthKey: String,
        rawText: String,
        allMonths: Boolean,
        existingByMonth: Map<String, List<GoalRecord>>,
    ): Result<Unit> {
        val text = rawText.trim().take(160)
        if (text.isEmpty()) return Result.failure(IllegalArgumentException("Goal text is required"))
        var path = "users/unauthenticated/goals"
        return try {
            val uid = requireUserId()
            path = "users/$uid/goals"
            val targets = if (allMonths) Calendar2027.MONTHS else listOf(Calendar2027.monthByKey(monthKey))
            val batch = db.batch()
            targets.forEach { month ->
                val nextOrder = ((existingByMonth[month.key]?.maxOfOrNull { it.sortOrderInt } ?: -1) + 1)
                    .coerceIn(0, 10000)
                val docRef = goalsCol(uid).document()
                batch.set(
                    docRef,
                    mapOf(
                        "monthKey" to month.key,
                        "text" to text,
                        "done" to false,
                        "sortOrder" to nextOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoal(
        goal: GoalRecord,
        rawText: String,
        done: Boolean,
        applyTextToAllMonths: Boolean,
        allGoals: List<GoalRecord>,
    ): Result<Unit> {
        val text = rawText.trim().take(160)
        if (text.isEmpty()) return Result.failure(IllegalArgumentException("Goal text is required"))
        var path = "users/unauthenticated/goals/${goal.id}"
        return try {
            val uid = requireUserId()
            require(goal.id.isNotBlank()) { "Goal ID must not be blank" }
            val batch = db.batch()
            val ref = goalsCol(uid).document(goal.id)
            path = ref.path
            batch.update(
                ref,
                mapOf(
                    "text" to text,
                    "done" to done,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (applyTextToAllMonths) {
                allGoals
                    .filter { it.id != goal.id && it.text.equals(goal.text, ignoreCase = true) }
                    .forEach { other ->
                        batch.update(
                            goalsCol(uid).document(other.id),
                            mapOf(
                                "text" to text,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGoalDone(goal: GoalRecord): Result<Unit> {
        var path = "users/unauthenticated/goals/${goal.id}"
        return try {
            val uid = requireUserId()
            require(goal.id.isNotBlank()) { "Goal ID must not be blank" }
            val ref = goalsCol(uid).document(goal.id)
            path = ref.path
            ref.update(
                mapOf(
                    "done" to !goal.done,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(
        goal: GoalRecord,
        deleteFromAllMonths: Boolean,
        allGoals: List<GoalRecord>,
    ): Result<Unit> {
        var path = "users/unauthenticated/goals/${goal.id}"
        return try {
            val uid = requireUserId()
            require(goal.id.isNotBlank()) { "Goal ID must not be blank" }
            val toDelete = if (deleteFromAllMonths) {
                allGoals.filter { it.text.equals(goal.text, ignoreCase = true) }
                    .ifEmpty { listOf(goal) }
            } else {
                listOf(goal)
            }
            val batch = db.batch()
            toDelete.forEach { item ->
                val ref = goalsCol(uid).document(item.id)
                path = ref.path
                batch.delete(ref)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun loadDemoData(
        habits: List<HabitRecord>,
        goals: List<GoalRecord>,
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val random = Random(2027)
            val batch = db.batch()
            // Realistic wave of completion rates across 2027 months
            val monthRates = mapOf(
                "Jan" to 0.78f, "Feb" to 0.72f, "Mar" to 0.85f, "Apr" to 0.68f,
                "May" to 0.81f, "Jun" to 0.74f, "Jul" to 0.65f, "Aug" to 0.77f,
                "Sep" to 0.89f, "Oct" to 0.75f, "Nov" to 0.69f, "Dec" to 0.82f,
            )

            habits.forEach { habit ->
                val month = Calendar2027.monthByKey(habit.monthKey)
                val baseRate = monthRates[month.key] ?: 0.72f
                val targetRatio = min(1f, habit.targetInt.toFloat() / month.days.toFloat())
                val probability = (baseRate * targetRatio + 0.12f).coerceIn(0.35f, 0.94f)
                val completed = (1..month.days).filter { day ->
                    val weekendDip = if (month.weekdayLetterForDay(day) == "S") 0.08f else 0f
                    random.nextFloat() < (probability - weekendDip)
                }
                batch.update(
                    habitsCol(uid).document(habit.id),
                    mapOf(
                        "completedDays" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            goals.forEach { goal ->
                val rate = monthRates[goal.monthKey] ?: 0.65f
                val done = random.nextFloat() < (rate - 0.1f)
                batch.update(
                    goalsCol(uid).document(goal.id),
                    mapOf(
                        "done" to done,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllChecks(
        habits: List<HabitRecord>,
        goals: List<GoalRecord>,
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val batch = db.batch()
            habits.forEach { habit ->
                batch.update(
                    habitsCol(uid).document(habit.id),
                    mapOf(
                        "completedDays" to emptyList<Int>(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            goals.forEach { goal ->
                batch.update(
                    goalsCol(uid).document(goal.id),
                    mapOf(
                        "done" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetToDefaults(
        habits: List<HabitRecord>,
        goals: List<GoalRecord>,
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            // Firestore batch limit is 500 ops; split deletes and seeds cleanly
            val deleteBatch = db.batch()
            habits.forEach { deleteBatch.delete(habitsCol(uid).document(it.id)) }
            goals.forEach { deleteBatch.delete(goalsCol(uid).document(it.id)) }
            if (habits.isNotEmpty() || goals.isNotEmpty()) {
                deleteBatch.commit().await()
            }

            val seedBatch = db.batch()
            Calendar2027.MONTHS.forEach { month ->
                Calendar2027.defaultHabitsFor(month).forEachIndexed { index, seed ->
                    val docId = "${month.key.lowercase()}_h_${index + 1}"
                    seedBatch.set(
                        habitsCol(uid).document(docId),
                        mapOf(
                            "monthKey" to month.key,
                            "name" to seed.name,
                            "target" to seed.target,
                            "sortOrder" to index,
                            "completedDays" to emptyList<Int>(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                Calendar2027.DEFAULT_GOALS.forEachIndexed { index, goalText ->
                    val docId = "${month.key.lowercase()}_g_${index + 1}"
                    seedBatch.set(
                        goalsCol(uid).document(docId),
                        mapOf(
                            "monthKey" to month.key,
                            "text" to goalText,
                            "done" to false,
                            "sortOrder" to index,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            seedBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
