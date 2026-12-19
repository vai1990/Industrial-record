package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AssetCategory
import com.example.data.model.AssetHistoryEvent
import com.example.data.model.AssetStatus
import com.example.data.model.ElectricalAsset
import com.example.data.model.Factory
import com.example.data.model.FactoryInvite
import com.example.data.model.FactoryMember
import com.example.data.model.FaultTicket
import com.example.data.model.HistoryEventType
import com.example.data.model.MemberRole
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import java.security.SecureRandom

class ElectroTrackRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("कृपया प्रथम Google ने साइन-इन करा.")

    private fun generateJoinCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    private fun <T> Flow<T>.logAndRethrow(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    // ---- User Profile (strictly private owner-only) ----
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        email: String?,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            val safeName = displayName.trim().ifBlank { "इलेक्ट्रिशन" }.take(100)
            val safeEmail = email?.trim()?.take(160)
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!safeEmail.isNullOrBlank()) {
                    updates["email"] = safeEmail
                }
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setActiveFactory(factoryId: String, factoryName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid).update(
                mapOf(
                    "activeFactoryId" to factoryId.take(128),
                    "activeFactoryName" to factoryName.take(120),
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

    // ---- Factories & Invites ----
    fun observeMyFactories(userId: String): Flow<List<Factory>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "factories"
        emitAll(
            db.collection("factories")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Factory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun createFactory(
        factoryName: String,
        plantLocation: String,
        creatorDisplayName: String,
        designation: String,
    ): Result<Factory> {
        return try {
            val uid = requireUserId()
            val cleanName = factoryName.trim().take(120)
            require(cleanName.length >= 2) { "फॅक्टरीचे नाव किमान २ अक्षरांचे असावे." }
            val cleanLocation = plantLocation.trim().take(160)
            val cleanDisplay = creatorDisplayName.trim().ifBlank { "मुख्य इलेक्ट्रिशन" }.take(100)
            val cleanDesignation = designation.trim().ifBlank { "मुख्य इलेक्ट्रिशन" }.take(80)

            var joinCode = generateJoinCode()
            // Ensure invite code doesn't collide
            repeat(4) {
                val existing = db.collection("factory_invites").document(joinCode).get().await()
                if (!existing.exists()) return@repeat
                joinCode = generateJoinCode()
            }

            val factoryRef = db.collection("factories").document()
            val inviteRef = db.collection("factory_invites").document(joinCode)
            val memberRef = factoryRef.collection("members").document(uid)

            val factoryData = mapOf(
                "name" to cleanName,
                "plantLocation" to cleanLocation.takeIf { it.isNotBlank() },
                "joinCode" to joinCode,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val inviteData = mapOf(
                "factoryId" to factoryRef.id,
                "factoryName" to cleanName,
                "ownerId" to uid,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val memberData = mapOf(
                "userId" to uid,
                "displayName" to cleanDisplay,
                "role" to MemberRole.LEAD.name,
                "designation" to cleanDesignation,
                "joinCode" to joinCode,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.set(factoryRef, factoryData)
            batch.set(inviteRef, inviteData)
            batch.set(memberRef, memberData)
            batch.update(
                userRef,
                mapOf(
                    "activeFactoryId" to factoryRef.id,
                    "activeFactoryName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()

            Result.success(
                Factory(
                    id = factoryRef.id,
                    name = cleanName,
                    plantLocation = cleanLocation,
                    joinCode = joinCode,
                    ownerId = uid,
                    memberUids = listOf(uid),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "factories")
            Result.failure(e)
        }
    }

    suspend fun joinFactoryByCode(
        rawCode: String,
        displayName: String,
        designation: String,
    ): Result<FactoryInvite> {
        val cleanCode = rawCode.trim().uppercase()
        return try {
            val uid = requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) {
                "कृपया ६ अक्षरांचा योग्य जॉईन कोड टाका."
            }
            val cleanDisplay = displayName.trim().ifBlank { "सहकारी" }.take(100)
            val cleanDesignation = designation.trim().ifBlank { "मेंटेनन्स सहकारी" }.take(80)

            val inviteSnap = db.collection("factory_invites").document(cleanCode).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("हा जॉईन कोड सापडला नाही. कृपया पुन्हा तपासा."))
            }
            val invite = inviteSnap.toObject(
                FactoryInvite::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("निमंत्रण माहिती वाचता आली नाही."))

            if (!invite.active) {
                return Result.failure(IllegalStateException("हा जॉईन कोड सध्या बंद करण्यात आला आहे."))
            }

            val factoryRef = db.collection("factories").document(invite.factoryId)
            val memberRef = factoryRef.collection("members").document(uid)
            val existingMember = memberRef.get().await()
            val userRef = db.collection("users").document(uid)

            if (existingMember.exists()) {
                userRef.update(
                    mapOf(
                        "activeFactoryId" to invite.factoryId,
                        "activeFactoryName" to invite.factoryName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                return Result.success(invite)
            }

            val batch = db.batch()
            batch.set(
                memberRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanDisplay,
                    "role" to MemberRole.COLLEAGUE.name,
                    "designation" to cleanDesignation,
                    "joinCode" to cleanCode,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                factoryRef,
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "activeFactoryId" to invite.factoryId,
                    "activeFactoryName" to invite.factoryName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "factory_invites/$cleanCode")
            Result.failure(e)
        }
    }

    // ---- Real-time Factory Subcollection Streams ----
    fun observeMembers(factoryId: String): Flow<List<FactoryMember>> = flow {
        val uid = requireUserId()
        val path = "factories/$factoryId/members"
        emitAll(
            db.collection("factories").document(factoryId).collection("members")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FactoryMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<FactoryMember> { it.role != MemberRole.LEAD.name }.thenBy { it.displayName })
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeAssets(factoryId: String): Flow<List<ElectricalAsset>> = flow {
        val uid = requireUserId()
        val path = "factories/$factoryId/assets"
        emitAll(
            db.collection("factories").document(factoryId).collection("assets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ElectricalAsset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeTickets(factoryId: String): Flow<List<FaultTicket>> = flow {
        val uid = requireUserId()
        val path = "factories/$factoryId/tickets"
        emitAll(
            db.collection("factories").document(factoryId).collection("tickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FaultTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeHistory(factoryId: String): Flow<List<AssetHistoryEvent>> = flow {
        val uid = requireUserId()
        val path = "factories/$factoryId/history"
        emitAll(
            db.collection("factories").document(factoryId).collection("history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AssetHistoryEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    // ---- Assets CRUD + History ----
    suspend fun addAsset(
        factoryId: String,
        assetCode: String,
        name: String,
        category: AssetCategory,
        currentLocation: String,
        status: AssetStatus,
        serialNumber: String,
        specs: String,
        performerName: String,
        performerRole: MemberRole,
    ): Result<String> {
        val path = "factories/$factoryId/assets"
        return try {
            val uid = requireUserId()
            val cleanCode = assetCode.trim().uppercase().take(40)
            val cleanName = name.trim().take(140)
            val cleanLocation = currentLocation.trim().take(160)
            require(cleanCode.isNotBlank()) { "वस्तूचा कोड आवश्यक आहे (उदा. MTR-104)." }
            require(cleanName.isNotBlank()) { "वस्तूचे नाव आवश्यक आहे." }
            require(cleanLocation.isNotBlank()) { "सध्याचे ठिकाण आवश्यक आहे." }

            val assetRef = db.collection("factories").document(factoryId).collection("assets").document()
            val historyRef = db.collection("factories").document(factoryId).collection("history").document()

            val assetPayload = mapOf(
                "assetCode" to cleanCode,
                "name" to cleanName,
                "category" to category.name,
                "currentLocation" to cleanLocation,
                "status" to status.name,
                "serialNumber" to serialNumber.trim().take(80).takeIf { it.isNotBlank() },
                "specs" to specs.trim().take(300).takeIf { it.isNotBlank() },
                "updatedByUid" to uid,
                "updatedByName" to performerName.trim().ifBlank { "इलेक्ट्रिशन" }.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val historyPayload = mapOf(
                "assetId" to assetRef.id,
                "assetCode" to cleanCode,
                "assetName" to cleanName,
                "eventType" to HistoryEventType.ASSET_ADDED.name,
                "toLocation" to cleanLocation,
                "summary" to "नवीन वस्तू जोडली (${category.marathiLabel}) — ठिकाण: $cleanLocation".take(600),
                "performedByUid" to uid,
                "performedByName" to performerName.trim().ifBlank { "इलेक्ट्रिशन" }.take(100),
                "performedByRole" to performerRole.name,
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(assetRef, assetPayload)
            batch.set(historyRef, historyPayload)
            batch.commit().await()
            Result.success(assetRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun moveOrUpdateAssetLocation(
        factoryId: String,
        asset: ElectricalAsset,
        newLocation: String,
        newStatus: AssetStatus,
        summaryNote: String,
        performerName: String,
        performerRole: MemberRole,
    ): Result<Unit> {
        val path = "factories/$factoryId/assets/${asset.id}"
        return try {
            val uid = requireUserId()
            require(asset.id.isNotBlank()) { "वस्तू आयडी रिकामा आहे." }
            val cleanLocation = newLocation.trim().take(160)
            require(cleanLocation.isNotBlank()) { "नवीन ठिकाण आवश्यक आहे." }

            val assetRef = db.collection("factories").document(factoryId).collection("assets").document(asset.id)
            val historyRef = db.collection("factories").document(factoryId).collection("history").document()

            val eventType = when (newStatus) {
                AssetStatus.STORE -> HistoryEventType.STORED
                AssetStatus.SCRAPPED -> HistoryEventType.SCRAPPED
                else -> HistoryEventType.MOVED_INSTALLED
            }
            val finalSummary = summaryNote.trim().ifBlank {
                "${asset.currentLocation} → $cleanLocation (${newStatus.marathiLabel})"
            }.take(600)

            val batch = db.batch()
            batch.update(
                assetRef,
                mapOf(
                    "currentLocation" to cleanLocation,
                    "status" to newStatus.name,
                    "updatedByUid" to uid,
                    "updatedByName" to performerName.trim().ifBlank { "इलेक्ट्रिशन" }.take(100),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                historyRef,
                mapOf(
                    "assetId" to asset.id,
                    "assetCode" to asset.assetCode.take(40),
                    "assetName" to asset.name.take(140),
                    "eventType" to eventType.name,
                    "fromLocation" to asset.currentLocation.take(160),
                    "toLocation" to cleanLocation,
                    "summary" to finalSummary,
                    "performedByUid" to uid,
                    "performedByName" to performerName.trim().ifBlank { "इलेक्ट्रिशन" }.take(100),
                    "performedByRole" to performerRole.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(factoryId: String, assetId: String): Result<Unit> {
        val path = "factories/$factoryId/assets/$assetId"
        return try {
            requireUserId()
            require(assetId.isNotBlank())
            db.collection("factories").document(factoryId)
                .collection("assets").document(assetId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Fault Reporting (Colleague OR Electrician) ----
    suspend fun reportFault(
        factoryId: String,
        asset: ElectricalAsset,
        removedFromLocation: String,
        faultDescription: String,
        priority: TicketPriority,
        reporterName: String,
        reporterRole: MemberRole,
    ): Result<String> {
        val path = "factories/$factoryId/tickets"
        return try {
            val uid = requireUserId()
            val cleanLocation = removedFromLocation.trim().take(160)
            val cleanDesc = faultDescription.trim().take(600)
            val cleanReporter = reporterName.trim().ifBlank { "सहकारी" }.take(100)
            require(asset.id.isNotBlank()) { "कृपया योग्य वस्तू निवडा." }
            require(cleanLocation.isNotBlank()) { "वस्तू कुठे लागली होती / कुठून काढली ते लिहा." }
            require(cleanDesc.isNotBlank()) { "बिघाडाचे कारण किंवा माहिती लिहा." }

            val factoryRef = db.collection("factories").document(factoryId)
            val ticketRef = factoryRef.collection("tickets").document()
            val assetRef = factoryRef.collection("assets").document(asset.id)
            val historyRef = factoryRef.collection("history").document()

            val batch = db.batch()
            batch.set(
                ticketRef,
                mapOf(
                    "assetId" to asset.id,
                    "assetCode" to asset.assetCode.take(40),
                    "assetName" to asset.name.take(140),
                    "status" to TicketStatus.REPORTED.name,
                    "priority" to priority.name,
                    "removedFromLocation" to cleanLocation,
                    "faultDescription" to cleanDesc,
                    "reportedByUid" to uid,
                    "reportedByName" to cleanReporter,
                    "repairCostInr" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                assetRef,
                mapOf(
                    "status" to AssetStatus.FAULTY.name,
                    "lastFaultSummary" to cleanDesc.take(300),
                    "updatedByUid" to uid,
                    "updatedByName" to cleanReporter,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                historyRef,
                mapOf(
                    "assetId" to asset.id,
                    "assetCode" to asset.assetCode.take(40),
                    "assetName" to asset.name.take(140),
                    "ticketId" to ticketRef.id,
                    "eventType" to HistoryEventType.FAULT_REPORTED.name,
                    "fromLocation" to cleanLocation,
                    "summary" to "बिघाड नोंद (${priority.marathiLabel}): $cleanDesc".take(600),
                    "performedByUid" to uid,
                    "performedByName" to cleanReporter,
                    "performedByRole" to reporterRole.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(ticketRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Electrician Repair Dispatch / Update ----
    suspend fun updateTicketRepairDetails(
        factoryId: String,
        ticket: FaultTicket,
        newStatus: TicketStatus,
        vendorOrDestination: String,
        workRequired: String,
        dispatchDate: String,
        expectedReturnDate: String,
        repairCostInr: Long,
        repairNotes: String,
        performerName: String,
        performerRole: MemberRole,
    ): Result<Unit> {
        val path = "factories/$factoryId/tickets/${ticket.id}"
        return try {
            val uid = requireUserId()
            require(ticket.id.isNotBlank()) { "तिकीट आयडी रिकामा आहे." }
            require(ticket.status != TicketStatus.CLOSED.name) { "पूर्ण झालेले तिकीट बदलता येत नाही." }

            val cleanVendor = vendorOrDestination.trim().take(160)
            val cleanWork = workRequired.trim().take(600)
            val cleanDispatch = dispatchDate.trim().take(32)
            val cleanEta = expectedReturnDate.trim().take(32)
            val cleanNotes = repairNotes.trim().take(600)
            val cleanCost = repairCostInr.coerceIn(0L, 100_000_000L)
            val cleanPerformer = performerName.trim().ifBlank { "इलेक्ट्रिशन" }.take(100)

            val factoryRef = db.collection("factories").document(factoryId)
            val ticketRef = factoryRef.collection("tickets").document(ticket.id)
            val assetRef = factoryRef.collection("assets").document(ticket.assetId)
            val historyRef = factoryRef.collection("history").document()

            val ticketUpdate = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "repairCostInr" to cleanCost,
                "assignedToUid" to uid,
                "assignedToName" to cleanPerformer,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanVendor.isNotBlank()) ticketUpdate["vendorOrDestination"] = cleanVendor
            if (cleanWork.isNotBlank()) ticketUpdate["workRequired"] = cleanWork
            if (cleanDispatch.isNotBlank()) ticketUpdate["dispatchDate"] = cleanDispatch
            if (cleanEta.isNotBlank()) ticketUpdate["expectedReturnDate"] = cleanEta
            if (cleanNotes.isNotBlank()) ticketUpdate["repairNotes"] = cleanNotes

            val nextAssetStatus = when (newStatus) {
                TicketStatus.REPORTED -> AssetStatus.FAULTY
                TicketStatus.SENT_FOR_REPAIR, TicketStatus.IN_PROGRESS -> AssetStatus.IN_REPAIR
                TicketStatus.READY_RETURN -> AssetStatus.STORE
                TicketStatus.REINSTALLED, TicketStatus.CLOSED -> AssetStatus.INSTALLED
            }
            val nextAssetLocation = when {
                (newStatus == TicketStatus.SENT_FOR_REPAIR || newStatus == TicketStatus.IN_PROGRESS) &&
                    cleanVendor.isNotBlank() -> cleanVendor
                newStatus == TicketStatus.READY_RETURN -> "इलेक्ट्रिकल स्टोअर (दुरुस्त)"
                else -> null
            }

            val assetUpdate = mutableMapOf<String, Any>(
                "status" to nextAssetStatus.name,
                "updatedByUid" to uid,
                "updatedByName" to cleanPerformer,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!nextAssetLocation.isNullOrBlank()) {
                assetUpdate["currentLocation"] = nextAssetLocation
            }

            val historyEventType = when (newStatus) {
                TicketStatus.SENT_FOR_REPAIR -> HistoryEventType.SENT_FOR_REPAIR
                TicketStatus.READY_RETURN -> HistoryEventType.RETURNED
                TicketStatus.CLOSED -> HistoryEventType.CLOSED
                else -> HistoryEventType.REPAIR_UPDATED
            }

            val summaryParts = buildList {
                add(newStatus.marathiLabel)
                if (cleanVendor.isNotBlank()) add("ठिकाण: $cleanVendor")
                if (cleanWork.isNotBlank()) add("काम: $cleanWork")
                if (cleanEta.isNotBlank()) add("अपेक्षित परत तारीख: $cleanEta")
                if (cleanCost > 0L) add("खर्च: ₹$cleanCost")
                if (cleanNotes.isNotBlank()) add("टिप: $cleanNotes")
            }

            val historyPayload = mapOf(
                "assetId" to ticket.assetId,
                "assetCode" to ticket.assetCode.take(40),
                "assetName" to ticket.assetName.take(140),
                "ticketId" to ticket.id,
                "eventType" to historyEventType.name,
                "fromLocation" to ticket.removedFromLocation.take(160).takeIf { it.isNotBlank() },
                "toLocation" to (cleanVendor.ifBlank { nextAssetLocation ?: "" }).take(160).takeIf { it.isNotBlank() },
                "summary" to summaryParts.joinToString(" • ").take(600),
                "expectedReturnDate" to cleanEta.takeIf { it.isNotBlank() },
                "performedByUid" to uid,
                "performedByName" to cleanPerformer,
                "performedByRole" to performerRole.name,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val batch = db.batch()
            batch.update(ticketRef, ticketUpdate)
            batch.update(assetRef, assetUpdate)
            batch.set(historyRef, historyPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Complete Return & Reinstall at New/Same Location ----
    suspend fun reinstallFromTicket(
        factoryId: String,
        ticket: FaultTicket,
        reinstalledLocation: String,
        sendToStore: Boolean,
        closeTicket: Boolean,
        finalNote: String,
        performerName: String,
        performerRole: MemberRole,
    ): Result<Unit> {
        val path = "factories/$factoryId/tickets/${ticket.id}"
        return try {
            val uid = requireUserId()
            require(ticket.status != TicketStatus.CLOSED.name) { "हे तिकीट आधीच पूर्ण झाले आहे." }
            val cleanLocation = if (sendToStore) {
                reinstalledLocation.trim().ifBlank { "इलेक्ट्रिकल स्टोअर रूम" }
            } else {
                reinstalledLocation.trim()
            }.take(160)
            require(cleanLocation.isNotBlank()) { "वस्तू कोठे बसवली ते ठिकाण लिहा." }

            val cleanPerformer = performerName.trim().ifBlank { "इलेक्ट्रिशन" }.take(100)
            val ticketStatus = if (closeTicket) TicketStatus.CLOSED else TicketStatus.REINSTALLED
            val assetStatus = if (sendToStore) AssetStatus.STORE else AssetStatus.INSTALLED
            val eventType = if (sendToStore) HistoryEventType.STORED else HistoryEventType.MOVED_INSTALLED

            val factoryRef = db.collection("factories").document(factoryId)
            val ticketRef = factoryRef.collection("tickets").document(ticket.id)
            val assetRef = factoryRef.collection("assets").document(ticket.assetId)
            val historyRef = factoryRef.collection("history").document()

            val ticketUpdate = mutableMapOf<String, Any>(
                "status" to ticketStatus.name,
                "reinstalledLocation" to cleanLocation,
                "assignedToUid" to uid,
                "assignedToName" to cleanPerformer,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (finalNote.isNotBlank()) {
                ticketUpdate["repairNotes"] = finalNote.trim().take(600)
            }

            val summary = buildString {
                if (sendToStore) append("दुरुस्त होऊन स्टोअरमध्ये ठेवले: ")
                else append("पुन्हा बसवले: ")
                append("${ticket.removedFromLocation} → $cleanLocation")
                if (finalNote.isNotBlank()) append(" • ${finalNote.trim()}")
            }.take(600)

            val batch = db.batch()
            batch.update(ticketRef, ticketUpdate)
            batch.update(
                assetRef,
                mapOf(
                    "status" to assetStatus.name,
                    "currentLocation" to cleanLocation,
                    "updatedByUid" to uid,
                    "updatedByName" to cleanPerformer,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                historyRef,
                mapOf(
                    "assetId" to ticket.assetId,
                    "assetCode" to ticket.assetCode.take(40),
                    "assetName" to ticket.assetName.take(140),
                    "ticketId" to ticket.id,
                    "eventType" to eventType.name,
                    "fromLocation" to ticket.removedFromLocation.take(160),
                    "toLocation" to cleanLocation,
                    "summary" to summary,
                    "performedByUid" to uid,
                    "performedByName" to cleanPerformer,
                    "performedByRole" to performerRole.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
