package com.example.data.remote

import com.example.data.local.CardEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.SakuKuDatabase
import com.example.data.local.TransactionEntity
import com.example.model.SyncSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

class CloudSyncRepository(
    private val firestore: FirebaseFirestore,
    private val localDb: SakuKuDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum sinkronisasi.")
        check(uid == expectedUserId) { "Akun Google aktif berubah; membatalkan sinkronisasi lintas akun." }
        return uid
    }

    fun observeRemoteTransactionCount(userId: String): Flow<Int> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            firestore.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransactionSyncDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).count { !it.deleted }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncAll(userId: String): Result<SyncSummary> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userDoc = firestore.collection("users").document(uid)
            val cardCol = userDoc.collection("cards")
            val catCol = userDoc.collection("categories")
            val txCol = userDoc.collection("transactions")

            var pushed = 0
            var pulled = 0

            // 1. Sync Categories
            currentPath = "users/$uid/categories"
            val remoteCats = catCol.get().await()
                .toObjects(CategorySyncDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .associateBy { it.id }
            val localCats = localDb.categoryDao().getAllCategoriesIncludingDeleted(uid).associateBy { it.id }

            for ((id, remote) in remoteCats) {
                val local = localCats[id]
                if (local == null || remote.clientUpdatedAt > local.clientUpdatedAt) {
                    localDb.categoryDao().upsertCategory(remote.toEntity())
                    pulled++
                }
            }
            for ((id, local) in localCats) {
                val remote = remoteCats[id]
                if (remote == null) {
                    currentPath = "users/$uid/categories/$id"
                    catCol.document(id).set(CategorySyncDto.toCreateMap(local, uid)).await()
                    localDb.categoryDao().markCategorySynced(id)
                    pushed++
                } else if (!local.isSynced && local.clientUpdatedAt >= remote.clientUpdatedAt) {
                    currentPath = "users/$uid/categories/$id"
                    catCol.document(id).update(CategorySyncDto.toUpdateMap(local)).await()
                    localDb.categoryDao().markCategorySynced(id)
                    pushed++
                }
            }

            // 2. Sync Cards
            currentPath = "users/$uid/cards"
            val remoteCards = cardCol.get().await()
                .toObjects(CardSyncDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .associateBy { it.id }
            val localCards = localDb.cardDao().getAllCardsIncludingDeleted(uid).associateBy { it.id }

            for ((id, remote) in remoteCards) {
                val local = localCards[id]
                if (local == null || remote.clientUpdatedAt > local.clientUpdatedAt) {
                    val preservedLocalImage = if (local?.customPhotoKey == remote.customPhotoKey) local?.customImagePath else null
                    localDb.cardDao().upsertCard(remote.toEntity(preservedLocalImage))
                    pulled++
                }
            }
            for ((id, local) in localCards) {
                val remote = remoteCards[id]
                if (remote == null) {
                    currentPath = "users/$uid/cards/$id"
                    cardCol.document(id).set(CardSyncDto.toCreateMap(local, uid)).await()
                    localDb.cardDao().markCardSynced(id)
                    pushed++
                } else if (!local.isSynced && local.clientUpdatedAt >= remote.clientUpdatedAt) {
                    currentPath = "users/$uid/cards/$id"
                    cardCol.document(id).update(CardSyncDto.toUpdateMap(local)).await()
                    localDb.cardDao().markCardSynced(id)
                    pushed++
                }
            }

            // 3. Sync Transactions
            currentPath = "users/$uid/transactions"
            val remoteTxs = txCol.get().await()
                .toObjects(TransactionSyncDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .associateBy { it.id }
            val localTxs = localDb.transactionDao().getAllTransactionsIncludingDeleted(uid).associateBy { it.id }

            for ((id, remote) in remoteTxs) {
                val local = localTxs[id]
                if (local == null || remote.clientUpdatedAt > local.clientUpdatedAt) {
                    localDb.transactionDao().upsertTransaction(remote.toEntity())
                    pulled++
                }
            }
            for ((id, local) in localTxs) {
                val remote = remoteTxs[id]
                if (remote == null) {
                    currentPath = "users/$uid/transactions/$id"
                    txCol.document(id).set(TransactionSyncDto.toCreateMap(local, uid)).await()
                    localDb.transactionDao().markTransactionSynced(id)
                    pushed++
                } else if (!local.isSynced && local.clientUpdatedAt >= remote.clientUpdatedAt) {
                    currentPath = "users/$uid/transactions/$id"
                    txCol.document(id).update(TransactionSyncDto.toUpdateMap(local)).await()
                    localDb.transactionDao().markTransactionSynced(id)
                    pushed++
                }
            }

            Result.success(
                SyncSummary(
                    pushedCount = pushed,
                    pulledCount = pulled,
                    syncedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun pushCard(userId: String, card: CardEntity): Result<Unit> {
        val path = "users/$userId/cards/${card.id}"
        return try {
            val uid = requireUserId(userId)
            val docRef = firestore.collection("users").document(uid).collection("cards").document(card.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(CardSyncDto.toUpdateMap(card)).await()
            } else {
                docRef.set(CardSyncDto.toCreateMap(card, uid)).await()
            }
            localDb.cardDao().markCardSynced(card.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushTransaction(userId: String, tx: TransactionEntity): Result<Unit> {
        val path = "users/$userId/transactions/${tx.id}"
        return try {
            val uid = requireUserId(userId)
            val docRef = firestore.collection("users").document(uid).collection("transactions").document(tx.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(TransactionSyncDto.toUpdateMap(tx)).await()
            } else {
                docRef.set(TransactionSyncDto.toCreateMap(tx, uid)).await()
            }
            localDb.transactionDao().markTransactionSynced(tx.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushCategory(userId: String, category: CategoryEntity): Result<Unit> {
        val path = "users/$userId/categories/${category.id}"
        return try {
            val uid = requireUserId(userId)
            val docRef = firestore.collection("users").document(uid).collection("categories").document(category.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(CategorySyncDto.toUpdateMap(category)).await()
            } else {
                docRef.set(CategorySyncDto.toCreateMap(category, uid)).await()
            }
            localDb.categoryDao().markCategorySynced(category.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
