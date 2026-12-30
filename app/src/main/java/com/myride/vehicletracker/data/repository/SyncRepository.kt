package com.myride.vehicletracker.data.repository

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.myride.vehicletracker.data.local.RecordDao
import com.myride.vehicletracker.data.local.ReminderDao
import com.myride.vehicletracker.data.local.ReminderEntity
import com.myride.vehicletracker.data.local.VehicleDao
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.io.File

data class SyncResult(
    val success: Boolean,
    val message: String
)

class SyncRepository(
    private val vehicleDao: VehicleDao,
    private val recordDao: RecordDao,
    private val reminderDao: ReminderDao,
    private val invoiceDir: File? = null,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val _currentUserEmail = MutableStateFlow(auth.currentUser?.email)
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _currentUserEmail.value = firebaseAuth.currentUser?.email
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    fun observeVehicles(): Flow<List<VehicleEntity>> = vehicleDao.observeAll()
    fun observeRecords(): Flow<List<VehicleRecord>> = recordDao.observeAll()
    fun observeReminders(): Flow<List<ReminderEntity>> = reminderDao.observeAll()

    suspend fun saveVehicle(vehicle: VehicleEntity): SyncResult {
        val updated = vehicle.copy(updatedAt = System.currentTimeMillis(), syncPending = true)
        vehicleDao.upsert(updated)
        return pushSingleVehicle(updated)
    }

    /**
     * Soft-deletes the vehicle along with its records and reminders (cascade).
     */
    suspend fun deleteVehicle(vehicleId: String): SyncResult {
        val now = System.currentTimeMillis()
        vehicleDao.softDelete(vehicleId, now)
        recordDao.softDeleteForVehicle(vehicleId, now)
        reminderDao.softDeleteForVehicle(vehicleId, now)

        val user = auth.currentUser ?: return SyncResult(true, "Vehicle and its entries removed on this device.")
        return try {
            val userDoc = firestore.collection("users").document(user.uid)
            val entity = vehicleDao.allRaw().firstOrNull { it.id == vehicleId }
            if (entity != null) {
                userDoc.collection("vehicles").document(vehicleId)
                    .set(entity.toFirestoreMap()).await()
                vehicleDao.upsert(entity.copy(syncPending = false))
            }
            recordDao.allRaw().filter { it.vehicleId == vehicleId && it.isDeleted && it.syncPending }.forEach { r ->
                userDoc.collection("records").document(r.id).set(r.toFirestoreMap(null)).await()
                recordDao.upsert(r.copy(syncPending = false))
            }
            reminderDao.allRaw().filter { it.vehicleId == vehicleId && it.isDeleted && it.syncPending }.forEach { rem ->
                userDoc.collection("reminders").document(rem.id).set(rem.toFirestoreMap()).await()
                reminderDao.upsert(rem.copy(syncPending = false))
            }
            SyncResult(true, "Vehicle and its entries removed and synced.")
        } catch (_: Exception) {
            SyncResult(true, "Vehicle removed locally; cloud sync pending.")
        }
    }

    suspend fun saveRecord(record: VehicleRecord): SyncResult {
        val updated = record.copy(updatedAt = System.currentTimeMillis(), syncPending = true)
        recordDao.upsert(updated)
        return pushSingleRecord(updated)
    }

    suspend fun deleteRecord(recordId: String): SyncResult {
        val now = System.currentTimeMillis()
        recordDao.softDelete(recordId, now)
        val user = auth.currentUser ?: return SyncResult(true, "Record deleted on this device.")
        return try {
            val entity = recordDao.allRaw().firstOrNull { it.id == recordId }
            if (entity != null) {
                firestore.collection("users").document(user.uid)
                    .collection("records").document(recordId)
                    .set(entity.toFirestoreMap(null)).await()
                recordDao.upsert(entity.copy(syncPending = false))
            }
            SyncResult(true, "Record deleted and synced.")
        } catch (_: Exception) {
            SyncResult(true, "Record deleted locally; cloud sync pending.")
        }
    }

    suspend fun restoreRecord(recordId: String): SyncResult {
        val now = System.currentTimeMillis()
        recordDao.restore(recordId, now)
        val entity = recordDao.allRaw().firstOrNull { it.id == recordId }
            ?: return SyncResult(false, "Could not find record to restore.")
        return pushSingleRecord(entity)
    }

    suspend fun saveReminder(reminder: ReminderEntity): SyncResult {
        val updated = reminder.copy(updatedAt = System.currentTimeMillis(), syncPending = true)
        reminderDao.upsert(updated)
        return pushSingleReminder(updated)
    }

    suspend fun deleteReminder(reminderId: String): SyncResult {
        val now = System.currentTimeMillis()
        reminderDao.softDelete(reminderId, now)
        val user = auth.currentUser ?: return SyncResult(true, "Reminder deleted on this device.")
        return try {
            val entity = reminderDao.allRaw().firstOrNull { it.id == reminderId }
            if (entity != null) {
                firestore.collection("users").document(user.uid)
                    .collection("reminders").document(reminderId)
                    .set(entity.toFirestoreMap()).await()
                reminderDao.upsert(entity.copy(syncPending = false))
            }
            SyncResult(true, "Reminder deleted and synced.")
        } catch (_: Exception) {
            SyncResult(true, "Reminder deleted locally; cloud sync pending.")
        }
    }

    suspend fun restoreReminder(reminderId: String): SyncResult {
        val now = System.currentTimeMillis()
        reminderDao.restore(reminderId, now)
        val entity = reminderDao.allRaw().firstOrNull { it.id == reminderId }
            ?: return SyncResult(false, "Could not find reminder to restore.")
        return pushSingleReminder(entity)
    }

    suspend fun importData(
        newVehicles: List<VehicleEntity>,
        records: List<VehicleRecord>
    ): SyncResult {
        val now = System.currentTimeMillis()
        if (newVehicles.isNotEmpty()) {
            vehicleDao.upsertAll(newVehicles.map { it.copy(syncPending = true, updatedAt = now) })
        }
        if (records.isNotEmpty()) {
            recordDao.upsertAll(records.map { it.copy(syncPending = true, updatedAt = now) })
        }
        val user = auth.currentUser
        if (user != null) {
            syncAll()
        }
        return SyncResult(
            true,
            buildString {
                append("Imported ${records.size} record")
                if (records.size != 1) append("s")
                if (newVehicles.isNotEmpty()) {
                    append(" and ${newVehicles.size} vehicle")
                    if (newVehicles.size != 1) append("s")
                }
                append(".")
            }
        )
    }

    suspend fun signIn(email: String, password: String): SyncResult {
        return try {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            _currentUserEmail.value = auth.currentUser?.email
            syncAll()
        } catch (e: Exception) {
            SyncResult(false, e.localizedMessage ?: "Sign-in failed")
        }
    }

    suspend fun createAccount(email: String, password: String): SyncResult {
        return try {
            auth.createUserWithEmailAndPassword(email.trim(), password).await()
            _currentUserEmail.value = auth.currentUser?.email
            val syncRes = syncAll()
            if (syncRes.success) SyncResult(true, "Account created & cloud sync complete.")
            else SyncResult(true, "Account created. ${syncRes.message}")
        } catch (e: Exception) {
            SyncResult(false, e.localizedMessage ?: "Account creation failed")
        }
    }

    suspend fun sendPasswordReset(email: String): SyncResult {
        val trimmed = email.trim()
        if (trimmed.isBlank()) {
            return SyncResult(false, "Enter your email address first.")
        }
        return try {
            auth.sendPasswordResetEmail(trimmed).await()
            SyncResult(true, "Password reset email sent to $trimmed.")
        } catch (e: Exception) {
            SyncResult(false, e.localizedMessage ?: "Could not send reset email.")
        }
    }

    fun signOut() {
        auth.signOut()
        _currentUserEmail.value = null
    }

    suspend fun syncAll(): SyncResult {
        val user = auth.currentUser ?: return SyncResult(false, "Sign in to enable cloud sync.")
        val userDoc = firestore.collection("users").document(user.uid)
        return try {
            var uploadedCount = 0
            var downloadedCount = 0

            // 1. Push pending vehicles, records (plus optional invoice files), and reminders
            val pendingVehicles = vehicleDao.pendingSync()
            for (v in pendingVehicles) {
                userDoc.collection("vehicles").document(v.id).set(v.toFirestoreMap()).await()
                vehicleDao.upsert(v.copy(syncPending = false))
                uploadedCount++
            }

            val pendingRecords = recordDao.pendingSync()
            for (r in pendingRecords) {
                val storagePath = uploadInvoiceIfPresent(user.uid, r)
                userDoc.collection("records").document(r.id).set(r.toFirestoreMap(storagePath)).await()
                recordDao.upsert(r.copy(syncPending = false))
                uploadedCount++
            }

            val pendingReminders = reminderDao.pendingSync()
            for (rem in pendingReminders) {
                userDoc.collection("reminders").document(rem.id).set(rem.toFirestoreMap()).await()
                reminderDao.upsert(rem.copy(syncPending = false))
                uploadedCount++
            }

            // 2. Pull remote collections and merge using updatedAt timestamp
            val localVehicles = vehicleDao.allRaw().associateBy { it.id }
            val remoteVehicles = userDoc.collection("vehicles").get().await().documents
                .mapNotNull { doc ->
                    val existing = localVehicles[doc.id]
                    vehicleFromMap(doc.id, doc.data, existing?.imagePath ?: "")
                }
            val vehiclesToSave = remoteVehicles.filter { remote ->
                val local = localVehicles[remote.id]
                local == null || remote.updatedAt > local.updatedAt
            }
            if (vehiclesToSave.isNotEmpty()) {
                vehicleDao.upsertAll(vehiclesToSave)
                downloadedCount += vehiclesToSave.size
            }

            val localRecords = recordDao.allRaw().associateBy { it.id }
            val remoteRecordDocs = userDoc.collection("records").get().await().documents
            val recordsToSave = mutableListOf<VehicleRecord>()
            for (doc in remoteRecordDocs) {
                val existing = localRecords[doc.id]
                val remoteStoragePath = doc.data?.get("invoiceStoragePath") as? String
                val localPath = existing?.invoicePath.orEmpty()
                val remoteRecord = recordFromMap(doc.id, doc.data, localPath) ?: continue

                val needsDownload = localPath.isBlank() || !File(localPath).exists()
                val restoredPath = if (needsDownload && !remoteStoragePath.isNullOrBlank() && !remoteRecord.isDeleted) {
                    downloadInvoiceIfMissing(remoteStoragePath, remoteRecord.id, remoteRecord.invoiceName) ?: localPath
                } else {
                    localPath
                }

                val isNewer = existing == null || remoteRecord.updatedAt > existing.updatedAt
                val gainedInvoice = restoredPath != localPath && restoredPath.isNotBlank()
                if (isNewer || gainedInvoice) {
                    recordsToSave.add(remoteRecord.copy(invoicePath = restoredPath))
                }
            }
            if (recordsToSave.isNotEmpty()) {
                recordDao.upsertAll(recordsToSave)
                downloadedCount += recordsToSave.size
            }

            val localReminders = reminderDao.allRaw().associateBy { it.id }
            val remoteReminders = userDoc.collection("reminders").get().await().documents
                .mapNotNull { doc -> reminderFromMap(doc.id, doc.data) }
            val remindersToSave = remoteReminders.filter { remote ->
                val local = localReminders[remote.id]
                local == null || remote.updatedAt > local.updatedAt
            }
            if (remindersToSave.isNotEmpty()) {
                reminderDao.upsertAll(remindersToSave)
                downloadedCount += remindersToSave.size
            }

            SyncResult(
                true,
                "Synced · $uploadedCount uploaded, $downloadedCount updated from cloud."
            )
        } catch (e: Exception) {
            SyncResult(false, "Sync failed: ${e.localizedMessage ?: "check connection"}")
        }
    }

    private suspend fun uploadInvoiceIfPresent(uid: String, record: VehicleRecord): String? {
        if (record.isDeleted || record.invoicePath.isBlank()) return null
        val file = File(record.invoicePath)
        if (!file.exists()) return null
        val storagePath = "users/$uid/invoices/${record.id}_${file.name}"
        return try {
            storage.reference.child(storagePath).putFile(Uri.fromFile(file)).await()
            storagePath
        } catch (_: Exception) {
            // Optional backup: keep Firestore record synced even if Storage bucket/rules aren't enabled yet.
            null
        }
    }

    private suspend fun downloadInvoiceIfMissing(
        storagePath: String,
        recordId: String,
        invoiceName: String
    ): String? {
        val dir = invoiceDir ?: return null
        return try {
            dir.mkdirs()
            val safeName = invoiceName.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "invoice.pdf" }
            val dest = File(dir, "${recordId}_cloud_$safeName")
            storage.reference.child(storagePath).getFile(dest).await()
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun pushSingleVehicle(vehicle: VehicleEntity): SyncResult {
        val user = auth.currentUser ?: return SyncResult(true, "Saved on this device.")
        return try {
            firestore.collection("users").document(user.uid)
                .collection("vehicles").document(vehicle.id)
                .set(vehicle.toFirestoreMap()).await()
            vehicleDao.upsert(vehicle.copy(syncPending = false))
            SyncResult(true, "Saved and synced to cloud.")
        } catch (_: Exception) {
            SyncResult(true, "Saved locally; will sync when online.")
        }
    }

    private suspend fun pushSingleRecord(record: VehicleRecord): SyncResult {
        val user = auth.currentUser ?: return SyncResult(true, "Saved on this device.")
        return try {
            val storagePath = uploadInvoiceIfPresent(user.uid, record)
            firestore.collection("users").document(user.uid)
                .collection("records").document(record.id)
                .set(record.toFirestoreMap(storagePath)).await()
            recordDao.upsert(record.copy(syncPending = false))
            SyncResult(true, if (storagePath != null) "Saved, invoice backed up & synced." else "Saved and synced to cloud.")
        } catch (_: Exception) {
            SyncResult(true, "Saved locally; will sync when online.")
        }
    }

    private suspend fun pushSingleReminder(reminder: ReminderEntity): SyncResult {
        val user = auth.currentUser ?: return SyncResult(true, "Saved on this device.")
        return try {
            firestore.collection("users").document(user.uid)
                .collection("reminders").document(reminder.id)
                .set(reminder.toFirestoreMap()).await()
            reminderDao.upsert(reminder.copy(syncPending = false))
            SyncResult(true, "Saved and synced to cloud.")
        } catch (_: Exception) {
            SyncResult(true, "Saved locally; will sync when online.")
        }
    }

    private fun VehicleEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "makeModel" to makeModel,
        "year" to year,
        "fuelType" to fuelType,
        "tankOrBatteryCapacity" to tankOrBatteryCapacity,
        "licensePlate" to licensePlate,
        "initialOdometerKm" to initialOdometerKm,
        "vehicleType" to vehicleType,
        "isDeleted" to isDeleted,
        "updatedAt" to updatedAt
    )

    private fun VehicleRecord.toFirestoreMap(invoiceStoragePath: String?): Map<String, Any?> = mapOf(
        "id" to id,
        "vehicleId" to vehicleId,
        "kind" to kind,
        "date" to date,
        "odometerKm" to odometerKm,
        "quantity" to quantity,
        "unitPrice" to unitPrice,
        "amount" to amount,
        "notes" to notes,
        "title" to title,
        "place" to place,
        "paymentMethod" to paymentMethod,
        "isFullTank" to isFullTank,
        "missedPrevious" to missedPrevious,
        "invoiceName" to invoiceName,
        "invoiceStoragePath" to invoiceStoragePath,
        "isDeleted" to isDeleted,
        "updatedAt" to updatedAt
    )

    private fun ReminderEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "vehicleId" to vehicleId,
        "title" to title,
        "category" to category,
        "dueOdometerKm" to dueOdometerKm,
        "intervalKm" to intervalKm,
        "dueDate" to dueDate,
        "intervalMonths" to intervalMonths,
        "estimatedCost" to estimatedCost,
        "notes" to notes,
        "isCompleted" to isCompleted,
        "lastCompletedDate" to lastCompletedDate,
        "lastCompletedOdometerKm" to lastCompletedOdometerKm,
        "isDeleted" to isDeleted,
        "updatedAt" to updatedAt
    )

    private fun vehicleFromMap(
        docId: String,
        data: Map<String, Any?>?,
        localImagePath: String = ""
    ): VehicleEntity? {
        if (data == null) return null
        return VehicleEntity(
            id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId,
            name = data["name"] as? String ?: "",
            makeModel = data["makeModel"] as? String ?: "",
            year = (data["year"] as? Number)?.toInt() ?: 2024,
            fuelType = data["fuelType"] as? String ?: "PETROL",
            tankOrBatteryCapacity = (data["tankOrBatteryCapacity"] as? Number)?.toDouble() ?: 0.0,
            licensePlate = data["licensePlate"] as? String ?: "",
            initialOdometerKm = (data["initialOdometerKm"] as? Number)?.toDouble() ?: 0.0,
            vehicleType = data["vehicleType"] as? String ?: "CAR",
            imagePath = localImagePath,
            isDeleted = data["isDeleted"] as? Boolean ?: false,
            syncPending = false,
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: 0L
        )
    }

    private fun recordFromMap(
        docId: String,
        data: Map<String, Any?>?,
        localInvoicePath: String = ""
    ): VehicleRecord? {
        if (data == null) return null
        return VehicleRecord(
            id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId,
            vehicleId = data["vehicleId"] as? String ?: return null,
            kind = data["kind"] as? String ?: "Fuel",
            date = data["date"] as? String ?: "",
            odometerKm = (data["odometerKm"] as? Number)?.toDouble() ?: 0.0,
            quantity = (data["quantity"] as? Number)?.toDouble() ?: 0.0,
            unitPrice = (data["unitPrice"] as? Number)?.toDouble() ?: 0.0,
            amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
            notes = data["notes"] as? String ?: "",
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: 0L,
            title = data["title"] as? String ?: "",
            place = data["place"] as? String ?: "",
            paymentMethod = data["paymentMethod"] as? String ?: "UPI",
            isFullTank = data["isFullTank"] as? Boolean ?: true,
            missedPrevious = data["missedPrevious"] as? Boolean ?: false,
            invoicePath = localInvoicePath,
            invoiceName = data["invoiceName"] as? String ?: "",
            isDeleted = data["isDeleted"] as? Boolean ?: false,
            syncPending = false
        )
    }

    private fun reminderFromMap(docId: String, data: Map<String, Any?>?): ReminderEntity? {
        if (data == null) return null
        return ReminderEntity(
            id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId,
            vehicleId = data["vehicleId"] as? String ?: return null,
            title = data["title"] as? String ?: "",
            category = data["category"] as? String ?: "Service",
            dueOdometerKm = (data["dueOdometerKm"] as? Number)?.toDouble(),
            intervalKm = (data["intervalKm"] as? Number)?.toDouble(),
            dueDate = data["dueDate"] as? String,
            intervalMonths = (data["intervalMonths"] as? Number)?.toInt(),
            estimatedCost = (data["estimatedCost"] as? Number)?.toDouble() ?: 0.0,
            notes = data["notes"] as? String ?: "",
            isCompleted = data["isCompleted"] as? Boolean ?: false,
            lastCompletedDate = data["lastCompletedDate"] as? String,
            lastCompletedOdometerKm = (data["lastCompletedOdometerKm"] as? Number)?.toDouble(),
            isDeleted = data["isDeleted"] as? Boolean ?: false,
            syncPending = false,
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: 0L
        )
    }
}
